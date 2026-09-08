package org.example.mysqldemo.Parser;

import org.example.mysqldemo.Tokenizer.Tokenizer;
import org.example.mysqldemo.entity.Query;
import org.example.mysqldemo.entity.UpdateQuery;
import org.example.mysqldemo.entity.ast.Expression;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class UpdateParser extends SqlParser {

    enum State {
        START,UPDATE,SET,WHERE
    }

    @Override
    public Query operation(String sql) {

        List<String> tokens = Tokenizer.tokenize(sql);

        UpdateQuery query = new UpdateQuery();
        State state = State.START;
        String table = "";
        ExpressionParser expressionParser = new ExpressionParser();
        List<String> columns = new ArrayList<>();
        List<String> values  = new ArrayList<>();


        for(int i=0;i < tokens.size();i++){
            switch(state){
                case START:
                    if(tokens.get(i).equalsIgnoreCase("UPDATE")){
                        state = State.UPDATE;
                    }
                    break;

                case UPDATE:
                    if(tokens.get(i).equalsIgnoreCase("SET")){
                        state = State.SET;
                    }

                    else {
                        table = tokens.get(i);
                    }
                    break;

                case SET:
                    if(tokens.get(i).equalsIgnoreCase("where")){
                        state = State.WHERE;
                    } else {

                        columns.add(tokens.get(i));
                        i++;
                        i++;
                        values.add(tokens.get(i));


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
        query.setValues(values);


        return query;
    }


}
