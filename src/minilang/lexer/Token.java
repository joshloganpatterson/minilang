package minilang.lexer;

public class Token {

    private final TokenType type;
    private final String lexeme;
    private final Double literal;
    private final int line;

    public Token(TokenType type, String lexeme, Double literal, int line) {
        this.type = type;
        this.lexeme = lexeme;
        this.literal = literal;
        this.line = line;
    }

    public Token(TokenType type, String lexeme, int line) {
        this(type, lexeme, null, line);
    }

    public TokenType getType() {
        return type;
    }

    public String getLexeme() {
        return lexeme;
    }

    //** Only set for NUMBER tokens
    public Double getLiteral() {
        return literal;
    }

    public int getLine() {
        return line;
    }

    @Override
    public String toString() {
        if (literal != null || type == TokenType.IDENTIFIER) {
            return type + "(" + lexeme + ")";
        }
        return type.toString();
    }
}