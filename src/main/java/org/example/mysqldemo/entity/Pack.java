package org.example.mysqldemo.entity;

import java.util.ArrayList;
import java.util.List;

public class Pack extends Component {
    List<Component> components = new ArrayList<>();
    public void addComponent(Component component) {
        components.add(component);
    }
    public void removeComponent(Component component) {
        components.remove(component);
    }


    @Override
    Component copy() {
        return this;
    }

    @Override
    void paste(Component component) {
        if (component instanceof Pack pack){
            pack.components.add(this);
        }
    }

    @Override
    public double getSize() {
        double size = 0;
        for(Component component : components){
            size += component.getSize();
        }
        return size;
    }
}
