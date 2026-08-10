package minilang.ast;

//** Base for anything that produces a value
public abstract class Expr {

    private final int line;

    protected Expr(int line) {
        this.line = line;
    }

    public int getLine() {
        return line;
    }

    public abstract <R> R accept(ExprVisitor<R> visitor);
}