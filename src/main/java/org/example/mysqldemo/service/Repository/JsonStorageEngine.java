package org.example.mysqldemo.service.Repository;


import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import org.example.mysqldemo.Analyzer.ExpressionAnalyzer;
import org.example.mysqldemo.dto.Row;
import org.example.mysqldemo.entity.DeleteQuery;
import org.example.mysqldemo.entity.InsertQuery;
import org.example.mysqldemo.entity.SelectQuery;
import org.example.mysqldemo.entity.UpdateQuery;
import org.example.mysqldemo.entity.ast.ConditionNode;
import org.example.mysqldemo.entity.ast.Expression;
import org.example.mysqldemo.index.Index;
import org.example.mysqldemo.service.IndexManager;
import org.example.mysqldemo.service.tx.TxCommitIntent;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

@Repository
public class JsonStorageEngine {

    private final ObjectMapper mapper;
    private final IndexManager indexManager;
    private final ExpressionAnalyzer expressionAnalyzer;
    private final String dataDir;

    /**
     * 表文件与内存索引共用一把读写锁：
     * - 读（select / 索引搜索 / load）共享，可并发
     * - 写（insert/update/delete/save）独占，与所有读互斥
     */
    private final ReadWriteLock rwLock = new ReentrantReadWriteLock();

    /** 事务内延迟落盘：true 时 save 只更新内存缓存 */
    private final AtomicBoolean delayPersist = new AtomicBoolean(false);

    /** 表级内存缓存（事务脏读对本进程可见；单活事务下可接受） */
    private final Map<String, List<Row>> tableCache = new HashMap<>();

    /**
     * 主键哈希回表：table -> (id -> Row)。
     * 与 tableCache 中 Row 为同一引用；二级索引命中 id 后 O(1) 取行，避免全表嵌套扫描。
     */
    private final Map<String, Map<String, Row>> pkIndex = new HashMap<>();

    /** 事务内被修改过、待 COMMIT 刷盘的表 */
    private final Set<String> dirtyTables = new LinkedHashSet<>();

    public JsonStorageEngine(ObjectMapper mapper,
                             IndexManager indexManager,
                             ExpressionAnalyzer expressionAnalyzer,
                             @Value("${storage.data-dir:data/}") String dataDir) {
        this.mapper = mapper;
        this.indexManager = indexManager;
        this.expressionAnalyzer = expressionAnalyzer;
        this.dataDir = dataDir.endsWith("/") || dataDir.endsWith("\\") ? dataDir : dataDir + "/";
    }

    @PostConstruct
    public void initIndex() {
        recoverIfNeeded();
        reloadIndexFromDisk();
    }

    public String getDataDir() {
        return dataDir;
    }

    /**
     * 启动恢复：发现未完成的 COMMIT 时用 .bak 还原，保证崩溃安全。
     */
    public void recoverIfNeeded() {
        rwLock.writeLock().lock();
        try {
            TxCommitIntent intent = readCommitIntentUnlocked();
            if (intent == null) {
                return;
            }
            if (TxCommitIntent.STATUS_COMMITTING.equals(intent.getStatus())) {
                restoreFromBackupUnlocked(intent.getDirtyTables());
                deleteCommitIntentUnlocked();
                clearTableCachesUnlocked();
                reloadIndexFromDiskUnlocked();
            } else if (TxCommitIntent.STATUS_COMMITTED.equals(intent.getStatus())) {
                // 提交已完成但清理中断：删 bak 与意图即可
                deleteBackupsUnlocked(intent.getDirtyTables());
                deleteCommitIntentUnlocked();
            } else {
                deleteCommitIntentUnlocked();
            }
        } finally {
            rwLock.writeLock().unlock();
        }
    }

    public void reloadIndexFromDisk() {
        rwLock.writeLock().lock();
        try {
            reloadIndexFromDiskUnlocked();
        } finally {
            rwLock.writeLock().unlock();
        }
    }

