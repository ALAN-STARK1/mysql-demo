package org.example.mysqldemo.service;

import lombok.RequiredArgsConstructor;
import org.example.mysqldemo.dto.Row;
import lombok.Data;
import org.example.mysqldemo.index.Index;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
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

    //expression条件查询
    public List<String> search(String table,String column,String operator,Object value){
        if(!indexes.containsKey(table)){
            return null;
        }

        if(!indexes.get(table).containsKey(column)){
            return null;
        }

        return indexes.get(table).get(column).search(operator,value);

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
        删除维护
     */
    public void delete(String table,Row row){

        if(!indexes.containsKey(table)) return;

        for(Index index : indexes.get(table).values()){

            index.delete(
                    row.get(index.getColumn()),
                    row.get("id")
            );

        }

    }

    /*
        更新维护
     */
    public void update(String table,Row oldRow,Row newRow){

        delete(table,oldRow);

        insert(table,newRow);

    }

    public TreeMap<Object, List<String>> getIndex(String table, String column) {
        return indexes.get(table).get(column).getBuckets();
    }
}
