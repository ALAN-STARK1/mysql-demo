package org.example.mysqldemo.entity.command;

import org.example.mysqldemo.service.Repository.JsonStorageEngine;
import org.example.mysqldemo.entity.UpdateQuery;

public class UpdateCommand implements Command {

    private JsonStorageEngine storage;
    private UpdateQuery query;

    private UpdateQuery oldData;

    public UpdateCommand(JsonStorageEngine storageEngine, UpdateQuery query) {
        this.storage = storageEngine;
        this.query = query;
    }

    @Override
    public void execute() {
        //执行前备份
        oldData = storage.updateQuery(query);
    }

    //通过操作返回值撤销
    @Override
    public void undo() {
        if(!oldData.getColumns().isEmpty()){
            storage.updateQuery(query);
        }
    }

}
