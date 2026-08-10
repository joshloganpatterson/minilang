package minilang.ast;

//** x = x + 1; Distinct from LetStmt: this one requires the variable to exist
public class AssignStmt extends Stmt {

    private final String name;
    private final Expr value;

    public AssignStmt(String name, Expr value, int line) {
        super(line);
        this.name = name;
        this.value = value;
    }

    public String getName() {
        return name;
    }

    public Expr getValue() {
        return value;
    }

    @Override
    public <R> R accept(StmtVisitor<R> visitor) {
        return visitor.visitAssignStmt(this);
    }
}