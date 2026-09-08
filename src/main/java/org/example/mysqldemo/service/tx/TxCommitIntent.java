package org.example.mysqldemo.service.tx;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * COMMIT 过程意图文件 data/tx/current.json，用于崩溃恢复。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TxCommitIntent {
    public static final String STATUS_COMMITTING = "COMMITTING";
    public static final String STATUS_COMMITTED = "COMMITTED";

    private String txId;
    private String status;
    @Builder.Default
    private List<String> dirtyTables = new ArrayList<>();
    private Long startedAtEpochMs;
}
