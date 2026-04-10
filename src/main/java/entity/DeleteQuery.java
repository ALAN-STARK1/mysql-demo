package entity;

import entity.ast.Expression;
import lombok.Data;

import java.util.List;

@Data
public class DeleteQuery {
    private String table;
    private List<String> columns;
    Expression expression;

}
