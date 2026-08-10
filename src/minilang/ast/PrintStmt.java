package minilang.ast;

public class PrintStmt extends Stmt {

    private final Expr expression;

    public PrintStmt(Expr expression, int line) {
        super(line);
        this.expression = expression;
    }

    public Expr getExpression() {
        return expression;
    }

    @Override
    public <R> R accept(StmtVisitor<R> visitor) {
        return visitor.visitPrintStmt(this);
    }
}