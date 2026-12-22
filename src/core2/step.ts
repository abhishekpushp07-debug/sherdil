import { updateTarget } from './aim.ts';
import { ammoWeight } from './ammo.ts';
import { BASE_CARRY_CAPACITY2 } from './data/index.ts';
import { fire, updateSettle } from './fire.ts';
import { changeStance, move } from './move.ts';
import { advanceReload, startReload } from './reload.ts';
import { advanceSwap, drawOnDry, startSwap } from './slots.ts';
import { stamina } from './stamina.ts';
import type { Input2, World2 } from './types.ts';
import { updateVisible } from './vision.ts';
import { dropHeldGun, takeItem } from './world.ts';

type System = { name: string; run: (world: World2, input: Input2) => Input2 | void };

const pending: System['run'] = () => {};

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
  { name: 'stance', run: changeStance },
  { name: 'move', run: move },
  {
    name: 'stamina',
    run(world) {
      world.soldier.load = ammoWeight(world.soldier) / BASE_CARRY_CAPACITY2;
      stamina(world);
    },
  },
  { name: 'noise', run: pending },
  { name: 'senses', run: updateVisible },
  { name: 'ai', run: pending },
  { name: 'aim', run: updateTarget },
  {
    name: 'fire',
    run(world, input) {
      dropHeldGun(world, input.drop);
      takeItem(world, input.take);
      startSwap(world, input.swap);
      if (input.reload || (world.settings.autoReload && world.soldier.gun?.mag === 0)) startReload(world);
      fire(world, input);
      // Commit only after this tick's chance to fire has passed.
      advanceReload(world);
      if (advanceSwap(world.soldier)) updateSettle(world);
      if (!input.holdFire && !input.swap && !input.reload) drawOnDry(world);
    },
  },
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
