package Parser;

import Executor.Executor;
import Tokenizer.Tokenizer;
import dto.Row;
import entity.Condition;
import entity.DeleteQuery;
import entity.InsertQuery;
import entity.SelectQuery;
import entity.ast.Expression;
import service.SqlParser;

import java.util.*;

public class SelectParser extends SqlParser {


    enum State {
        START,SELECT,FROM,WHERE
    }

    @Override
    public int operation(String sql) {

        List<String> tokens = Tokenizer.tokenize(sql);


        DeleteQuery query = new DeleteQuery();
        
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

        Executor executor = new Executor();
        try {
            System.out.println(executor.executeDelete(query));
        } catch (Exception e) {
            throw new RuntimeException(e);
        }

        return 1;
    }



    public static void main(String[] args) throws Exception {
        SelectParser sp = new SelectParser();
        System.out.println(sp.operation("select id,name from user where id = 1 AND name = jack"));
    }

}
