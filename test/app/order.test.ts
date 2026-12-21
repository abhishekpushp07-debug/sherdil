import { readdirSync, readFileSync } from 'node:fs';
import { join, resolve } from 'node:path';
import { API } from 'typescript/sync';
import { isArrowFunction, isBinaryExpression, isCallExpression, isPropertyAccessExpression, SyntaxKind, type Node } from 'typescript/ast';
import assert from 'node:assert/strict';
import { test } from 'node:test';
import { botInput } from '../../src/core/bot.ts';
import { DT, joshNeed } from '../../src/core/data/arsenal.ts';
import { expectedLoadout, missionById } from '../../src/core/data/missions.ts';
import { spawn } from '../../src/core/foes.ts';
import { createWorld, step } from '../../src/core/sim.ts';
import type { GameEvent, Input } from '../../src/core/types.ts';

const still: Input = { mx: 0, my: 0, pick: -1 };
const fresh = (id: number) => createWorld(missionById(id), 7, expectedLoadout(id));

test('order: mission 1 event types for sixty ticks', () => {
  const world = fresh(1);
  const events: [number, GameEvent['type'][]][] = [];
  for (let tick = 0; tick < 60; tick++) {
    step(world, still);
    if (world.events.length) events.push([world.tick, world.events.map((event) => event.type)]);
  }
  assert.ok(events.length > 0);
  assert.deepEqual(events, [[30, ['radio']]]);
});

test('order: choosing freezes tick and random state', () => {
  const world = fresh(3);
  world.p.xp = joshNeed(1);
  step(world, still);
  assert.equal(world.status, 'choosing');
  const tick = world.tick;
  const randomState = world.rng.s;

  for (let i = 0; i < 30; i++) step(world, still);
  assert.equal(world.status, 'choosing');
  assert.equal(world.tick, tick);
  assert.equal(world.rng.s, randomState);

  step(world, { ...still, pick: 0 });
  assert.equal(world.status, 'playing');
  assert.equal(world.tick, tick);
  step(world, still);
  assert.equal(world.tick, tick + 1);
});

test('order: filter keeps insertion order', () => {
  const world = fresh(1);
  const originals = Array.from({ length: 5 }, (_, index) =>
    spawn(world, 'sipahi', { x: 300 + index * 130, y: 180 }, 0, false));
  originals[1]!.hp = 0;
  originals[3]!.hp = 0;
  const originalIds = new Set(originals.map((enemy) => enemy.id));

  step(world, still);

  const survivors = world.enemies.filter((enemy) => originalIds.has(enemy.id)).map((enemy) => enemy.id);
  assert.deepEqual(survivors, [originals[0]!.id, originals[2]!.id, originals[4]!.id]);
});

test('order: live enemies keep rising ids', () => {
  let sawMultiple = false;
  for (const mission of [1, 8]) {
    const world = fresh(mission);
    while (world.tick < 60 / DT && (world.status === 'playing' || world.status === 'choosing')) {
      const tick = world.tick;
      const choosing = world.status === 'choosing';
      step(world, botInput(world));
      if (choosing) {
        assert.equal(world.status, 'playing');
        continue;
      }
      assert.equal(world.tick, tick + 1);
      if (world.tick % 30 !== 0) continue;

      let previousId = -Infinity;
      for (const { id } of world.enemies) {
        assert.ok(id > previousId, `Mission ${mission}, tick ${world.tick}: enemy ${id} followed ${previousId}`);
        previousId = id;
      }
      sawMultiple ||= world.enemies.length >= 2;
    }
  }
  assert.ok(sawMultiple);
});

test('order: every core sort has a tie breaker', () => {
  const api = new API();
  const sorts: string[] = [];
  try {
    for (const entry of readdirSync('src/core', { recursive: true, withFileTypes: true })) {
      if (!entry.isFile() || !entry.name.endsWith('.ts')) continue;
      const path = join(entry.parentPath, entry.name);
      const text = readFileSync(path, 'utf8');
      const source = api.createSourceFile(resolve(path), text);
      try {
        const visit = (node: Node): void => {
          if (isCallExpression(node) && isPropertyAccessExpression(node.expression) && node.expression.name.text === 'sort') {
            const loc = path + ':' + text.slice(0, node.expression.name.pos).split('\n').length;
            const fn = node.arguments[0];
            assert.ok(fn && isArrowFunction(fn) && isBinaryExpression(fn.body) &&
              fn.body.operatorToken.kind === SyntaxKind.BarBarToken, loc + ' needs an explicit secondary comparison');
            const comparison = fn.body.right;
            assert.ok(isBinaryExpression(comparison) && comparison.operatorToken.kind === SyntaxKind.MinusToken,
              loc + ' needs a numeric tie breaker');
            if (entry.name === 'combat.ts') {
              assert.match(fn.body.getText().replace(/\s+/g, ''), /^b\.hp-a\.hp\|\|a\.id-b\.id$/, loc);
            }
            sorts.push(entry.name);
          }
          node.forEachChild(visit);
        };
        visit(source.sourceFile);
      } finally {
        source.dispose();
      }
    }
  } finally {
    api.close();
  }
  assert.ok(sorts.includes('combat.ts'), 'Expected the target sort in combat.ts');
});

test('order: same tick radio precedes the level-up offer', () => {
  const world = fresh(1);
  for (let i = 0; i < 29; i++) step(world, still);
  world.p.xp = joshNeed(1);
  step(world, still);
  assert.equal(world.tick, 30);
  assert.deepEqual(world.events.map(event => event.type), ['radio', 'levelup']);
});
