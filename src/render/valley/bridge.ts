import { BoxGeometry, Color, Group, InstancedMesh, Matrix4, Mesh, MeshStandardMaterial, PlaneGeometry } from 'three';
import type { MissionDef } from '../../core/types.ts';
import { METRE } from './camera.ts';
import { grain, tile } from './land-grain.ts';
import { hash, noise, smooth } from './land-noise.ts';
import { block, link, object, type Parts } from './object-geometry.ts';

type Crossing = { width: number; north: number; south: number };
const deckHeight = 0.032;

function cutRavine(land: Group, { north, south }: Crossing): void {
  // The crossing covers the whole walkable strip at y = 0. The cut only
  // affects the land below it and the exposed bank on either side.
  const rock = new Color();
  for (const label of ['Valley floor', 'Scree and grass']) {
    const mesh = land.getObjectByName(label);
    if (!(mesh instanceof Mesh)) continue;
    const positions = mesh.geometry.getAttribute('position');
    const colors = mesh.geometry.getAttribute('color');
    for (let i = 0; i < positions.count; i++) {
      const z = positions.getZ(i);
      const edge = Math.min(z - north, south - z);
      if (edge <= 0) continue;
      const x = positions.getX(i);
      const profile = smooth((edge - 0.28) / 7.3);
      const grain = noise(x * 0.62, z * 0.74);
      positions.setY(i, positions.getY(i) - profile * (5.35 + 0.42 * grain));
      const tint = smooth(edge / 4.4);
      rock.setHex(0x615d59).multiplyScalar(0.72 + grain * 0.42);
      colors.setXYZ(i, colors.getX(i) * (1 - tint) + rock.r * tint,
        colors.getY(i) * (1 - tint) + rock.g * tint, colors.getZ(i) * (1 - tint) + rock.b * tint);
    }
    positions.needsUpdate = true;
    colors.needsUpdate = true;
    mesh.geometry.computeVertexNormals();
  }
}

function river({ width, north, south }: Crossing): Mesh {
  const geometry = new PlaneGeometry(width + 20, south - north - 6);
  geometry.rotateX(-Math.PI / 2);
  geometry.translate(width / 2, -4.63, (north + south) / 2);
  const map = grain(256, (u, v) => {
    const current = v + (tile(u * 0.2, v, 8) - 0.5) * 0.12;
    const ribs = tile(u * 0.16, current, 64);
    const foam = smooth((ribs * 0.61 + tile(u, current, 16) * 0.39 - 0.54) * 6);
    return 0.22 + ribs * 0.25 + foam * 0.53;
  });
  map.repeat.set(2, 1);
  const water = new Mesh(geometry, new MeshStandardMaterial({
    color: 0x88c9d6, map, bumpMap: map, bumpScale: 0.07, roughness: 0.3, metalness: 0.16,
  }));
  water.receiveShadow = true;
  water.name = 'Glacial whitewater';
  return water;
}

function timber({ width, north, south }: Crossing): InstancedMesh {
  const rows = Math.ceil((south - north) / 0.53);
  const across = 5;
  const board = (south - north) / rows;
  const map = grain(128, (u, v) => {
    const warp = tile(u, v, 8) * 0.065;
    const fibres = tile(u * 0.19, v + warp, 32);
    const split = smooth((fibres - 0.62) * 5);
    return 0.57 + 0.24 * fibres + 0.23 * tile(u * 0.13, v * 2, 64) - 0.24 * split;
  });
  const boards = new InstancedMesh(new BoxGeometry(1, 0.17, 1),
    new MeshStandardMaterial({ map, bumpMap: map, bumpScale: 0.023, roughness: 0.93 }), rows * across);
  const matrix = new Matrix4();
  const color = new Color(), warm = new Color(0x806b59), ash = new Color(0xa29688);
  for (let row = 0; row < rows; row++) {
    let left = -0.24;
    const z = north + board * (row + 0.5);
    for (let column = 0; column < across; column++) {
      const i = row * across + column;
      const right = column === across - 1 ? width + 0.24
        : -0.24 + (width + 0.48) * (column + 1) / across + (hash(row, column) - 0.5) * 2.6;
      matrix.makeScale(right - left - 0.011, 1, board - 0.014);
      boards.setMatrixAt(i, matrix.setPosition((left + right) / 2, deckHeight - 0.085, z));
      boards.setColorAt(i, color.copy(warm).lerp(ash, hash(i, 17)).multiplyScalar(0.81 + hash(i, 8) * 0.19));
      left = right;
    }
  }
  boards.name = 'Weathered timber deck';
  boards.receiveShadow = true;
  return boards;
}

