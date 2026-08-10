package minilang.ast;

//** let x = 5;
public class LetStmt extends Stmt {

    private final String name;
    private final Expr initializer;

    public LetStmt(String name, Expr initializer, int line) {
        super(line);
        this.name = name;
        this.initializer = initializer;
    }

    public String getName() {
        return name;
    }

    public Expr getInitializer() {
        return initializer;
    }

    @Override
    public <R> R accept(StmtVisitor<R> visitor) {
        return visitor.visitLetStmt(this);
    }
}