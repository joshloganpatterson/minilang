# MiniLang

MiniLang is a small interpreted programming language I built from scratch in Java.

It has a hand-written lexer, recursive-descent parser, AST, tree-walking interpreter, block scoping, control flow, a REPL, and a couple of debugging tools for inspecting tokens and syntax trees.

I built it mainly because I wanted to understand what actually happens between writing something like:

```text
print 2 + 3 * 4;
```

and getting `14` back. I also wanted a project where things like the Visitor pattern and recursive descent had a real reason to exist, rather than using design patterns just for the sake of using them.

A MiniLang program looks like this:

```text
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

The repository includes a prebuilt JAR, so if Java is installed you can run one of the examples immediately:

```bash
java -jar minilang.jar examples/hello.ml
```

Check that Java is available with:

```bash
java -version
```

There are several programs in `examples/`, including Fibonacci, FizzBuzz, prime numbers, scoping and operator-precedence examples.

Running the JAR without a filename starts the REPL:

```bash
java -jar minilang.jar
```

There are also two inspection modes:

```bash
java -jar minilang.jar --tokens examples/hello.ml
java -jar minilang.jar --ast examples/precedence.ml
```

`--tokens` prints the output of the lexer.

`--ast` prints the tree produced by the parser, which is particularly useful for seeing how precedence and associativity are represented internally.

<details>
<summary>Building from source</summary>

A JDK is required (`javac -version` should work).

On macOS/Linux:

```bash
./build.sh
```

The script compiles the source into `out/` and creates a new `minilang.jar`.

The equivalent commands are:

```bash
javac -d out $(find src -name "*.java")
jar --create --file minilang.jar --main-class minilang.Main -C out .
```

There is also a small `./minilang` wrapper on macOS/Linux for convenience.

</details>

## How it works

MiniLang uses a fairly traditional interpreter pipeline:

```text
source code
    │
    ▼
  Lexer
    │
    ▼
  tokens
    │
    ▼
  Parser
    │
    ▼
   AST
    │
    ▼
Interpreter
    │
    ▼
  output
```

Each stage has a fairly narrow job.

### Lexer

The lexer reads the source one character at a time and turns it into tokens.

For example:

```text
let x = 10 + 5;
```

becomes roughly:

```text
LET
IDENTIFIER(x)
EQUAL
NUMBER(10)
PLUS
NUMBER(5)
SEMICOLON
EOF
```

At this point MiniLang doesn't care whether those tokens make sense as a program. The lexer only knows how to recognise things such as numbers, identifiers, keywords and operators.

That separation made the later stages much easier to reason about.

### Parser

The parser takes those tokens and builds an abstract syntax tree.

It is a hand-written recursive-descent parser rather than using a parser generator. Most grammar rules correspond directly to methods in `Parser.java`.

Expression parsing is split into precedence levels:

```text
or
 ↓
and
 ↓
equality
 ↓
comparison
 ↓
term
 ↓
factor
 ↓
unary
 ↓
primary
```

This is what makes:

```text
2 + 3 * 4
```

parse as:

```text
2 + (3 * 4)
```

instead of:

```text
(2 + 3) * 4
```

I originally expected operator precedence to need some separate precedence table. With recursive descent it comes naturally from which parsing method calls which.

The `--ast` option is useful for seeing this directly.

### AST

The parser doesn't execute anything. Its output is a tree of Java objects representing the program.

Expressions and statements have separate hierarchies:

```text
Expr
├── NumberLiteral
├── BooleanLiteral
├── Variable
├── Grouping
├── Unary
├── Binary
└── Logical

