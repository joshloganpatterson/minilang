package minilang.ast;

import java.util.List;

//** A { ... } block. Counts as one statement, and introduces a new scope
public class BlockStmt extends Stmt {

    private final List<Stmt> statements;

    public BlockStmt(List<Stmt> statements, int line) {
        super(line);
        this.statements = statements;
    }

    public List<Stmt> getStatements() {
        return statements;
    }

    @Override
    public <R> R accept(StmtVisitor<R> visitor) {
        return visitor.visitBlockStmt(this);
    }
}