package minilang.tools;

import java.util.List;
import java.util.function.Supplier;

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

/**
 * Renders the tree as indented text for the --ast flag.
 *
 * A second operation over the same AST, added without editing a single node
 * class. That is what the visitor pattern buys.
 */
public class AstPrinter implements ExprVisitor<String>, StmtVisitor<String> {

    private int indentLevel = 0;

    public String print(List<Stmt> statements) {
        StringBuilder builder = new StringBuilder();
        for (Stmt statement : statements) {
            builder.append(statement.accept(this));
        }
        return builder.toString();
    }

    //** STATEMENTS:

    @Override
    public String visitLetStmt(LetStmt stmt) {
        return line("Let " + stmt.getName()) + nested(() -> stmt.getInitializer().accept(this));
    }

    @Override
    public String visitAssignStmt(AssignStmt stmt) {
        return line("Assign " + stmt.getName()) + nested(() -> stmt.getValue().accept(this));
    }

    @Override
    public String visitPrintStmt(PrintStmt stmt) {
        return line("Print") + nested(() -> stmt.getExpression().accept(this));
    }

    @Override
    public String visitIfStmt(IfStmt stmt) {
        StringBuilder builder = new StringBuilder(line("If"));
        builder.append(labelled("condition:", () -> stmt.getCondition().accept(this)));
        builder.append(labelled("then:", () -> stmt.getThenBranch().accept(this)));
        if (stmt.getElseBranch() != null) {
            builder.append(labelled("else:", () -> stmt.getElseBranch().accept(this)));
        }
        return builder.toString();
    }

    @Override
    public String visitWhileStmt(WhileStmt stmt) {
        return line("While")
                + labelled("condition:", () -> stmt.getCondition().accept(this))
                + labelled("body:", () -> stmt.getBody().accept(this));
    }

    @Override
    public String visitBlockStmt(BlockStmt stmt) {
        return line("Block") + nested(() -> {
            StringBuilder inner = new StringBuilder();
            for (Stmt statement : stmt.getStatements()) {
                inner.append(statement.accept(this));
            }
            return inner.toString();
        });
    }

    //EXPRESSIONS:

    @Override
    public String visitNumberLiteral(NumberLiteral expr) {
        double value = expr.getValue();
        return line("Number " + (value == Math.floor(value) ? String.valueOf((long) value) : value));
    }

    @Override
    public String visitBooleanLiteral(BooleanLiteral expr) {
        return line("Boolean " + expr.getValue());
    }

    @Override
    public String visitVariable(Variable expr) {
        return line("Variable " + expr.getName());
    }

    @Override
    public String visitGrouping(Grouping expr) {
        return line("Group") + nested(() -> expr.getExpression().accept(this));
    }

    @Override
    public String visitUnary(Unary expr) {
        return line("Unary " + expr.getOperator().getLexeme())
                + nested(() -> expr.getRight().accept(this));
    }

    @Override
    public String visitBinary(Binary expr) {
        return branch("Binary", expr.getOperator().getLexeme(), expr.getLeft(), expr.getRight());
    }

    @Override
    public String visitLogical(Logical expr) {
        return branch("Logical", expr.getOperator().getLexeme(), expr.getLeft(), expr.getRight());
    }

    // ---- indentation ----

    private String branch(String label, String operator, Expr left, Expr right) {
        return line(label + " " + operator)
                + nested(() -> left.accept(this) + right.accept(this));
    }

    private String labelled(String label, Supplier<String> body) {
        return nested(() -> line(label) + nested(body));
    }

    private String line(String text) {
        return "  ".repeat(indentLevel) + text + System.lineSeparator();
    }

    private String nested(Supplier<String> body) {
        indentLevel++;
        try {
            return body.get();
        } finally {
            indentLevel--;
        }
    }
}