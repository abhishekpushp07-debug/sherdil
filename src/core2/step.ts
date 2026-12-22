import { DT2, PLAYER2, SOLDIER_RADIUS } from './data/index.ts';
import type { Input2, World2 } from './types.ts';

type System = { name: string; run: (world: World2, input: Input2) => Input2 | void };

const pending: System['run'] = () => {};

function clampSoldierAxis(position: number, size: number): number {
  if (size < 2 * SOLDIER_RADIUS) return size / 2;
  return Math.max(SOLDIER_RADIUS, Math.min(position, size - SOLDIER_RADIUS));
}

export const SYSTEMS: readonly System[] = [
  {
    name: 'input',
    run(_world, input) {
      const x = Number.isFinite(input.mx) ? input.mx : 0;
      const y = Number.isFinite(input.my) ? input.my : 0;
      // Scale before squaring so even the largest finite components are safe.
      const scale = Math.max(1, Math.abs(x), Math.abs(y));
      const sx = x / scale;
      const sy = y / scale;
      const length = Math.max(1, Math.sqrt(sx * sx + sy * sy));
      const mx = sx / length;
      const my = sy / length;
      return mx === input.mx && my === input.my ? input : { ...input, mx, my };
    },
  },
  { name: 'stance', run: pending },
  {
    name: 'move',
    run({ soldier, size }, { mx, my }) {
      const distance = PLAYER2.walk * DT2;
      soldier.pos.x = clampSoldierAxis(soldier.pos.x + mx * distance, size.w);
      soldier.pos.y = clampSoldierAxis(soldier.pos.y + my * distance, size.h);
      if (mx !== 0 || my !== 0) soldier.facing = Math.atan2(my, mx);
    },
  },
  { name: 'stamina', run: pending },
  { name: 'noise', run: pending },
  { name: 'senses', run: pending },
  { name: 'ai', run: pending },
  { name: 'aim', run: pending },
  { name: 'fire', run: pending },
  { name: 'damage', run: pending },
  { name: 'items', run: pending },
  { name: 'objectives', run: pending },
  {
    name: 'end',
    run(world) {
      if (world.soldier.hp <= 0) {
        world.status = 'lost';
        world.events.push({ type: 'lost' });
      }
    },
  },
];

export function step2(world: World2, input: Input2): void {
  if (world.status !== 'playing') return;
  world.events.length = 0;
  let controls = input;
  for (const system of SYSTEMS) controls = system.run(world, controls) ?? controls;
  world.tick += 1;
}
