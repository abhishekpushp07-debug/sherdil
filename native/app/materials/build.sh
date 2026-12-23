#!/bin/sh
# Supply the same pinned matc binary documented in native/trial/materials.
set -eu
cd "$(dirname "$0")/.."
compiler=${MATC:-matc}
test "$("$compiler" --version)" = 70
"$compiler" -p mobile -a opengl -S -o src/main/assets/materials/valley.filamat materials/valley.mat
"$compiler" -p mobile -a opengl -S -o src/main/assets/materials/route.filamat materials/route.mat
"$compiler" -p mobile -a opengl -S -o src/main/assets/materials/patrol.filamat materials/patrol.mat
"$compiler" -p mobile -a opengl -S -o src/main/assets/materials/shot.filamat materials/shot.mat
python3 -B materials/grain.py
python3 -B materials/relief.py
python3 -B materials/bough.py
python3 -B materials/spruce.py
python3 -B materials/sedge.py
python3 -B materials/runner.py
