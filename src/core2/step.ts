import { DT2, PLAYER2 } from './data/index.ts';
import type { Input2, World2 } from './types.ts';

type System = { name: string; run: (world: World2, input: Input2) => void };

const pending: System['run'] = () => {};

export const SYSTEMS: readonly System[] = [
  { name: 'input', run: pending },
  { name: 'stance', run: pending },
  {
    name: 'move',
    run({ soldier }, { mx, my }) {
      if (mx === 0 && my === 0) return;
      const distance = PLAYER2.walk * DT2;
      soldier.pos.x += mx * distance;
      soldier.pos.y += my * distance;
      soldier.facing = Math.atan2(my, mx);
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
  for (const system of SYSTEMS) system.run(world, input);
  world.tick += 1;
}
