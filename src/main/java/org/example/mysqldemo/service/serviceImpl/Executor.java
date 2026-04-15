package org.example.mysqldemo.service.serviceImpl;

import lombok.RequiredArgsConstructor;
import org.example.mysqldemo.Parser.DeleteParser;
import org.example.mysqldemo.Parser.InsertParser;
import org.example.mysqldemo.Parser.SelectParser;
import org.example.mysqldemo.Parser.UpdateParser;
import org.example.mysqldemo.service.IndexManager;
import org.example.mysqldemo.service.JsonStorageEngine;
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

import java.util.List;



@Service
@RequiredArgsConstructor
public class Executor {

    private final JsonStorageEngine storage;

    private final IndexManager indexManager;

    private final TransactionManager tx;

    public void executeInsert(String sql) {
        InsertParser parser = new InsertParser();
        InsertQuery insertQuery = (InsertQuery)parser.operation(sql);
        tx.execute(new InsertCommand(storage,insertQuery));
        storage.saveIndex(indexManager.getIndexes());
    }


    public List<Row> executeSelect(String sql) {
        SelectParser parser = new SelectParser();
        SelectQuery selectQuery = (SelectQuery)parser.operation(sql);
        storage.saveIndex(indexManager.getIndexes());
        return storage.selectQuery(selectQuery);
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

    public void rollback(){
        tx.rollback();
    }


}
