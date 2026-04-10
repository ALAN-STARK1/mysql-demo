package entity;

import lombok.Data;
import entity.ast.Expression;

import java.util.List;

@Data
public class UpdateQuery {
    private String table;
    private List<String> columns;
    private List<String> values;
    private List<String> where;
    private Expression expression;

}
