import { BufferAttribute, BufferGeometry, Color, Mesh, MeshStandardMaterial } from 'three';
import { hash, noise, smooth } from './land-noise.ts';
import { grain, tile } from './land-grain.ts';

// Staggered moraines carry the tree line up the valley's last bend.
function moraine(x: number, z: number, ravine: number): number {
  if (z > -18 || z < -176 || Math.abs(x) > 29) return 0;
  const cut = 9 * (noise(x * .17, z * .12) - .5);
  const left = smooth((12 - x) / 23) * smooth(1 - Math.abs(z + 61 + .68 * x + cut) / 15);
  const right = smooth((x + 15) / 25) * smooth(1 - Math.abs(z + 101 + .47 * x - cut) / 15);
  const far = smooth((15 - x) / 28) * smooth(1 - Math.abs(z + 143 + .46 * x + cut) / 17);
  return smooth((29 - Math.abs(x)) / 17) * (left * 4.5 + right * 8 + far * 11) * (.83 + .65 * ravine);
}

// North of the mission the valley curves inwards, leaving a saddle against the far skyline.
export function relief(x: number, z: number, width: number, depth: number): number {
  const bend = smooth(-z / 58);
  const u = x - width / 2 + bend * Math.sin(z * .046) * 3;
  const shoulder = Math.abs(u) - (width / 2 * (1 - bend) + 4 * bend)
    - 8 * bend * noise(8 * Math.sign(u), z * .034);
  const apron = Math.max(0, -z, z - depth);
  const rise = smooth(apron / 52);
  const edge = smooth(Math.max(0, shoulder) / 9);
  if (edge === 0 && rise === 0) return 0;
  const folds = noise(x * .046, z * .04) + .47 * noise(x * .094, z * .091);
  const ravine = Math.abs(noise(u * .06 + 4, z * .08 + folds) - .5);
  const crags = .16 * (noise(u * .35, z * .32) - .5) + .08 * (noise(u * .72, z * .75) - .5);
  const foot = Math.min(1, Math.max(0, shoulder) / 18);
  const crest = 1 - Math.abs(noise(u * .021 + 5, z * .018 + folds * .22) - .5) * 1.8;
  // The distant mesh samples metres apart. Broad ribs follow the drainage across
  // the slope, leaving fine broken stone to the material instead of the skyline.
  const upper = smooth((shoulder - 13) / 35);
  const rib = Math.abs(noise(u * .04 + 3, z * .122 + Math.abs(u) * .081 + folds * .22) - .46);
  const spurs = (3 + 11 * crest + 7 * folds) * foot * (.44 + ravine + crags * (1.2 - upper));
  const ramp = Math.min(71, Math.max(0, shoulder - 18));
  const high = (.42 + .17 * crest + .12 * folds) * ramp + upper * (18 * rib - 4);
  return rise * (1 + folds * 2.2) + edge * (.4 + folds + spurs + high)
    + moraine(x - width / 2, z, ravine);
}

