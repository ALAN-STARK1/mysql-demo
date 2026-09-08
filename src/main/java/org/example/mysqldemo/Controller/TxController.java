package org.example.mysqldemo.Controller;

import org.example.mysqldemo.service.serviceImpl.Executor;
import org.example.mysqldemo.service.tx.TxStatus;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 事务控制 API：开启 / 提交 / 回滚 / 实时状态。
 */
@RestController
@RequestMapping("/tx")
public class TxController {

    private final Executor executor;

    public TxController(Executor executor) {
        this.executor = executor;
    }

    @PostMapping("/begin")
    public ResponseEntity<?> begin() {
        try {
            executor.begin();
            return ResponseEntity.ok(executor.txStatus());
        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/commit")
    public ResponseEntity<?> commit() {
        try {
            executor.commit();
            return ResponseEntity.ok(executor.txStatus());
        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", e.getMessage()));
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/rollback")
    public ResponseEntity<?> rollback() {
        try {
            executor.rollback();
            return ResponseEntity.ok(executor.txStatus());
        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", e.getMessage()));
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/status")
    public TxStatus status() {
        return executor.txStatus();
    }
}
