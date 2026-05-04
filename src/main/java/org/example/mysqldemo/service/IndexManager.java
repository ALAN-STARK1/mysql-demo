package org.example.mysqldemo.service;

import lombok.RequiredArgsConstructor;
import org.example.mysqldemo.dto.Row;
import lombok.Data;
import org.example.mysqldemo.entity.ast.AndNode;
import org.example.mysqldemo.entity.ast.ConditionNode;
import org.example.mysqldemo.entity.ast.Expression;
import org.example.mysqldemo.entity.ast.OrNode;
import org.example.mysqldemo.index.Index;
import org.springframework.stereotype.Service;

import java.util.*;

@Data
@Service
public class IndexManager {


    private Map<String,Map<String, Index>> indexes = new HashMap<>();

    public void createIndex(String table,String column,List<Row> rows){
        indexes.putIfAbsent(table, new HashMap<>());
        Index index = new Index(column);

        for(Row row:rows){

            index.insert(
                    row.get(column),
                    row.get("id")
            );
        }

        indexes.get(table).put(column,index);
    }

    //expression条件查询主函数
    public Set<String> rangeSearch(String table, Expression expression){
        if(!indexes.containsKey(table)){
            return null;
        }

        while(true){

            Set<Index> indexList = getExpressionIndexes(table,expression);
            Map<Index, Integer> versionSnapshot = new HashMap<>();
            if (indexList != null) {
                for (Index index : indexList) {
                    versionSnapshot.put(index, index.getVersion());
                }
            }

            Set<String> result = search(table,expression);

            boolean valid = true;
            if (indexList != null) {
                for (Index index : indexList) {
                    if (!versionSnapshot.get(index).equals(index.getVersion())) {
                        valid = false;
                        break;
                    }
                }
            }
            if(valid){
                return result;
            }

        }


    }

    private Set<Index> getExpressionIndexes(String table,Expression expr){
        Set<Index> result = new HashSet<>();
        if(expr instanceof ConditionNode){
            ConditionNode node = (ConditionNode) expr;
            if(!indexes.get(table).containsKey(node.getColumn())){
                return null;
            }
            result.add(indexes.get(table).get(node.getColumn()));
        }
        else if(expr instanceof AndNode){
            AndNode andNode = (AndNode)expr;
            result.addAll(getExpressionIndexes(table,andNode.getLeft()));
            result.addAll(getExpressionIndexes(table,andNode.getRight()));
        }
        else if(expr instanceof OrNode){
            OrNode orNode = (OrNode)expr;
            result.addAll(getExpressionIndexes(table,orNode.getLeft()));
            result.addAll(getExpressionIndexes(table,orNode.getRight()));
        }
        return result;
    }

    //条件辅助函数,处理部分节点使用索引问题
    public Set<String> search(String table, Expression expr){
        Map<String,Expression> columnExprMap = splitByColumn(expr);

        Set<String> finalResult = null;

        for(String column :  columnExprMap.keySet()){
            Expression colExpr = columnExprMap.get(column);

            Index index = indexes.get(table).get(column);
            if(index == null) continue;
            Set<String> partial = index.getBPlusTree()
                    .search(colExpr,column);

            if(finalResult == null){
                finalResult = partial;
            } else {
                finalResult.retainAll(partial);
            }
        }

        return finalResult;
    }


    private Map<String,Expression> splitByColumn(Expression expr){
    //todo
        return null;
    }


    /*
        插入维护
     */
    public void insert(String table,Row row){

        if(!indexes.containsKey(table)) return;

        for(Index index : indexes.get(table).values()){

            index.insert(
                    row.get(index.getColumn()),
                    row.get("id")
            );

        }

    }


    /*
        todo删除维护
     */
    public void delete(String table,Row row){

        if(!indexes.containsKey(table)) return;

        Set<String> keys = row.keySet();

        Set<String> indexKeys = indexes.get(table).keySet();

        for(String key:keys){
            if(indexKeys.contains(key)){
                //删除索引中数据
                indexes.get(table).get(key).getBPlusTree().deleteValue(indexes.get(table).get(key).getBPlusTree().getRoot(), row.get(key),row.get("id"));
            }
        }
    }

    /*
        更新维护
     */
    public void update(String table,Row oldRow,Row newRow){

        delete(table,oldRow);

        insert(table,newRow);

    }

    public Index getIndex(String table, String column) {
        return indexes.get(table).get(column);
    }
}
