package org.example.mysqldemo.entity;

import lombok.Data;

import java.util.List;

@Data
public class InsertQuery extends Query {

    private List<String> column;
    private List<String> value;

}
