import {
  BufferAttribute, BufferGeometry, Color, DataTexture, DoubleSide, InstancedMesh, LinearFilter,
  LinearMipmapLinearFilter, MeshLambertMaterial, Object3D, SRGBColorSpace, type Mesh,
} from 'three';
import { hash, noise } from './land-noise.ts';
import { relief } from './land-relief.ts';

// One atlas holds a strip of bark, sheltered needles and boughs carrying fresh powder.
function needles(): DataTexture {
  const data = new Uint8Array(256 * 128 * 4);
  function stroke(x: number, y: number, dx: number, dy: number, r: number, color: number): void {
    const steps = Math.ceil(Math.hypot(dx, dy));
    for (let k = 0; k <= steps; k++) {
      const px = Math.round(x + dx * k / steps), py = Math.round(y + dy * k / steps);
      for (let u = px - r; u <= px + r; u++) for (let v = py - r; v <= py + r; v++) {
        if (u < 0 || u >= 256 || v < 0 || v >= 128) continue;
        const i = 4 * (u + v * 256);
        data[i] = color >> 16;
        data[i + 1] = color >> 8;
        data[i + 2] = color;
        data[i + 3] = 255;
      }
    }
  }
  // Settle a rounded pad on a twig. The loose crown catches sky light
  // and the hanging edge is blue in its own shade.
  function powder(cx: number, cy: number, r: number, base: number): void {
    for (let x = Math.ceil(cx-r); x <= cx+r; x++) {
      const t = (x-cx)/r, flake = hash(x,Math.floor(cy));
      const top = Math.min(base+56,cy + (1-t*t)*r*.56 + flake);
      const bottom = cy - (.85 + flake*.56)*r*.29*(1-Math.abs(t)**3);
      for (let y = Math.ceil(bottom); y <= top; y++) {
        const i = (y*256+x)*4;
        const light = Math.min(1,(y-bottom)/3.9);
        const grain = 21*hash(x,y) - 9 - 12*t*t;
        data[i] = Math.min(255,105 + 140*light + grain);
        data[i+1] = Math.min(255,130 + 117*light + grain);
        data[i+2] = Math.min(255,146 + 105*light + grain);
        data[i+3] = 255;
      }
    }
  }
  let seed = 0;
  const rand = () => hash(++seed, 118);
  // Long irregular fissures with short silvered scales on the raised bark.
  for (let y = 0; y < 128; y++) for (let x = 0; x < 16; x++) {
    const offset = noise(x*.3,y*.065);
    const fissure = noise(x*.76 + 1.8*offset,y*.086);
    const scale = 20*hash(x,y) + 32*offset + 76*fissure;
    const i = (x+y*256)*4;
    data[i] = 35 + scale;
    data[i+1] = 28 + .73*scale;
    data[i+2] = 24 + .56*scale;
    data[i+3] = 255;
  }
  // Four sprays share the same atlas. A sheltered bough carries very little
  // powder, while exposed twigs carry drifts broken by hanging needle tips.
  for (let panel = 0; panel < 4; panel++) {
    const start = panel < 2 ? 20 : 138, base = (panel % 2) * 64;
    const stem = (t: number) => base + 37 + 3 * Math.sin((5 + panel) * t) - 12 * t * t;
    for (let i = 0; i < 34; i++) {
      const t = i / 34;
      const x = start + 97 * t;
      const y = stem(t);
      const above = i % 2 === 0;
      const length = (.44 + rand() * .56) * (1 - .8 * t);
      const dx = 3 + length * (8 + 17 * rand());
      const dy = (above ? 17 : -27) * length;
      stroke(x, y, 4, -t, 0, t < .65 ? 0x573c28 : 0x283924);
      stroke(x, y, dx, dy, 0, 0x273928);
      const snow = above && panel > 0 && hash(i,119+panel) < .2 + panel*.26;
      for (let j = 0; j < 12; j++) {
        const f = rand();
        const px = x + dx * f, py = y + dy * f;
        const col = above ? (rand() < .5 ? 0x657a56 : 0x335443) : (rand() < .6 ? 0x20362c : 0x456450);
        stroke(px, py, 1 + rand() * 5, 2 - rand() * 12, 0, col);
      }
      if (snow) powder(x + dx*.66, y + dy*.74, 4.5 + 6.7*length, base);
    }
    // Reveal the lower face of the old limb at its collar, breaking up
    // the warm highlight where younger shoots hang in front of it.
    for (let i = 0; i < 51; i++) {
      const y = Math.round(stem(i/97));
      const x = start+i;
      if (i < 25) stroke(x,y-2,0,1,0,0x402e23);
      if (i < 6 || hash(i>>2,panel+16) > .38) {
        stroke(x,y-1,0,1,0,hash(i,panel+71) > .53 ? 0x95694a : 0x76533b);
      }
    }
    // Fine hanging shoots beyond the last tuft of snow.
    const end = stem(1);
    stroke(start+96,end,9,-4,0,0x344535);
    for (let j = 0; j < 4; j++) {
      stroke(start+96+j*2,end-j,2,-3-4*hash(panel,j),0,j%2 ? 0x4e684e : 0x273f31);
    }
  }
  // Mipmaps average colours even from transparent neighbours. Carry the
  // edge colour out by one texel while keeping those pixels transparent.
  for (let y = 1; y < 127; y++) for (let x = 19; x < 255; x++) {
    const i = (x+y*256)*4;
    if (data[i+3]) continue;
    const row = 256*4;
    const source = data[i+7] ? i+4 : data[i-1] ? i-4 :
      data[i+row+3] ? i+row : data[i-row+3] ? i-row : -1;
    if (source >= 0) {
      data[i] = data[source]!;
      data[i+1] = data[source+1]!;
      data[i+2] = data[source+2]!;
    }
  }
  const map = new DataTexture(data, 256, 128);
  map.colorSpace = SRGBColorSpace;
  map.generateMipmaps = true;
  map.minFilter = LinearMipmapLinearFilter;
  map.magFilter = LinearFilter;
  map.needsUpdate = true;
  return map;
}

