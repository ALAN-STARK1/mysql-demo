package org.example.mysqldemo.entity.command;

import org.example.mysqldemo.service.Repository.JsonStorageEngine;
import org.example.mysqldemo.entity.DeleteQuery;
import org.example.mysqldemo.entity.InsertQuery;
import org.example.mysqldemo.entity.ast.AndNode;
import org.example.mysqldemo.entity.ast.ConditionNode;
import org.example.mysqldemo.entity.ast.Expression;

public class InsertCommand implements Command {

    private JsonStorageEngine storage;
    private InsertQuery query;
    private boolean executed =  false;

    
    public InsertCommand(JsonStorageEngine storage, InsertQuery query) {
        this.storage = storage;
        this.query = query;
    }


    @Override
    public void execute() {
        storage.insert(query);
        executed = true;
    }


    //通过操作的语义反转来撤销
    @Override
    public void undo() {
        //回滚，删除刚刚插入的数据
        //将数据格式转化为deleteQuery
        if (executed) {
            if(query.getColumn().size() <= 0){
                return;
            }
            Expression expression = null;
            Expression lastExpression = new ConditionNode(query.getColumn().get(0),"=",query.getValue().get(0));

            for(int i = 1; i < query.getColumn().size(); i++) {

                Expression newExpression = new ConditionNode(query.getColumn().get(i),"=",query.getValue().get(i));
                expression = new AndNode(newExpression,lastExpression);
                lastExpression = expression;
            }
            DeleteQuery deleteQuery = new DeleteQuery(query.getTable(),query.getColumn(),expression);
            storage.deleteQuery(deleteQuery);
        }

    }
}
