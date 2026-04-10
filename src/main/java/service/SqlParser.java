package service;

import static constant.ResponseConstant.OK;

public abstract class SqlParser implements CommandLine {
    public abstract int operation(String sql);
}
