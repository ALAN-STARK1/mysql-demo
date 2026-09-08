package org.example.mysqldemo.index;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.deser.std.StringDeserializer;
import lombok.Data;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
@Data

@JsonTypeInfo(
        use = JsonTypeInfo.Id.CLASS,
        include = JsonTypeInfo.As.PROPERTY
)
@JsonSubTypes({
        @JsonSubTypes.Type(value = LeafNode.class),
        @JsonSubTypes.Type(value = InternalNode.class)
})
public abstract class Node<K extends Comparable, V> {
    @JsonDeserialize(contentUsing = StringDeserializer.class)
    protected List<K> keys = new ArrayList<>();


    @JsonIgnore
    protected Node<K,V> parent;


    @JsonIgnore
    public abstract boolean isLeaf();
}
