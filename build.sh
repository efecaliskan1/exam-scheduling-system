#!/usr/bin/env sh
# Compiles, runs all tests and builds target/exam-scheduler.jar (JDK 17+ needed, no other tools).
# Works on a partial repository too: steps with nothing to do are skipped.
# Usage: ./build.sh          (build + test)
#        ./build.sh run      (build + start the application)
set -e
cd "$(dirname "$0")"

rm -rf target
mkdir -p target/classes target/test-classes

if [ -d src/main/java ]; then
  find src/main/java -name '*.java' > target/main-sources.txt
else
  : > target/main-sources.txt
fi
if [ ! -s target/main-sources.txt ]; then
  echo "No Java sources yet - nothing to build."
  exit 0
fi

echo "== Compiling application"
javac --release 17 -encoding UTF-8 -d target/classes @target/main-sources.txt
if [ -d src/main/resources ]; then
  cp -r src/main/resources/. target/classes/
fi

if [ -f src/test/java/examscheduler/AllTests.java ]; then
  echo "== Compiling and running tests"
  find src/test/java -name '*.java' > target/test-sources.txt
  javac --release 17 -encoding UTF-8 -cp target/classes -d target/test-classes @target/test-sources.txt
  java -cp target/classes:target/test-classes examscheduler.AllTests
else
  echo "== No tests yet (src/test/java/examscheduler/AllTests.java missing) - skipped"
fi

if [ -f src/main/java/examscheduler/Main.java ]; then
  echo "== Packaging"
  jar --create --file target/exam-scheduler.jar --main-class examscheduler.Main -C target/classes .
  echo "Built target/exam-scheduler.jar"
  if [ "$1" = "run" ]; then
    java -jar target/exam-scheduler.jar
  fi
else
  echo "== Main.java not written yet - compiled and tested only, no JAR"
fi
