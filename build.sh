#!/usr/bin/env bash
# Compiles the interpreter into a runnable jar. Needs a JDK.
set -e
cd "$(dirname "$0")"

rm -rf out
mkdir -p out
javac -d out $(find src -name "*.java")
jar --create --file minilang.jar --main-class minilang.Main -C out .

echo "built minilang.jar"
