// Proof that the parser builds the tree with the right shape.
// Try `--ast` on this file to see WHY each answer comes out as it does.

print 1 + 2 * 3;        // 7,  not 9  -> * binds tighter than +
print (1 + 2) * 3;      // 9          -> brackets override it
print 10 - 2 - 3;       // 5,  not 11 -> - is left-associative
print 2 + 3 * 4 - 6 / 2;// 11
print -3 + 10;          // 7          -> unary minus binds tightest
print 1 + 2 == 3;       // true       -> comparison is looser than arithmetic
print 7 % 3;            // 1