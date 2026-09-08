package org.example.mysqldemo.index;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
@Data
public class LeafNode<K extends Comparable,V> extends Node<K,V> {
    //一个key对应一个索引
    private List<List<V>> values =  new ArrayList<>();
    //通过链表指针支撑范围查询
    @JsonIgnore
    private LeafNode<K,V> next;

    @Override
    @JsonIgnore
    public boolean isLeaf() {
        return true;
    }
}
