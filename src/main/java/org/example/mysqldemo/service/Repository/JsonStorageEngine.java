package org.example.mysqldemo.service.Repository;


import lombok.RequiredArgsConstructor;
import org.example.mysqldemo.Analyzer.ExpressionAnalyzer;
import org.example.mysqldemo.dto.Row;
import org.example.mysqldemo.entity.DeleteQuery;
import org.example.mysqldemo.entity.InsertQuery;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.mysqldemo.entity.SelectQuery;
import org.example.mysqldemo.entity.UpdateQuery;
import org.example.mysqldemo.entity.ast.ConditionNode;
import jakarta.annotation.PostConstruct;
import org.example.mysqldemo.index.Index;
import org.example.mysqldemo.service.IndexManager;
import org.springframework.stereotype.Repository;

import java.io.File;
import java.io.IOException;
import java.util.*;

@RequiredArgsConstructor
@Repository
public class JsonStorageEngine {

    private static final String DATA_DIR = "data/";


    private final ObjectMapper mapper;


    private final IndexManager indexManager;

    private final ExpressionAnalyzer expressionAnalyzer;

    private final Object lock = new Object();



    @PostConstruct
    //初始化数据
    public void initIndex(){
        File file = new File(DATA_DIR + "index.json");

        if(!file.exists()){
            return ;
        }
        if(file.length()==0){
            return;
        }
            try {
                indexManager.setIndexes(mapper.readValue(file, new TypeReference<>() {
                }));
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
    }

    public void saveIndex(Map<String, Map<String, Index>> indexes){

        File dir = new File(DATA_DIR);

        if(!dir.exists()){
            dir.mkdirs();
        }

        File file = new File(DATA_DIR + "index.json");

        try{
            mapper.writerWithDefaultPrettyPrinter().writeValue(file,indexes);
        } catch(IOException e){
            throw new RuntimeException(e);
        }

    }


    //插入数据
    public void insert(InsertQuery query) {


       String table = query.getTable();
       List<String> columns = query.getColumn();
       List<String> values = query.getValue();
       synchronized (lock) {
       try{
            //获取表中所有行
           List<Row> rows = loadTable(table);

           //填写一个新行
           Row row = new Row();
//            Map<String, Map<String, Index>> indexes = indexManager.getIndexes();
           for(int i = 0; i < columns.size(); i++ ){

               row.put(columns.get(i),values.get(i));

           }
            //这里传入的row一定要有id
            indexManager.insert(query.getTable(), row);

            rows.add(row);

           saveTable(table,rows);

       } catch (Exception e){
            e.printStackTrace();
       }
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
        List<Row> deletedData = new ArrayList<>();

        //感觉这里后续要优化，毕竟删除总不能是直接查询所有数据再删除吧
        for (Row row : tableData) {
            //没有WHERE
            if(!query.getExpression().evaluate(row)){
                result.add(row);
            }
            else {
                deletedData.add(row);
                indexManager.delete(query.getTable(),row);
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

    //通过索引id查找列
    public List<Row> selectQueryByIndex(String table,List<String> ids){

        List<Row> tableData = loadTable(table);
        List<Row> result = new ArrayList<>();
        for (Row row : tableData) {
            for(String id : ids){
                if(row.get("id").equals(id)){
                    result.add(row);
                }
            }
        }
        return result;
    }

    //通过搜索条件查找
    public List<Row> selectQuery(SelectQuery query) {

        List<Row> result = new ArrayList<>();
        //判断ast是否适合索引查找
        if(query.getExpression() != null && query.getExpression() instanceof ConditionNode){
            ConditionNode node = (ConditionNode) query.getExpression();
            Set<String> searched = indexManager.search(query.getTable(), query.getExpression());
            if(searched != null){
                //从数据库中搜索出所有索引对应数据
                List<Row> rows = loadTable(query.getTable());

                Map<String,Row> rowMap = new HashMap<>();

                for (Row row : rows) {
                    rowMap.put(row.get("id"),row);
                }

                for(String id:searched){
                    result.add(rowMap.get(id));
                }
                return  result;
            }
        }

        List<Row> tableData = loadTable(query.getTable());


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
        List<Row>  updatedData = new ArrayList<>();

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
                        Row oldRow = row;
                        updatedData.add(row);
                        oldData.getColumns().add(column);
                        oldData.getValues().add(oldRow.get(column));
                        //存入新数据
                        row.put(column,value);
                        //索引更新
                        indexManager.update(query.getTable(), oldRow,row);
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
