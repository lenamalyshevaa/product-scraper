#!/bin/zsh
# Бенчмарки JMH: perf/run-jmh.sh <метка> [фильтр]. Результат: perf/results/<метка>/jmh.txt и jmh.json
set -eu
cd ${0:A:h:h}
export JAVA_HOME=$(/usr/libexec/java_home -v 21)
out=${OUT:-$PWD/perf/results/$1}; mkdir -p $out
./mvnw -q -B test-compile dependency:build-classpath -Dmdep.outputFile=target/jmh-classpath.txt
$JAVA_HOME/bin/java -cp "target/test-classes:target/classes:$(cat target/jmh-classpath.txt)" org.openjdk.jmh.Main \
  "${2:-.*Benchmark.*}" -prof gc -rf json -rff $out/jmh.json -o $out/jmh.txt
grep -E '^(Benchmark|[A-Za-z]+\.[a-zA-Z]+ )' $out/jmh.txt
