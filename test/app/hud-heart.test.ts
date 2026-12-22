import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import { heartbeat, SFX } from '../../src/web/audio.ts';

test('hud: heartbeat only when low', () => {
  const ticks = Array.from({ length: 92 }, (_, tick) => tick);
  assert.deepEqual(ticks.filter(tick => heartbeat(true, tick)), [30, 60, 90]);
  assert.deepEqual(ticks.filter(tick => heartbeat(false, tick)), []);
  assert.deepEqual(SFX.low, { wave: 'sine', from: 90, to: 80, secs: 0.25, gain: 0.15 });

  const main = readFileSync(new URL('../../src/web/main.ts', import.meta.url), 'utf8');
  assert.match(main, /\bstep\(world, input\);[\s\S]*?\bheartbeat\([^;]*?\bworld\.tick\)\)\s*play\('low'\)/);
});
