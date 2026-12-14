#!/bin/sh
# Compile and run (macOS/Linux). Extra arguments are passed to the program, e.g.: ./run.sh --validate
mkdir -p out
javac -d out src/*.java || exit 1
java -cp out Main "$@"