Stmt
├── LetStmt
├── AssignStmt
├── PrintStmt
├── BlockStmt
├── IfStmt
└── WhileStmt
```

I kept expressions and statements separate because they have different jobs.

An expression produces a value:

```text
x + 5
```

A statement performs an action:

```text
print x;
```

The distinction also becomes useful in the Java types themselves. A `while` condition, for example, contains an `Expr`, so a statement cannot accidentally become the condition of a loop.

### Interpreter

The interpreter walks the AST and evaluates each node.

For example, evaluating a `Binary` node means:

1. evaluate its left expression;
2. evaluate its right expression;
3. inspect the operator;
4. perform the operation;
5. return the result.

Statements work similarly, except they generally change program state or produce output rather than returning a language value.

The interpreter implements:

```java
ExprVisitor<Object>
StmtVisitor<Void>
```

so the behaviour for the language is kept mostly in one place.

---

## Some design choices

There were a few places where I had to choose between different implementations. These were probably the most useful parts of the project because they forced me to think about the semantics of the language rather than just getting the parser to accept input.

### Visitor pattern

Every AST node could have had its own `evaluate()` method.

That would work, but it would spread interpreter behaviour across all of the AST classes. I wanted the AST objects to mostly represent structure and keep the actual interpretation logic together.

Instead, expression and statement nodes accept visitors.

That means `Interpreter` can define what every node means in one place.

It also made `AstPrinter` straightforward to add later. `AstPrinter` is another visitor over exactly the same tree, but instead of executing nodes it produces a readable representation of them. None of the AST classes had to be changed to add it.

There is a trade-off: adding a new AST node means every visitor needs a corresponding method.

For MiniLang that seemed reasonable. I expect to add new operations over the tree more often than completely changing its basic structure.

### Logical expressions are not ordinary binary expressions

Something like:

```text
a + b
```

and:

```text
a and b
```

look structurally similar. Both have a left operand, an operator and a right operand.

Initially it is tempting to represent both with `Binary`.

The problem is evaluation.

For:

```text
false and something
```

`something` should never be evaluated.

Likewise:

```text
true or something
```

already has a known result.

Because `and` and `or` have different evaluation behaviour, MiniLang represents them with a separate `Logical` node. The interpreter can then short-circuit before visiting the right-hand side.

### Explicit types instead of truthiness

MiniLang doesn't treat arbitrary values as true or false.

This is valid:

```text
if (x > 5) {
    print x;
}
```

This is not:

```text
if (5) {
    print 10;
}
```

Conditions must evaluate to booleans.

Arithmetic operators similarly expect numbers.

I preferred keeping those rules explicit rather than introducing implicit conversions into a language this small.

### Declaration and assignment are different

These are intentionally separate operations:

```text
let x = 10;
x = 20;
```

`let` creates a variable in the current environment.

Assignment searches for an existing variable and updates it. If the name doesn't exist, MiniLang reports a runtime error rather than silently creating it.

For example:

```text
counter = 1;
```

fails if `counter` hasn't previously been declared.

Apart from making the language easier to reason about, this also catches misspelled variable names.

### Assignment is a statement

MiniLang does not allow assignment inside another expression.

So this is valid:

```text
x = 5;
```

but this isn't:

```text
while (x = 5) {
    ...
}
```

I didn't need chained assignments or assignments that produce values, so keeping assignment as a statement made the grammar simpler and avoids the accidental `=` versus `==` case.

### Scope is implemented with linked environments

Each block creates an `Environment`.

An environment contains its own variables and a reference to its parent:

```text
global
  │
  └── block
        │
        └── nested block
```

Variable lookup starts in the current environment and walks outward until it finds the name.

For example:

```text
let x = 10;

{
    let x = 20;
    print x;
}

print x;
```

prints:

```text
20
10
```

The inner `x` shadows the outer one, and when the block finishes its environment is discarded.

Assignment uses the same chain, except it searches for the environment where the variable was originally declared and updates it there.

This ended up being one of my favourite parts of the interpreter because a relatively small amount of code gives the language proper nested local scopes.

---

## Language reference

| Feature | Syntax |
|---|---|
| Variable declaration | `let x = 5;` |
| Assignment | `x = x + 1;` |
| Output | `print x;` |
| Arithmetic | `+` `-` `*` `/` `%` |
| Unary operators | `-` `!` |
| Comparison | `<` `<=` `>` `>=` |
| Equality | `==` `!=` |
| Booleans | `true` `false` |
| Logical operators | `and` `or` |
| Conditional | `if (...) { ... } else { ... }` |
| Loop | `while (...) { ... }` |
| Block | `{ ... }` |
| Comment | `// comment` |

MiniLang currently has two value types:

- numbers;
- booleans.

Numbers are represented internally using Java `double`s, although whole values are printed without a trailing `.0`.

Logical `and` and `or` short-circuit.

`else if` doesn't need its own AST node or grammar rule. Since the body following `else` can itself be any statement, another `if` can simply appear there:

```text
if (x < 0) {
    print -1;
} else if (x == 0) {
    print 0;
} else {
    print 1;
}
```

## Grammar

The current grammar is small enough to fit here in full:

