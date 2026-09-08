package org.example.mysqldemo.entity;

import lombok.Data;

@Data
public abstract class Component {
    private String name;
    private double size;

    public Component() {
    }
    public Component(String name) {
        this.name = name;
    }

    abstract Component copy();
    abstract void paste(Component component);
}
