import {
  Box3, BufferAttribute, BufferGeometry, Color, DynamicDrawUsage, InstancedMesh, Matrix4, Mesh,
  MeshStandardMaterial, PlaneGeometry, Vector3, type Group,
} from 'three';
import type { MissionDef } from '../../core/types.ts';
import { bootContact } from './boot-contact.ts';
import { METRE } from './camera.ts';
import { footPowder, powderTrail } from './powder.ts';

const trailCapacity = 28;
const soleRadius = 0.175;
export type FootSurface = 'snow' | 'timber';

function soleGeometry(): BufferGeometry {
  // Toe at -Z, with a slightly narrower heel. The outer rim blends into the snow.
  const outline = [
    [-0.033, -0.142], [-0.057, -0.118], [-0.064, -0.071], [-0.060, -0.023],
    [-0.046, 0.026], [-0.046, 0.087], [-0.031, 0.124], [0.025, 0.128], [0.046, 0.106],
    [0.052, 0.052], [0.044, 0.015], [0.059, -0.043], [0.065, -0.103], [0.043, -0.137],
  ] as const;
  const position: number[] = [], color: number[] = [], faces: number[] = [];
  for (const [scale, y, tint, alpha] of [
    [1.16, 0.001, 0xc3d5df, 0], [1.04, 0.007, 0xe4eff5, 0.72],
    [0.87, 0.003, 0x839aaf, 0.59], [0.43, 0.002, 0x597489, 0.63],
  ] as const) {
    const shade = new Color(tint);
    for (const [x, z] of outline) {
      position.push(x * scale, y, z * scale);
      color.push(shade.r, shade.g, shade.b, alpha);
    }
  }
  const n = outline.length;
  for (let ring = 0; ring < 3; ring++) {
    for (let i = 0; i < n; i++) {
      const a = ring * n + i, b = ring * n + (i + 1) % n;
      faces.push(a, b, a + n, b, b + n, a + n);
    }
  }
  const center = position.length / 3;
  const shade = new Color(0x698193);
  position.push(0, 0.002, -0.012);
  color.push(shade.r, shade.g, shade.b, 0.58);
  for (let i = 0; i < n; i++) faces.push(3 * n + i, 3 * n + (i + 1) % n, center);
  const geometry = new BufferGeometry();
  geometry.setAttribute('position', new BufferAttribute(new Float32Array(position), 3));
  geometry.setAttribute('color', new BufferAttribute(new Float32Array(color), 4));
  geometry.setIndex(faces);
  geometry.computeVertexNormals();
  return geometry;
}

function overDeck(deck: Box3 | null, x: number, z: number, padding = 0): boolean {
  return deck !== null && x > deck.min.x - padding && x < deck.max.x + padding
    && z > deck.min.z - padding && z < deck.max.z + padding;
}

function snowHeight(land: Group, mission: MissionDef) {
  const ice = mission.obstacles.filter(({ kind }) => kind === 'ice').map(({ pos, r }) => ({
    x: pos.x / METRE, z: pos.y / METRE, radiusSquared: (r / METRE + soleRadius) ** 2,
  }));
  const ground = land.getObjectByName('Valley floor');
  if (!(ground instanceof Mesh) || !(ground.geometry instanceof PlaneGeometry)) return () => undefined;
  const { geometry } = ground;
  const { width, height, widthSegments, heightSegments } = geometry.parameters;
  const position = geometry.getAttribute('position');
  const color = geometry.getAttribute('color');
  const minX = position.getX(0), minZ = position.getZ(0);
  if (!color) return () => undefined;

  return (x: number, z: number): number | undefined => {
    for (const patch of ice) {
      if ((x - patch.x) ** 2 + (z - patch.z) ** 2 < patch.radiusSquared) return;
    }

    const u = (x - minX) * widthSegments / width, v = (z - minZ) * heightSegments / height;
    const col = Math.floor(u), row = Math.floor(v);
    if (col < 0 || row < 0 || col >= widthSegments || row >= heightSegments) return;
    const s = u - col, t = v - row;
    const a = row * (widthSegments + 1) + col;
    const b = a + widthSegments + 1, d = a + 1;
    const back = s + t > 1;
    const corner = back ? b + 1 : a;
    const wb = back ? 1 - s : t, wd = back ? 1 - t : s, wc = 1 - wb - wd;
    // Sample the same triangle and cool snow tint that the landscape renders.
    const blue = color.getZ(b) * wb + color.getZ(d) * wd + color.getZ(corner) * wc;
    const red = color.getX(b) * wb + color.getX(d) * wd + color.getX(corner) * wc;
    if (blue < red * 1.18) return;
    return position.getY(b) * wb + position.getY(d) * wd + position.getY(corner) * wc;
  };
}

