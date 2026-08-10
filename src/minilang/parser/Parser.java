package minilang.parser;

import java.util.ArrayList;
import java.util.List;

import minilang.ast.AssignStmt;
import minilang.ast.Binary;
import minilang.ast.BlockStmt;
import minilang.ast.BooleanLiteral;
import minilang.ast.Expr;
import minilang.ast.Grouping;
import minilang.ast.IfStmt;
import minilang.ast.LetStmt;
import minilang.ast.Logical;
import minilang.ast.NumberLiteral;
import minilang.ast.PrintStmt;
import minilang.ast.Stmt;
import minilang.ast.Unary;
import minilang.ast.Variable;
import minilang.ast.WhileStmt;
import minilang.error.SyntaxError;
import minilang.lexer.Token;
import minilang.lexer.TokenType;

/**
 * Recursive descent parser: one method per grammar rule.
 *
 *   program     -> statement* EOF
 *   statement   -> letStmt | assignStmt | printStmt | ifStmt | whileStmt | block
 *   letStmt     -> "let" IDENTIFIER "=" expression ";"
 *   assignStmt  -> IDENTIFIER "=" expression ";"
 *   printStmt   -> "print" expression ";"
 *   ifStmt      -> "if" "(" expression ")" statement ( "else" statement )?
 *   whileStmt   -> "while" "(" expression ")" statement
 *   block       -> "{" statement* "}"
 *
 *   expression  -> or
 *   or          -> and ( "or" and )*
 *   and         -> equality ( "and" equality )*
 *   equality    -> comparison ( ( "==" | "!=" ) comparison )*
 *   comparison  -> term ( ( "<" | "<=" | ">" | ">=" ) term )*
 *   term        -> factor ( ( "+" | "-" ) factor )*
 *   factor      -> unary ( ( "*" | "/" | "%" ) unary )*
 *   unary       -> ( "-" | "!" ) unary | primary
 *   primary     -> NUMBER | "true" | "false" | IDENTIFIER | "(" expression ")"
 *
 * Precedence comes from the order of that chain, not from a table. term() calls
 * factor() for both operands, so multiplication is already bundled into a
 * subtree by the time a '+' node is built - and deeper means evaluated first.
 */
public class Parser {

    private final List<Token> tokens;
    private int current = 0;

    public Parser(List<Token> tokens) {
        this.tokens = tokens;
    }

    public List<Stmt> parse() {
        List<Stmt> statements = new ArrayList<>();
        while (!isAtEnd()) {
            statements.add(statement());
        }
        return statements;
    }

    //** STATEMENTS:

    private Stmt statement() {
        if (match(TokenType.LET))        return letStatement();
        if (match(TokenType.PRINT))      return printStatement();
        if (match(TokenType.IF))         return ifStatement();
        if (match(TokenType.WHILE))      return whileStatement();
        if (match(TokenType.LEFT_BRACE)) return block();

        if (check(TokenType.IDENTIFIER)) {
            return assignStatement();
        }

        throw new SyntaxError("Expected a statement but found '" + describe(peek()) + "'.", peek().getLine());
    }

    private Stmt letStatement() {
        int line = previous().getLine();
        Token name = consume(TokenType.IDENTIFIER, "Expected a variable name after 'let'.");
        consume(TokenType.ASSIGN, "Expected '=' after variable name in a let declaration.");
        Expr initializer = expression();
        consume(TokenType.SEMICOLON, "Expected ';' after variable declaration.");
        return new LetStmt(name.getLexeme(), initializer, line);
    }

    private Stmt assignStatement() {
        Token name = advance();
        int line = name.getLine();
        consume(TokenType.ASSIGN, "Expected '=' after variable name. "
                + "(Did you mean to declare it with 'let'?)");
        Expr value = expression();
        consume(TokenType.SEMICOLON, "Expected ';' after assignment.");
        return new AssignStmt(name.getLexeme(), value, line);
    }

    private Stmt printStatement() {
        int line = previous().getLine();
        Expr value = expression();
        consume(TokenType.SEMICOLON, "Expected ';' after print statement.");
        return new PrintStmt(value, line);
    }

    private Stmt ifStatement() {
        int line = previous().getLine();
        consume(TokenType.LEFT_PAREN, "Expected '(' after 'if'.");
        Expr condition = expression();
        consume(TokenType.RIGHT_PAREN, "Expected ')' after if condition.");

        Stmt thenBranch = statement();
        Stmt elseBranch = null;
        if (match(TokenType.ELSE)) {
            elseBranch = statement();
        }
        return new IfStmt(condition, thenBranch, elseBranch, line);
    }

