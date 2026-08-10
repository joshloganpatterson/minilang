package minilang.ast;

import minilang.lexer.Token;

/**
 * and / or. Separate from Binary because these short-circuit: the right side
 * may never be evaluated at all.
 */
public class Logical extends Expr {

    private final Expr left;
    private final Token operator;
    private final Expr right;

    public Logical(Expr left, Token operator, Expr right) {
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
        return visitor.visitLogical(this);
    }
}