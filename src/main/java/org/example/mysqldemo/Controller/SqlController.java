package org.example.mysqldemo.Controller;

import org.apache.commons.lang3.RandomStringUtils;
import org.example.mysqldemo.dto.Row;
import org.example.mysqldemo.exception.SqlParseException;
import org.example.mysqldemo.service.serviceImpl.Executor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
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

    /**
     * JMeter「查询年龄」打的是 POST /select，参数名 sql。
     * form 参数优先，再兼容 text/plain 请求体（含可选 sql= 前缀）。
     */
    @PostMapping(
            value = "/select",
            consumes = {
                    MediaType.APPLICATION_FORM_URLENCODED_VALUE,
                    MediaType.TEXT_PLAIN_VALUE,
                    MediaType.ALL_VALUE
            }
    )
    public List<Row> select(@RequestParam(value = "sql", required = false) String sqlParam,
                            HttpServletRequest request) throws IOException {
        String sql = resolveSql(sqlParam, request);
        if (sql == null || sql.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "缺少 sql 参数");
        }
        return executor.executeSelect(sql.trim());
    }

    private String resolveSql(String sqlParam, HttpServletRequest request) throws IOException {
        if (sqlParam != null && !sqlParam.isBlank()) {
            return sqlParam;
        }

        String body = new String(request.getInputStream().readAllBytes(), StandardCharsets.UTF_8).trim();
        if (body.isEmpty()) {
            return null;
        }
        if (body.regionMatches(true, 0, "sql=", 0, 4)) {
            return URLDecoder.decode(body.substring(4), StandardCharsets.UTF_8);
        }
        return body;
    }

    @ExceptionHandler(SqlParseException.class)
    public ResponseEntity<Map<String, String>> handleSqlParse(SqlParseException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Map.of("error", ex.getMessage()));
    }

}
