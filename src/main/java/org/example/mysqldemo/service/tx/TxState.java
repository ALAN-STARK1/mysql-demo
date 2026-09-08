package org.example.mysqldemo.service.tx;

/**
 * 单活事务状态（ACID 教学实现）。
 */
public enum TxState {
    IDLE,
    ACTIVE,
    COMMITTING,
    ROLLING_BACK
}
