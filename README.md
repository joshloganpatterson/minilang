# MiniLang

A tree-walking interpreter for a small imperative scripting language, written from scratch in Java with no parser generators or external libraries.

I built this to understand how programming languages actually execute code, and to learn object-oriented design on a problem where the patterns earn their place rather than being bolted on.

```
let a = 0;
let b = 1;
let count = 0;

while (count < 15) {
    print a;
    let next = a + b;
    a = b;
    b = next;
    count = count + 1;
}
```

## Quick start

1. Unzip.
2. Open a terminal in the `minilang` folder.
3. Run:

```bash
java -jar minilang.jar examples/hello.ml
```

That's it — `minilang.jar` is already built and sitting in the folder, so this is the one command you need. No `javac`, no build step, no package/classpath setup. It works the same on Windows, Mac, or Linux, as long as Java is installed (`java -version` in a terminal to check).

Swap `examples/hello.ml` for any other file, or drop the filename entirely to get an interactive prompt:

```bash
java -jar minilang.jar
```

Two debug flags, if you want to see how the interpreter works internally:

```bash
java -jar minilang.jar --tokens examples/hello.ml   # what the lexer produced
java -jar minilang.jar --ast examples/precedence.ml  # what the parser built
```

<details>
<summary>Rebuilding from source (optional — only needed if you edit the .java files)</summary>

Requires a JDK, not just a JRE (`javac -version` to check). From the `minilang` folder:

```bash
./build.sh
```

This recompiles everything into `out/` and repacks `minilang.jar`. Or by hand:

```bash
javac -d out $(find src -name "*.java")
jar --create --file minilang.jar --main-class minilang.Main -C out .
```

On Mac/Linux there's also a `./minilang` wrapper that runs the jar and rebuilds it first if missing — purely a convenience, `java -jar minilang.jar` always works too.

</details>

## How it works

Source code passes through three stages, each of which knows nothing about the others' internals:

```
source text ──► Lexer ──► tokens ──► Parser ──► AST ──► Interpreter ──► output
```

**Lexer** (`lexer/`) scans raw characters and groups them into tokens — `NUMBER(42)`, `PLUS`, `IDENTIFIER(count)`. It understands characters, not grammar, so it has no opinion on whether the tokens form a valid program.

**Parser** (`parser/`) is a hand-written recursive descent parser: one method per grammar rule, each calling the methods for the rules it depends on. Operator precedence isn't implemented with a table — it falls out of the order in which those methods call each other, so `*` ends up deeper in the tree than `+` and therefore evaluates first. You can watch this happen with `--ast`.

**Interpreter** (`interpreter/`) walks the finished tree and executes it, using the Visitor pattern to keep every evaluation rule in one file.

## Design decisions worth explaining

**Expressions and statements are separate class hierarchies.** An expression produces a value (`2 + 3`); a statement performs an action (`print x;`). Keeping them apart means the type system enforces the distinction for free — a `WhileStmt`'s condition field is typed `Expr`, so a tree where a loop condition is a print statement is not merely rejected at runtime, it's impossible to construct.

**The Visitor pattern, and what it costs.** The obvious alternative is an `eval()` method on each of the seventeen node classes. That scatters the interpreter across seventeen files, and every new operation over the tree forces you to edit all of them again. With Visitor, every evaluation rule lives in `Interpreter.java`, and adding a completely new operation means writing one new class and touching zero existing ones — `AstPrinter` is exactly that, and none of the node classes know it exists. The trade-off runs the other way for node types: adding a new kind of node means updating every visitor. Visitor makes operations cheap and node types expensive, which is the right bargain for a language whose grammar is stable.

**`Logical` is a separate node type from `Binary`,** despite looking identical in the source. It has to be, because it evaluates differently: `and` and `or` short-circuit, so the right operand may never run at all. Nodes are separated by how they behave, not by how they look.

**No truthiness.** Conditions must be actual booleans, and arithmetic operands must be actual numbers — `if (5)` is a runtime error rather than silently true. Implicit conversions are a well-known bug source, and refusing them cost nothing here.

**Assignment is a statement, not an expression.** This rules out `while (x = 5)` — the classic `=` vs `==` typo — at the cost of also ruling out chained assignment, which this language doesn't need.

**Declaration and assignment are distinct.** `let x = 1` creates a variable; `x = 2` updates one that must already exist. Assigning to an undeclared name is an error rather than a silent new declaration, which catches the typo class that bites people in Python.

**Scopes are a linked chain of `Environment` objects.** Each block gets a new `Environment` pointing at its parent. Lookup walks outwards and stops at the first match, which gives shadowing for free; the block's environment is discarded on exit, which is what "local variable" means in about ten lines of code.

