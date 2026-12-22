import { BufferAttribute, BufferGeometry, Color, DoubleSide, Mesh, MeshStandardMaterial, PlaneGeometry } from 'three';
import { grain, tile } from './land-grain.ts';
import { hash, noise, smooth } from './land-noise.ts';

const height = (x: number, z: number) => (noise(x * .7, z * .7) - .5) * .035;

function thaw(x: number, z: number): number {
  const banks = noise(x * .21, z * .16);
  const trace = noise(x * .73, z * .65) + .42 * noise(x * 1.6, z * 1.6);
  return smooth((banks * .64 + trace * .3 - .57) * 6);
}

function snowCrust(): MeshStandardMaterial {
  // Domain-warp the wind-carved ridges at two scales so they split into ripples.
  const size = 448;
  const map = grain(size, (u, v) => {
    const bow = .053 * tile(u, v, 4) + .015 * tile(u, v, 16);
    const drift = tile(u, v + bow, 8);
    const ridge = tile(u, (v + bow) * 4, 16);
    const ripple = tile(u, (v + bow * .8) * 3, 64);
    const frost = hash(Math.round(u * size), Math.round(v * size));
    return .15 + drift * .15 + .375 * smooth((ridge + .48 * drift - .38) * 1.45)
      + .18 * ripple + .145 * frost;
  });

  // Differentiate the periodic height in blue. Slopes and flecks share the
  // same texture so a fragment only has to sample the snow once.
  const pixels = map.image.data!;
  const wrap = (n: number) => (n + size) % size;
  const sample = (x: number, y: number) => pixels[(wrap(x) + wrap(y) * size) * 4 + 2]!;
  for (let y = 0; y < size; y++) for (let x = 0; x < size; x++) {
    const i = 4 * (x + size * y), u = x / size, v = y / size;
    pixels[i] = 128 + (sample(x - 1, y) - sample(x + 1, y)) * .47;
    pixels[i + 1] = 128 + (sample(x, y - 1) - sample(x, y + 1)) * .47;
    const grit = tile(u, v, 128) + .55 * hash(y, x) + 1.7 * tile(u, v, 16);
    pixels[i + 3] = 255 * smooth((grit - 1.05 * sample(x, y) / 255 - 1.86) * 3);
  }
  map.anisotropy = 4;
  const material = new MeshStandardMaterial({ normalMap: map, vertexColors: true, roughness: .86 });
  // Where the ground vertices are warm, expose more grit through the thaw.
  material.onBeforeCompile = shader => {
    shader.fragmentShader = shader.fragmentShader.replace('#include <normal_fragment_maps>', `
      vec4 crust = texture2D(normalMap, vNormalMapUv);
      normal = normalize(tbn * vec3(2. * crust.rg - 1., .38));
      float melt = 1. - smoothstep(-.02, .19, vColor.b - vColor.r);
      diffuseColor.rgb *= vec3(.49, .54, .61) + vec3(.77, .67, .55) * crust.b;
      diffuseColor.rgb *= 1. - vec3(.46, .51, .57) * min(1., crust.a * (.86 + melt));
    `);
  };
  return material;
}

export function floor(width: number, depth: number): Mesh {
  const span = width + 20, length = depth + 56;
  const spacing = Math.max(.32, Math.sqrt(span * length / 24000));
  const geometry = new PlaneGeometry(span, length, Math.ceil(span / spacing), Math.ceil(length / spacing));
  geometry.rotateX(-Math.PI / 2);
  geometry.translate(width / 2, 0, depth / 2);
  const pos = geometry.getAttribute('position'), uv = geometry.getAttribute('uv');
  const colors = new Float32Array(pos.count * 3);
  const snow = new Color(0xe7f3fe), shade = new Color(0x98b3d0), earth = new Color(0x83694e);
  const color = new Color();
  for (let i = 0; i < pos.count; i++) {
    const x = pos.getX(i), z = pos.getZ(i);
    const edge = Math.max(-x, x - width, -z * .46, (z - depth) * .46);
    const fringe = smooth((edge - spacing) / 8);
    pos.setY(i, height(x, z) + fringe * (noise(x * .4, z * .4) - .35) * .68);
    uv.setXY(i, (x + .241 * z) / 13.4, (z - .241 * x) / 13.4);
    const drift = noise(x * .41, z * .74);
    color.copy(snow).lerp(shade, .6 * drift).lerp(earth, (.42 + hash(i, 9) * .37) * thaw(x, z) * (1 - fringe));
    color.multiplyScalar(.85 + hash(i, 12) * .24).toArray(colors, i * 3);
  }
  geometry.setAttribute('color', new BufferAttribute(colors, 3));
  geometry.computeVertexNormals();
  const mesh = new Mesh(geometry, snowCrust());
  mesh.receiveShadow = true;
  mesh.name = 'Valley floor';
  return mesh;
}

