import assert from 'node:assert/strict';
import { coinsForRun } from '../../src/app/economy.ts';
import { applyResult, type Unlock } from '../../src/app/progress.ts';
import { newSave } from '../../src/app/save.ts';
import { DT } from '../../src/core/data/arsenal.ts';
import { expectedLoadout, missionById } from '../../src/core/data/missions.ts';
import { createWorld, stars } from '../../src/core/sim.ts';

const REFERENCE_SEED = 1999;

function missionWorld(id: number) {
  return createWorld(missionById(id), REFERENCE_SEED, expectedLoadout(id));
}

export function checkMissionStars(id: number): void {
  const world = missionWorld(id);
  const { objective, par } = world.m;
  const fixedClock = objective.kind === 'survive' || objective.kind === 'hold';
  const parTick = Math.round(par.seconds / DT);
  world.status = 'won';
  world.tick = fixedClock ? parTick : parTick + 1;
  world.stats.kills = par.kills - 1;
  world.stats.damageTaken = par.hpLoss + 1;
  assert.equal(stars(world), 1);

  if (fixedClock) world.stats.kills = par.kills;
  else world.tick = parTick;
  assert.equal(stars(world), 2);

  world.stats.damageTaken = par.hpLoss;
  assert.equal(stars(world), 3);
  world.status = 'lost';
  assert.equal(stars(world), 0);
}

export function checkMissionReward(id: number, expected: readonly Unlock[]): void {
  const save = newSave();
  for (let previous = 1; previous < id; previous++) save.stars[previous] = 1;
  const result = { mission: id, won: true, stars: 1, seconds: 180, kills: 0 };
  const first = applyResult(save, result);
  assert.deepEqual(first.unlocked.slice(0, expected.length), expected);
  assert.equal(first.save.stars[id], 1);
  assert.deepEqual(applyResult(first.save, result).unlocked, []);
}

export function checkMissionCoins(id: number, wins: readonly [number, number, number, number], loss: number): void {
  const mission = missionById(id);
  for (const [stars, coins] of wins.entries()) {
    assert.equal(coinsForRun(mission, true, stars, 0), coins);
    assert.equal(coinsForRun(mission, true, stars, 120), coins + 12);
  }
  assert.equal(coinsForRun(mission, false, 0, 0), loss);
  assert.equal(coinsForRun(mission, false, 0, 120), loss + 12);
}
