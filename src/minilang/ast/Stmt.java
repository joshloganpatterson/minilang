package minilang.ast;

//** Base for anything that performs an action rather than producing a value:
public abstract class Stmt {

    private final int line;

    protected Stmt(int line) {
        this.line = line;
    }

    public int getLine() {
        return line;
    }

    public abstract <R> R accept(StmtVisitor<R> visitor);
}