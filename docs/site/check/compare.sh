#!/bin/bash
# Does the website type exactly like the app? Needs a JDK and Node. Run it after changing Translit.java, Lexicon.java or engine.js.
set -e
cd "$(dirname "$0")/../../.."
T=$(mktemp -d); trap 'rm -rf "$T"' EXIT
J=app/src/main/java/lk/offline/keyboard W=app/src/main/assets/si.words
javac -encoding UTF-8 -d "$T" $J/Translit.java $J/Lexicon.java docs/site/check/Answers.java
cmp $W docs/site/si.words || { echo "docs/site/si.words is old: copy $W there"; exit 1; }
node docs/site/check/compare.mjs make $W > "$T/typed.txt"
java -Dfile.encoding=UTF-8 -cp "$T" lk.offline.keyboard.Answers $W < "$T/typed.txt" > "$T/answers.txt"
node docs/site/check/compare.mjs check $W "$T/answers.txt"
