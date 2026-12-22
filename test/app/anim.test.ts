import assert from 'node:assert/strict';
import { test } from 'node:test';
import { crateBob, cycle, fallPose, flareShade, hitPush, progress, recoil, starPop, starsPopping, walkBob } from '../../src/render/anim.ts';
import { fxNew, fxStep } from '../../src/render/fx.ts';
import { loopFrame, loopNew } from '../../src/app/loop.ts';
import { cardPose } from '../../src/app/cards.ts';
import { coinsShown } from '../../src/app/results.ts';
import { pressScale } from '../../src/app/screens.ts';

test('anim: progress depends on seconds, not frames', () => {
  assert.equal(progress(-1, 2), 0);
  assert.equal(progress(0.5, 2), 0.25);
  assert.equal(progress(3, 2), 1);
  assert.equal(progress(1, 0), 1);
  assert.equal(cycle(2.5, 2), 0.25);
  assert.equal(cycle(-0.5, 2), 0.75);
  assert.equal(cycle(4, 2), 0);
  assert.equal(cycle(4, 0), 0);
});

test('anim: same pose at 30, 60 and 144 fps', () => {
  const capture = (fps: number) => {
    const samples = [];
    const fx = fxNew(), pos = { x: 80, y: 120 };
    fxStep(fx, [
      { type: 'fire', weapon: 'insas' }, { type: 'kill', kind: 'tez', pos },
      { type: 'boom', r: 64, tag: 'grenade', pos }, { type: 'hurt', amount: 5 },
    ], pos);
    let clock = loopNew();
    for (let frame = 0; frame <= fps * 2; frame++) {
      const t = frame / fps, ms = t * 1000;
      const elapsed = loopFrame(clock, ms);
      clock = elapsed.loop;
      for (let i = 0; i < elapsed.ticks; i++) fxStep(fx, []);
      const age = fx.fireAge;
      assert.ok(Math.abs(age - Math.floor(t * 30 + 1e-8) / 30) < 1e-8);
      const pose = {
        walk: walkBob(t, true), crate: crateBob(t, 17), flare: flareShade(2 - t, 2),
        phase: cycle(t, .35), alpha: progress(t, .25), fall: fallPose(age),
        star: starPop(t, 1), popping: starsPopping(t, 3), coins: coinsShown(87, 3, t),
        press: pressScale(ms), card: cardPose(ms, 1, 1), slide: cardPose(ms, 0, 1),
        kick: recoil(age), hit: hitPush(age), shake: fx.shake, hurt: fx.hurt,
        burn: fx.booms[0]?.age, mark: fx.decals[0]!.age, life: fx.sparks[0]!.life,
      };
      if (frame % (fps / 6) === 0) samples.push(pose);
    }
    return samples;
  };
  const baseline = capture(30);
  assert.equal(baseline.length, 13);
  assert.deepEqual(capture(60), baseline);
  assert.deepEqual(capture(144), baseline);
});
