import { BoxGeometry, BufferAttribute, Color, Mesh, MeshStandardMaterial, type BufferGeometry } from 'three';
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

export function object(parts: Parts, name: string, roughness = 0.9, metalness = 0): Mesh {
  const geometry = mergeGeometries(parts);
  for (const piece of parts) piece.dispose();
  const mesh = new Mesh(geometry, new MeshStandardMaterial({ vertexColors: true, roughness, metalness }));
  mesh.castShadow = true;
  mesh.receiveShadow = true;
  mesh.name = name;
  return mesh;
}
