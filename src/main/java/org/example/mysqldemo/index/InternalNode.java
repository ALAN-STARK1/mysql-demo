package org.example.mysqldemo.index;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class InternalNode<K extends Comparable,V> extends Node<K,V> {
    private List<Node<K,V>>  children = new ArrayList<>();
    public boolean isLeaf() {
        return false;
    }
}
