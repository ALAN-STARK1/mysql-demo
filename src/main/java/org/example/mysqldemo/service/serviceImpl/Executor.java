package org.example.mysqldemo.service.serviceImpl;

import lombok.RequiredArgsConstructor;
import org.example.mysqldemo.Parser.DeleteParser;
import org.example.mysqldemo.Parser.InsertParser;
import org.example.mysqldemo.Parser.SelectParser;
import org.example.mysqldemo.Parser.UpdateParser;
import org.example.mysqldemo.entity.ast.Expression;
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
import org.example.mysqldemo.service.tx.TxStatus;
import org.springframework.stereotype.Service;

import java.util.*;


@Service
@RequiredArgsConstructor
public class Executor {

    private final JsonStorageEngine storage;

    private final IndexManager indexManager;

    private final TransactionManager tx;


    public void executeInsert(String sql) {
        InsertParser parser = new InsertParser();
        InsertQuery insertQuery = (InsertQuery) parser.operation(sql);
        // 索引维护统一在 storage.insert → indexManager.insert，避免重复插入
        tx.execute(new InsertCommand(storage, insertQuery));
        persistIndexIfAutoCommit();
    }


    public List<Row> executeSelect(String sql) {
        SelectParser parser = new SelectParser();
        SelectQuery selectQuery = (SelectQuery)parser.operation(sql);
        Expression expression = selectQuery.getExpression();

        List<Row> candidates = storage.selectCandidates(selectQuery);

        if(expression == null){
            return candidates == null ? new ArrayList<>() : candidates;
        }

        List<Row> finalResult = new ArrayList<>();
        if (candidates == null) {
            return finalResult;
        }
        for(Row row : candidates) {
            if(row != null && expression.evaluate(row)) {
                finalResult.add(row);
            }
        }

       return finalResult;
    }



    public void executeDelete(String sql)  {
        DeleteParser parser = new DeleteParser();
        DeleteQuery deleteQuery = (DeleteQuery)parser.operation(sql);
        tx.execute(new DeleteCommand(storage,deleteQuery));
        persistIndexIfAutoCommit();
    }

    public void executeUpdate(String sql) {
        UpdateParser parser = new UpdateParser();
        UpdateQuery updateQuery = (UpdateQuery)parser.operation(sql);
        tx.execute(new UpdateCommand(storage,updateQuery));
        persistIndexIfAutoCommit();
    }

    public void begin() {
        tx.begin();
    }

    public void commit() {
        tx.commit();
    }

    public void rollback() {
        tx.rollback();
    }

    public TxStatus txStatus() {
        return tx.status();
    }

    public void createIndex(String table,String column) {
        List<Row> rows = executeSelect("SELECT " + column + " FROM " + table);
        indexManager.createIndex(table,column,rows);
        storage.saveIndex(indexManager.getIndexes());
    }

    private void persistIndexIfAutoCommit() {
        if (!tx.isActive()) {
            storage.saveIndex(indexManager.getIndexes());
        }
    }


}
