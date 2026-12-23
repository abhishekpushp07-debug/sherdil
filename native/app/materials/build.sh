#!/bin/sh
# Supply the same pinned matc binary documented in native/trial/materials.
set -eu
cd "$(dirname "$0")/.."
compiler=${MATC:-matc}
test "$("$compiler" --version)" = 70
"$compiler" -p mobile -a opengl -S -o src/main/assets/materials/valley.filamat materials/valley.mat
python3 -B materials/grain.py
