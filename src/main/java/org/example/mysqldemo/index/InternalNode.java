package org.example.mysqldemo.index;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
@Data
public class InternalNode<K extends Comparable,V> extends Node<K,V> {
    private List<Node<K,V>>  children = new ArrayList<>();
    @Override
    @JsonIgnore
    public boolean isLeaf() {
        return false;
    }
}
