package entity.ast;

import dto.Row;
import lombok.Data;

@Data
public class AndNode implements Expression {
    Expression left;
    Expression right;

    public boolean evaluate(Row row) {
        return left.evaluate(row) && right.evaluate(row);
    }
}
