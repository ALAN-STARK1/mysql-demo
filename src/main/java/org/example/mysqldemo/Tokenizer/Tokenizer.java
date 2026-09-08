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

            // 比较运算符：先匹配双字符，再单字符
            if (c == '>' || c == '<' || c == '=') {
                flushCurrent(tokens, current);
                if (i + 1 < sql.length()) {
                    char next = sql.charAt(i + 1);
                    if ((c == '>' || c == '<') && next == '=') {
                        tokens.add("" + c + next);
                        i++;
                        continue;
                    }
                    if (c == '<' && next == '>') {
                        tokens.add("<>");
                        i++;
                        continue;
                    }
                }
                tokens.add(String.valueOf(c));
                continue;
            }

            // 分隔符
            if(c == ' ' || c == ',' || c == '(' || c == ')'){
                flushCurrent(tokens, current);

                if(c != ' '){
                    tokens.add(String.valueOf(c));
                }
            } else {
                current.append(c);
            }
        }

        flushCurrent(tokens, current);

        return tokens;
    }

    private static void flushCurrent(List<String> tokens, StringBuilder current) {
        if (!current.isEmpty()) {
            tokens.add(current.toString());
            current.setLength(0);
        }
    }
}