function pine(): BufferGeometry {
  const pos: number[] = [], uv: number[] = [], colors: number[] = [], faces: number[] = [];
  const tau = Math.PI * 2;
  for (let i = 0; i < 6; i++) {
    const x = Math.sin(i * tau / 6), z = Math.cos(i * tau / 6);
    const u = (3 + 2 * i) / 256;
    pos.push(x * .016, -.18, z * .016, x * .0017, 1.005, z * .0017);
    uv.push(u, 0, u, 1);
    colors.push(1, .86, .8, .53, .56, .47);
    const a = i * 2, b = (a + 2) % 12;
    faces.push(a, b, a + 1, b, b + 1, a + 1);
  }
  // Offset the lower branches more than the crown to break up horizontal rows.
  for (let i = 0; i < 78; i++) {
    const t = i / 78, h = .17 + .83 * t + (.15 * t + .14 * (hash(i, 314) - .5)) * (1 - t);
    const a = i * 2.4 + hash(i, 348) * 1.34;
    const dx = Math.sin(a), dz = Math.cos(a);
    const exposed = hash(i, 70) < .41 + .37 * t;
    const crown = Math.max(0, (t-.81)/.19);
    const span = (.04 + .2 * (1 - t ** 1.23)) * (.62 + hash(i, 14) * .54);
    const down = span * (.07 + .29*hash(i,4) + (exposed ? .07 : 0) - .38*t) - .019*crown*crown;
    const lift = .015 + span * (.235 + .154 * hash(i, 99));
    const fan = span * (hash(i,75) - .5) * .51;
    const bx = dx * span, bz = dz * span;
    const j = pos.length / 3;
    // Anchor the painted stem, at row 37, to the trunk. The collar is
    // narrower and twists independently from the hanging outer needles.
    const collar = 1.08*lift;
    const twist = .18*span*(hash(i,91)-.5);
    const root = (37.5-6.4)/51.2;
    pos.push(-dz*twist*root, h - collar*root, dx*twist*root,
      bx - dz * fan, h - down - lift, bz + dx * fan,
      dz*twist*(1-root), h + collar*(1-root), -dx*twist*(1-root),
      bx + dz * fan, h - down + lift, bz - dx * fan);
    const u = (exposed ? 138.5 : 20.5) / 256;
    // Trim empty borders from each card to limit overdraw at the tree line.
    const v = hash(i, 217) < .5 ? .55 : .05;
    uv.push(u, v, u + .42, v, u, v + .4, u + .42, v + .4);
    const light = .71 + .95 * hash(i, 59) + .49 * t;
    for (const s of [.15, light * .49, .55, light * 1.19]) colors.push(s, s, s);
    faces.push(j, j + 1, j + 2, j + 1, j + 3, j + 2);
  }
  const geometry = new BufferGeometry();
  geometry.setAttribute('position', new BufferAttribute(new Float32Array(pos), 3));
  geometry.setAttribute('color', new BufferAttribute(new Float32Array(colors), 3));
  geometry.setAttribute('uv', new BufferAttribute(new Float32Array(uv), 2));
  geometry.setIndex(faces);
  geometry.computeVertexNormals();
  return geometry;
}

