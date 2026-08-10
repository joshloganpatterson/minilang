package minilang.ast;

/**
 * Branches are Stmt rather than BlockStmt, so "else if" works for free -
 * it's just another IfStmt in the else slot.
 */
public class IfStmt extends Stmt {

    private final Expr condition;
    private final Stmt thenBranch;
    private final Stmt elseBranch;

    public IfStmt(Expr condition, Stmt thenBranch, Stmt elseBranch, int line) {
        super(line);
        this.condition = condition;
        this.thenBranch = thenBranch;
        this.elseBranch = elseBranch;
    }

    public Expr getCondition() {
        return condition;
    }

    public Stmt getThenBranch() {
        return thenBranch;
    }

    //** Null when there was no else
    public Stmt getElseBranch() {
        return elseBranch;
    }

    @Override
    public <R> R accept(StmtVisitor<R> visitor) {
        return visitor.visitIfStmt(this);
    }
}