package org.example.mysqldemo.Parser;

import org.example.mysqldemo.entity.Query;

public interface CommandLine{
    Query operation(String sql);
}
