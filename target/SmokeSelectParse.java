import org.example.mysqldemo.Tokenizer.Tokenizer;
import org.example.mysqldemo.Parser.ExpressionParser;
import org.example.mysqldemo.exception.SqlParseException;
import java.util.List;

public class SmokeSelectParse {
  public static void main(String[] args) {
    List<String> spaced = Tokenizer.tokenize("select age from user where age > 10 and age < 13");
    List<String> sticky = Tokenizer.tokenize("select age from user where age>10 and age<13");
    System.out.println("spaced=" + spaced);
    System.out.println("sticky=" + sticky);
    if (!sticky.contains(">") || !sticky.contains("<")) {
      throw new AssertionError("operators not split");
    }
    ExpressionParser p = new ExpressionParser();
    List<String> where = List.of("age", ">", "10", "and", "age", "<", "13");
    p.buildAST(p.infixToPostfix(where));
    System.out.println("full where ok");
    try {
      p.infixToPostfix(List.of("age", ">", "10", "and", "age"));
      throw new AssertionError("truncated should fail");
    } catch (SqlParseException e) {
      System.out.println("truncated ok: " + e.getMessage());
    }
  }
}
