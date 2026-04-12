package service;

import entity.command.Command;

import java.util.Stack;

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
