package org.example.mysqldemo.entity.command;

import org.example.mysqldemo.service.Repository.JsonStorageEngine;
import org.example.mysqldemo.entity.InsertQuery;

public class InsertCommand implements Command {

    private final JsonStorageEngine storage;
    private final InsertQuery query;
    private boolean executed = false;
    private String insertedId;

    public InsertCommand(JsonStorageEngine storage, InsertQuery query) {
        this.storage = storage;
        this.query = query;
    }

    @Override
    public void execute() {
        insertedId = resolveId(query);
        storage.insert(query);
        executed = true;
    }

    @Override
    public void undo() {
        if (!executed) {
            return;
        }
        if (insertedId == null || insertedId.isBlank()) {
            throw new IllegalStateException("Insert 回滚失败：缺少 id");
        }
        storage.deleteById(query.getTable(), insertedId);
        executed = false;
    }

    private static String resolveId(InsertQuery query) {
        for (int i = 0; i < query.getColumn().size(); i++) {
            if ("id".equals(query.getColumn().get(i))) {
                return query.getValue().get(i);
            }
        }
        return null;
    }
}
