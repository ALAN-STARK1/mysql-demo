package org.example.mysqldemo;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.example.mysqldemo.service.IndexManager;

@SpringBootTest
class MysqlDemoApplicationTests {

    @Autowired
    IndexManager indexManager;

    @Test
    void testindex() {
        System.out.println(indexManager.search("user","id",">","2"));
    }

}
