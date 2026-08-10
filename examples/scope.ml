// How blocks create and destroy scopes.

let x = 10;

{
    let x = 99;     // shadows the outer x rather than overwriting it
    print x;        // 99
}

print x;            // 10 - the outer x was never touched

{
    x = 42;         // no `let`, so this assigns to the OUTER x
}

print x;            // 42