    private void reloadIndexFromDiskUnlocked() {
        File file = new File(dataDir + "index.json");

        if (!file.exists() || file.length() == 0) {
            indexManager.setIndexes(new HashMap<>());
            return;
        }
        try {
            indexManager.setIndexes(mapper.readValue(file, new TypeReference<>() {
            }));
            indexManager.rebuildLeafLinks();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public void enterTransactionMode() {
        rwLock.writeLock().lock();
        try {
            delayPersist.set(true);
            dirtyTables.clear();
        } finally {
            rwLock.writeLock().unlock();
        }
    }

    /**
     * @param invalidateCache true=回滚后丢弃缓存（随后从磁盘加载已提交版本）
     */
    public void exitTransactionMode(boolean invalidateCache) {
        rwLock.writeLock().lock();
        try {
            delayPersist.set(false);
            dirtyTables.clear();
            if (invalidateCache) {
                clearTableCachesUnlocked();
            }
        } finally {
            rwLock.writeLock().unlock();
        }
    }

    public Set<String> getDirtyTables() {
        rwLock.readLock().lock();
        try {
            return new LinkedHashSet<>(dirtyTables);
        } finally {
            rwLock.readLock().unlock();
        }
    }

    /**
     * COMMIT 第一步：写意图文件，并为脏表与索引建立 .bak。
     */
    public void beginCommit(String txId, Collection<String> tables) {
        rwLock.writeLock().lock();
        try {
            List<String> dirty = tables == null ? new ArrayList<>() : new ArrayList<>(tables);
            ensureTxDirUnlocked();

            TxCommitIntent intent = TxCommitIntent.builder()
                    .txId(txId)
                    .status(TxCommitIntent.STATUS_COMMITTING)
                    .dirtyTables(dirty)
                    .startedAtEpochMs(System.currentTimeMillis())
                    .build();
            writeCommitIntentUnlocked(intent);

            for (String table : dirty) {
                backupIfExistsUnlocked(tableFile(table), tableBakFile(table));
            }
            backupIfExistsUnlocked(indexFile(), indexBakFile());
        } finally {
            rwLock.writeLock().unlock();
        }
    }

    /** COMMIT：把脏表刷到磁盘（调用前应已 beginCommit） */
    public void flushDirtyTables() {
        rwLock.writeLock().lock();
        try {
            for (String table : new ArrayList<>(dirtyTables)) {
                List<Row> rows = tableCache.get(table);
                if (rows != null) {
                    persistTableToDiskUnlocked(table, rows);
                }
            }
            dirtyTables.clear();
        } finally {
            rwLock.writeLock().unlock();
        }
    }

    /**
     * COMMIT 成功收尾：标记已提交、删除 bak 与意图文件。
     */
    public void finishCommit(String txId, Collection<String> tables) {
        rwLock.writeLock().lock();
        try {
            List<String> dirty = tables == null ? new ArrayList<>() : new ArrayList<>(tables);
            TxCommitIntent intent = TxCommitIntent.builder()
                    .txId(txId)
                    .status(TxCommitIntent.STATUS_COMMITTED)
                    .dirtyTables(dirty)
                    .startedAtEpochMs(System.currentTimeMillis())
                    .build();
            writeCommitIntentUnlocked(intent);
            deleteBackupsUnlocked(dirty);
            deleteCommitIntentUnlocked();
        } finally {
            rwLock.writeLock().unlock();
        }
    }

    /**
     * COMMIT 失败或崩溃恢复：用 .bak 还原表与索引，删除意图文件，清空缓存。
     */
    public void abortCommitRestore() {
        rwLock.writeLock().lock();
        try {
            TxCommitIntent intent = readCommitIntentUnlocked();
            List<String> tables = intent != null && intent.getDirtyTables() != null
                    ? intent.getDirtyTables()
                    : new ArrayList<>(dirtyTables);
            restoreFromBackupUnlocked(tables);
            deleteCommitIntentUnlocked();
            clearTableCachesUnlocked();
            reloadIndexFromDiskUnlocked();
        } finally {
            rwLock.writeLock().unlock();
        }
    }

    /** 测试/运维：主动丢弃内存表缓存 */
    public void invalidateTableCache() {
        rwLock.writeLock().lock();
        try {
            clearTableCachesUnlocked();
        } finally {
            rwLock.writeLock().unlock();
        }
    }

    /** 测试用：主键映射中的行数（表未加载时为 0） */
    public int primaryKeyCount(String table) {
        rwLock.readLock().lock();
        try {
            Map<String, Row> map = pkIndex.get(table);
            return map == null ? 0 : map.size();
        } finally {
            rwLock.readLock().unlock();
        }
    }

    private void clearTableCachesUnlocked() {
        tableCache.clear();
        pkIndex.clear();
    }

    public void saveIndex(Map<String, Map<String, Index>> indexes) {
        rwLock.writeLock().lock();
        try {
            if (delayPersist.get()) {
                return;
            }
            persistIndexToDiskUnlocked(indexes);
        } finally {
            rwLock.writeLock().unlock();
        }
    }

    /** COMMIT 专用：无视 delayPersist，强制写 index.json */
    public void forceSaveIndex(Map<String, Map<String, Index>> indexes) {
        rwLock.writeLock().lock();
        try {
            persistIndexToDiskUnlocked(indexes);
        } finally {
            rwLock.writeLock().unlock();
        }
    }

    private void persistIndexToDiskUnlocked(Map<String, Map<String, Index>> indexes) {
        File dir = new File(dataDir);
        if (!dir.exists()) {
            dir.mkdirs();
        }
        File file = indexFile();
        File tmp = new File(dataDir + "index.json.tmp");
        try {
            mapper.writerWithDefaultPrettyPrinter().writeValue(tmp, indexes);
            replaceAtomically(tmp, file);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public void insert(InsertQuery query) {
        String table = query.getTable();
        List<String> columns = query.getColumn();
        List<String> values = query.getValue();
        rwLock.writeLock().lock();
        try {
            List<Row> rows = loadTableUnlocked(table);

            Row row = new Row();
            for (int i = 0; i < columns.size(); i++) {
                row.put(columns.get(i), values.get(i));
            }
            indexManager.insert(query.getTable(), row);

            rows.add(row);
            pkPutUnlocked(table, row);

            saveTableUnlocked(table, rows, false);
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException("insert failed: " + e.getMessage(), e);
        } finally {
            rwLock.writeLock().unlock();
        }
    }

    public List<Row> loadTable(String table) {
        rwLock.readLock().lock();
        try {
            return loadTableUnlocked(table);
        } finally {
            rwLock.readLock().unlock();
        }
    }

    private List<Row> loadTableUnlocked(String table) {
        List<Row> cached = tableCache.get(table);
        if (cached != null) {
            ensurePkIndexUnlocked(table, cached);
            return cached;
        }
        List<Row> fromDisk = loadTableFromDisk(table);
        tableCache.put(table, fromDisk);
        rebuildPkIndexUnlocked(table, fromDisk);
        return fromDisk;
    }

    private void ensurePkIndexUnlocked(String table, List<Row> rows) {
        if (!pkIndex.containsKey(table)) {
            rebuildPkIndexUnlocked(table, rows);
        }
    }

    private void pkPutUnlocked(String table, Row row) {
        if (row == null || row.get("id") == null) {
            return;
        }
        pkIndex.computeIfAbsent(table, t -> new HashMap<>()).put(row.get("id"), row);
    }

    private void rebuildPkIndexUnlocked(String table, List<Row> rows) {
        Map<String, Row> map = new HashMap<>();
        if (rows != null) {
            for (Row row : rows) {
                if (row != null && row.get("id") != null) {
                    map.put(row.get("id"), row);
                }
            }
        }
        pkIndex.put(table, map);
    }

    private List<Row> loadTableFromDisk(String table) {
        File file = tableFile(table);

        if (!file.exists()) {
            return new ArrayList<>();
        }
        if (file.length() == 0) {
            return new ArrayList<>();
        }

        try {
            return mapper.readValue(file, new TypeReference<List<Row>>() {
            });
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public void saveTable(String table, List<Row> rows) {
        rwLock.writeLock().lock();
        try {
            saveTableUnlocked(table, rows);
        } finally {
            rwLock.writeLock().unlock();
        }
    }

    private void saveTableUnlocked(String table, List<Row> rows) {
        saveTableUnlocked(table, rows, true);
    }

    /**
     * @param rebuildPkIndex false 表示调用方已增量维护主键映射，避免整表 O(n) 重建
     */
    private void saveTableUnlocked(String table, List<Row> rows, boolean rebuildPkIndex) {
        tableCache.put(table, rows);
        if (rebuildPkIndex) {
            rebuildPkIndexUnlocked(table, rows);
        }
        if (delayPersist.get()) {
            dirtyTables.add(table);
            return;
        }
        persistTableToDiskUnlocked(table, rows);
        dirtyTables.remove(table);
    }

    private void persistTableToDiskUnlocked(String table, List<Row> rows) {
        File dir = new File(dataDir);
        if (!dir.exists()) {
            dir.mkdirs();
        }

        File file = tableFile(table);
        File tmp = new File(dataDir + table + ".json.tmp");

        try {
            mapper.writerWithDefaultPrettyPrinter().writeValue(tmp, rows);
            replaceAtomically(tmp, file);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private void replaceAtomically(File tmp, File target) throws IOException {
        try {
            Files.move(tmp.toPath(), target.toPath(),
                    StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException atomicFailed) {
            Files.move(tmp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING);
        }
    }

    public List<Row> deleteQuery(DeleteQuery query) {
        rwLock.writeLock().lock();
        try {
            List<Row> tableData = loadTableUnlocked(query.getTable());
            List<Row> result = new ArrayList<>();
            List<Row> deletedData = new ArrayList<>();

            for (Row row : tableData) {
                if (!query.getExpression().evaluate(row)) {
                    result.add(row);
                } else {
                    deletedData.add(copyRow(row));
                    indexManager.delete(query.getTable(), row);
                }
            }
            saveTableUnlocked(query.getTable(), result);
            return deletedData;
        } finally {
            rwLock.writeLock().unlock();
        }
    }

    public void deleteById(String table, String id) {
        rwLock.writeLock().lock();
        try {
            List<Row> tableData = loadTableUnlocked(table);
            List<Row> result = new ArrayList<>();
            for (Row row : tableData) {
                if (row != null && id != null && id.equals(row.get("id"))) {
                    indexManager.delete(table, row);
                } else if (row != null) {
                    result.add(row);
                }
            }
            saveTableUnlocked(table, result);
        } finally {
            rwLock.writeLock().unlock();
        }
    }

    public void restoreDeletedRows(String table, List<Row> rows) {
        rwLock.writeLock().lock();
        try {
            List<Row> result = loadTableUnlocked(table);
            for (Row row : rows) {
                if (row == null) {
                    continue;
                }
                result.add(copyRow(row));
                indexManager.insert(table, row);
            }
            saveTableUnlocked(table, result);
        } finally {
            rwLock.writeLock().unlock();
        }
    }

    public List<Row> updateQuery(UpdateQuery query) {
        rwLock.writeLock().lock();
        try {
            List<Row> tableData = loadTableUnlocked(query.getTable());
            List<Row> result = new ArrayList<>();
            List<Row> beforeImages = new ArrayList<>();

            for (Row row : tableData) {
                boolean matched = query.getExpression() == null || query.getExpression().evaluate(row);
                if (matched) {
                    Row before = copyRow(row);
                    boolean changed = false;
                    for (int i = 0; i < query.getColumns().size(); i++) {
                        String column = query.getColumns().get(i);
                        String value = query.getValues().get(i);
                        if (row.get(column) != null) {
                            row.put(column, value);
                            changed = true;
                        }
                    }
                    if (changed) {
                        beforeImages.add(before);
                        indexManager.update(query.getTable(), before, row);
                    }
                }
                result.add(row);
            }
            saveTableUnlocked(query.getTable(), result);
            return beforeImages;
        } finally {
            rwLock.writeLock().unlock();
        }
    }

    public void restoreRowsById(String table, List<Row> beforeImages) {
        rwLock.writeLock().lock();
        try {
            List<Row> tableData = loadTableUnlocked(table);
            Map<String, Row> byId = new HashMap<>();
            for (Row row : tableData) {
                if (row != null && row.get("id") != null) {
                    byId.put(row.get("id"), row);
                }
            }
            for (Row before : beforeImages) {
                if (before == null || before.get("id") == null) {
                    continue;
                }
                Row current = byId.get(before.get("id"));
                if (current == null) {
                    continue;
                }
                Row currentCopy = copyRow(current);
                current.clear();
                current.putAll(before);
                indexManager.update(table, currentCopy, current);
            }
            saveTableUnlocked(table, tableData);
        } finally {
            rwLock.writeLock().unlock();
        }
    }

    private Row copyRow(Row source) {
        Row copy = new Row();
        if (source != null) {
            copy.putAll(source);
        }
        return copy;
    }

    public List<Row> addRowToTable(String table, List<Row> tableData) {
        restoreDeletedRows(table, tableData);
        return loadTable(table);
    }

    public List<Row> selectCandidates(SelectQuery selectQuery) {
        rwLock.readLock().lock();
        try {
            Expression expression = selectQuery.getExpression();
            Set<String> ids = indexManager.rangeSearch(selectQuery.getTable(), expression);
            if (ids != null) {
                return selectQueryByIndexUnlocked(selectQuery.getTable(), new ArrayList<>(ids));
            }
            return selectQueryUnlocked(selectQuery);
        } finally {
            rwLock.readLock().unlock();
        }
    }

    public List<Row> selectQueryByIndex(String table, List<String> ids) {
        rwLock.readLock().lock();
        try {
            return selectQueryByIndexUnlocked(table, ids);
        } finally {
            rwLock.readLock().unlock();
        }
    }

    private List<Row> selectQueryByIndexUnlocked(String table, List<String> ids) {
        // 确保表已加载且 pkIndex 就绪；回表走哈希，不再全表嵌套扫描
        loadTableUnlocked(table);
        Map<String, Row> byId = pkIndex.getOrDefault(table, Collections.emptyMap());
        List<Row> result = new ArrayList<>();
        if (ids == null || ids.isEmpty()) {
            return result;
        }
        for (String id : ids) {
            if (id == null) {
                continue;
            }
            Row hit = byId.get(id);
            if (hit != null) {
                result.add(hit);
            }
        }
        return result;
    }

    public List<Row> selectQuery(SelectQuery query) {
        rwLock.readLock().lock();
        try {
            return selectQueryUnlocked(query);
        } finally {
            rwLock.readLock().unlock();
        }
    }

    private List<Row> selectQueryUnlocked(SelectQuery query) {
        List<Row> result = new ArrayList<>();
        if (query.getExpression() != null && query.getExpression() instanceof ConditionNode) {
            Set<String> searched = indexManager.search(query.getTable(), query.getExpression());
            if (searched != null) {
                return selectQueryByIndexUnlocked(query.getTable(), new ArrayList<>(searched));
            }
        }

        List<Row> tableData = loadTableUnlocked(query.getTable());

        for (Row row : tableData) {
            if (row == null) {
                continue;
            }
            if (query.getExpression() == null) {
                result.add(row);
            } else if (query.getExpression().evaluate(row)) {
                result.add(row);
            }
        }

        return result;
    }

    // ---------- COMMIT 文件辅助 ----------

    private File tableFile(String table) {
        return new File(dataDir + table + ".json");
    }

    private File tableBakFile(String table) {
        return new File(dataDir + table + ".json.bak");
    }

    private File indexFile() {
        return new File(dataDir + "index.json");
    }

    private File indexBakFile() {
        return new File(dataDir + "index.json.bak");
    }

    private File commitIntentFile() {
        return new File(dataDir + "tx/current.json");
    }

    private void ensureTxDirUnlocked() {
        File txDir = new File(dataDir + "tx");
        if (!txDir.exists()) {
            txDir.mkdirs();
        }
    }

    private void writeCommitIntentUnlocked(TxCommitIntent intent) {
        try {
            ensureTxDirUnlocked();
            File target = commitIntentFile();
            File tmp = new File(dataDir + "tx/current.json.tmp");
            mapper.writerWithDefaultPrettyPrinter().writeValue(tmp, intent);
            replaceAtomically(tmp, target);
        } catch (IOException e) {
            throw new RuntimeException("写事务意图失败: " + e.getMessage(), e);
        }
    }

    private TxCommitIntent readCommitIntentUnlocked() {
        File file = commitIntentFile();
        if (!file.exists() || file.length() == 0) {
            return null;
        }
        try {
            return mapper.readValue(file, TxCommitIntent.class);
        } catch (IOException e) {
            throw new RuntimeException("读事务意图失败: " + e.getMessage(), e);
        }
    }

    private void deleteCommitIntentUnlocked() {
        File file = commitIntentFile();
        if (file.exists() && !file.delete()) {
            file.deleteOnExit();
        }
        File tmp = new File(dataDir + "tx/current.json.tmp");
        if (tmp.exists()) {
            tmp.delete();
        }
    }

    private void backupIfExistsUnlocked(File source, File bak) {
        if (!source.exists()) {
            return;
        }
        try {
            Files.copy(source.toPath(), bak.toPath(), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new RuntimeException("备份失败: " + source.getName(), e);
        }
    }

    private void restoreFromBackupUnlocked(Collection<String> tables) {
        if (tables != null) {
            for (String table : tables) {
                restoreFileUnlocked(tableBakFile(table), tableFile(table));
            }
        }
        restoreFileUnlocked(indexBakFile(), indexFile());
        if (tables != null) {
            deleteBackupsUnlocked(tables);
        } else {
            File indexBak = indexBakFile();
            if (indexBak.exists()) {
                indexBak.delete();
            }
        }
    }

    private void restoreFileUnlocked(File bak, File target) {
        if (!bak.exists()) {
            return;
        }
        try {
            Files.copy(bak.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new RuntimeException("从备份恢复失败: " + target.getName(), e);
        }
    }

    private void deleteBackupsUnlocked(Collection<String> tables) {
        if (tables != null) {
            for (String table : tables) {
                File bak = tableBakFile(table);
                if (bak.exists()) {
                    bak.delete();
                }
            }
        }
        File indexBak = indexBakFile();
        if (indexBak.exists()) {
            indexBak.delete();
        }
    }
}
