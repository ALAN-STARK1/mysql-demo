package org.example.mysqldemo.Parser;

import org.example.mysqldemo.entity.ast.AndNode;
import org.example.mysqldemo.entity.ast.ConditionNode;
import org.example.mysqldemo.entity.ast.Expression;
import org.example.mysqldemo.entity.ast.OrNode;
import org.example.mysqldemo.exception.SqlParseException;
import org.springframework.stereotype.Component;

import java.util.*;

@Component
public class ExpressionParser {

    public Expression buildAST(List<String> tokens) {
        if (tokens == null || tokens.isEmpty()) {
            throw new SqlParseException("WHERE 条件为空");
        }

        Deque<Expression> stack = new ArrayDeque<>();

        for (int i = 0; i < tokens.size(); i++) {
            String token = tokens.get(i);

            if (token.equalsIgnoreCase("AND")) {
                if (stack.size() < 2) {
                    throw new SqlParseException("WHERE 条件不完整：AND 缺少操作数");
                }
                Expression right = stack.pop();
                Expression left = stack.pop();

                AndNode andNode = new AndNode();
                andNode.setLeft(left);
                andNode.setRight(right);
                stack.push(andNode);
            } else if (token.equalsIgnoreCase("OR")) {
                if (stack.size() < 2) {
                    throw new SqlParseException("WHERE 条件不完整：OR 缺少操作数");
                }
                Expression right = stack.pop();
                Expression left = stack.pop();
                OrNode orNode = new OrNode();
                orNode.setLeft(left);
                orNode.setRight(right);
                stack.push(orNode);
            } else {
                if (i + 2 >= tokens.size()) {
                    throw new SqlParseException("WHERE 条件不完整：需要「列 运算符 值」");
                }
                String column = token;
                String operator = tokens.get(++i);
                String value = tokens.get(++i);

                ConditionNode condition = new ConditionNode(column, operator, value);
                stack.push(condition);
            }
        }

        if (stack.size() != 1) {
            throw new SqlParseException("WHERE 条件解析失败");
        }
        return stack.pop();
    }

    public List<String> infixToPostfix(List<String> tokens) {
        if (tokens == null || tokens.isEmpty()) {
            throw new SqlParseException("WHERE 条件为空");
        }

        List<String> output = new ArrayList<>();
        Deque<String> stack = new ArrayDeque<>();

        Map<String, Integer> priority = new HashMap<>();
        priority.put("OR", 1);
        priority.put("AND", 2);

        for (int i = 0; i < tokens.size(); i++) {
            String token = tokens.get(i);

            if (!token.equalsIgnoreCase("AND") && !token.equalsIgnoreCase("OR")) {
                if (i + 2 >= tokens.size()) {
                    throw new SqlParseException("WHERE 条件不完整：需要「列 运算符 值」");
                }
                output.add(token);
                output.add(tokens.get(++i));
                output.add(tokens.get(++i));
            } else {
                while (!stack.isEmpty()
                        && priority.get(stack.peek()) >= priority.get(token.toUpperCase())) {
                    output.add(stack.pop());
                }
                stack.push(token.toUpperCase());
            }
        }

        while (!stack.isEmpty()) {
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
