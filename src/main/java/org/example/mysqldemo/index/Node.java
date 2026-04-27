package org.example.mysqldemo.index;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public abstract class Node<K extends Comparable, V> {
    //键
    protected List<K> keys = new ArrayList<>();
    protected Node<K,V> parent;

    public abstract boolean isLeaf();
}
