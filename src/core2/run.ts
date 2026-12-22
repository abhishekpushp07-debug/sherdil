import type { Bot2 } from './bot2.ts';
import { fingerprint2 } from './fingerprint.ts';
import type { Scenario2 } from './scenario.ts';
import { step2 } from './step.ts';
import type { Shape, Vec2, World2 } from './types.ts';
import { createWorld2 } from './world.ts';

export function runScenario(scenario: Scenario2, seed: number, bot: Bot2, maxTicks: number) {
  if (!Number.isSafeInteger(maxTicks) || maxTicks < 0) throw new Error('Invalid tick limit');

  const world = createWorld2(scenario, seed);
  for (let tick = 0; tick < maxTicks && world.status === 'playing'; tick++) {
    step2(world, bot(world));
  }
  return { status: world.status, ticks: world.tick, fingerprint: fingerprint2(world), world };
}

function hasNonFinite(value: unknown): boolean {
  if (typeof value === 'number') return !Number.isFinite(value);
  return value !== null && typeof value === 'object' && Object.values(value).some(hasNonFinite);
}

export function worldProblem(world: World2): string | null {
  if (hasNonFinite(world)) return 'World contains a non-finite number';
  const { size, soldier, foes, civilians, items, cover, zones, objectives = [] } = world;
  if (size.w <= 0 || size.h <= 0) return 'Map has invalid dimensions';

  const onMap = (x: number, y: number) => x >= 0 && y >= 0 && x <= size.w && y <= size.h;
  const pointFits = ({ x, y }: Vec2) => onMap(x, y);
  const circleFits = ({ x, y }: Vec2, r: number) => r >= 0 && onMap(x - r, y - r) && onMap(x + r, y + r);
  const shapeFits = (shape: Shape) => shape.kind === 'circle'
    ? shape.r > 0 && circleFits(shape, shape.r)
    : shape.w > 0 && shape.h > 0 && pointFits(shape) && onMap(shape.x + shape.w, shape.y + shape.h);

  for (const { id, hp } of [soldier, ...foes, ...cover]) {
    if (hp < 0) return `Entity ${id} has negative hp`;
  }
  for (const { id, pos } of [soldier, ...foes, ...civilians, ...items]) {
    if (!pointFits(pos)) return `Entity ${id} is outside the map`;
  }
  for (const { id, routine } of foes) {
    if (routine?.k === 'patrol' && !routine.points.every(pointFits)) return `Foe ${id} patrol point is outside the map`;
  }
  for (const { id, count } of items) {
    if (count < 0) return `Item ${id} has negative count`;
  }
  for (const { id, shape } of cover) {
    if (!shapeFits(shape)) return `Cover ${id} has invalid dimensions or is outside the map`;
  }
  if (zones.some(({ shape }) => !shapeFits(shape))) return 'Zone has invalid dimensions or is outside the map';
  if (objectives.some(({ pos, r }) => !circleFits(pos, r))) return 'Objective has invalid radius or is outside the map';
  return null;
}