export function ridges(width: number, depth: number): Mesh {
  const geometry = new BufferGeometry();
  const pos: number[] = [], indices: number[] = [];
  // Concentrate samples on the near slopes and the view down the valley.
  const xs: number[] = [];
  for (let x = width / 2; x < width + 124; x += x < width - 6 ? 1.8 : x < width + 20 ? 1 : x < width + 58 ? 2.5 : 5) xs.push(x);
  xs.unshift(...xs.slice(1).reverse().map(x => width - x));
  const stride = xs.length;
  for (let z = -190, row = 0; z <= depth + 62; z += z < -115 ? 3 : z < 0 ? 1 : 3.5, row++) {
    for (let col = 0; col < stride; col++) {
      const i = row * stride + col;
      const x = xs[col]! + (hash(col, row) - .5) * .5;
      const v = z + (hash(row + 32, col) - .5) * .5;
      const h = relief(x, v, width, depth);
      pos.push(x, h - .18, v);
      if (col && row) {
        const a = i - stride - 1;
        if (x < -1 || x > width || v < 2 || v > depth) indices.push(a, i - 1, i, a, i, a + 1);
      }
    }
  }
  geometry.setAttribute('position', new BufferAttribute(new Float32Array(pos), 3));
  geometry.setIndex(indices);
  geometry.computeVertexNormals();
  const normal = geometry.getAttribute('normal');
  const color = new Color(), snow = new Color(0xe5eff7), shade = new Color(0xa4bfdb);
  const slate = new Color(0x363c48), ochre = new Color(0x796152);
  const colors = new Float32Array(pos.length);
  const uv = new Float32Array(pos.length / 3 * 2);
  for (let i = 0; i < pos.length / 3; i++) {
    const x = pos[i * 3]!, h = pos[i * 3 + 1]!, z = pos[i * 3 + 2]!;
    const grit = hash(i, 75), streak = noise(x * .15, z * .13);
    const bed = .5 + .5 * Math.sin(h * 2.9 + x * .76 + z * .22 + streak * 8);
    // Snow catches on ledges. Less sticks to steep, wind-scoured faces,
    // even near the top. Vary the snow edge along the folded rock strata.
    const sunward = Math.max(0, normal.getY(i) * .71 - normal.getX(i) * .55 - normal.getZ(i) * .44);
    const exposure = .14 * (streak - .5) + .075 * (grit - .5) + .052 * (bed - .5);
    const alpine = smooth((h - 4) / 14);
    const deposit = normal.getY(i) + Math.min(.066, h * .0035) + exposure * (1 + alpine);
    const cover = smooth((deposit - .645 + .018 * alpine) * 5.8);
    color.copy(slate).lerp(ochre, smooth((sunward + .17 * bed - .36) * 1.7));
    color.multiplyScalar(.36 + bed * .71 + grit * .46);
    color.lerp(shade, cover).lerp(snow, cover * (.22 + .78 * sunward));
    color.multiplyScalar(.77 + .29 * streak);
    const light = alpine * (sunward - .52);
    color.r *= 1 + .62 * light;
    color.g *= 1 + .34 * light;
    color.b *= 1 - .22 * light;
    // On the high pass, warm the exposed snow and cool the lee of each spur.
    if (z < -32 && Math.abs(x - width / 2) < 31) {
      const pass = smooth((-z - 32) / 34) * smooth((31 - Math.abs(x - width / 2)) / 14);
      const lee = pass * smooth((.82 - sunward) * 1.75);
      const glint = pass * cover * smooth((sunward - .57) * 3);
      color.r *= 1 - .81 * lee + .48 * glint;
      color.g *= 1 - .69 * lee + .06 * glint;
      color.b *= 1 - .48 * lee - .19 * glint;
    }
    color.toArray(colors, i * 3);
    // Combine elevation with distance across the slope to avoid stretching the stone.
    // Keep the gravel in the central channel finer than the cracks on the walls.
    const across = Math.abs(x - width / 2);
    const run = across + 6 * Math.min(0, across - 15);
    uv[i * 2] = (.86 * z + .69 * run) / 21;
    uv[i * 2 + 1] = (.72 * h + .74 * run - .32 * z + streak) / 19;
  }
  geometry.setAttribute('color', new BufferAttribute(colors, 3));
  geometry.setAttribute('uv', new BufferAttribute(uv, 2));
  const map = grain(256, (u, v) => {
    const warp = tile(u, v, 4) * .21 + tile(u, v, 16) * .056;
    const bedding = tile(u + v, 3 * v + warp, 8);
    const cracks = tile(3 * u + warp, v + warp, 8) + .22 * tile(u, v, 64);
    const grit = tile(u, v, 128);
    const fissure = smooth(1 - Math.abs(cracks - .55) * 8);
    return .27 + .64 * bedding + .56 * grit - .65 * fissure;
  });
  map.anisotropy = 2;
  const mesh = new Mesh(geometry, new MeshStandardMaterial({ vertexColors: true, roughness: .95, map, bumpMap: map, bumpScale: .55 }));
  mesh.name = 'Valley ridges';
  return mesh;
}
