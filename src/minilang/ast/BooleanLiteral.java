package minilang.ast;

public class BooleanLiteral extends Expr {

    private final boolean value;

    public BooleanLiteral(boolean value, int line) {
        super(line);
        this.value = value;
    }

    public boolean getValue() {
        return value;
    }

    @Override
    public <R> R accept(ExprVisitor<R> visitor) {
        return visitor.visitBooleanLiteral(this);
    }
}