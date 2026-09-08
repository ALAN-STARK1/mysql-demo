package org.example.mysqldemo.entity.command;

import org.example.mysqldemo.dto.Row;
import org.example.mysqldemo.service.Repository.JsonStorageEngine;
import org.example.mysqldemo.entity.UpdateQuery;

import java.util.ArrayList;
import java.util.List;

public class UpdateCommand implements Command {

    private final JsonStorageEngine storage;
    private final UpdateQuery query;

    /** 更新前行快照（深拷贝），undo 时按 id 写回 */
    private List<Row> beforeImages = new ArrayList<>();

    public UpdateCommand(JsonStorageEngine storageEngine, UpdateQuery query) {
        this.storage = storageEngine;
        this.query = query;
    }

    @Override
    public void execute() {
        beforeImages = storage.updateQuery(query);
    }

    @Override
    public void undo() {
        if (beforeImages == null || beforeImages.isEmpty()) {
            return;
        }
        storage.restoreRowsById(query.getTable(), beforeImages);
        beforeImages = new ArrayList<>();
    }
}
