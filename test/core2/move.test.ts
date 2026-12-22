import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';

test('move: stances differ in four ways', async () => {
  const { STANCE2, NOISE2, SURFACE_NOISE } = await import('../../src/core2/data/index.ts');
  assert.deepEqual(STANCE2, {
    stand: { speed: 4.2, noise: 14, sight: 1, accuracy: 1, noticeTime: 1 },
    crouch: { speed: 1.3, noise: 2.5, sight: 0.75, accuracy: 1.15, noticeTime: 2 },
    prone: { speed: 0.6, noise: 1, sight: 0.5, accuracy: 1.3, noticeTime: 4 },
  });
  assert.deepEqual(NOISE2, { walk: 6, run: 14, sprint: 20, crouch: 2.5, prone: 1 });
  assert.deepEqual(SURFACE_NOISE, { ground: 1, snow: 1.2, wood: 1.5, grass: 0.8 });

  const file = (path: string) => readFileSync(new URL(`../../${path}`, import.meta.url), 'utf8');
  const player: { run: number; crouch: number; prone: number } = JSON.parse(file('design2/player.json'));
  const senses: { stance: string; noise: string } = JSON.parse(file('design2/senses.json'));
  const { stand, crouch, prone } = STANCE2;
  assert.deepEqual([stand.speed, crouch.speed, prone.speed], [player.run, player.crouch, player.prone]);
  assert.ok(senses.stance.includes(
    `crouched x${crouch.noticeTime} time and range x${crouch.sight}; prone x${prone.noticeTime} time and range x${prone.sight}`,
  ));
  assert.ok(senses.noise.includes(
    `crouch-walk ${NOISE2.crouch} m, walk ${NOISE2.walk}, run ${NOISE2.run}, sprint ${NOISE2.sprint}, prone ${NOISE2.prone}`,
  ));
  assert.ok(senses.noise.includes(
    `snow x${SURFACE_NOISE.snow}, wood floor x${SURFACE_NOISE.wood}, grass x${SURFACE_NOISE.grass}`,
  ));
  assert.ok(file('docs/v2/ACCURACY.md').includes(
    `stance = ${stand.accuracy.toFixed(2)} standing, ${crouch.accuracy.toFixed(2)} crouched, ${prone.accuracy.toFixed(2)} prone.`,
  ));
});
