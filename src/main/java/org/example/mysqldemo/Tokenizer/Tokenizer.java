package org.example.mysqldemo.Tokenizer;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class Tokenizer {
    public static List<String> tokenize(String sql) {
        List<String> tokens = new ArrayList<>();
        StringBuilder current = new StringBuilder();

        boolean inString = false;

        for (int i = 0; i < sql.length(); i++) {
            char c = sql.charAt(i);

            //处理字符串
            if(c == '"'){
                inString = !inString;
                current.append(c);
                continue;
            }

            if(inString){
                current.append(c);
                 continue;
            }

            // 分隔符
            if(c == ' ' || c == ',' || c == '(' || c == ')'){
                if(!current.isEmpty()){
                    tokens.add(current.toString());
                    current.setLength(0);
                }

                if(c != ' '){
                    tokens.add(String.valueOf(c));
                }
            } else {
                current.append(c);
            }
        }

        if(!current.isEmpty()){
            tokens.add(current.toString());
        }

        return tokens;
    }
}
