package org.example.mysqldemo;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.mysqldemo.dto.Row;
import org.example.mysqldemo.service.IndexManager;
import org.example.mysqldemo.service.Repository.JsonStorageEngine;
import org.example.mysqldemo.service.serviceImpl.Executor;
import org.example.mysqldemo.service.tx.TxState;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

import java.io.File;
import java.nio.file.Files;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@TestPropertySource(properties = "storage.data-dir=target/test-data-tx/")
public class TransactionAcidTest {

    private static final String TABLE = "user";

    @Autowired
    private Executor executor;

    @Autowired
    private JsonStorageEngine storage;

    @Autowired
    private IndexManager indexManager;

    @Autowired
    private ObjectMapper mapper;

    @BeforeEach
    void cleanTxState() {
        if (executor.txStatus().isActive()) {
            try {
                executor.rollback();
            } catch (RuntimeException ignored) {
                // 测试隔离：尽量回到 IDLE
            }
        }
        storage.invalidateTableCache();
    }

    @Test
    void rollbackDiscardsUncommittedInsert() throws Exception {
        String id = randomId();

        executor.begin();
        executor.executeInsert(insertSql(id));
        assertEquals(TxState.ACTIVE, executor.txStatus().getState());
        assertTrue(storage.getDirtyTables().contains(TABLE));

        executor.rollback();
        assertEquals(TxState.IDLE, executor.txStatus().getState());

        storage.invalidateTableCache();
        assertFalse(diskContainsId(id), "ROLLBACK 后磁盘不应有未提交行");
        assertTrue(executor.executeSelect("select id from user where id = " + id).isEmpty());
    }

    @Test
    void commitPersistsInsertToDisk() throws Exception {
        String id = randomId();

        executor.begin();
        executor.executeInsert(insertSql(id));
        executor.commit();
        assertEquals(TxState.IDLE, executor.txStatus().getState());

        storage.invalidateTableCache();
        assertTrue(diskContainsId(id), "COMMIT 后磁盘应持久化该行");
        assertFalse(executor.executeSelect("select id from user where id = " + id).isEmpty());

        executor.executeDelete("delete from user where id = " + id);
    }

    @Test
    void recoverRestoresBackupWhenCommitInterrupted() throws Exception {
        String id = randomId();
        String baselineId = randomId();

        executor.executeInsert(insertSql(baselineId));
        assertTrue(diskContainsId(baselineId));

        executor.begin();
        executor.executeInsert(insertSql(id));
        List<String> dirty = List.copyOf(storage.getDirtyTables());
        String txId = executor.txStatus().getTransactionId();

        storage.beginCommit(txId, dirty);
        storage.flushDirtyTables();
        storage.forceSaveIndex(indexManager.getIndexes());

        assertTrue(diskContainsId(id), "中断前新行已写入表文件");

        storage.recoverIfNeeded();
        storage.invalidateTableCache();

        assertFalse(diskContainsId(id), "恢复后应回退未完成提交的行");
        assertTrue(diskContainsId(baselineId), "基线已提交行应保留");

        if (executor.txStatus().isActive()) {
            executor.rollback();
        }
        executor.executeDelete("delete from user where id = " + baselineId);
    }

    private static String randomId() {
        return String.valueOf(ThreadLocalRandom.current().nextInt(800000, 899999));
    }

    private static String insertSql(String id) {
        return "INSERT INTO user(id, name, age, phone, status) VALUES ("
                + id + ", TXTEST, 20, 10000000000, 0)";
    }

    private boolean diskContainsId(String id) throws Exception {
        File file = new File(storage.getDataDir() + TABLE + ".json");
        if (!file.exists() || file.length() == 0) {
            return false;
        }
        List<Row> rows = mapper.readValue(Files.readAllBytes(file.toPath()), new TypeReference<>() {
        });
        return rows.stream().anyMatch(r -> r != null && id.equals(r.get("id")));
    }
}
