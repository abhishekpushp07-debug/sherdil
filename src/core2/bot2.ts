import { dist, dist2 } from '../core/geom.ts';
import { pick, rndInt, rndRange, rngNew } from '../core/rng.ts';
import { hitChance, sightLimit } from './aim.ts';
import { DT2, PLAYER2, SOLDIER_RADIUS, STICK2 } from './data/index.ts';
import { WEAPONS2 } from './data/weapons.ts';
import { crossing } from './los.ts';
import type { Foe, Gun2, Input2, Shape, Soldier, Vec2, World2 } from './types.ts';
import { canSee } from './vision.ts';

export type Bot2 = (world: World2) => Input2;

export const NEUTRAL: Readonly<Input2> = Object.freeze({
  mx: 0, my: 0, sprint: false, stance: null, holdFire: false, tap: null,
});

export const idleBot: Bot2 = () => ({ ...NEUTRAL });

type ScriptEntry = readonly [tick: number, input: Readonly<Partial<Input2>>];

export function scriptBot(entries: readonly ScriptEntry[]): Bot2 {
  // Reversing the stable sort also puts later entries first at equal ticks.
  const schedule = entries.map(([tick, input]) => ({ tick, input: { ...input } }))
    .sort((a, b) => a.tick - b.tick).reverse();
  return ({ tick }) => {
    const active = schedule.find((entry) => entry.tick <= tick);
    return { ...NEUTRAL, ...active?.input };
  };
}

export function randomBot(seed: number): Bot2 {
  const rng = rngNew(seed);
  const ticksPerSecond = Math.round(1 / DT2);
  const stances = [null, 'stand', 'crouch', 'prone'] as const;
  let second = -1;
  let input = NEUTRAL;

  return ({ tick, foes }) => {
    const currentSecond = Math.floor(tick / ticksPerSecond);
    if (currentSecond !== second) {
      second = currentSecond;
      input = {
        mx: rndRange(rng, -1, 1),
        my: rndRange(rng, -1, 1),
        sprint: rndInt(rng, 2) === 1,
        stance: pick(rng, stances),
        holdFire: rndInt(rng, 2) === 1,
        tap: foes[rndInt(rng, foes.length + 1)]?.id ?? null,
      };
    }
    return { ...input };
  };
}

export function figureEightBot(): Bot2 {
  const radius = 8;
  const reach = 0.5;
  const segments = 24;
  const waypoints: Vec2[] = [];
  for (const side of [-1, 1]) {
    for (let point = 1; point <= segments; point++) {
      const angle = point * 2 * Math.PI / segments;
      waypoints.push({ x: side * radius * (1 - Math.cos(angle)), y: radius * Math.sin(angle) });
    }
  }

  const routes = new WeakMap<World2, { origin: Vec2; next: number }>();
  return (world) => {
    const { pos } = world.soldier;
    let route = routes.get(world);
    if (!route) {
      route = { origin: { ...pos }, next: 0 };
      routes.set(world, route);
    }

    for (;;) {
      const target = waypoints[route.next];
      if (!target) return idleBot(world);
      const dx = route.origin.x + target.x - pos.x;
      const dy = route.origin.y + target.y - pos.y;
      const remaining = Math.sqrt(dx * dx + dy * dy);
      if (remaining > reach) return { ...NEUTRAL, mx: dx / remaining, my: dy / remaining };
      route.next += 1;
    }
  };
}

// Offset used for this exercise's shelter samples and detours.
const shelterOffset = 1;
const walkStick = (STICK2.walk + STICK2.run) / 2;
const walkStep = PLAYER2.walk * DT2;

function expanded(shape: Shape, margin: number): Shape {
  return shape.kind === 'circle'
    ? { ...shape, r: shape.r + margin }
    : { kind: 'box', x: shape.x - margin, y: shape.y - margin, w: shape.w + 2 * margin, h: shape.h + 2 * margin };
}

function limits(shape: Shape) {
  return shape.kind === 'circle'
    ? { left: shape.x - shape.r, right: shape.x + shape.r, top: shape.y - shape.r, bottom: shape.y + shape.r }
    : { left: shape.x, right: shape.x + shape.w, top: shape.y, bottom: shape.y + shape.h };
}

