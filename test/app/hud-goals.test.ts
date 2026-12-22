import { objectiveText } from '../../src/render/field-objective.ts';
import assert from 'node:assert/strict';
import { test } from 'node:test';
import { DT } from '../../src/core/data/arsenal.ts';
import { loadoutFor, missionById, MISSIONS } from '../../src/core/data/missions.ts';
import { STRINGS, tr } from '../../src/core/data/strings.ts';
import { STOP_R } from '../../src/core/goals.ts';
import { createWorld, seconds } from '../../src/core/sim.ts';
import { goalText } from '../../src/render/field-goals.ts';
import { hudClock } from '../../src/render/field-header.ts';

const english = tr(2);

function worldFor(id: number) {
  return createWorld(missionById(id), 1, loadoutFor([], 0));
}

test('hud: goal text shows live numbers', () => {
  const survival = worldFor(1);
  assert.equal(goalText(survival, english), 'Hold out 3:00');
  survival.tick = Math.round(179.6 / DT);
  assert.equal(goalText(survival, english), 'Hold out 0:01');
  survival.tick = Math.round(181 / DT);
  assert.equal(goalText(survival, english), 'Hold out 0:00');

  const delivery = worldFor(2);
  assert.equal(goalText(delivery, english), 'Deliver supplies 1/3');
  delivery.goal.step = 1;
  delivery.goal.hold = 4;
  assert.equal(goalText(delivery, english), 'Deliver supplies 2/3 · 50%');
  delivery.goal.step = 3;
  assert.equal(goalText(delivery, english), 'Deliver supplies 3/3');
});

test('hud: goal text for destroy and rescue', () => {
  const destroy = worldFor(3);
  assert.equal(goalText(destroy, english), 'Targets left: 3');
  const target = destroy.enemies.find(enemy => enemy.target);
  assert.ok(target);
  target.hp = 0;
  assert.equal(goalText(destroy, english), 'Targets left: 2');

  const rescue = worldFor(14);
  const objective = rescue.m.objective;
  assert.equal(objective.kind, 'rescue');
  assert.equal(goalText(rescue, english), 'Bring him to the post 0/2');
  const second = objective.casualties[1];
  assert.ok(second);
  rescue.goal.step = 2;
  rescue.goal.hold = 2;
  rescue.p.pos = { x: second.x + STOP_R, y: second.y };
  assert.equal(goalText(rescue, english), 'Bring him to the post 1/2 · 40%');
  rescue.p.pos.x++;
  assert.equal(goalText(rescue, english), 'Bring him to the post 1/2');
  rescue.p.carrying = 1;
  rescue.goal.step = 3;
  assert.equal(goalText(rescue, english), 'Bring him to the post 1/2');
  rescue.goal.step = 4;
  assert.equal(goalText(rescue, english), 'Bring him to the post 2/2');
});

test('hud: goal text for hold, climb and boss', () => {
  const hold = worldFor(6);
  hold.goal.leaks = 2;
  assert.equal(goalText(hold, english), 'Got past 2/12');
  hold.goal.outside = 1.5;
  assert.equal(goalText(hold, english), 'Got past 2/12 · Return to the bridge 3 s');
  hold.goal.outside = 5;
  assert.equal(goalText(hold, english), 'Got past 2/12 · Return to the bridge 0 s');

  const climb = worldFor(9);
  const objective = climb.m.objective;
  assert.equal(objective.kind, 'climb');
  climb.p.pos.y = objective.summitY + 11;
  assert.equal(goalText(climb, english), 'To the top: 2 m');

  const battle = worldFor(20);
  assert.equal(goalText(battle, english), 'Bunkers first, then the Commander · 3');
  const bunker = battle.enemies.find(enemy => enemy.kind === 'bunker');
  assert.ok(bunker);
  bunker.hp = 0;
  assert.equal(goalText(battle, english), 'Bunkers first, then the Commander · 2');
  for (const enemy of battle.enemies) if (enemy.kind === 'bunker') enemy.hp = 0;
  const commander = battle.enemies.find(enemy => enemy.kind === 'boss');
  assert.ok(commander);
  commander.hp = commander.maxHp / 2;
  assert.equal(goalText(battle, english), 'Commander health 50%');
  commander.hp = 1;
  assert.equal(goalText(battle, english), 'Commander health 1%');

  for (const key of ['hud.return', 'hud.boss']) {
    const row = STRINGS[key];
    assert.equal(row?.length, 3, key);
    assert.ok(row?.every(label => label.trim()), key);
  }
});

test('hud: every mission has clock and goal text', () => {
  assert.equal(MISSIONS.length, 20);
  for (const mission of MISSIONS) {
    const world = worldFor(mission.id);
    for (const tick of [0, Math.round(61.25 / DT)]) {
      world.tick = tick;
      const clock = hudClock(mission.objective, seconds(world));
      assert.match(clock, /^\d+:[0-5]\d$/, `clock for mission ${mission.id}`);
      for (const lang of [0, 1, 2] as const) {
        const line = goalText(world, tr(lang));
        const context = `goal for mission ${mission.id}, language ${lang}, tick ${tick}`;
        assert.ok(line.trim().length > 0, context);
        assert.doesNotMatch(line, /\b(?:undefined|NaN|(?:goal|hud)\.[\w.]+)\b/, context);
      }
    }
  }
});

test('hud: compact rescue shows only teammates already returned', () => {
  const rescue = worldFor(14);
  assert.equal(goalText(rescue, english, true), '0/2');
  assert.equal(objectiveText(rescue, english, true)[0], 'Reach your teammate');
  rescue.goal.step = 2;
  assert.equal(goalText(rescue, english, true), '1/2');
  assert.equal(objectiveText(rescue, english, true)[0], 'Reach your teammate');
  assert.ok(objectiveText(rescue, english)[0].endsWith('2/2'));
});
