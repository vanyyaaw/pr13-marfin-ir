#!/bin/sh
set -eu
cd "$(dirname "$0")"
mkdir -p build
if [ -n "${JAVA_HOME:-}" ]; then
  "$JAVA_HOME/bin/javac" -encoding UTF-8 -d build src/ru/edu/pr10/*.java
  "$JAVA_HOME/bin/java" -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 -cp build ru.edu.pr10.SelfCheck "$@"
else
  javac -encoding UTF-8 -d build src/ru/edu/pr10/*.java
  java -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 -cp build ru.edu.pr10.SelfCheck "$@"
fi
