package Executor;

import Storage.JsonStorageEngine;
import dto.Row;
import entity.*;

import java.util.ArrayList;
import java.util.List;




public class Executor {

    private TransactionManager txManager = new TransactionManager();
    private JsonStorageEngine storage = new JsonStorageEngine();

    public void executeInsert(InsertQuery query) {
        storage.insert(query);
    }

    public List<Row> executeSelect(SelectQuery query) throws Exception {
        JsonStorageEngine storage = new JsonStorageEngine();
        List<Row> tableData = storage.loadTable(query.getTable());
        List<Row> result = new ArrayList<>();

        for (Row row : tableData) {
            //没有WHERE
            if(query.getExpression() == null){
                result.add(row);
            }

            //有WHERE
            else if(query.getExpression().evaluate(row)){
                result.add(row);
            }
        }
        return result;
    }

    public List<Row> executeDelete(DeleteQuery query) throws Exception {

        List<Row> tableData = storage.loadTable(query.getTable());
        List<Row> result = new ArrayList<>();
        //感觉这里后续要优化，毕竟删除总不能是直接查询所有数据再删除吧
        for (Row row : tableData) {
            //没有WHERE
            if(!query.getExpression().evaluate(row)){
                result.add(row);
            }
        }
        storage.saveTable(query.getTable(), result);
        return result;
    }

    public List<Row> executeUpdate(UpdateQuery query) throws Exception {
        List<Row> tableData = storage.loadTable(query.getTable());
        List<Row> result = new ArrayList<>();

        for (Row row : tableData) {
            if(query.getExpression() == null){
                for(int i = 0; i < query.getColumns().size(); i++){
                    if(row.get(query.getColumns().get(i)) != null){
                        row.put(query.getColumns().get(i),query.getValues().get(i));
                    }

                }
            }
            else if(query.getExpression().evaluate(row)){
                for(int i = 0; i < query.getColumns().size(); i++){
                    if(row.get(query.getColumns().get(i)) != null){
                        row.put(query.getColumns().get(i),query.getValues().get(i));
                    }
                }
            }
            result.add(row);
        }
        storage.saveTable(query.getTable(), result);

        return result;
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
