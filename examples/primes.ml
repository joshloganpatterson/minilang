// Every prime below 50, by trial division.
// Shows nested loops, `and`, and boolean variables working together.

let n = 2;

while (n < 50) {
    let divisor = 2;
    let isPrime = true;

    while (divisor * divisor <= n and isPrime) {
        if (n % divisor == 0) {
            isPrime = false;
        }
        divisor = divisor + 1;
    }

    if (isPrime) {
        print n;
    }

    n = n + 1;
}