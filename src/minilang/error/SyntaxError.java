package minilang.error;

//** Malformed source: bad character, or tokens that don't fit the grammar
public class SyntaxError extends MiniLangError {

    public SyntaxError(String message, int line) {
        super(message, line);
    }
}