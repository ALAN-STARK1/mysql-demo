package org.example.mysqldemo.Analyzer;

import org.example.mysqldemo.entity.ast.ConditionNode;
import org.example.mysqldemo.entity.ast.Expression;
import org.springframework.stereotype.Component;

@Component
public class ExpressionAnalyzer {

    /**
     * 判断是不是单索引条件
     */
    public static ConditionNode extracSingleCondition(Expression expression) {
        if(expression instanceof  ConditionNode){
            return (ConditionNode) expression;
        }

        return null;
    }


}
