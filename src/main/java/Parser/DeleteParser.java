package Parser;

import Executor.Executor;
import Tokenizer.Tokenizer;
import entity.DeleteQuery;
import entity.Query;
import entity.ast.Expression;

import java.util.ArrayList;
import java.util.List;

public class DeleteParser extends SqlParser {



    enum State{
        START,DELETE,FROM,WHERE
    }


    @Override
    public Query operation(String sql) {

        List<String> tokens = Tokenizer.tokenize(sql);
        DeleteQuery query = new DeleteQuery();

        State state = State.START;
        String table = "";
        List<String> column = new ArrayList<>();
        ExpressionParser expressionParser = new ExpressionParser();

        for(int i = 0; i < tokens.size(); i++){
            switch(state){

                case START:
                    if(tokens.get(i).equalsIgnoreCase("DELETE")){
                        state = State.DELETE;
                    }
                    break;

                case DELETE:
                    if(tokens.get(i).equalsIgnoreCase("FROM")){
                        state = State.FROM;
                    }
                    break;

                case FROM:
                    if(tokens.get(i).equalsIgnoreCase("WHERE")){
                        state = State.WHERE;
                    }
                    else {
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

                    ExpressionParser parser = new ExpressionParser();
                    Expression expression = parser.buildAST(postfix);

                    query.setExpression(expression);
            }
        }
        query.setTable(table);
        query.setColumns(column);

        System.out.println("表："  + query.getTable());
        System.out.println("列： " + query.getColumns());


        return query;
    }


}