## Language reference

| Feature | Syntax |
|---|---|
| Declaration | `let x = 5;` |
| Assignment | `x = x + 1;` |
| Print | `print x * 2;` |
| Arithmetic | `+` `-` `*` `/` `%`, unary `-` |
| Comparison | `<` `<=` `>` `>=` `==` `!=` |
| Booleans | `true`, `false`, `and`, `or`, `!` |
| Conditionals | `if (cond) { ... } else { ... }` |
| Loops | `while (cond) { ... }` |
| Blocks | `{ ... }` — introduces a new scope |
| Comments | `// to end of line` |

Values are numbers (stored as doubles, printed without a trailing `.0` when whole) and booleans. `and`/`or` short-circuit. `else if` works without being a feature — it's just an `if` statement sitting in another `if`'s else slot.

### Grammar

```
program     -> statement* EOF
statement   -> letStmt | assignStmt | printStmt | ifStmt | whileStmt | block
letStmt     -> "let" IDENTIFIER "=" expression ";"
assignStmt  -> IDENTIFIER "=" expression ";"
printStmt   -> "print" expression ";"
ifStmt      -> "if" "(" expression ")" statement ( "else" statement )?
whileStmt   -> "while" "(" expression ")" statement
block       -> "{" statement* "}"

expression  -> or
or          -> and ( "or" and )*
and         -> equality ( "and" equality )*
equality    -> comparison ( ( "==" | "!=" ) comparison )*
comparison  -> term ( ( "<" | "<=" | ">" | ">=" ) term )*
term        -> factor ( ( "+" | "-" ) factor )*
factor      -> unary ( ( "*" | "/" | "%" ) unary )*
unary       -> ( "-" | "!" ) unary | primary
primary     -> NUMBER | "true" | "false" | IDENTIFIER | "(" expression ")"
```

## Errors

All errors carry a line number and are reported through a common `MiniLangError` base class, so `Main` catches one type and handles everything.

```
$ ./minilang broken.ml
[line 4] SyntaxError: Expected ';' after variable declaration. Found 'print' instead.
[line 2] RuntimeError: Undefined variable 'y'.
[line 7] RuntimeError: Operator '+' expects a number but got a boolean.
[line 3] RuntimeError: Cannot assign to undefined variable 'z'. Declare it first with 'let'.
```

## Project layout

```
minilang.jar               prebuilt, runnable
build.sh                   recompiles it
minilang                   convenience wrapper
src/minilang/
├── Main.java              entry point: file runner, REPL, --tokens, --ast
├── lexer/
│   ├── TokenType.java     enum of every token kind
│   ├── Token.java         immutable type + lexeme + literal + line
│   └── Lexer.java         characters -> tokens
├── ast/
│   ├── Expr.java          abstract base for expressions
│   ├── ExprVisitor.java   one visit method per expression node
│   ├── Stmt.java          abstract base for statements
│   ├── StmtVisitor.java   one visit method per statement node
│   └── ...                17 node classes
├── parser/
│   └── Parser.java        tokens -> AST, recursive descent
├── interpreter/
│   ├── Interpreter.java   ExprVisitor<Object> + StmtVisitor<Void>
│   └── Environment.java   scope chain for variables
├── error/
│   ├── MiniLangError.java shared base, carries a line number
│   ├── SyntaxError.java   detected before the program runs
│   └── RuntimeError.java  detected while it runs
└── tools/
    └── AstPrinter.java    ExprVisitor<String> — a second operation over the
                           same tree, added without editing any node class
```

## Examples

| File | Shows |
|---|---|
| `hello.ml` | variables, arithmetic, comparison |
| `precedence.ml` | precedence and associativity — pair with `--ast` |
| `scope.ml` | shadowing, and why `let` inside a block differs from assignment |
| `fibonacci.ml` | a `while` loop with block-scoped locals |
| `fizzbuzz.ml` | `else if` chains and `%` |
| `primes.ml` | nested loops, `and`, boolean variables |

## Possible extensions

Ordered roughly by effort. Each is a genuine next step rather than a wishlist:

- **Strings**, so `print` can say something. Mostly lexer work plus overloading `+`.
- **Functions and `return`**, which need a call node, a `Callable` interface, and a `Return` exception to unwind the Java stack.
- **A resolver pass** that walks the tree once before execution to catch undefined variables at "compile time" and to resolve each variable to a fixed scope depth, turning lookup from a chain walk into an array index.
- **`for` loops**, which can be desugared into a `while` inside a block during parsing, adding no new node types at all.
- **Parser error recovery**, synchronising at statement boundaries so one syntax error doesn't hide the next five.
