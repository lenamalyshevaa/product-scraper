#!/bin/zsh
# Один прогон нагрузки: perf/run-load.sh <метка> <jar> [секунды]
# Результаты: perf/results/<метка>. Тяжёлые файлы (heap dump, JFR) остаются в perf/run/<метка>.
set -eu
label=$1; jar=${2:A}; duration=${3:-120}
cd ${0:A:h:h}
export JAVA_HOME=$(/usr/libexec/java_home -v 21)
java=$JAVA_HOME/bin/java; jcmd=$JAVA_HOME/bin/jcmd
jmeter=(tools/jmeter/apache-jmeter-*/bin/jmeter)
out=perf/results/$label; raw=perf/run/$label
if lsof -nP -iTCP:8080 -iTCP:8099 -sTCP:LISTEN >/dev/null; then echo "Порт 8080 или 8099 занят"; exit 1; fi
rm -rf $out $raw; rm -f perf/run/loaddb*(N) perf/run/results.jsonl perf/run/parser-events.log
mkdir -p $out $raw

pids=(); trap 'kill $pids 2>/dev/null || true; wait 2>/dev/null || true' EXIT
$java perf/StubSite.java > $raw/stub.log 2>&1 & pids+=($!)
TRACE_EXPORT=true TRACE_SAMPLING=0.05 $java -Xms512m -Xmx512m -XX:+UseG1GC \
  "-Xlog:gc*:file=$raw/gc.log:time,uptime" -XX:+HeapDumpOnOutOfMemoryError -XX:HeapDumpPath=$raw \
  -XX:StartFlightRecording=filename=$raw/app.jfr,settings=profile,dumponexit=true \
  -jar $jar --spring.profiles.active=load > $raw/app.log 2>&1 & app=$!; pids+=($app)
until curl -sf localhost:8080/actuator/health >/dev/null && curl -sf localhost:8099/books/1/ >/dev/null; do
  kill -0 $app || { tail -30 $raw/app.log; exit 1; }; sleep 0.5
done

echo "Прогрев"; $jmeter -n -t perf/load-test.jmx -Jduration=20 -l $raw/warmup.jtl -j $raw/warmup.log >/dev/null
date +%s > $out/started-at
$jmeter -n -t perf/load-test.jmx -Jduration=$duration -l $raw/load.jtl -j $raw/jmeter.log -e -o $out/jmeter-report & load=$!
# под нагрузкой: два thread dump подряд, чтобы видеть, где потоки стоят
sleep $((duration / 2)); $jcmd $app Thread.print -l > $out/thread-dump-1.txt; sleep 5; $jcmd $app Thread.print -l > $out/thread-dump-2.txt
wait $load
date +%s > $out/finished-at
curl -s localhost:8080/actuator/prometheus > $out/metrics.txt
$jcmd $app GC.class_histogram | head -40 > $out/class-histogram.txt   # перед подсчётом делает полную сборку
$jcmd $app GC.heap_info > $out/heap-after-gc.txt
$jcmd $app GC.heap_dump $PWD/$raw/heap.hprof > /dev/null
kill $app; wait $app 2>/dev/null || true
cp $out/jmeter-report/statistics.json $out/statistics.json
echo "Готово: $out"
