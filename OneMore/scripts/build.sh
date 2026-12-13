#!/usr/bin/env bash
# Build, uji, dan bungkus One More menjadi dist/OneMore.jar (JDK 17+).
# Pemakaian:   scripts/build.sh            -> kompilasi + JUnit + JAR
#              scripts/build.sh --no-test  -> kompilasi + JAR saja
# Variabel opsional: JUNIT_CONSOLE=/path/junit-platform-console-standalone.jar
set -euo pipefail
cd "$(dirname "$0")/.."

OUT=build/classes
TOUT=build/test-classes
rm -rf build dist
mkdir -p "$OUT" "$TOUT" dist

echo "== Kompilasi (Java 17)"
javac --release 17 -encoding UTF-8 -Xlint:all -d "$OUT" $(find src -name '*.java')
cp src/music.wav "$OUT"/

if [[ "${1:-}" != "--no-test" ]]; then
  JUNIT="${JUNIT_CONSOLE:-/usr/share/java/junit-platform-console-standalone.jar}"
  if [[ -f "$JUNIT" ]]; then
    echo "== JUnit"
    DRIVER=$(ls lib/*.jar 2>/dev/null | tr '\n' ':' || true)
    javac --release 17 -encoding UTF-8 -cp "$OUT:$JUNIT" -d "$TOUT" $(find test -name '*.java')
    java -jar "$JUNIT" execute --class-path "$OUT:$TOUT:$DRIVER" --scan-class-path "$TOUT" \
         --details=summary --disable-banner
  else
    echo "!! JUnit console tidak ditemukan ($JUNIT), pengujian dilewati. Set JUNIT_CONSOLE=..."
  fi
fi

echo "== JAR"
jar --create --file dist/OneMore.jar --manifest manifest.mf -C "$OUT" .
echo "Selesai: dist/OneMore.jar  (jalankan: java -jar dist/OneMore.jar, driver JDBC di lib/)"
