package org.example.mysqldemo.entity.command;

import org.example.mysqldemo.service.Repository.JsonStorageEngine;
import org.example.mysqldemo.dto.Row;
import org.example.mysqldemo.entity.DeleteQuery;

import java.util.ArrayList;
import java.util.List;

public class DeleteCommand implements Command {

    private final JsonStorageEngine storage;
    private final DeleteQuery query;

    private List<Row> oldData = new ArrayList<>();

    public DeleteCommand(JsonStorageEngine storage, DeleteQuery query) {
        this.storage = storage;
        this.query = query;
    }

    @Override
    public void execute() {
        oldData = storage.deleteQuery(query);
    }

    @Override
    public void undo() {
        if (oldData == null || oldData.isEmpty()) {
            return;
        }
        storage.restoreDeletedRows(query.getTable(), oldData);
        oldData = new ArrayList<>();
    }
}
