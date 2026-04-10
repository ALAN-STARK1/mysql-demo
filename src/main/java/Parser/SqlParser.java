package Parser;

public abstract class SqlParser implements CommandLine {
    public abstract int operation(String sql);
}
