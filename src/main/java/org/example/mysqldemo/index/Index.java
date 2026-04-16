package org.example.mysqldemo.index;

import lombok.Data;
import lombok.RequiredArgsConstructor;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;

@RequiredArgsConstructor
@Data
public class Index {

    private String column;

    private TreeMap<Object, List<String>> buckets = new TreeMap<>();

    public Index(String column) {
        this.column = column;
    }



    public void insert(Object value,String rowId){
        buckets.putIfAbsent(value,new ArrayList<>());
        buckets.get(value).add(rowId);
    }

    public void delete(Object value,String rowId){
        List<String> ids = buckets.get(value);
        if(ids!=null){
            return;
        }

        ids.remove(rowId);

        if(ids.isEmpty()){
            buckets.remove(value);
        }

    }

    public List<String> search(String operator,Object value){

        List<String> result = new ArrayList<>();

        switch (operator){

            case "=":
                return buckets.getOrDefault(value,new ArrayList<>());

            case ">":
                for(List<String> ids : buckets.tailMap(value,false).values()){
                    result.addAll(ids);
                }
                break;

            case ">=":
                for(List<String> ids : buckets.tailMap(value,true).values()){
                    result.addAll(ids);
                }
                break;

            case "<":
                for(List<String> ids : buckets.headMap(value,false).values()){
                    result.addAll(ids);
                }
                break;

            case "<=":
                for(List<String> ids : buckets.headMap(value,true).values()){
                    result.addAll(ids);
                }
                break;

        }

        return result;
    }

}
