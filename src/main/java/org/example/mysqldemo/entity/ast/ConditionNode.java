package org.example.mysqldemo.entity.ast;

import org.example.mysqldemo.dto.Row;
import lombok.Data;

import java.util.HashSet;
import java.util.Set;

@Data
public class ConditionNode implements Expression {
    private String column;
    private String operator;
    private String value;

    public ConditionNode() {

    }

    public ConditionNode(String column, String operator, String value) {
        this.column = column;
        this.operator = operator;
        this.value = value;
    }

    public boolean evaluate(Row row) {
        if(!row.containsKey(column)){
            return false;
        }
        String val = row.get(column);

        try {
            switch (operator) {
                case "=":
                    return val.equals(value);
                case ">":
                    return Integer.parseInt(val) > Integer.parseInt(value);
                case "<":
                    return Integer.parseInt(val) < Integer.parseInt(value);
                case ">=":
                    return Integer.parseInt(val) >= Integer.parseInt(value);
                case "<=":
                    return Integer.parseInt(val) <= Integer.parseInt(value);
                default:
                    return false;
            }
        } catch (NumberFormatException e) {
            return false;
        }
    }



}
