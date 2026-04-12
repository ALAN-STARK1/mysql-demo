package ExecutorTest;

import Executor.Executor;
import org.junit.jupiter.api.Test;

import java.sql.Time;
import java.time.LocalDateTime;

public class ExecutorTest {
    @Test
    public void testInsert() {
        Executor executor = new Executor();
        executor.executeInsert("INSERT INTO User(id,name) VALUES (2,JACK)");
    }

    @Test
    public void testSelect() {
        Executor executor = new Executor();
        System.out.println(executor.executeSelect("SELECT * FROM user WHERE id = 2"));
    }

    @Test
    public void testDelete() {
        Executor executor = new Executor();
        executor.executeDelete("DELETE FROM user WHERE id = 2");
    }

    @Test
    public void testUpdate() {
        Executor executor = new Executor();
        LocalDateTime now = LocalDateTime.now();
        executor.executeUpdate("update check set time = " + now + " where id = 1");
    }
}
