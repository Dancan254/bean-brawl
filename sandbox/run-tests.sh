#!/bin/sh
# Compiles /work/*.java against the sandbox libraries, then runs every JUnit test found.
# Prints BEANBRAWL_BUILD=ok|failed, then the JUnit summary that the host parses.
LIB=/opt/sandbox/lib
OUT=/tmp/classes
mkdir -p "$OUT"

if ! javac -nowarn -proc:none -d "$OUT" -cp "$LIB/*" /work/*.java 2>/tmp/javac.log; then
  echo "BEANBRAWL_BUILD=failed"
  head -c 4000 /tmp/javac.log
  exit 2
fi
echo "BEANBRAWL_BUILD=ok"

exec java -XX:TieredStopAtLevel=1 -jar "$LIB"/junit-platform-console-standalone-*.jar execute \
  --class-path "$OUT" --scan-class-path --disable-banner --details=summary --disable-ansi-colors
