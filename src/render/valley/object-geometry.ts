import { BoxGeometry, BufferAttribute, Color, CylinderGeometry, Mesh, MeshStandardMaterial, Vector3, type BufferGeometry } from 'three';
import { mergeGeometries } from 'three/addons/utils/BufferGeometryUtils.js';

export type Parts = BufferGeometry[];
export type Paint = (out: Color, x: number, y: number, z: number, up: number) => void;
type Triple = readonly [number, number, number];

export function grain(x: number, y: number, z: number, seed: number): number {
  const n = Math.sin(x * 21.49 + y * 31.27 + z * 11.09 + seed * 7.13) * 43758.5453;
  return n - Math.floor(n);
}

export function part(parts: Parts, geometry: BufferGeometry, paint: string | Paint): void {
  const flat = geometry.index ? geometry.toNonIndexed() : geometry;
  if (flat !== geometry) geometry.dispose();
  flat.deleteAttribute('uv');
  const position = flat.getAttribute('position');
  const normal = flat.getAttribute('normal');
  const color = new Color(typeof paint === 'string' ? paint : '#ffffff');
  const rgb = new Float32Array(position.count * 3);
  for (let i = 0; i < position.count; i++) {
    if (typeof paint !== 'string') paint(color, position.getX(i), position.getY(i), position.getZ(i), normal.getY(i));
    color.toArray(rgb, i * 3);
  }
  flat.setAttribute('color', new BufferAttribute(rgb, 3));
  parts.push(flat);
}

export function block(parts: Parts, size: Triple, at: Triple, paint: string | Paint, yaw = 0): void {
  part(parts, new BoxGeometry(...size).rotateY(yaw).translate(...at), paint);
}

export function link(parts: Parts, from: Triple, to: Triple, radius: number, paint: string | Paint, sides = 6): void {
  const start = new Vector3(...from);
  const end = new Vector3(...to);
  const axis = end.clone().sub(start);
  const cylinder = new CylinderGeometry(radius, radius, axis.length(), sides);
  cylinder.rotateX(Math.atan2(Math.hypot(axis.x, axis.z), axis.y));
  cylinder.rotateY(Math.atan2(axis.x, axis.z));
  const midpoint = start.lerp(end, 0.5);
  part(parts, cylinder.translate(midpoint.x, midpoint.y, midpoint.z), paint);
}

export function object(parts: Parts, name: string, roughness = 0.9, metalness = 0): Mesh<BufferGeometry, MeshStandardMaterial> {
  const geometry = mergeGeometries(parts);
  for (const piece of parts) piece.dispose();
  const mesh = new Mesh(geometry, new MeshStandardMaterial({ vertexColors: true, roughness, metalness }));
  mesh.castShadow = true;
  mesh.receiveShadow = true;
  mesh.name = name;
  return mesh;
}
