#!/usr/bin/env zsh
set -e

JAVA_BIN="/opt/homebrew/opt/openjdk@21/bin/java"
JAVAC_BIN="/opt/homebrew/opt/openjdk@21/bin/javac"

if [[ ! -x "$JAVA_BIN" ]]; then
  JAVA_BIN="java"
  JAVAC_BIN="javac"
fi

echo "Compiling HospitalSupplyAllocation.java..."
"$JAVAC_BIN" -Xlint:all HospitalSupplyAllocation.java
echo "Compilation successful."
echo ""

for test_file in test_cases/*.txt; do
  echo "============================================================"
  echo "RUNNING: $test_file"
  echo "--- Input ---"
  cat "$test_file"
  echo "--- Output ---"
  "$JAVA_BIN" HospitalSupplyAllocation < "$test_file"
  echo ""
done
