package org.example.mysqldemo.index;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class LeafNode<K extends Comparable,V> extends Node<K,V> {
    //一个key对应一个索引
    private List<List<V>> values =  new ArrayList<>();
    //通过链表指针支撑范围查询
    private LeafNode<K,V> next;

    public boolean isLeaf() {
        return true;
    }
}
