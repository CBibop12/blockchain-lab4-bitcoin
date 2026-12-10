#!/usr/bin/env bash
# Збирання та запуск без зовнішніх залежностей (JDK 8+).
#   ./run.sh calc [каталог] — розрахунки (таблиці в консолі; CSV у каталог, якщо задано)
#   ./run.sh test           — модульні тести
set -euo pipefail
cd "$(dirname "$0")"

rm -rf out
mkdir -p out/main out/test
javac -encoding UTF-8 -d out/main $(find src/main/java -name '*.java')

case "${1:-calc}" in
  calc)
    java -Dfile.encoding=UTF-8 -cp out/main lab4.Main "${@:2}"
    ;;
  test)
    javac -encoding UTF-8 -cp out/main -d out/test $(find src/test/java -name '*.java')
    java -Dfile.encoding=UTF-8 -cp out/main:out/test lab4.TestRunner
    ;;
  *)
    echo "Використання: $0 [calc|test]" >&2
    exit 2
    ;;
esac
