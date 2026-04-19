package org.example.mysqldemo.service.serviceImpl;

import com.sun.source.tree.Tree;
import org.example.mysqldemo.Analyzer.ObjectConverter;
import org.example.mysqldemo.entity.ast.AndNode;
import org.example.mysqldemo.entity.ast.ConditionNode;
import org.example.mysqldemo.entity.ast.Expression;
import org.example.mysqldemo.entity.ast.OrNode;
import org.example.mysqldemo.service.IndexManager;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class ExpressionSearcher {
    @Autowired
    private IndexManager indexManager;

    public ExpressionSearcher(IndexManager indexManager) {
        this.indexManager = indexManager;
    }

    public Set<String> search(String table, Expression expr) {

        if(expr==null) return null;

        if (expr instanceof ConditionNode node) {
            return searchCondition(table,node);
        }

        if (expr instanceof AndNode node) {
            Set<String> left = search(table,node.getLeft());
            Set<String> right = search(table,node.getRight());
            if(left == null && right == null) {
                return null;
            }
            else if(left == null) {
                return right;
            }
            else if(right == null){
                return left;
            }
            left.retainAll(right);
            return left;
        }

        if (expr instanceof OrNode node) {
            Set<String> left = search(table,node.getLeft());
            Set<String> right = search(table,node.getRight());
            if(left==null || right==null) return null;
            left.addAll(right);
            return left;
        }

        return new HashSet<>();
    }


    private Set<String> searchCondition(String table,ConditionNode node) {
        //获取条件值
        String column = node.getColumn();
        Object value = ObjectConverter.converter(node.getValue());
        String op =  node.getOperator();
        TreeMap<Object, List<String>> indexTree = new TreeMap<>();
        if(!indexManager.getIndexes().get(table).containsKey(column)){
            return null;
        }

        indexTree = indexManager.getIndex(table, column);

        Set<String> result = new HashSet<>();

        if(op.equals("=")){
            List<String> ids = indexManager.search(table,column,op,value);
            if( ids != null) {
                result.addAll(ids);
            }
        }

        //支持 > <
        else if(op.equals(">")){

            SortedMap<Object,List<String>> tailView = indexTree.tailMap(value);

            for(Map.Entry<Object,List<String>> entry : tailView.entrySet()){
                result.addAll(entry.getValue());
            }

        }
        else if(op.equals("<")){
            SortedMap<Object,List<String>> headView = indexTree.headMap(value);
            for(List<String> ids :headView.values()){
                result.addAll(ids);
            }
        }

        return result;
    }
}
