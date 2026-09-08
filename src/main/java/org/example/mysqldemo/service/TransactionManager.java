package org.example.mysqldemo.service;

import org.example.mysqldemo.entity.command.Command;
import org.example.mysqldemo.service.Repository.JsonStorageEngine;
import org.example.mysqldemo.service.tx.TxState;
import org.example.mysqldemo.service.tx.TxStatus;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Stack;
import java.util.UUID;

/**
 * 基于命令 Undo 链的事务管理器（单活事务）。
 * <p>
 * ACID 对应关系：<br>
 * A - BEGIN 后多条写进同一 undo 栈，ROLLBACK 逆序补偿；COMMIT 带 bak+意图文件落盘<br>
 * C - 写路径维护表数据与索引；回滚/恢复后从磁盘重载校验<br>
 * I - 同时只允许一个 ACTIVE 事务<br>
 * D - 仅 COMMIT（或非事务自动提交）时刷盘，并支持 COMMITTING 崩溃恢复
 */
@Service
public class TransactionManager {

    private final JsonStorageEngine storage;
    private final IndexManager indexManager;

    private final Object txMonitor = new Object();
    private volatile TxState state = TxState.IDLE;
    private volatile String transactionId;
    private volatile Long startedAtEpochMs;
    private final Stack<Command> undoStack = new Stack<>();

    public TransactionManager(JsonStorageEngine storage, IndexManager indexManager) {
        this.storage = storage;
        this.indexManager = indexManager;
    }

    public void begin() {
        synchronized (txMonitor) {
            if (state == TxState.ACTIVE) {
                throw new IllegalStateException("已有活动事务: " + transactionId + "，请先 COMMIT 或 ROLLBACK");
            }
            transactionId = UUID.randomUUID().toString().replace("-", "");
            startedAtEpochMs = System.currentTimeMillis();
            undoStack.clear();
            storage.enterTransactionMode();
            state = TxState.ACTIVE;
        }
    }

    public void commit() {
        synchronized (txMonitor) {
            if (state != TxState.ACTIVE) {
                throw new IllegalStateException("当前没有活动事务，无法 COMMIT");
            }
            state = TxState.COMMITTING;
            String txId = transactionId;
            List<String> dirtySnapshot = new ArrayList<>(storage.getDirtyTables());
            try {
                // 1) 意图 + bak  2) 刷脏表  3) 强制写索引  4) 清理 bak/意图  5) 退出延迟模式
                storage.beginCommit(txId, dirtySnapshot);
                storage.flushDirtyTables();
                storage.forceSaveIndex(indexManager.getIndexes());
                storage.finishCommit(txId, dirtySnapshot);
                storage.exitTransactionMode(false);
                undoStack.clear();
                clearTxMeta();
                state = TxState.IDLE;
            } catch (RuntimeException e) {
                try {
                    storage.abortCommitRestore();
                } catch (RuntimeException restoreError) {
                    e.addSuppressed(restoreError);
                }
                // 磁盘已回到提交前；内存仍可能含脏写，保持 ACTIVE 以便调用方 ROLLBACK 用 Undo 校正
                state = TxState.ACTIVE;
                throw e;
            }
        }
    }

    public void rollback() {
        synchronized (txMonitor) {
            if (state != TxState.ACTIVE && state != TxState.COMMITTING) {
                throw new IllegalStateException("当前没有活动事务，无法 ROLLBACK");
            }
            state = TxState.ROLLING_BACK;
            try {
                while (!undoStack.isEmpty()) {
                    Command cmd = undoStack.pop();
                    cmd.undo();
                }
                storage.exitTransactionMode(true);
                reloadIndexFromDisk();
                clearTxMeta();
                state = TxState.IDLE;
            } catch (RuntimeException e) {
                state = TxState.ACTIVE;
                throw new RuntimeException("ROLLBACK 失败: " + e.getMessage(), e);
            }
        }
    }

    /**
     * 执行写命令：活动事务内只记 undo、延迟落盘；否则自动提交（立即持久化索引由 Executor 配合）。
     */
    public void execute(Command cmd) {
        synchronized (txMonitor) {
            cmd.execute();
            if (state == TxState.ACTIVE) {
                undoStack.push(cmd);
            }
        }
    }

    public boolean isActive() {
        return state == TxState.ACTIVE;
    }

    public TxStatus status() {
        synchronized (txMonitor) {
            return TxStatus.builder()
                    .active(state == TxState.ACTIVE || state == TxState.COMMITTING || state == TxState.ROLLING_BACK)
                    .state(state)
                    .transactionId(transactionId)
                    .commandCount(undoStack.size())
                    .dirtyTables(new ArrayList<>(storage.getDirtyTables()))
                    .startedAtEpochMs(startedAtEpochMs)
                    .message(state == TxState.IDLE ? "无活动事务（单语句自动提交模式）" : "事务进行中")
                    .build();
        }
    }

    private void clearTxMeta() {
        transactionId = null;
        startedAtEpochMs = null;
        undoStack.clear();
    }

    private void reloadIndexFromDisk() {
        storage.reloadIndexFromDisk();
    }
}
