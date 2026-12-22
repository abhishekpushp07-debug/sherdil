import { pick, rndInt, rndRange, rngNew } from '../core/rng.ts';
import { DT2 } from './data/index.ts';
import type { Input2, Vec2, World2 } from './types.ts';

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

export function botByName(name: string): Bot2 | null {
  if (name === 'figure8') return figureEightBot();
  return name === 'idle' || name === 'main' ? idleBot : null;
}
