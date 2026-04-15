package org.example.mysqldemo.Parser;

import org.example.mysqldemo.Tokenizer.Tokenizer;
import org.example.mysqldemo.entity.Query;
import org.example.mysqldemo.entity.SelectQuery;
import org.example.mysqldemo.entity.ast.Expression;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class SelectParser extends SqlParser {


    enum State {
        START,SELECT,FROM,WHERE
    }

    @Override
    public Query operation(String sql) {

        List<String> tokens = Tokenizer.tokenize(sql);


        SelectQuery query = new SelectQuery();
        
        State state = State.START;
        String table = "";
        ExpressionParser expressionParser = new ExpressionParser();
        List<String> columns = new ArrayList<>();


        for(int i=0;i < tokens.size();i++){
            switch(state){
                case START:
                    if(tokens.get(i).equalsIgnoreCase("select")){
                        state = State.SELECT;
                    }
                    break;
                case SELECT:
                    if(tokens.get(i).equalsIgnoreCase("from")){
                        state = State.FROM;
                    }

                    else if(!tokens.get(i).equals(",")){
                        columns.add(tokens.get(i));
                    }
                    break;
                case FROM:
                    if(tokens.get(i).equalsIgnoreCase("where")){
                        state = State.WHERE;
                    }

                    else{
                        table = tokens.get(i);
                    }
                    break;
                case WHERE:

                    List<String> whereTokens = new ArrayList<>();

                    while(i < tokens.size()){
                        whereTokens.add(tokens.get(i));
                        i++;
                    }

                    List<String> postfix = expressionParser.infixToPostfix(whereTokens);

                    Expression expression = expressionParser.buildAST(postfix);

                    query.setExpression(expression);

                    break;

            }

        }

        query.setTable(table);
        query.setColumns(columns);

        return query;
    }




}
