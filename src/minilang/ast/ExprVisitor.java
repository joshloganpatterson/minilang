package minilang.ast;

//** <R> is whatever the visitor produces: Object for evaluation, String for printing:
public interface ExprVisitor<R> {

    R visitNumberLiteral(NumberLiteral expr);

    R visitBooleanLiteral(BooleanLiteral expr);

    R visitVariable(Variable expr);

    R visitUnary(Unary expr);

    R visitBinary(Binary expr);

    R visitLogical(Logical expr);

    R visitGrouping(Grouping expr);
}