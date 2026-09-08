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
            Set<Index> left = getExpressionIndexes(table,andNode.getLeft());
            Set<Index> right = getExpressionIndexes(table,andNode.getRight());
            if (left != null) {
                result.addAll(left);
            }
            if (right != null) {
                result.addAll(right);
            }
        }
        else if(expr instanceof OrNode){
            OrNode orNode = (OrNode)expr;
            Set<Index> left = getExpressionIndexes(table,orNode.getLeft());
            Set<Index> right = getExpressionIndexes(table,orNode.getRight());
            if (left != null) {
                result.addAll(left);
            }
            if (right != null) {
                result.addAll(right);
            }
        }
        return result;
    }

    //条件辅助函数,处理部分节点使用索引问题
    public Set<String> search(String table, Expression expr){
        if(expr instanceof ConditionNode){
            ConditionNode node = (ConditionNode) expr;
            if(!indexes.get(table).containsKey(node.getColumn())){
                return null;
            }
            Index index = indexes.get(table).get(node.getColumn());
            return index.getBPlusTree().search(expr, index.getColumn());
        }
        else if(expr instanceof AndNode){
            AndNode andNode = (AndNode)expr;
            Set<String> result1 = search(table,andNode.getLeft());
            Set<String> result2 = search(table,andNode.getRight());
            if (result1 == null) {
                return result2;
            }
            if (result2 == null) {
                return result1;
            }
            result1.retainAll(result2);
            return result1;
        }
        else if(expr instanceof OrNode){
            OrNode orNode = (OrNode)expr;
            Set<String> result1 = search(table,orNode.getLeft());
            Set<String> result2 = search(table,orNode.getRight());
            if (result1 == null) {
                return result2;
            }
            if (result2 == null) {
                return result1;
            }
            result1.addAll(result2);
            return result1;
        }
        return null;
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

    public void rebuildLeafLinks() {
        if (indexes == null) {
            return;
        }
        for (Map<String, Index> tableIndexes : indexes.values()) {
            if (tableIndexes == null) {
                continue;
            }
            for (Index index : tableIndexes.values()) {
                if (index != null && index.getBPlusTree() != null) {
                    index.getBPlusTree().rebuildLeafLinks();
                }
            }
        }
    }
}
