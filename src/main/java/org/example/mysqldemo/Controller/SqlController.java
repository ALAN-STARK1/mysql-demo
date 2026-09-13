package org.example.mysqldemo.Controller;

import org.apache.commons.lang3.RandomStringUtils;
import org.example.mysqldemo.dto.Row;
import org.example.mysqldemo.exception.SqlParseException;
import org.example.mysqldemo.service.serviceImpl.Executor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

@RestController
public class SqlController {

    @Autowired
    Executor executor;

//    @PostMapping("/createIndex")
//    public void createIndex(@RequestParam String table, @RequestParam String indexCol) {
//        executor.createIndex(table, indexCol);
//    }

    @PostMapping("/createIndex")
    public void createIndex() {
        executor.createIndex("user","age");
    }

    @PostMapping("/execute")
    public void insertSql(@RequestBody String sql) {
        executor.executeInsert(sql);
    }

    @PostMapping("/randomSql")
    public void insertRandomSql() {
        int num = ThreadLocalRandom.current().nextInt(10000, 100000);
        String randomStr = RandomStringUtils.random(5, 'A', 'Z', true, false);
        int age = ThreadLocalRandom.current().nextInt(10, 60);
        String phone = "1" + RandomStringUtils.randomNumeric(10);
        int status = ThreadLocalRandom.current().nextInt(0, 2);

        String randomSql = "INSERT INTO user(id, name, age, phone, status) "
                + "VALUES (" + num + ", '" + randomStr + "', " + age + ", '" + phone + "', " + status + ")";
        executor.executeInsert(randomSql);
    }

    @PostMapping("/selectAge")
    public List<Row> selectAgeIndex() {
        return executor.executeSelect("select age from user where age > 10  and age < 13");
    }

    /** POST/GET 均可：参数名 sql，对应 Postman Params / JMeter Parameters。 */
    @RequestMapping(value = "/select", method = {RequestMethod.POST, RequestMethod.GET})
    public List<Row> select(@RequestParam("sql") String sql) {
        return executor.executeSelect(sql);
    }

    @ExceptionHandler(SqlParseException.class)
    public ResponseEntity<Map<String, String>> handleSqlParse(SqlParseException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Map.of("error", ex.getMessage()));
    }
}
