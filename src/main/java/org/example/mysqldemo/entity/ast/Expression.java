package org.example.mysqldemo.entity.ast;

import org.example.mysqldemo.dto.Row;

public interface Expression {
    boolean evaluate(Row row);
}