export function scatter(width: number, depth: number): Mesh {
  const pos: number[] = [], colors: number[] = [], indices: number[] = [];
  const pebbles: number[] = [];
  const color = new Color();
  const cap = new Color(), frost = new Color(0xbac8d0);
  const count = Math.min(2700, Math.ceil((width + 6) * (depth + 6) * 1.8));
  for (let i = 0; i < count; i++) {
    const x = hash(i, 123) * (width + 6) - 3;
    const z = hash(i, 234) * (depth + 6) - 3;
    const y = height(x, z) - .018;
    const exposed = thaw(x, z);
    const start = pos.length / 3;
    if (hash(i, 412) < .2 + .4 * exposed) {
      const r = .05 + hash(i, 29) ** 3 * .15;
      color.setHex(hash(i, 21) > .5 ? 0x615447 : 0x4e5559).multiplyScalar(.72 + hash(i, 13));
      const snow = .53 * (1 - exposed) * (.48 + .52 * hash(i, 87));
      for (let k = 0; k < 5; k++) {
        const a = k * Math.PI * .4 + i;
        const dx = Math.sin(a) * r, dz = Math.cos(a) * r;
        const ledge = .26 + .48 * hash(i, k);
        pos.push(x + dx, y - .012, z + dz * .74,
          x + dx * ledge - .13 * r, y + r * (.43 + .34 * hash(k, i)), z + dz * ledge * .69);
        // Uneven mineral colour shows through the dust on the lee side.
        const dust = snow * smooth(.32 + .78 * (dx + .34 * dz) / r);
        cap.copy(color).multiplyScalar(.82 + .28 * hash(i, k + 97)).lerp(frost, dust);
        colors.push(color.r * .22, color.g * .22, color.b * .22, cap.r, cap.g, cap.b);
        pebbles.push(1, 1);
        const j = start + k * 2, m = start + (k + 1) % 5 * 2;
        indices.push(j, m, j + 1, m, m + 1, j + 1);
      }
      for (let k = 3; k < 9; k += 2) indices.push(start + 1, start + k, start + k + 2);
    } else if (exposed > .34) {
      color.setHex(hash(i, 33) > .4 ? 0xb08d55 : 0x8d8c51);
      for (let k = 0; k < 11; k++) {
        const a = i + k * 2.4;
        const dx = Math.cos(a), dz = Math.sin(a);
        const r = .014 + .08 * hash(i, k);
        const bx = x + r * dx, bz = z + r * dz;
        const base = pos.length / 3;
        pos.push(bx - dz * .012, y, bz + dx * .012, bx + dz * .012, y, bz - dx * .012,
          bx + r * dx * 1.25 - .035, y + .045 + hash(k, i) * .132, bz + r * dz * 1.25);
        colors.push(.07, .045, .02, .07, .045, .02, color.r, color.g, color.b);
        pebbles.push(0, 0, 0);
        indices.push(base, base + 1, base + 2);
      }
    }
  }
  const geometry = new BufferGeometry();
  geometry.setAttribute('position', new BufferAttribute(new Float32Array(pos), 3));
  geometry.setAttribute('color', new BufferAttribute(new Float32Array(colors), 3));
  geometry.setAttribute('pebble', new BufferAttribute(new Uint8Array(pebbles), 1));
  geometry.setIndex(indices);
  geometry.computeVertexNormals();
  // Pebbles share vertices across their weathered edges. Grass blades still
  // shade as individual faces because they do not share any vertices.
  const material = new MeshStandardMaterial({ vertexColors: true, side: DoubleSide });
  material.onBeforeCompile = shader => {
    shader.vertexShader = shader.vertexShader
      .replace('#include <common>', '#include <common>\nattribute float pebble;\nvarying vec4 vPebble;')
      .replace('#include <begin_vertex>', '#include <begin_vertex>\nvPebble = vec4(position, pebble);');
    shader.fragmentShader = shader.fragmentShader.replace('#include <common>', `
      #include <common>
      varying vec4 vPebble;
      float mineral(vec2 p) {
        p = fract(p * vec2(.1031, .1030));
        p += dot(p, p.yx + 33.33);
        return fract(p.x * p.y);
      }
    `).replace('#include <color_fragment>', `
      #include <color_fragment>
      if (vPebble.w > .5) {
        vec2 grain = (vPebble.xz + vPebble.y * vec2(-.54, 1.)) * vec2(54., 85.);
        float weight = 1. - smoothstep(.45, 1.35, max(length(dFdx(grain)), length(dFdy(grain))));
        if (weight > 0.) {
          vec2 cell = floor(grain);
          vec2 f = smoothstep(0., 1., fract(grain));
          float fleck = mix(mix(mineral(cell), mineral(cell + vec2(1., 0.)), f.x),
                            mix(mineral(cell + vec2(0., 1.)), mineral(cell + 1.), f.x), f.y);
          float mica = smoothstep(.71, .96, fleck);
          diffuseColor.rgb *= mix(1., .88 + .21 * fleck + .12 * mica, weight);
        }
      }
    `);
  };
  const mesh = new Mesh(geometry, material);
  mesh.name = 'Scree and grass';
  return mesh;
}
