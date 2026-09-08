package org.example.mysqldemo.entity;

import lombok.Data;

@Data
public abstract class Query {
    protected String table;
}
