package minilang.ast;

public class NumberLiteral extends Expr {

    private final double value;

    public NumberLiteral(double value, int line) {
        super(line);
        this.value = value;
    }

    public double getValue() {
        return value;
    }

    @Override
    public <R> R accept(ExprVisitor<R> visitor) {
        return visitor.visitNumberLiteral(this);
    }
}