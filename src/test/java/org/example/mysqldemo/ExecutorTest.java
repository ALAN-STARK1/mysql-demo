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

    //有个数据异常丢失的问题待解决
    @Test
    public void testInsert() {
        executor.executeInsert("INSERT INTO user(id,name) VALUES (10,MARK)");
//        executor.executeInsert("INSERT INTO user(id,name) VALUES (1,LILI)");
//        executor.executeInsert("INSERT INTO user(id,name) VALUES (7,LUCY)");
//        executor.executeInsert("INSERT INTO user(id,name) VALUES (9,ROSE)");
//        executor.executeInsert("INSERT INTO user(id,name) VALUES (4,wanggaopeng)");
//        executor.executeInsert("INSERT INTO user(id,name) VALUES (8,DAVID)");
    }

    @Test
    public void testSelect() {

        System.out.println(executor.executeSelect("SELECT id FROM user WHERE id < 3"));
    }

    @Test
    public void testIndexSelect() {
        System.out.println(executor.executeSelect("SELECT id FROM user WHERE name = LILI or name = JACK "));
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
