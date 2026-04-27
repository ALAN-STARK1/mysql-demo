package org.example.mysqldemo.entity.command;

import org.example.mysqldemo.service.Repository.JsonStorageEngine;
import org.example.mysqldemo.dto.Row;
import org.example.mysqldemo.entity.DeleteQuery;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class DeleteCommand implements Command {

    private JsonStorageEngine storage;
    private DeleteQuery query;

    private List<Row> oldData;

    public DeleteCommand(JsonStorageEngine storage, DeleteQuery query) {
        this.storage = storage;
        this.query = query;
    }

    public DeleteCommand() {
    }

    @Override
    public void execute() {
        //执行前备份
        oldData = storage.deleteQuery(query);
    }

    //通过返回的列来进行撤销
    @Override
    public void undo() {
        if(!oldData.isEmpty()){
            storage.addRowToTable(query.getTable(),  oldData);
        }
    }
}
