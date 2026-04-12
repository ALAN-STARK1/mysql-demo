package Storage;


import dto.Row;
import entity.DeleteQuery;
import entity.InsertQuery;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import entity.SelectQuery;
import entity.UpdateQuery;

import java.io.File;
import java.io.IOException;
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

    public List<Row> loadTable(String table){
        File file = new File(DATA_DIR + table + ".json");

        if(!file.exists()){
            return new ArrayList<>();
        }
        if(file.length()==0){
            return new ArrayList<>();
        }

        try {
            return mapper.readValue(file, new TypeReference<List<Row>>() {});
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public void saveTable(String table,List<Row> rows){
        File dir = new File(DATA_DIR);
        if(!dir.exists()){
            dir.mkdirs();
        }

        File file = new File(DATA_DIR + table + ".json");

        try {
            mapper.writerWithDefaultPrettyPrinter().writeValue(file,rows);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    //返回旧信息的直接信息
    public List<Row> deleteQuery(DeleteQuery query) {
        //todo 回滚插入命令
        List<Row> tableData = loadTable(query.getTable());
        List<Row> result = new ArrayList<>();
        List<Row>  deletedData = new ArrayList<>();

        //感觉这里后续要优化，毕竟删除总不能是直接查询所有数据再删除吧
        for (Row row : tableData) {
            //没有WHERE
            if(!query.getExpression().evaluate(row)){
                result.add(row);
            }
            else {
                deletedData.add(row);
            }
        }
        saveTable(query.getTable(), result);
        return deletedData;
    }


    public List<Row> addRowToTable(String table,List<Row> tableData){
        List<Row> result = new ArrayList<>();
        result = loadTable(table);
        result.addAll(tableData);
        return result;
    }


    public List<Row> selectQuery(SelectQuery query) {
        List<Row> tableData = loadTable(query.getTable());
        List<Row> result = new ArrayList<>();

        for (Row row : tableData) {
            //没有WHERE
            if(query.getExpression() == null){
                result.add(row);
            }

            //有WHERE
            else if(query.getExpression().evaluate(row)){
                result.add(row);
            }
        }
        return result;
    }

    //返回更改前的老数据
    public UpdateQuery updateQuery(UpdateQuery query) {
        List<Row> tableData = loadTable(query.getTable());
        List<Row> result = new ArrayList<>();
        UpdateQuery oldData = new UpdateQuery();

        for (Row row : tableData) {
            //判断where条件
            if(query.getExpression() == null){
                for(int i = 0; i < query.getColumns().size(); i++){
                    if(row.get(query.getColumns().get(i)) != null){
                        row.put(query.getColumns().get(i),query.getValues().get(i));
                    }
                }
            }
            else if(query.getExpression().evaluate(row)){
                for(int i = 0; i < query.getColumns().size(); i++){
                    String column = query.getColumns().get(i);
                    String value = query.getValues().get(i);
                    if(row.get(column) != null){
                        //保存旧数据
                        oldData.getColumns().add(column);
                        oldData.getValues().add(row.get(column));
                        //存入新数据
                        row.put(column,value);
                    }
                }
            }
            result.add(row);
        }
        saveTable(query.getTable(), result);

        oldData.setTable(query.getTable());
        oldData.setExpression(query.getExpression());

        return oldData;
    }


}
