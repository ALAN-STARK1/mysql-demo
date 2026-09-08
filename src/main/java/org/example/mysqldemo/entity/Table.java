package org.example.mysqldemo.entity;

import lombok.Data;

import java.util.HashMap;
import java.util.Map;

@Data
public class Table<T,V> extends Paper {
    private T row;
    private V col;
    public Map<T,V> list = new HashMap<>();
    public Table() {

    }
    public Table(T row, V col) {
        this.row = row;
        this.col = col;
    }

}
