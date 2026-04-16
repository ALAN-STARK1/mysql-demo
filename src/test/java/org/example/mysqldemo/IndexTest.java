package org.example.mysqldemo;

import org.example.mysqldemo.service.IndexManager;
import org.example.mysqldemo.service.serviceImpl.Executor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
public class IndexTest {
    @Autowired
    Executor executor;

    @Test
    public void createIndex() {
        executor.createIndex("user","name");
    }
}
