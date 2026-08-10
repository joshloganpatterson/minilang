package minilang.ast;

import minilang.lexer.Token;

//** -x or !flag
public class Unary extends Expr {

    private final Token operator;
    private final Expr right;

    public Unary(Token operator, Expr right) {
        super(operator.getLine());
        this.operator = operator;
        this.right = right;
    }

    public Token getOperator() {
        return operator;
    }

    public Expr getRight() {
        return right;
    }

    @Override
    public <R> R accept(ExprVisitor<R> visitor) {
        return visitor.visitUnary(this);
    }
}