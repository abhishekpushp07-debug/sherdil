import {
  BufferAttribute, BufferGeometry, DynamicDrawUsage, Mesh, MeshBasicMaterial, Vector3, type Matrix4,
} from 'three';

// Feathered bands from toe to heel and across the sole, in boot-local metres.
const lengthwise = [[-0.33, 0], [-0.25, 0.36], [-0.18, 1], [0.043, 1], [0.12, 0.36], [0.20, 0]] as const;
const across = [[-0.175, 0], [-0.10, 0.32], [-0.04, 1], [0.04, 1], [0.10, 0.32], [0.175, 0]] as const;
const size = lengthwise.length * across.length;
const halfSole = 0.065;

export function bootContact(heightAt: (x: number, z: number) => number | undefined) {
  const geometry = new BufferGeometry();
  const position = new BufferAttribute(new Float32Array(2 * size * 3), 3).setUsage(DynamicDrawUsage);
  const color = new BufferAttribute(new Uint8Array(2 * size * 4), 4, true).setUsage(DynamicDrawUsage);
  const faces: number[] = [];
  for (let i = 0; i < position.count; i++) {
    color.setXYZW(i, 1, 1, 1, 0);
    if (i % across.length === 0 || i % size < across.length) continue;
    const top = i - across.length;
    faces.push(top - 1, i - 1, top, i - 1, i, top);
  }
  geometry.setAttribute('position', position).setAttribute('color', color).setIndex(faces);
  const mesh = new Mesh(geometry, new MeshBasicMaterial({
    color: 0x132239, transparent: true, vertexColors: true, depthWrite: false,
    polygonOffset: true, polygonOffsetFactor: -1, polygonOffsetUnits: -1,
  }));
  mesh.name = 'Boot contact';
  mesh.frustumCulled = false;
  mesh.renderOrder = 1;

  const point = new Vector3();
  let visible = false;
  function place(slot: number, world: Matrix4): void {
    let i = slot * size;
    const basis = world.elements;
    for (let row = 0; row < lengthwise.length; row++) {
      const band = lengthwise[row]!, z = band[0];
      point.set(0, -0.08, z).applyMatrix4(world);
      // Beyond the sole, fade by the clearance of the nearest sole edge.
      const edge = Math.max(-0.216, Math.min(0.086, z));
      const rowY = point.y + (edge - z) * basis[9]!;
      for (let col = 0; col < across.length; col++) {
        const sample = across[col]!, offset = sample[0];
        const x = point.x + basis[0]! * offset, z = point.z + basis[2]! * offset;
        const ground = heightAt(x, z);
        const soleY = rowY + Math.max(-halfSole, Math.min(halfSole, offset)) * basis[1]!;
        const gap = ground === undefined ? 1 : Math.max(0, soleY - ground - 0.008);
        const weight = Math.max(0, 1 - gap / 0.105);
        const shade = 0.55 * band[1] * sample[1] * weight * weight;
        position.setXYZ(i, x, (ground ?? soleY) + 0.005, z);
        color.setW(i++, shade);
        if (shade > 0) visible = true;
      }
    }
  }
  function finish(): void {
    mesh.visible = visible;
    if (visible) position.needsUpdate = color.needsUpdate = true;
    visible = false;
  }
  return { mesh, place, finish };
}
