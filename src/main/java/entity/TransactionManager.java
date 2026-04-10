package entity;

import java.util.Stack;

public class TransactionManager {
    private boolean inTransaction = false;

    // 保存回滚操作
    private Stack<Runnable> undoLog = new Stack<>();

    public void begin(){
        inTransaction = true;
        undoLog.clear();
    }

    public void commit(){
        inTransaction = false;
        undoLog.clear();
    }

    public void rollback(){
        while(!undoLog.isEmpty()){
            undoLog.pop().run();//执行回滚操作
        }
        inTransaction = false;
    }

    public boolean isInTransaction(){
        return inTransaction;
    }

    public void addUndo(Runnable action){
        if(inTransaction){
            undoLog.push(action);
        }
    }

}
