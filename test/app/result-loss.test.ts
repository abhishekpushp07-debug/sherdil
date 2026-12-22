import assert from 'node:assert/strict';
import test from 'node:test';
import { howFar, tipKey } from '../../src/app/result-loss.ts';
import { DT } from '../../src/core/data/arsenal.ts';
import { expectedLoadout, missionById } from '../../src/core/data/missions.ts';
import { STRINGS } from '../../src/core/data/strings.ts';
import { createWorld } from '../../src/core/sim.ts';

test('results: stat labels', () => {
  assert.deepEqual(STRINGS['result.kills'], ['Dher', 'ढेर', 'Kills']);
  assert.deepEqual(STRINGS['result.time'], ['Samay', 'समय', 'Time']);
  assert.deepEqual(STRINGS['result.hurt'], ['Health gayi', 'हेल्थ गई', 'Health lost']);
});

function lostRun(missionId: number) {
  const world = createWorld(missionById(missionId), 42, expectedLoadout(missionId));
  world.status = 'lost';
  return world;
}

test('results: how far depends on the mission kind', () => {
  for (const id of [1, 6]) {
    const world = lostRun(id);
    const objective = world.m.objective;
    assert.ok(objective.kind === 'survive' || objective.kind === 'hold');
    world.tick = objective.seconds / DT / 2;
    assert.equal(howFar(world), 50);
    world.tick = objective.seconds / DT - 1;
    assert.equal(howFar(world), 99);
  }

  const deliver = lostRun(2);
  deliver.goal.step = 2;
  assert.equal(howFar(deliver), 67);

  for (const id of [3, 17]) {
    const destroy = lostRun(id);
    destroy.enemies = destroy.enemies.filter((enemy) => enemy.target);
    assert.equal(howFar(destroy), 0, 'non-target bunkers do not count');
    destroy.enemies.shift();
    assert.equal(howFar(destroy), 33, 'destroy one mission target');
  }

  const boss = lostRun(10);
  const shield = boss.enemies.find((enemy) => enemy.kind === 'bunker')!;
  shield.hp = 0;
  assert.equal(howFar(boss), 33);
  boss.enemies = boss.enemies.filter((enemy) => enemy.kind !== 'bunker');
  assert.equal(howFar(boss), 67, 'the main target remains');

  const climb = lostRun(9);
  const objective = climb.m.objective;
  assert.equal(objective.kind, 'climb');
  climb.p.pos.y = climb.m.start.y + 20;
  assert.equal(howFar(climb), 0);
  climb.p.pos.y = (climb.m.start.y + objective.summitY) / 2;
  assert.equal(howFar(climb), 50);
  climb.p.pos.y = objective.summitY + 1;
  assert.equal(howFar(climb), 99);

  const rescue = lostRun(4);
  assert.equal(howFar(rescue), 0);
  rescue.p.carrying = 1;
  rescue.goal.step = 1;
  assert.equal(howFar(rescue), 50);

  const twoRescues = lostRun(14);
  for (let leg = 0; leg < 4; leg++) {
    twoRescues.p.carrying = leg % 2;
    twoRescues.goal.step = leg;
    assert.equal(howFar(twoRescues), leg * 25);
  }
});

test('results: the tip follows the biggest hurt source', () => {
  const { hurtBy } = lostRun(1).stats;
  assert.equal(tipKey(hurtBy), 'tip.none');
  for (const source of ['touch', 'bullet', 'sniper', 'shell', 'rock'] as const) {
    assert.equal(tipKey({ ...hurtBy, [source]: 9.5 }), `tip.${source}`);
  }
  assert.equal(tipKey({ touch: 12, bullet: 12, sniper: 12, shell: 12, rock: 12 }), 'tip.touch');
  assert.equal(tipKey({ touch: 0, bullet: 5, sniper: 12, shell: 12, rock: 5 }), 'tip.sniper');
  assert.equal(tipKey({ touch: 19, bullet: 24, sniper: 1, shell: 4, rock: 25 }), 'tip.rock');
});

test('results: every tip has three languages', () => {
  for (const source of ['touch', 'bullet', 'sniper', 'shell', 'rock', 'none'] as const) {
    const key = `tip.${source}`;
    const lines = STRINGS[key];
    assert.equal(lines?.length, 3, key);
    for (const line of lines ?? []) {
      assert.ok(line.trim().length > 0 && line.length < 60, key);
    }
  }
});
