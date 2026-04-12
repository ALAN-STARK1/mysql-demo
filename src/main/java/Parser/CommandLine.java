package Parser;

import entity.Query;

public interface CommandLine{
    Query operation(String sql);
}
