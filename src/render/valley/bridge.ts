import { BoxGeometry, Color, Group, Mesh, MeshStandardMaterial, PlaneGeometry } from 'three';
import { DT } from '../../core/data/arsenal.ts';
import type { MissionDef } from '../../core/types.ts';
import { timberDeck, type Crossing } from './bridge-deck.ts';
import { METRE } from './camera.ts';
import { grain, tile } from './land-grain.ts';
import { hash, noise, smooth } from './land-noise.ts';
import { block, link, object, part, type Parts } from './object-geometry.ts';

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

function river({ width, north, south }: Crossing) {
  const span = width + 20;
  const geometry = new PlaneGeometry(span, south - north - 6);
  geometry.rotateX(-Math.PI / 2);
  geometry.translate(width / 2, -4.63, (north + south) / 2);
  const map = grain(256, (u, v) => {
    const current = v + (tile(u, v, 4) - 0.5) * 0.12;
    const ribs = tile(u, current * 8, 8);
    const foam = smooth((ribs * 0.61 + tile(u, current, 16) * 0.39 - 0.54) * 6);
    return 0.22 + ribs * 0.25 + foam * 0.53;
  });
  map.repeat.set(2, 1);
  const bumpMap = map.clone();
  bumpMap.repeat.set(2.75, 1.25);
  const water = new Mesh(geometry, new MeshStandardMaterial({
    color: 0x88c9d6, map, bumpMap, bumpScale: 0.07, roughness: 0.3, metalness: 0.16,
  }));
  water.receiveShadow = true;
  water.name = 'Glacial whitewater';
  // Foam travels downriver faster than the underlying ripples. Both layers
  // use the same periodic texture and are driven by the simulation clock.
  const foamStep = 3.3 * DT * map.repeat.x / span;
  const rippleStep = 1.85 * DT * bumpMap.repeat.x / span;
  function updateWater(tick: number): void {
    map.offset.x = -(tick * foamStep % 1);
    bumpMap.offset.x = -(tick * rippleStep % 1);
    bumpMap.offset.y = 0.021 * Math.sin(tick * DT * 1.4);
  }
  return { water, updateWater };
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

function structure({ width, north, south, seed }: Crossing): Mesh {
  const parts: Parts = [];
  const west = -0.61, east = width + 0.61, span = south - north;
  const middle = width / 2;
  const steel = '#515b5f', rust = '#725747', dark = '#424a4b', snow = '#afb9bd';
  const stain = new Color('#79503b');
  for (const z of [north + 0.37, south - 0.37]) {
    for (const [y, h, depth, base] of [[4.64, 0.23, 0.39, dark], [5.49, 0.21, 0.44, steel]] as const) {
      const beam = new BoxGeometry(east - west, h, depth, 15).translate(middle, y, z);
      part(parts, beam, (paint, x, height, at) => {
        const weathering = noise(seed + x * 0.8, at + height * 3);
        paint.set(base).lerp(stain, smooth((weathering - 0.23) * 1.35));
      });
    }
  }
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

export function missionBridge({ id, key, name, size, objective }: MissionDef, landscape: Group) {
  if (objective.kind !== 'hold' || (key !== 'pul' && key !== 'aakhripul')) return null;
  const { y, h } = objective.zone;
  const crossing = { width: size.w / METRE, north: y / METRE, south: (y + h) / METRE, seed: id };
  cutRavine(landscape, crossing);
  const { water, updateWater } = river(crossing);
  const bridge = Object.assign(new Group(), { updateWater });
  bridge.name = name;
  bridge.add(water, masonry(crossing), timberDeck(crossing), structure(crossing));
  return bridge;
}
