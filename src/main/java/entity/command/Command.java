package entity.command;

public interface Command {
    void execute();
    void undo();
}