export function footTracks(hero: Group, land: Group, mission: MissionDef, bridge: Group | null,
  onPlant?: (surface: FootSurface) => void, reducedMotion = false) {
  const deck = bridge?.getObjectByName('Weathered timber deck');
  const timber = deck ? new Box3().setFromObject(deck) : null;
  const snowAt = snowHeight(land, mission);
  const heightAt = (x: number, z: number) => overDeck(timber, x, z, soleRadius) ? undefined : snowAt(x, z);
  const mesh = new InstancedMesh(soleGeometry(), new MeshStandardMaterial({
    vertexColors: true, transparent: true, depthWrite: false, roughness: 1,
    polygonOffset: true, polygonOffsetFactor: -1, polygonOffsetUnits: -1,
  }), trailCapacity);
  mesh.name = 'Player boot impressions';
  mesh.count = 0;
  mesh.frustumCulled = false;
  mesh.receiveShadow = true;
  mesh.instanceMatrix.setUsage(DynamicDrawUsage);

  const contact = bootContact(heightAt);
  const powder = reducedMotion ? null : footPowder(!!mission.modifiers.night);
  mesh.add(contact.mesh);
  if (powder) mesh.add(powder.mesh);
  const feet = ['left.foot', 'right.foot'].map((name, slot) => ({
    slot,
    joint: hero.getObjectByName(name), lifted: false, x: Infinity, z: Infinity,
  }));
  const sole = new Vector3(), toe = new Vector3(), side = new Vector3(), normal = new Vector3(), transform = new Matrix4();
  let last = -1, x = hero.position.x, z = hero.position.z, cursor = 0;

  function update(tick: number): void {
    if (tick === last) return;
    const dx = hero.position.x - x, dz = hero.position.z - z;
    const elapsed = tick - last;
    const moving = last >= 0 && Math.hypot(dx, dz) > 0.002;
    last = tick;
    x = hero.position.x;
    z = hero.position.z;
    powder?.update(tick);
    let changed = false;
    for (const foot of feet) {
      const { joint } = foot;
      if (!joint) continue;
      joint.updateWorldMatrix(true, false);
      contact.place(foot.slot, joint.matrixWorld);
      if (!moving) { foot.lifted = false; continue; }
      const ankle = joint.matrixWorld.elements[13]!;
      if (ankle > 0.108) foot.lifted = true;
      if (!foot.lifted || ankle > 0.0815) continue;
      foot.lifted = false;
      sole.set(0, -0.08, -0.065).applyMatrix4(joint.matrixWorld);
      if ((foot.x - sole.x) ** 2 + (foot.z - sole.z) ** 2 < 0.13 ** 2) continue;
      if (overDeck(timber, sole.x, sole.z)) {
        onPlant?.('timber');
        continue;
      }
      const y = snowAt(sole.x, sole.z);
      if (y === undefined) continue;
      onPlant?.('snow');
      if (overDeck(timber, sole.x, sole.z, soleRadius)) continue;
      toe.set(0, 0, -1).transformDirection(joint.matrixWorld).setY(0).normalize();
      side.set(-toe.z, 0, toe.x);
      const front = heightAt(sole.x + toe.x * 0.14, sole.z + toe.z * 0.14);
      const back = heightAt(sole.x - toe.x * 0.14, sole.z - toe.z * 0.14);
      const right = heightAt(sole.x + side.x * 0.065, sole.z + side.z * 0.065);
      const left = heightAt(sole.x - side.x * 0.065, sole.z - side.z * 0.065);
      if (front === undefined || back === undefined || right === undefined || left === undefined) continue;
      toe.y = (front - back) / 0.28;
      side.y = (right - left) / 0.13;
      normal.crossVectors(side, toe).normalize();
      toe.normalize();
      side.crossVectors(toe, normal);
      transform.makeBasis(side, normal, toe.negate()).setPosition(sole.x, y + 0.0035, sole.z);
      mesh.setMatrixAt(cursor, transform);
      mesh.count = Math.min(trailCapacity, mesh.count + 1);
      cursor = (cursor + 1) % trailCapacity;
      foot.x = sole.x;
      foot.z = sole.z;
      if (powder) {
        const drift = powderTrail(dx, dz, elapsed);
        if (drift) powder.kick(sole.x, y, sole.z, drift);
      }
      changed = true;
    }
    contact.finish();
    if (changed) mesh.instanceMatrix.needsUpdate = true;
  }
  return { mesh, update };
}
