// The first 15 Fibonacci numbers, computed iteratively.

let a = 0;
let b = 1;
let count = 0;

while (count < 15) {
    print a;

    let next = a + b;   // declared inside the block, so it's a fresh
    a = b;              // variable each iteration and gone afterwards
    b = next;

    count = count + 1;
}