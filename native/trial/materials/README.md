# Trial materials

The trial packages both compiled materials in `src/main/assets/materials/` for offline builds. To rebuild them, use the [Filament 1.70.2 Linux archive](https://github.com/google/filament/releases/download/v1.70.2/filament-v1.70.2-linux.tgz) matching the Gradle catalog. The material format reported by `matc --version` is 70.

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
"$matc" -p mobile -a opengl -S -o src/main/assets/materials/corners.filamat materials/corners.mat
```

`textures/corners.rgba` contains four opaque RGBA8 texels in two rows. The upper row is snow (`#DEF2FA`) and amber (`#F4B153`). The lower row is green (`#38B295`) and blue (`#4C79CC`). UV (0, 0) maps to the upper left.
