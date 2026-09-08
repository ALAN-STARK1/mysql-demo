package org.example.mysqldemo.entity;

import org.example.mysqldemo.entity.ast.Expression;
import lombok.Data;

import java.util.List;

@Data

public class SelectQuery extends Query {
    List<String> columns;
    String table;
    Expression expression;

}
