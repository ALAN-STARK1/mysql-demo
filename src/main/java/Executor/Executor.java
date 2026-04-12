package Executor;

import Parser.DeleteParser;
import Parser.InsertParser;
import Parser.SelectParser;
import Parser.UpdateParser;
import Storage.JsonStorageEngine;
import dto.Row;
import entity.*;
import entity.command.DeleteCommand;
import entity.command.InsertCommand;
import entity.command.UpdateCommand;
import service.TransactionManager;

import java.util.ArrayList;
import java.util.List;




public class Executor {

    private JsonStorageEngine storage = new JsonStorageEngine();
    private TransactionManager tx = new TransactionManager();

    public void executeInsert(String sql) {
        InsertParser parser = new InsertParser();
        InsertQuery insertQuery = (InsertQuery)parser.operation(sql);
        tx.execute(new InsertCommand(storage,insertQuery));
    }


    public List<Row> executeSelect(String sql) {
        SelectParser parser = new SelectParser();
        SelectQuery selectQuery = (SelectQuery)parser.operation(sql);
        return storage.selectQuery(selectQuery);
    }



    public void executeDelete(String sql)  {
        DeleteParser parser = new DeleteParser();
        DeleteQuery deleteQuery = (DeleteQuery)parser.operation(sql);
        tx.execute(new DeleteCommand(storage,deleteQuery));
    }

    public void executeUpdate(String sql) {
        UpdateParser parser = new UpdateParser();
        UpdateQuery updateQuery = (UpdateQuery)parser.operation(sql);
        tx.execute(new UpdateCommand(storage,updateQuery));
    }

    public void rollback(){
        tx.rollback();
    }

    //WHERE 过滤
    private List<Row> filter(List<Row> rows, Condition condition) {
        List<Row> result = new ArrayList<>();

        for(Row row : rows){
            String value = row.get(condition.getColumn());

            if(value == null){
                continue;
            }

            if(match(value,condition)){
                result.add(row);
            }

        }

        return result;
    }

    //条件判断
    private  boolean match(String value,Condition condition){
        String op =  condition.getOperator();
        String target = condition.getValue();

        switch (op){
            case "=":
                return value.equals(target);
            case ">":
                return Integer.parseInt(value) > Integer.parseInt(target);

            case "<":
                return Integer.parseInt(value) < Integer.parseInt(target);
            default:
                return false;
        }
    }

    //SELECT列筛选
    private List<Row> project(List<Row> rows, List<String> columns){

        //如果是*
        if(columns.size() == 1 && columns.get(0).equals("*")){
            return rows;
        }

        List<Row> result = new ArrayList<>();

        for(Row row : rows){
            Row newRow = new Row();
            for(String column : columns){
                newRow.put(column, row.get(column));
            }
            result.add(newRow);
        }

        return result;
    }



}
