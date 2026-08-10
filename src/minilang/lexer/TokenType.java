package minilang.lexer;

public enum TokenType {

    NUMBER,
    IDENTIFIER,

    //** KEYWORDS:
    LET,
    PRINT,
    IF,
    ELSE,
    WHILE,
    TRUE,
    FALSE,
    AND,
    OR,

    //** ARITHMETIC:
    PLUS,
    MINUS,
    STAR,
    SLASH,
    PERCENT,

    //** COMPARISON:
    ASSIGN,
    EQUAL_EQUAL,
    BANG,
    BANG_EQUAL,
    LESS,
    LESS_EQUAL,
    GREATER,
    GREATER_EQUAL,

    // PUNCTUATION:
    LEFT_PAREN,
    RIGHT_PAREN,
    LEFT_BRACE,
    RIGHT_BRACE,
    SEMICOLON,

    EOF
}