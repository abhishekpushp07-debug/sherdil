import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { coinsForRun, settle } from '../../src/app/economy.ts';
import { applyResult, type Unlock } from '../../src/app/progress.ts';
import { tipKey } from '../../src/app/result-loss.ts';
import { newSave } from '../../src/app/save.ts';
import { tutSeen, tutStart, tutStep } from '../../src/app/tutorial.ts';
import { botInput } from '../../src/core/bot.ts';
import { vision } from '../../src/core/combat.ts';
import { DT } from '../../src/core/data/arsenal.ts';
import { ENEMY_KINDS, SOLID } from '../../src/core/data/enemies.ts';
import { expectedLoadout, missionById } from '../../src/core/data/missions.ts';
import { STRINGS } from '../../src/core/data/strings.ts';
import { dist2 } from '../../src/core/geom.ts';
import { fingerprint, runMission } from '../../src/core/run.ts';
import { createWorld, seconds, stars, step } from '../../src/core/sim.ts';
import type { EnemyKind, RunResult } from '../../src/core/types.ts';
import { checkStrings, loadDenyWords } from '../../tools/validate-data.ts';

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

function saveBeforeMission(id: number) {
  const save = newSave();
  for (let previous = 1; previous < id; previous++) save.stars[previous] = 1;
  return save;
}

export function checkMissionReward(id: number, expected: readonly Unlock[]): void {
  const save = saveBeforeMission(id);
  const result = { mission: id, won: true, stars: 1, seconds: 180, kills: 0 };
  const first = applyResult(save, result);
  assert.deepEqual(first.unlocked.slice(0, expected.length), expected);
  assert.equal(first.save.stars[id], 1);
  assert.deepEqual(applyResult(first.save, result).unlocked, []);
}

export function checkMissionCoinReward(id: number, coins: number): void {
  const mission = missionById(id);
  const save = saveBeforeMission(id);
  assert.equal(settle(save, mission, false, 0, 0).missionBonus, 0);

  const first = settle(save, mission, true, 1, 0);
  assert.equal(first.missionBonus, coins);
  assert.equal(first.save.coins - save.coins, first.runCoins + first.starBonus + coins);
  const result = { mission: id, won: true, stars: 1, seconds: mission.par.seconds, kills: 0 };
  const completed = applyResult(first.save, result);
  assert.equal(completed.save.stars[id], 1);
  const replay = settle(completed.save, mission, true, 3, 0);
  assert.equal(replay.missionBonus, 0);
  assert.equal(replay.earned, replay.runCoins + replay.starBonus);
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

export function checkMissionTip(id: number, expected: ReturnType<typeof tipKey>): void {
  const { world } = runMission(id, REFERENCE_SEED);
  assert.equal(tipKey(world.stats.hurtBy), expected);
  assert.deepEqual(checkStrings({ [expected]: STRINGS[expected] }), []);
}

export function checkMissionIntroductions(id: number, expected: readonly EnemyKind[]): void {
  const save = newSave();
  const world = missionWorld(id);
  let tutorial = tutStart(save.seen);
  const encountered = new Set<EnemyKind>();
  const shown: string[] = [];
  while (seconds(world) < 60 && (world.status === 'playing' || world.status === 'choosing')) {
    const input = botInput(world);
    const elapsed = world.status === 'playing' ? DT : 0;
    step(world, input);
    const sight = Math.min(420, vision(world));
    for (const enemy of world.enemies) {
      if (enemy.hp > 0 && dist2(enemy.pos, world.p.pos) <= sight * sight) encountered.add(enemy.kind);
    }
    const previous = tutorial.active;
    tutorial = tutStep(tutorial, world, input.mx !== 0 || input.my !== 0, elapsed);
    if (tutorial.active?.startsWith('foe.') && tutorial.active !== previous) shown.push(tutorial.active);
  }
  assert.deepEqual([...encountered].sort(), [...expected].sort());
  const prompts = expected.map(kind => `foe.${kind}`).sort();
  assert.deepEqual(shown.sort(), prompts);
  const persisted = tutSeen(tutorial, save);
  assert.deepEqual(persisted.seen.filter(key => key.startsWith('foe.')).sort(), prompts);
}

export function checkMissionReference(id: number): void {
  const data = JSON.parse(readFileSync(new URL('../../design/data.json', import.meta.url), 'utf8')) as {
    runs: Record<number, { results: readonly RunResult[]; fingerprint: string }>;
  };
  const reference = data.runs[id];
  assert.ok(reference, `missing export for mission ${id}`);
  const expected = reference.results.find(result => result.seed === REFERENCE_SEED);
  assert.ok(expected, `missing seed ${REFERENCE_SEED} for mission ${id}`);
  const { result, world } = runMission(id, REFERENCE_SEED);
  assert.deepEqual(result, expected);
  assert.equal(fingerprint(world), reference.fingerprint);
}

export function checkMissionRespect(id: number, tips: readonly ReturnType<typeof tipKey>[]): void {
  const mission = missionById(id);
  const keys = [`m${id}.name`, `m${id}.brief`, ...mission.radio.map(line => line.key), ...tips];
  const strings = Object.fromEntries(keys.map(key => [key, STRINGS[key]]));
  assert.deepEqual(checkStrings(strings, loadDenyWords()), []);

  for (const enemy of mission.placed) {
    assert.ok(ENEMY_KINDS.includes(enemy.kind));
    assert.deepEqual(Object.keys(enemy).sort(), ['facing', 'kind', 'pos', 'target']);
  }
  for (const obstacle of mission.obstacles) {
    assert.ok(Object.hasOwn(SOLID, obstacle.kind));
    assert.deepEqual(Object.keys(obstacle).sort(), ['kind', 'pos', 'r']);
  }
  for (const box of mission.boxes) {
    assert.ok(box.kind === 'dawai' || box.kind === 'goli');
    assert.deepEqual(Object.keys(box).sort(), ['kind', 'pos']);
  }
}
