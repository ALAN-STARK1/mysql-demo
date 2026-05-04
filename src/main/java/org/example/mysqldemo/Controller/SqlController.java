package org.example.mysqldemo.Controller;

import ch.qos.logback.core.testUtil.RandomUtil;
import org.apache.commons.lang3.RandomStringUtils;
import org.example.mysqldemo.dto.Row;
import org.example.mysqldemo.service.serviceImpl.Executor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

@RestController
public class SqlController {

    @Autowired
    Executor executor;

    @PostMapping("/execute")
    public void insertSql(@RequestBody String sql){

        executor.executeInsert(sql);
    }

    @PostMapping("/randomSql")
    public void insertRandomSql(){
        // 随机 id（5位数字）
        int num = ThreadLocalRandom.current().nextInt(10000, 100000);

        // 随机 5位大写字母 name
        String randomStr = RandomStringUtils.random(5, 'A', 'Z', true, false);

        // 随机年龄 10-60
        int age = ThreadLocalRandom.current().nextInt(10, 60);

        // 随机手机号（11位数字）
        String phone = "1" + RandomStringUtils.randomNumeric(10);

        // 随机状态 0/1
        int status = ThreadLocalRandom.current().nextInt(0, 2);


        String randomSql = "INSERT INTO user(id, name, age, phone, status) "
                + "VALUES (" + num + ", '" + randomStr + "', " + age + ", '" + phone + "', " + status + ")";

        // 执行
        executor.executeInsert(randomSql);
    }

    @PostMapping("/selectAge")
    public List<Row> selectAgeIndex(){
        return executor.executeSelect("select age from user where age > 10  and age < 13");
    }

}