function masonry({ width, north, south }: Crossing): Mesh {
  const parts: Parts = [];
  for (const [bank, direction] of [[north, 1], [south, -1]] as const) {
    block(parts, [width + 1.1, 0.31, 1.4], [width / 2, -0.3, bank + direction * 0.32], '#756c65');
    for (let row = 0; row < 6; row++) {
      for (let column = -1; column <= Math.ceil(width / 1.22); column++) {
        const x = (column + (row % 2 ? 0.32 : 0.82)) * 1.22;
        const shade = hash(row, column);
        block(parts, [1.205, 0.395, 1.35 + shade * 0.28],
          [x, -0.64 - row * 0.405, bank + direction * (0.45 + row * 0.39)],
          shade > 0.62 ? '#817872' : shade > 0.29 ? '#69635f' : '#5a5857');
      }
    }
  }
  const bed = object(parts, 'Coursed stone abutments');
  bed.castShadow = false;
  return bed;
}

function structure({ width, north, south }: Crossing): Mesh {
  const parts: Parts = [];
  const west = -0.61, east = width + 0.61, span = south - north;
  const middle = width / 2;
  const steel = '#515b5f', rust = '#725747', dark = '#424a4b', snow = '#afb9bd';
  for (const x of [west, east]) {
    block(parts, [0.3, 0.75, span], [x, -0.42, (north + south) / 2], rust);
    block(parts, [0.13, 0.15, span], [x, 0.34, (north + south) / 2], dark);
    block(parts, [0.28, 0.28, span - 0.42], [x, 4.64, (north + south) / 2], steel);
    for (let i = 0; i <= 6; i++) {
      const z = north + 0.21 + i * (span - 0.42) / 6;
      block(parts, [0.34, 5.01, 0.34], [x, 2.24, z], steel);
      block(parts, [0.48, 0.33, 0.51], [x, 4.57, z], rust);
      block(parts, [0.49, 0.07, 0.52], [x, 4.77, z], snow);
      if (i === 6) continue;
      const next = z + (span - 0.42) / 6;
      link(parts, [x, 0.25, i % 2 ? next : z], [x, 4.52, i % 2 ? z : next], 0.13, steel, 4);
      for (const y of [0.77, 1.14]) {
        link(parts, [x, y, z], [x, y - 0.07, (z + next) / 2], 0.023, dark);
        link(parts, [x, y - 0.07, (z + next) / 2], [x, y, next], 0.023, dark);
      }
    }
  }
  for (const z of [north + 0.37, south - 0.37]) {
    block(parts, [east - west, 0.23, 0.39], [middle, 4.64, z], dark);
    block(parts, [east - west, 0.21, 0.44], [middle, 5.49, z], steel);
    block(parts, [east - west, 0.05, 0.43], [middle, 5.61, z], snow);
    for (let i = 0; i < 10; i++) {
      const x = west + i * (east - west) / 10, step = (east - west) / 10;
      link(parts, [x, i % 2 ? 5.48 : 4.65, z], [x + step, i % 2 ? 4.65 : 5.48, z], 0.075, rust, 4);
    }
    for (const side of [-1, 1]) {
      const outer = side < 0 ? west : east;
      const inner = middle + side * width * 0.21;
      link(parts, [outer, 2.35, z], [inner, 4.64, z], 0.14, steel, 4);
    }
  }
  for (let i = 0; i < 7; i++) {
    const z = north + span * i / 6;
    block(parts, [east - west, 0.3, 0.32], [middle, -0.4, z], rust);
  }
  return object(parts, 'Steel trusses and cable rails', 0.83, 0.32);
}

export function missionBridge({ key, size, objective }: MissionDef, landscape: Group): Group | null {
  if (key !== 'aakhripul' || objective.kind !== 'hold') return null;
  const { y, h } = objective.zone;
  const crossing = { width: size.w / METRE, north: y / METRE, south: (y + h) / METRE };
  cutRavine(landscape, crossing);
  const bridge = new Group();
  bridge.name = 'Aakhri Pul';
  bridge.add(river(crossing), masonry(crossing), timber(crossing), structure(crossing));
  return bridge;
}
