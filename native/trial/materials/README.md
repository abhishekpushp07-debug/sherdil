# Trial material

The trial packages `src/main/assets/materials/triangle.filamat` for offline builds. To rebuild it, use the [Filament 1.70.2 Linux archive](https://github.com/google/filament/releases/download/v1.70.2/filament-v1.70.2-linux.tgz) matching the Gradle catalog. The material format reported by `matc --version` is 70.

Run from `native/trial` with the archive in `$HOME/Downloads`.

```sh
set -eu
archive="$HOME/Downloads/filament-v1.70.2-linux.tgz"
echo "05451b7f633b902648d5266ce7c021d6991e50638d41e16179870e317c111925  $archive" | sha256sum -c -
tools=$(mktemp -d)
tar -xzf "$archive" -C "$tools" filament/bin/matc
matc="$tools/filament/bin/matc"
test "$("$matc" --version)" = 70
"$matc" -p mobile -a opengl -S -o src/main/assets/materials/triangle.filamat materials/triangle.mat
```
