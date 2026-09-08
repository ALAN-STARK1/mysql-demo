package org.example.mysqldemo.entity;

import org.example.mysqldemo.entity.ast.Expression;
import lombok.Data;

import java.util.List;

@Data
public class DeleteQuery extends Query {
    private List<String> columns;
    private Expression expression;

    public DeleteQuery() {

    }

    public DeleteQuery(String table, List<String> columns, Expression expression) {
        this.table = table;
        this.columns = columns;
        this.expression = expression;
    }
}