    private Stmt whileStatement() {
        int line = previous().getLine();
        consume(TokenType.LEFT_PAREN, "Expected '(' after 'while'.");
        Expr condition = expression();
        consume(TokenType.RIGHT_PAREN, "Expected ')' after while condition.");
        Stmt body = statement();
        return new WhileStmt(condition, body, line);
    }

    private Stmt block() {
        int line = previous().getLine();
        List<Stmt> statements = new ArrayList<>();

        while (!check(TokenType.RIGHT_BRACE) && !isAtEnd()) {
            statements.add(statement());
        }

        consume(TokenType.RIGHT_BRACE, "Expected '}' to close this block.");
        return new BlockStmt(statements, line);
    }

    //** EXPRESSIONS:

    private Expr expression() {
        return or();
    }

    private Expr or() {
        Expr expr = and();
        while (match(TokenType.OR)) {
            Token operator = previous();
            Expr right = and();
            expr = new Logical(expr, operator, right);
        }
        return expr;
    }

    private Expr and() {
        Expr expr = equality();
        while (match(TokenType.AND)) {
            Token operator = previous();
            Expr right = equality();
            expr = new Logical(expr, operator, right);
        }
        return expr;
    }

    private Expr equality() {
        Expr expr = comparison();
        while (match(TokenType.EQUAL_EQUAL, TokenType.BANG_EQUAL)) {
            Token operator = previous();
            Expr right = comparison();
            expr = new Binary(expr, operator, right);
        }
        return expr;
    }

    private Expr comparison() {
        Expr expr = term();
        while (match(TokenType.LESS, TokenType.LESS_EQUAL,
                     TokenType.GREATER, TokenType.GREATER_EQUAL)) {
            Token operator = previous();
            Expr right = term();
            expr = new Binary(expr, operator, right);
        }
        return expr;
    }

    //** */ 1 - 2 - 3 groups as (1 - 2) - 3, not 1 - (2 - 3)
    private Expr term() {
        Expr expr = factor();
        while (match(TokenType.PLUS, TokenType.MINUS)) {
            Token operator = previous();
            Expr right = factor();
            expr = new Binary(expr, operator, right);
        }
        return expr;
    }

    private Expr factor() {
        Expr expr = unary();
        while (match(TokenType.STAR, TokenType.SLASH, TokenType.PERCENT)) {
            Token operator = previous();
            Expr right = unary();
            expr = new Binary(expr, operator, right);
        }
        return expr;
    }

    //** */ Right - Associative:
    private Expr unary() {
        if (match(TokenType.MINUS, TokenType.BANG)) {
            Token operator = previous();
            Expr right = unary();
            return new Unary(operator, right);
        }
        return primary();
    }

    private Expr primary() {
        Token token = peek();

        if (match(TokenType.NUMBER)) {
            return new NumberLiteral(previous().getLiteral(), token.getLine());
        }
        if (match(TokenType.TRUE)) {
            return new BooleanLiteral(true, token.getLine());
        }
        if (match(TokenType.FALSE)) {
            return new BooleanLiteral(false, token.getLine());
        }
        if (match(TokenType.IDENTIFIER)) {
            return new Variable(previous().getLexeme(), token.getLine());
        }
        if (match(TokenType.LEFT_PAREN)) {
            Expr inner = expression();
            consume(TokenType.RIGHT_PAREN, "Expected ')' after expression.");
            return new Grouping(inner, token.getLine());
        }

        throw new SyntaxError("Expected a number, variable or '(' but found '"
                + describe(token) + "'.", token.getLine());
    }

    //** TOKEN HELPERS:

    private boolean match(TokenType... types) {
        for (TokenType type : types) {
            if (check(type)) {
                advance();
                return true;
            }
        }
        return false;
    }

    private Token consume(TokenType type, String message) {
        if (check(type)) {
            return advance();
        }
        throw new SyntaxError(message + " Found '" + describe(peek()) + "' instead.", peek().getLine());
    }

    private boolean check(TokenType type) {
        return !isAtEnd() && peek().getType() == type;
    }

    private Token advance() {
        if (!isAtEnd()) {
            current++;
        }
        return previous();
    }

    private boolean isAtEnd() {
        return peek().getType() == TokenType.EOF;
    }

    private Token peek() {
        return tokens.get(current);
    }

    private Token previous() {
        return tokens.get(current - 1);
    }

    private String describe(Token token) {
        return token.getType() == TokenType.EOF ? "end of file" : token.getLexeme();
    }
}