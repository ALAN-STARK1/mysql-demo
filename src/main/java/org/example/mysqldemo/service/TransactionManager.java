package org.example.mysqldemo.service;

import org.example.mysqldemo.entity.command.Command;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Stack;

@Service
public class TransactionManager {

    private Stack<Command> history = new Stack<>();

    //执行命令
    public void execute(Command cmd) {
        cmd.execute();
        history.push(cmd);
    }


    //回滚
    public void rollback() {
        while (!history.isEmpty()) {
            Command cmd = history.pop();
            cmd.undo();
        }
    }

}
