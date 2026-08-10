package minilang;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import minilang.ast.Stmt;
import minilang.error.MiniLangError;
import minilang.interpreter.Interpreter;
import minilang.lexer.Lexer;
import minilang.lexer.Token;
import minilang.parser.Parser;
import minilang.tools.AstPrinter;

/**
 * Entry point.
 *
 *   java -jar minilang.jar script.ml       run a file
 *   java -jar minilang.jar                 REPL
 *   java -jar minilang.jar --tokens f.ml   print the token stream
 *   java -jar minilang.jar --ast f.ml      print the syntax tree
 */
public class Main {

    private enum Mode { RUN, TOKENS, AST }

    public static void main(String[] args) throws IOException {
        if (args.length == 0) {
            runRepl();
        } else if (args.length == 1 && !args[0].startsWith("--")) {
            runFile(args[0], Mode.RUN);
        } else if (args.length == 2 && args[0].equals("--tokens")) {
            runFile(args[1], Mode.TOKENS);
        } else if (args.length == 2 && args[0].equals("--ast")) {
            runFile(args[1], Mode.AST);
        } else {
            System.err.println("usage: minilang [--tokens | --ast] [script.ml]");
            System.exit(64);
        }
    }

    private static void runFile(String path, Mode mode) throws IOException {
        Path file = Path.of(path);
        if (!Files.exists(file)) {
            System.err.println("Cannot find file: " + path);
            System.exit(66);
        }

        String source = Files.readString(file, StandardCharsets.UTF_8);

        try {
            List<Token> tokens = new Lexer(source).scanTokens();
            if (mode == Mode.TOKENS) {
                tokens.forEach(System.out::println);
                return;
            }

            List<Stmt> program = new Parser(tokens).parse();
            if (mode == Mode.AST) {
                System.out.print(new AstPrinter().print(program));
                return;
            }

            new Interpreter().interpret(program);

        } catch (MiniLangError error) {
            System.err.println(error.format());
            System.exit(70);
        }
    }

    //** One Interpreter for the whole session, so variables persist between lines
    private static void runRepl() throws IOException {
        BufferedReader reader = new BufferedReader(new InputStreamReader(System.in));
        Interpreter interpreter = new Interpreter();

        System.out.println("MiniLang REPL - 'exit' to quit.");

        StringBuilder buffer = new StringBuilder();
        int openBraces = 0;

        while (true) {
            System.out.print(openBraces > 0 ? "... " : "> ");
            System.out.flush();

            String line = reader.readLine();
            if (line == null || (buffer.length() == 0 && line.trim().equals("exit"))) {
                System.out.println();
                return;
            }

            buffer.append(line).append(System.lineSeparator());
            openBraces += countBraces(line);

            // keep reading until every '{' is closed
            if (openBraces > 0) {
                continue;
            }

            String source = buffer.toString();
            buffer.setLength(0);
            openBraces = 0;

            if (source.isBlank()) {
                continue;
            }

            try {
                List<Stmt> program = new Parser(new Lexer(source).scanTokens()).parse();
                interpreter.interpret(program);
            } catch (MiniLangError error) {
                System.out.println(error.format());
            }
        }
    }

    private static int countBraces(String line) {
        int depth = 0;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '/' && i + 1 < line.length() && line.charAt(i + 1) == '/') {
                break;
            }
            if (c == '{') depth++;
            if (c == '}') depth--;
        }
        return depth;
    }
}