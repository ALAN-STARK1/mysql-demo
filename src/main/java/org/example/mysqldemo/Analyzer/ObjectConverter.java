package org.example.mysqldemo.Analyzer;

public class ObjectConverter {

    public static Object converter(String value) {
        //识别字符串
        if(value.length() > 2 &&  value.startsWith("'") && value.endsWith("'")  ){
            return value.substring(1, value.length()-1);
        }
        //识别数字
        try{
            return Double.parseDouble(value);
        } catch (NumberFormatException e) {
            return value;
        }
    }
}
