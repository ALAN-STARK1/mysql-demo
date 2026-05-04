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
        executor.createIndex("user","age");
    }

    @Test
    public void selectByIndex() {
        //不知道为什么在执行System.out.println(executor.executeSelect("select * from user where age > 18 and age < 25"));
        //搜索不到任何数据
        System.out.println(executor.executeSelect("select * from user where age > 10 and age < 12"));

    }
}
