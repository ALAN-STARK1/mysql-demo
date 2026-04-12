package Parser;

import entity.Query;

public abstract class SqlParser implements CommandLine {
    public abstract Query operation(String sql);
}
