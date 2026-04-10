package entity.ast;

import dto.Row;

public interface Expression {
    boolean evaluate(Row row);
}