export const hideBot: Bot2 = (world) => {
  const { soldier, cover, foes, size } = world;
  const start = soldier.pos;
  const obstacles = cover.map(({ shape }) => expanded(shape, SOLDIER_RADIUS));
  const blocker = (from: Vec2, to: Vec2) => obstacles.find((shape) => crossing(from, to, shape) !== null);
  const inside = ({ x, y }: Vec2) => x >= SOLDIER_RADIUS && x <= size.w - SOLDIER_RADIUS
    && y >= SOLDIER_RADIUS && y <= size.h - SOLDIER_RADIUS;

  let nearest = Infinity;
  let target: { next: Vec2; stance: Input2['stance'] } | undefined;
  for (const piece of cover) {
    const { left, right, top, bottom } = limits(expanded(piece.shape, shelterOffset));
    const x = (left + right) / 2, y = (top + bottom) / 2;
    const stance = piece.height === 'low' ? 'crouch' : 'stand';
    const spots = [{ x: left, y }, { x: right, y }, { x, y: top }, { x, y: bottom }];
    for (const pos of spots) {
      const distance = dist2(start, pos);
      if (distance >= nearest || !inside(pos) || blocker(pos, pos)) continue;
      const hidden = { ...soldier, pos, stance } as const;
      if (foes.some((foe) => foe.hp > 0 && canSee(world, foe, hidden))) continue;
      const obstruction = blocker(start, pos);
      const next = obstruction ? hideDetour(start, pos, obstruction, blocker, inside) : pos;
      if (!next) continue;
      nearest = distance;
      target = { next, stance };
    }
  }

  const input = { ...NEUTRAL, holdFire: true };
  if (!target) return input;
  const { next, stance } = target;
  input.stance = stance;
  const remaining = dist(start, next);
  if (remaining <= walkStep) return input;
  input.mx = walkStick * (next.x - start.x) / remaining;
  input.my = walkStick * (next.y - start.y) / remaining;
  return input;
};

// Two clear corner waypoints can take the bot around opposite sides of a piece.
function hideDetour(
  start: Vec2, end: Vec2, obstruction: Shape,
  blocker: (from: Vec2, to: Vec2) => Shape | undefined, inside: (pos: Vec2) => boolean,
): Vec2 | undefined {
  const { left, right, top, bottom } = limits(expanded(obstruction, shelterOffset - SOLDIER_RADIUS));
  const corners = [{ x: left, y: top }, { x: right, y: top }, { x: left, y: bottom }, { x: right, y: bottom }]
    .filter(inside);
  let best = Infinity;
  let next: Vec2 | undefined;
  for (const first of corners) {
    const approach = dist(start, first);
    if (approach <= walkStep || blocker(start, first)) continue;
    for (const last of corners) {
      if (blocker(first, last) || blocker(last, end)) continue;
      const length = approach + dist(first, last) + dist(last, end);
      if (length >= best) continue;
      best = length;
      next = first;
    }
  }
  return next;
}

function spareRounds({ ammo }: Soldier, gun: Gun2): number {
  const { cal } = WEAPONS2[gun.id];
  return cal ? ammo?.[cal] ?? 0 : 0;
}

export const fightBot: Bot2 = (world) => {
  const { soldier, foes } = world;
  const { gun, pos } = soldier;
  if (!gun) return idleBot(world);

  let target: Foe | undefined;
  let nearest = Infinity;
  for (const foe of foes) {
    if (foe.hp <= 0 || foe.surrendered) continue;
    const distance = dist2(pos, foe.pos);
    if (target && (target.aiming === foe.aiming ? distance >= nearest : target.aiming)) continue;
    target = foe;
    nearest = distance;
  }
  if (!target) return idleBot(world);

  const length = Math.sqrt(nearest);
  const tap = canSee(world, soldier, target) ? target.id : null;
  const input = { ...NEUTRAL, tap };
  if (gun.mag === 0) {
    if ((soldier.action ?? 'none') !== 'none') return input;
    if (spareRounds(soldier, gun) > 0) return world.settings.autoReload ? input : { ...input, reload: true };

    const { hand, stowed } = soldier;
    const sidearm = stowed?.side;
    if ((hand === 'long0' || hand === 'long1') && sidearm?.id === 'pistol'
      && ((sidearm.mag ?? 0) > 0 || spareRounds(soldier, sidearm) > 0)) return { ...input, swap: 'side' };
    return input;
  }
  if (length <= walkStep) return input;

  const weapon = WEAPONS2[gun.id];
  // Judge whether stopping here would give the gun a clear shot at its threshold.
  if (tap !== null && length <= sightLimit(gun)
    && hitChance(world, { ...soldier, gait: 'still' }, target, weapon, gun.bloom) >= weapon.fire_at) return input;

  input.mx = walkStick * (target.pos.x - pos.x) / length;
  input.my = walkStick * (target.pos.y - pos.y) / length;
  return input;
};

export function botByName(name: string): Bot2 | null {
  if (name === 'hide') return hideBot;
  if (name === 'figure8') return figureEightBot();
  if (name === 'fight' || name === 'main') return fightBot;
  return name === 'idle' ? idleBot : null;
}
