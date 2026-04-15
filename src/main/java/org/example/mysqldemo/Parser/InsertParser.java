package org.example.mysqldemo.Parser;

import org.example.mysqldemo.Tokenizer.Tokenizer;
import org.example.mysqldemo.entity.InsertQuery;
import org.example.mysqldemo.entity.Query;
import org.springframework.stereotype.Component;


import java.util.ArrayList;

import java.util.List;

@Component
public class InsertParser extends SqlParser {

    enum State {
        START,INSERT,INTO,TABLE,VALUES
    }


    @Override
    public Query operation(String sql) {

        List<String> tokens = Tokenizer.tokenize(sql);

        InsertQuery query = new InsertQuery();

        State state = State.START;
        String table = "";
        List<String> column = new ArrayList<>();
        List<String> values = new ArrayList<>();

        for(int i = 0; i < tokens.size(); i++){
            switch(state){

                case START:
                    if(tokens.get(i).equalsIgnoreCase("INSERT")){
                        state = State.INSERT;
                    }
                    break;

                case INSERT:
                    if(tokens.get(i).equalsIgnoreCase("INTO")){
                        state = State.INTO;
                    }
                    break;

                case INTO:
                    table = tokens.get(i);
                    state = State.TABLE;
                    break;

                case TABLE:
                    if(tokens.get(i).equalsIgnoreCase("VALUES")){
                        state = State.VALUES;
                    }
                    else if(!tokens.get(i).equals("(") && !tokens.get(i).equals(")") && !tokens.get(i).equals(",")){

                        column.add(tokens.get(i));
                    }
                    break;
                case VALUES:
                    if(!tokens.get(i).equalsIgnoreCase("(") && !tokens.get(i).equals(")") && !tokens.get(i).equals(",") ){
                        values.add(tokens.get(i));
                    }
            }
        }
        query.setTable(table);
        query.setColumn(column);
        query.setValue(values);

//        Executor executor = new Executor();
//        executor.executeInsert(query);
        System.out.println("表："  + query.getTable());
        System.out.println("列： " + query.getColumn());
        System.out.println("值：" + query.getValue());


        return query;
    }

}