// Soft ground contact and morning shadow baked into the nearby snow vertices once.
function shade(ground: Mesh[], pines: InstancedMesh): void {
  const cells = new Map<number, { x: number; z: number; h: number }[]>();
  const key = (x: number, z: number) => Math.floor(x / 8) * 1024 + Math.floor(z / 8);
  const m = pines.instanceMatrix.array;
  for (let i = 0; i < m.length; i += 16) {
    const tree = { x: m[i + 12]!, z: m[i + 14]!, h: m[i + 5]! };
    const start = -.3 * tree.h, end = .9 * tree.h + 8;
    for (let x = start; x < end; x += 8) for (let z = start; z < end; z += 8) {
      const k = key(tree.x + x, tree.z + z);
      if (!cells.has(k)) cells.set(k, []);
      cells.get(k)!.push(tree);
    }
  }
  for (const mesh of ground) {
    const pos = mesh.geometry.getAttribute('position'), color = mesh.geometry.getAttribute('color');
    for (let i = 0; i < pos.count; i++) {
      const x = pos.getX(i), z = pos.getZ(i);
      const near = cells.get(key(x, z));
      if (!near) continue;
      let f = 0;
      for (const tree of near) {
        const dx = (x - tree.x) / tree.h, dz = (z - tree.z) / tree.h;
        const t = Math.min(.63, Math.max(0, (dx + dz) * .5));
        f = Math.max(f, (.76 - .57 * t) * (1 - ((dx - t) ** 2 + (dz - t) ** 2) * 14));
      }
      color.setXYZ(i, color.getX(i) * (1 - f), color.getY(i) * (1 - .88 * f), color.getZ(i) * (1 - .72 * f));
    }
  }
}

export function pines(width: number, depth: number, ground: Mesh[]): InstancedMesh<BufferGeometry, MeshLambertMaterial> {
  // Alpha-to-coverage can let bright background samples through the crowns.
  const material = new MeshLambertMaterial({
    map: needles(), alphaTest: .25, vertexColors: true, side: DoubleSide,
  });
  const count = Math.min(250, Math.ceil(depth * 1.1)) + 148;
  const mesh = new InstancedMesh(pine(), material, count);
  const tree = new Object3D(), tint = new Color();
  for (let i = 0; i < count; i++) {
    const side = i % 2 ? -1 : 1, center = width / 2;
    let x: number, z: number, h: number;
    if (i < 28) {
      z = -78 - hash(i, 619) * 30;
      x = center + (hash(i, 88) - .5) * 33;
      h = 1.7 + hash(i, 605) * 3;
    } else if (i < 148) {
      z = -5 - hash(i, 61) * 73;
      x = center + side * (3.85 - .114 * z + hash(i, 14) ** 2 * 13) + Math.sin(z * .082) * 1.85;
      h = 2.4 + hash(i, 143) ** 1.35 * 6;
    } else {
      z = hash(i, 205) * (depth + 3);
      x = center + side * (center + 3.65 + hash(i, 522) * 8);
      h = 3.7 + hash(i, 85) * 6;
    }
    const ground = Math.max(0, relief(x, z, width, depth) - .18);
    const girth = h * (.72 + hash(i, 62) * .5);
    tree.position.set(x, ground, z);
    tree.rotation.set(0, i * 2.4 + hash(i, 3), (hash(i, 14) - .5) * .116);
    tree.scale.set(girth, h, girth * (.74 + .4 * hash(i, 209)));
    tree.updateMatrix();
    mesh.setMatrixAt(i, tree.matrix);
    mesh.setColorAt(i, tint.setRGB(.85 + hash(i, 9) * .24, .96 + hash(i, 6) * .23, .82 + hash(i, 8) * .23));
  }
  shade(ground, mesh);
  mesh.name = 'Valley pines';
  return mesh;
}
