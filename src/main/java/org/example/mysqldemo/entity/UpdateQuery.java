package org.example.mysqldemo.entity;

import lombok.Data;
import org.example.mysqldemo.entity.ast.Expression;

import java.util.ArrayList;
import java.util.List;

@Data
public class UpdateQuery extends Query {
    private List<String> columns = new ArrayList<>();
    private List<String> values = new ArrayList<>();
    private Expression expression;

}
