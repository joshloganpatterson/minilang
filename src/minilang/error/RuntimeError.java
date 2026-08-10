package minilang.error;

//** Valid syntax, impossible operation: undefined variable, divide by zero, type mismatch:
public class RuntimeError extends MiniLangError {

    public RuntimeError(String message, int line) {
        super(message, line);
    }
}