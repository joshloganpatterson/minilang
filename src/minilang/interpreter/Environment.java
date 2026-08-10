package minilang.interpreter;

import java.util.HashMap;
import java.util.Map;

import minilang.error.RuntimeError;

/**
 * A scope. Each block gets one pointing at its parent, forming a chain out to
 * the global scope. Lookup walks outwards and stops at the first match, which
 * is what gives shadowing; the inner environment is discarded on block exit,
 * which is what makes its variables local.
 */
public class Environment {

    private final Environment enclosing;
    private final Map<String, Object> values = new HashMap<>();

    public Environment() {
        this.enclosing = null;
    }

    public Environment(Environment enclosing) {
        this.enclosing = enclosing;
    }

    public void define(String name, Object value, int line) {
        if (values.containsKey(name)) {
            throw new RuntimeError("Variable '" + name + "' is already declared in this scope.", line);
        }
        values.put(name, value);
    }

    public Object get(String name, int line) {
        if (values.containsKey(name)) {
            return values.get(name);
        }
        if (enclosing != null) {
            return enclosing.get(name, line);
        }
        throw new RuntimeError("Undefined variable '" + name + "'.", line);
    }

    //** Unlike define(), never creates a variable - assigning to an unknown name is an error:
    public void assign(String name, Object value, int line) {
        if (values.containsKey(name)) {
            values.put(name, value);
            return;
        }
        if (enclosing != null) {
            enclosing.assign(name, value, line);
            return;
        }
        throw new RuntimeError("Cannot assign to undefined variable '" + name
                + "'. Declare it first with 'let'.", line);
    }
}