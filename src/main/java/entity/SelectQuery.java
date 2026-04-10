package entity;

import entity.ast.Expression;
import lombok.Data;

import java.util.List;

@Data
public class SelectQuery {
    List<String> columns;
    String table;
    String where;
    Expression expression;

}
