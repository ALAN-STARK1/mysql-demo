package org.example.mysqldemo.entity.command;

public interface Command {
    void execute();
    void undo();
}
