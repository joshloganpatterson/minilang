package minilang.interpreter;

import java.util.List;

import minilang.ast.AssignStmt;
import minilang.ast.Binary;
import minilang.ast.BlockStmt;
import minilang.ast.BooleanLiteral;
import minilang.ast.Expr;
import minilang.ast.ExprVisitor;
import minilang.ast.Grouping;
import minilang.ast.IfStmt;
import minilang.ast.LetStmt;
import minilang.ast.Logical;
import minilang.ast.NumberLiteral;
import minilang.ast.PrintStmt;
import minilang.ast.Stmt;
import minilang.ast.StmtVisitor;
import minilang.ast.Unary;
import minilang.ast.Variable;
import minilang.ast.WhileStmt;
import minilang.error.RuntimeError;
import minilang.lexer.Token;
import minilang.lexer.TokenType;

/**
 * Walks the AST and executes it. Every evaluation rule in the language lives in
 * this one file, which is the point of the visitor pattern - the node classes
 * hold structure only.
 *
 * Values are Doubles and Booleans, carried around as Object.
 */
public class Interpreter implements ExprVisitor<Object>, StmtVisitor<Void> {

    private final Environment globals = new Environment();
    private Environment environment = globals;

    public void interpret(List<Stmt> statements) {
        for (Stmt statement : statements) {
            execute(statement);
        }
    }

    private void execute(Stmt stmt) {
        stmt.accept(this);
    }

    private Object evaluate(Expr expr) {
        return expr.accept(this);
    }

    //** STATEMENTS:

    @Override
    public Void visitLetStmt(LetStmt stmt) {
        Object value = evaluate(stmt.getInitializer());
        environment.define(stmt.getName(), value, stmt.getLine());
        return null;
    }

    @Override
    public Void visitAssignStmt(AssignStmt stmt) {
        Object value = evaluate(stmt.getValue());
        environment.assign(stmt.getName(), value, stmt.getLine());
        return null;
    }

    @Override
    public Void visitPrintStmt(PrintStmt stmt) {
        System.out.println(stringify(evaluate(stmt.getExpression())));
        return null;
    }

    @Override
    public Void visitIfStmt(IfStmt stmt) {
        if (checkBoolean(evaluate(stmt.getCondition()), "if condition", stmt.getLine())) {
            execute(stmt.getThenBranch());
        } else if (stmt.getElseBranch() != null) {
            execute(stmt.getElseBranch());
        }
        return null;
    }

    @Override
    public Void visitWhileStmt(WhileStmt stmt) {
        while (checkBoolean(evaluate(stmt.getCondition()), "while condition", stmt.getLine())) {
            execute(stmt.getBody());
        }
        return null;
    }

    @Override
    public Void visitBlockStmt(BlockStmt stmt) {
        Environment previous = this.environment;
        try {
            this.environment = new Environment(previous);
            for (Stmt statement : stmt.getStatements()) {
                execute(statement);
            }
        } finally {
            // restore even if the block threw, or the REPL would stay stuck in the inner scope
            this.environment = previous;
        }
        return null;
    }

    //** EXPRESSIONS:

    @Override
    public Object visitNumberLiteral(NumberLiteral expr) {
        return expr.getValue();
    }

    @Override
    public Object visitBooleanLiteral(BooleanLiteral expr) {
        return expr.getValue();
    }

    @Override
    public Object visitVariable(Variable expr) {
        return environment.get(expr.getName(), expr.getLine());
    }

    @Override
    public Object visitGrouping(Grouping expr) {
        return evaluate(expr.getExpression());
    }

    @Override
    public Object visitUnary(Unary expr) {
        Object right = evaluate(expr.getRight());
        int line = expr.getLine();

        switch (expr.getOperator().getType()) {
            case MINUS:
                return -checkNumber(right, "-", line);
            case BANG:
                return !checkBoolean(right, "!", line);
            default:
                throw new RuntimeError("Unknown unary operator '"
                        + expr.getOperator().getLexeme() + "'.", line);
        }
    }

    @Override
    public Object visitBinary(Binary expr) {
        Object left = evaluate(expr.getLeft());
        Object right = evaluate(expr.getRight());

        Token operator = expr.getOperator();
        String symbol = operator.getLexeme();
        int line = expr.getLine();

        switch (operator.getType()) {
            case PLUS:
                return checkNumber(left, symbol, line) + checkNumber(right, symbol, line);
            case MINUS:
                return checkNumber(left, symbol, line) - checkNumber(right, symbol, line);
            case STAR:
                return checkNumber(left, symbol, line) * checkNumber(right, symbol, line);

            case SLASH: {
                double divisor = checkNumber(right, symbol, line);
                if (divisor == 0) {
                    throw new RuntimeError("Division by zero.", line);
                }
                return checkNumber(left, symbol, line) / divisor;
            }

            case PERCENT: {
                double divisor = checkNumber(right, symbol, line);
                if (divisor == 0) {
                    throw new RuntimeError("Modulo by zero.", line);
                }
                return checkNumber(left, symbol, line) % divisor;
            }

            case LESS:
                return checkNumber(left, symbol, line) < checkNumber(right, symbol, line);
            case LESS_EQUAL:
                return checkNumber(left, symbol, line) <= checkNumber(right, symbol, line);
            case GREATER:
                return checkNumber(left, symbol, line) > checkNumber(right, symbol, line);
            case GREATER_EQUAL:
                return checkNumber(left, symbol, line) >= checkNumber(right, symbol, line);

            // equals(), not ==, which would compare references on boxed values
            case EQUAL_EQUAL:
                return left.equals(right);
            case BANG_EQUAL:
                return !left.equals(right);

            default:
                throw new RuntimeError("Unknown binary operator '" + symbol + "'.", line);
        }
    }

    @Override
    public Object visitLogical(Logical expr) {
        int line = expr.getLine();
        boolean left = checkBoolean(evaluate(expr.getLeft()), expr.getOperator().getLexeme(), line);

        // short-circuit: return before the right side is ever evaluated
        if (expr.getOperator().getType() == TokenType.OR) {
            if (left) {
                return true;
            }
        } else {
            if (!left) {
                return false;
            }
        }

        return checkBoolean(evaluate(expr.getRight()), expr.getOperator().getLexeme(), line);
    }

    //** TYPE CHECKS + OUTPUTS:

    //** no truthiness: conditions must be booleans and arithmetic needs numbers,
    //** so if (5) is an error rather than silently true

    private double checkNumber(Object value, String context, int line) {
        if (value instanceof Double number) {
            return number;
        }
        throw new RuntimeError("Operator '" + context + "' expects a number but got "
                + typeName(value) + ".", line);
    }

    private boolean checkBoolean(Object value, String context, int line) {
        if (value instanceof Boolean bool) {
            return bool;
        }
        throw new RuntimeError(context + " expects a boolean but got "
                + typeName(value) + ".", line);
    }

    private String typeName(Object value) {
        if (value instanceof Double) {
            return "a number";
        }
        if (value instanceof Boolean) {
            return "a boolean";
        }
        return "an unknown value";
    }

    /** Numbers are doubles internally, but whole ones shouldn't print as "10.0". */
    private String stringify(Object value) {
        if (value instanceof Double number) {
            if (number == Math.floor(number) && !number.isInfinite()) {
                return String.valueOf(number.longValue());
            }
            return value.toString();
        }
        return String.valueOf(value);
    }
}