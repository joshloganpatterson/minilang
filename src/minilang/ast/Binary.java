package minilang.ast;

import minilang.lexer.Token;

//** a + b, a < b, a == b
public class Binary extends Expr {

    private final Expr left;
    private final Token operator;
    private final Expr right;

    public Binary(Expr left, Token operator, Expr right) {
        super(operator.getLine());
        this.left = left;
        this.operator = operator;
        this.right = right;
    }

    public Expr getLeft() {
        return left;
    }

    public Token getOperator() {
        return operator;
    }

    public Expr getRight() {
        return right;
    }

    @Override
    public <R> R accept(ExprVisitor<R> visitor) {
        return visitor.visitBinary(this);
    }
}