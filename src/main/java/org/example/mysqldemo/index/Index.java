package org.example.mysqldemo.index;

import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.example.mysqldemo.entity.ast.Expression;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;
import java.util.stream.Collectors;

@RequiredArgsConstructor
@Data
@Component
public class Index <K extends Comparable, V>{

    private String column;
    private BPlusTree bPlusTree = new BPlusTree();
    private Integer version = 0;

    //插入索引数据
    public void insert(V value,String rowId){
        this.version++;
        bPlusTree.insert(bPlusTree.getRoot(), (Comparable) value,rowId);
    }



    //todo删除该索引
    public void delete(){
        this.bPlusTree = null;
    }
    //todo根据条件搜索返回索引数据集
    public List<String> search(Expression expression,String column){
        List<String> list = (List<String>) bPlusTree.search(expression,column).stream()
                .collect(Collectors.toList());

        return list;
    }

    public Index(String column){

        this.column = column;

    }


    //旧版treemap方案
//    private String column;
//
//    private TreeMap<Object, List<String>> bPlusTree = new TreeMap<>();
//
//    public Index(String column) {
//        this.column = column;
//    }
//
//
//
//    public void insert(Object value,String rowId){
//        bPlusTree.putIfAbsent(value,new ArrayList<>());
//        bPlusTree.get(value).add(rowId);
//    }
//
//    public void delete(Object value,String rowId){
//        List<String> ids = bPlusTree.get(value);
//        if(ids!=null){
//            return;
//        }
//
//        ids.remove(rowId);
//
//        if(ids.isEmpty()){
//            bPlusTree.remove(value);
//        }
//
//    }
//
//    public List<String> search(String operator,Object value){
//
//        List<String> result = new ArrayList<>();
//
//        switch (operator){
//
//            case "=":
//                return bPlusTree.getOrDefault(value,new ArrayList<>());
//
//            case ">":
//                for(List<String> ids : bPlusTree.tailMap(value,false).values()){
//                    result.addAll(ids);
//                }
//                break;
//
//            case ">=":
//                for(List<String> ids : bPlusTree.tailMap(value,true).values()){
//                    result.addAll(ids);
//                }
//                break;
//
//            case "<":
//                for(List<String> ids : bPlusTree.headMap(value,false).values()){
//                    result.addAll(ids);
//                }
//                break;
//
//            case "<=":
//                for(List<String> ids : bPlusTree.headMap(value,true).values()){
//                    result.addAll(ids);
//                }
//                break;
//
//        }
//
//        return result;
//    }

}
