package org.example.mysqldemo.entity.ast;

import org.example.mysqldemo.dto.Row;
import lombok.Data;

@Data
public class AndNode implements Expression {
    Expression left;
    Expression right;

    public AndNode(Expression left, Expression right) {
        this.left = left;
        this.right = right;
    }

    public AndNode() {
    }

    public boolean evaluate(Row row) {
        return left.evaluate(row) && right.evaluate(row);
    }
}
