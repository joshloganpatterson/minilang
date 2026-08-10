package minilang.error;

//** Base for all language errors, so Main can catch one type
public class MiniLangError extends RuntimeException {

    private final int line;

    public MiniLangError(String message, int line) {
        super(message);
        this.line = line;
    }

    public int getLine() {
        return line;
    }

    public String format() {
        return "[line " + line + "] " + getClass().getSimpleName() + ": " + getMessage();
    }
}