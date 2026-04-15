package org.example.mysqldemo.index;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;
import java.util.SortedMap;
import java.util.TreeMap;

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

    public List<String> search(Object value){
        return buckets.getOrDefault(value,new ArrayList<>());
    }

}
