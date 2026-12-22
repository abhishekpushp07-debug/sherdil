import assert from 'node:assert/strict';
import { test } from 'node:test';
import { createCreditsController } from '../../src/app/credits.ts';
import type { Ctx } from '../../src/render/primitives.ts';

test('credits: roll draws three lines and keeps Back fixed', () => {
  const names = ['app.tribute', 'app.fiction', 'credits.respect', 'menu.back'];
  const positions = new Map<string, number>();
  const offsets: number[] = [];
  const noop = () => {};
  let offset = 0;
  const ctx = {
    save: () => offsets.push(offset), restore: () => { offset = offsets.pop()!; },
    beginPath: noop, rect: noop, roundRect: noop, clip: noop, stroke: noop, fill: noop, fillRect: noop,
    translate: (_x: number, y: number) => { offset += y; },
    createLinearGradient: () => ({ addColorStop: noop }),
    measureText: (value: string) => ({ width: value.length * 9 }),
    fillText: (value: string, _x: number, y: number) => positions.set(value, offset + y),
  } as unknown as Ctx;
  const credits = createCreditsController({ t: key => key });
  credits.enter();
  assert.equal(credits.tick(2), null);
  credits.startRoll();
  assert.deepEqual(credits.tick(17), { y: 260, done: false });
  credits.draw?.(ctx, 17_000);
  assert.deepEqual([...positions.keys()], names);
  const first = new Map(positions);
  credits.tick(18);
  credits.draw?.(ctx, 18_000);
  for (const name of names.slice(0, 3)) assert.equal(positions.get(name), first.get(name)! - 60);
  assert.equal(positions.get('menu.back'), first.get('menu.back'));
  assert.deepEqual(credits.tick(100), { y: -630, done: true });
  credits.leave();
  assert.equal(credits.tick(100), null);
});
