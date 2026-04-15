package org.example.mysqldemo.entity;

public class Paper extends Component {
    public Paper() {
    }
    public Paper(String name) {
        super(name);
    }

    @Override
    Component copy() {
        return this;
    }

    @Override
    void paste(Component component) {

    }



}
