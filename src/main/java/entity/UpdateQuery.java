package entity;

import lombok.Data;
import entity.ast.Expression;

import java.util.ArrayList;
import java.util.List;

@Data
public class UpdateQuery extends Query {
    private List<String> columns = new ArrayList<>();
    private List<String> values = new ArrayList<>();
    private Expression expression;

}
