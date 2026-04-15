package org.example.mysqldemo.Parser;

import org.example.mysqldemo.entity.ast.AndNode;
import org.example.mysqldemo.entity.ast.ConditionNode;
import org.example.mysqldemo.entity.ast.Expression;
import org.example.mysqldemo.entity.ast.OrNode;
import org.springframework.stereotype.Component;

import java.util.*;

@Component
public class ExpressionParser {

    public Expression buildAST(List<String> tokens) {
    Deque<Expression> stack = new ArrayDeque<>();

    for(int i = 0;i <  tokens.size();i++) {
        String token = tokens.get(i);

        //AND
        if(token.equalsIgnoreCase("AND")) {
            Expression right = stack.pop();
            Expression left = stack.pop();

            AndNode andNode = new AndNode();
            andNode.setLeft(left);
            andNode.setRight(right);
            stack.push(andNode);

        }

        //OR
        else if(token.equalsIgnoreCase("OR")) {
            Expression right = stack.pop();
            Expression left = stack.pop();
            OrNode orNode = new OrNode();
            orNode.setLeft(left);
            orNode.setRight(right);
            stack.push(orNode);
        }

        else {
            String column = token;
            String operator = tokens.get(++i);
            String value = tokens.get(++i);

            ConditionNode condition = new ConditionNode(column,operator,value);

            stack.push(condition);
        }

    }

    return stack.pop();
    }

    public List<String> infixToPostfix(List<String> tokens){
        List<String> output = new ArrayList<>();
        Deque<String> stack = new ArrayDeque<>();

        Map<String,Integer> priority = new HashMap<>();
        priority.put("OR",1);
        priority.put("AND",2);

        for(int i = 0;i < tokens.size();i++){
            String token = tokens.get(i);

            //column op  value
            if(!token.equalsIgnoreCase("AND") && !token.equalsIgnoreCase("OR")){
                output.add(token);       //column
                output.add(tokens.get(++i));         //operator
                output.add(tokens.get(++i));         //value
            }

            //AND / OR
            else {
                while(!stack.isEmpty() &&
                        priority.get(stack.peek()) >= priority.get(token.toUpperCase())){
                    output.add(stack.pop());
                }
                stack.push(token.toUpperCase());
            }
        }

        while(!stack.isEmpty()){
            output.add(stack.pop());
        }

        return output;

    }

    public static void main(String[] args) {
        //测试建立AST
        List<String> tokens = new ArrayList<>();
        tokens.add("id");
        tokens.add("=");
        tokens.add("1");
        tokens.add("and");
        tokens.add("name");
        tokens.add("=");
        tokens.add("jack");
        ExpressionParser parser = new ExpressionParser();
        Expression expression = parser.buildAST(tokens);
        System.out.println(expression);
    }
}
