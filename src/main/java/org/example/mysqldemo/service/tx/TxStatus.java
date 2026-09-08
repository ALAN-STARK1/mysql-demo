package org.example.mysqldemo.service.tx;

import lombok.Builder;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 事务实时状态（供 /tx/status 查询）。
 */
@Data
@Builder
public class TxStatus {
    private boolean active;
    private TxState state;
    private String transactionId;
    private int commandCount;
    @Builder.Default
    private List<String> dirtyTables = new ArrayList<>();
    private Long startedAtEpochMs;
    private String message;
}
