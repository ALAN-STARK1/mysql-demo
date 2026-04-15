package org.example.mysqldemo;

import org.example.mysqldemo.service.serviceImpl.Executor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.LocalDateTime;

@SpringBootTest
public class ExecutorTest {

    @Autowired
    Executor executor;

    @Test
    public void testInsert() {
//        executor.executeInsert("INSERT INTO User(id,name) VALUES (1,LILI)");
        executor.executeInsert("INSERT INTO user(id,name,age,email) VALUES (9,ROSE,22,rose@qq.com)");

    }

    @Test
    public void testSelect() {

        System.out.println(executor.executeSelect("SELECT id FROM user WHERE id < 3"));
    }

    @Test
    public void testDelete() {

        executor.executeDelete("DELETE FROM user WHERE id = 2");
    }

    @Test
    public void testUpdate() {
        LocalDateTime now = LocalDateTime.now();
        executor.executeUpdate("update check set time = " + now + " where id = 1");
    }
}
