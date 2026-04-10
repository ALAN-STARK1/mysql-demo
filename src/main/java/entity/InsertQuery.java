package entity;

import lombok.Data;

import java.util.List;

@Data
public class InsertQuery {

    private String table;
    private List<String> column;
    private List<String> value;

}
