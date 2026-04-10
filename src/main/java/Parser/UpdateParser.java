package Parser;

import Executor.Executor;
import Tokenizer.Tokenizer;
import entity.Condition;
import entity.DeleteQuery;
import entity.SelectQuery;
import entity.UpdateQuery;
import entity.ast.Expression;

import java.time.LocalDateTime;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

public class UpdateParser extends SqlParser {

    enum State {
        START,UPDATE,SET,WHERE
    }

    @Override
    public int operation(String sql) {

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

        Executor executor = new Executor();
        try {
            System.out.println(executor.executeUpdate(query));
        } catch (Exception e) {
            throw new RuntimeException(e);
        }

        return 1;
    }

    public static void main(String[] args) {
        LocalDateTime now = LocalDateTime.now();
        UpdateParser sp = new UpdateParser();
        System.out.println(sp.operation("update check set time = " + now + " where id = 1"));
    }

}
