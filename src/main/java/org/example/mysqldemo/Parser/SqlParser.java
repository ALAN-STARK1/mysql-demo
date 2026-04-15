package org.example.mysqldemo.Parser;

import org.example.mysqldemo.entity.Query;

public abstract class SqlParser implements CommandLine {
    public abstract Query operation(String sql);
}
