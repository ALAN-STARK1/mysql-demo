package org.example.mysqldemo.exception;

public class SqlParseException extends RuntimeException {

    public SqlParseException(String message) {
        super(message);
    }
}
