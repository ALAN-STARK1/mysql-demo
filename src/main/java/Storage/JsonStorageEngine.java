package Storage;


import dto.Row;
import entity.InsertQuery;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.File;
import java.util.ArrayList;
import java.util.List;



public class JsonStorageEngine {

    private static final String DATA_DIR = "data/";

    private ObjectMapper mapper = new ObjectMapper();

    //插入数据
    public void insert(InsertQuery query) {
       String table = query.getTable();
       List<String> columns = query.getColumn();
       List<String> values = query.getValue();
        try{
           List<Row> rows = loadTable(table);

           Row row = new Row();
           for(int i = 0; i < columns.size(); i++ ){
               row.put(columns.get(i),values.get(i));
           }

           rows.add(row);

           saveTable(table,rows);

       } catch (Exception e){
            e.printStackTrace();
        }
    }

    //查询数据
    public List<Row> select(String table) {
        try {
            return loadTable(table);
        } catch (Exception e) {
            e.printStackTrace();
            return new ArrayList<>();
        }
    }

    public List<Row> loadTable(String table) throws Exception{
        File file = new File(DATA_DIR + table + ".json");

        if(!file.exists()){
            return new ArrayList<>();
        }
        if(file.length()==0){
            return new ArrayList<>();
        }

        return mapper.readValue(file, new TypeReference<List<Row>>() {});
    }

    public void saveTable(String table,List<Row> rows) throws Exception{
        File dir = new File(DATA_DIR);
        if(!dir.exists()){
            dir.mkdirs();
        }

        File file = new File(DATA_DIR + table + ".json");

        mapper.writerWithDefaultPrettyPrinter().writeValue(file,rows);
    }



}
