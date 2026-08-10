// FizzBuzz without strings: we print a code instead.
//   -1 = Fizz, -2 = Buzz, -3 = FizzBuzz, otherwise the number itself.

let i = 1;

while (i <= 20) {
    if (i % 15 == 0) {
        print -3;
    } else if (i % 3 == 0) {
        print -1;
    } else if (i % 5 == 0) {
        print -2;
    } else {
        print i;
    }

    i = i + 1;
}
