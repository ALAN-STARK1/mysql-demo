package org.example.mysqldemo.entity.ast;

import org.example.mysqldemo.dto.Row;
import lombok.Data;

@Data
public class OrNode implements Expression {
    Expression left;
    Expression right;

    public OrNode(Expression left, Expression right) {
        this.left = left;
        this.right = right;
    }

    public OrNode() {
    }

    public boolean evaluate(Row row) {
        return left.evaluate(row) || right.evaluate(row);
    }
}
