package minilang.ast;

//** Redundant for evaluation, but kept so --ast can reproduce the source
public class Grouping extends Expr {

    private final Expr expression;

    public Grouping(Expr expression, int line) {
        super(line);
        this.expression = expression;
    }

    public Expr getExpression() {
        return expression;
    }

    @Override
    public <R> R accept(ExprVisitor<R> visitor) {
        return visitor.visitGrouping(this);
    }
}