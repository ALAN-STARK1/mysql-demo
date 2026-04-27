package org.example.mysqldemo.service.serviceImpl;

import lombok.RequiredArgsConstructor;
import org.example.mysqldemo.Parser.DeleteParser;
import org.example.mysqldemo.Parser.InsertParser;
import org.example.mysqldemo.Parser.SelectParser;
import org.example.mysqldemo.Parser.UpdateParser;
import org.example.mysqldemo.entity.ast.Expression;
import org.example.mysqldemo.index.Index;
import org.example.mysqldemo.service.IndexManager;
import org.example.mysqldemo.service.Repository.JsonStorageEngine;
import org.example.mysqldemo.dto.Row;
import org.example.mysqldemo.entity.DeleteQuery;
import org.example.mysqldemo.entity.InsertQuery;
import org.example.mysqldemo.entity.SelectQuery;
import org.example.mysqldemo.entity.UpdateQuery;
import org.example.mysqldemo.entity.command.DeleteCommand;
import org.example.mysqldemo.entity.command.InsertCommand;
import org.example.mysqldemo.entity.command.UpdateCommand;
import org.example.mysqldemo.service.TransactionManager;
import org.springframework.stereotype.Service;

import java.util.*;


@Service
@RequiredArgsConstructor
public class Executor {

    private final JsonStorageEngine storage;

    private final IndexManager indexManager;

    private final TransactionManager tx;

    private final ExpressionSearcher expressionSearcher;

    public void executeInsert(String sql) {
        InsertParser parser = new InsertParser();
        InsertQuery insertQuery = (InsertQuery)parser.operation(sql);
        Map<String,Map<String, Index>> indexes = indexManager.getIndexes();
        //查询是否在索引能够找到列
        if(indexes.containsKey(insertQuery.getTable() ) ) {
            String id = null;
            for( int i = 0; i < insertQuery.getColumn().size();i++) {
                String column = insertQuery.getColumn().get(i);
                //获取id,
                // todo限制了传入id必须在最前面的属性,后期可能要修改
                if(column.equals("id")) {
                    id = insertQuery.getValue().get(i);
                    break;
                }
                if(indexes.get(insertQuery.getTable()).containsKey(column)){
                    //查询原索引列表中是否存在对应值
                    //如果有，就添加到集合中
                    //否则就新建一个indexes集合并添加到列表中
                    List<String> res = indexes.get(insertQuery.getTable()).get(column).getBuckets().get(insertQuery.getValue());
                    if(res == null) {
                        res = new ArrayList<>();
                    }
                    if(!res.contains(id)) {
                        res.add(id);
                    }

                    //插入列到索引
                    indexes.get(insertQuery.getTable()).get(column).getBuckets().put(insertQuery.getValue(), res);
                }
            }

        }
        tx.execute(new InsertCommand(storage,insertQuery));
        storage.saveIndex(indexManager.getIndexes());
    }


    public List<Row> executeSelect(String sql) {
        SelectParser parser = new SelectParser();
        SelectQuery selectQuery = (SelectQuery)parser.operation(sql);
        //查询是否在索引能够找到列
        String table = selectQuery.getTable();
        Expression expression = selectQuery.getExpression();
        Set<String> ids = expressionSearcher.search(table,expression);
        //第一次索引筛选后的数据
        List<Row> candidates = null;

        if(ids != null) {
            candidates = storage.selectQueryByIndex(selectQuery.getTable(), new ArrayList<>(ids));
        } else {
            candidates = storage.selectQuery(selectQuery);
        }

        //二次过滤

        if(expression == null){
            return candidates;
        }

        List<Row> finalResult = new ArrayList<>();
        for(Row row : candidates) {
            if(expression.evaluate(row)) {
                finalResult.add(row);
            }
        }



       return finalResult;
    }



    public void executeDelete(String sql)  {
        DeleteParser parser = new DeleteParser();
        DeleteQuery deleteQuery = (DeleteQuery)parser.operation(sql);
        tx.execute(new DeleteCommand(storage,deleteQuery));
        storage.saveIndex(indexManager.getIndexes());
    }

    public void executeUpdate(String sql) {
        UpdateParser parser = new UpdateParser();
        UpdateQuery updateQuery = (UpdateQuery)parser.operation(sql);
        tx.execute(new UpdateCommand(storage,updateQuery));
        storage.saveIndex(indexManager.getIndexes());
    }

    public void rollback() {
        tx.rollback();
    }

    public void createIndex(String table,String column) {
        List<Row> rows = executeSelect("SELECT " + column + " FROM " + table);
        indexManager.createIndex(table,column,rows);
        storage.saveIndex(indexManager.getIndexes());
    }


}