```text
program     -> statement* EOF

statement   -> letStmt
             | assignStmt
             | printStmt
             | ifStmt
             | whileStmt
             | block

letStmt     -> "let" IDENTIFIER "=" expression ";"
assignStmt  -> IDENTIFIER "=" expression ";"
printStmt   -> "print" expression ";"

ifStmt      -> "if" "(" expression ")" statement
               ( "else" statement )?

whileStmt   -> "while" "(" expression ")" statement

block       -> "{" statement* "}"

expression  -> or
or          -> and ( "or" and )*
and         -> equality ( "and" equality )*

equality    -> comparison
               ( ( "==" | "!=" ) comparison )*

comparison  -> term
               ( ( "<" | "<=" | ">" | ">=" ) term )*

term        -> factor
               ( ( "+" | "-" ) factor )*

factor      -> unary
               ( ( "*" | "/" | "%" ) unary )*

unary       -> ( "-" | "!" ) unary
             | primary

primary     -> NUMBER
             | "true"
             | "false"
             | IDENTIFIER
             | "(" expression ")"
```

One thing I like about having the grammar written out is that it maps quite closely to `Parser.java`. It makes the parser much easier to navigate.

## Error handling

MiniLang distinguishes errors found while parsing from errors that only become apparent during execution.

Both inherit from `MiniLangError` and carry the source line where the problem occurred.

Examples:

```text
[line 4] SyntaxError: Expected ';' after variable declaration. Found 'print' instead.
```

```text
[line 2] RuntimeError: Undefined variable 'y'.
```

```text
[line 7] RuntimeError: Operator '+' expects a number but got a boolean.
```

```text
[line 3] RuntimeError: Cannot assign to undefined variable 'z'. Declare it first with 'let'.
```

Keeping a shared base error type means the entry point doesn't need to know about every individual error the lexer, parser or interpreter might produce.

## Project structure

```text
minilang.jar
build.sh
minilang

src/minilang/
├── Main.java
│
├── lexer/
│   ├── TokenType.java
│   ├── Token.java
│   └── Lexer.java
│
├── parser/
│   └── Parser.java
│
├── ast/
│   ├── Expr.java
│   ├── ExprVisitor.java
│   ├── Stmt.java
│   ├── StmtVisitor.java
│   └── [AST node classes]
│
├── interpreter/
│   ├── Interpreter.java
│   └── Environment.java
│
├── error/
│   ├── MiniLangError.java
│   ├── SyntaxError.java
│   └── RuntimeError.java
│
└── tools/
    └── AstPrinter.java
```

The main dependency flow is roughly:

```text
Lexer
  ↓
Parser
  ↓
AST
  ↓
Interpreter
  ↓
Environment
```

`AstPrinter` is separate from execution and operates on the same AST through the Visitor interfaces.

## Examples

The `examples/` directory contains a few programs intended both as demos and as useful inputs when changing the interpreter.

| File | Demonstrates |
|---|---|
| `hello.ml` | variables, arithmetic and comparisons |
| `precedence.ml` | precedence and associativity |
| `scope.ml` | nested environments and shadowing |
| `fibonacci.ml` | loops and block-local variables |
| `fizzbuzz.ml` | `%`, conditionals and `else if` |
| `primes.ml` | nested loops, boolean variables and `and` |

For example:

```bash
java -jar minilang.jar examples/fizzbuzz.ml
```

Or to inspect how an expression was parsed:

```bash
java -jar minilang.jar --ast examples/precedence.ml
```

## What I'd like to add next

MiniLang is deliberately small at the moment. There are a few additions I'd like to explore without turning it into a completely different project.

**Automated tests** are the immediate priority. The examples are useful for manually exercising the interpreter, but lexer, parser and interpreter tests would make changes much safer, especially around precedence, scoping and error handling.

**Strings** would make the language much more usable for example programs and would require extending both the lexer and runtime operations.

**Functions and `return`** are probably the next major language feature. They would introduce calls, parameters, function-local environments and recursion, and would be the first feature that substantially changes how execution works.

**A resolver pass** would be interesting as a separate stage between parsing and interpretation. Instead of resolving variable names by walking the environment chain every time they are used, the resolver could determine lexical scope depth before execution.

**`for` loops** could potentially be implemented without changing the interpreter at all. The parser could translate:

```text
for (...) {
    ...
}
```

into the existing block and `while` nodes.

I'd also like to add **parser error recovery** eventually. At the moment parsing stops at the first syntax error. Synchronising at statement boundaries would allow MiniLang to report several independent syntax errors in one run.

## Why I built it

Before this project I understood the broad idea of lexing, parsing and interpretation, but mostly as separate concepts.

Building the whole path from a source file to actual execution made the boundaries between them much clearer.

A lexer doesn't need to understand expressions.

A parser doesn't need to know what `+` actually does.

An AST doesn't need to execute itself.

And the interpreter doesn't need to know anything about the characters that originally produced the tree it receives.

MiniLang is intentionally not a large language. The point of the project was to build enough of one that those pieces became concrete, and to end up with something small enough that I can still open the repository and understand the entire execution path.
