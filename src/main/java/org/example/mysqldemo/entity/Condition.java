package org.example.mysqldemo.entity;

import lombok.Data;

@Data
public class Condition {
    private String column;
    private String operator;
    private String value;
}
