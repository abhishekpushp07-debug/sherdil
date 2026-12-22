import assert from 'node:assert/strict';
import { test } from 'node:test';
import { soundFor, watch, watchNew } from '../../src/app/sound-events.ts';
import { ENEMY_KINDS } from '../../src/core/data/enemies.ts';
import { expectedLoadout, missionById } from '../../src/core/data/missions.ts';
import { addBlast } from '../../src/core/combat.ts';
import { spawn } from '../../src/core/foes.ts';
import { createWorld } from '../../src/core/sim.ts';
import type { GameEvent } from '../../src/core/types.ts';

test('events: hurt, levelup, flare, radio, goal and end map', () => {
  const events: GameEvent[] = [
    { type: 'hurt', amount: 5 }, { type: 'levelup', level: 2 },
    { type: 'flare' }, { type: 'radio', key: 'm5.mid' },
    { type: 'goal', step: 1 }, { type: 'end', won: true },
    { type: 'end', won: false },
  ];
  assert.deepEqual(events.map(soundFor), ['hurt', 'levelup', 'flare', 'radio', 'goal', 'win', 'lose'].map(name => ({ name })));
  assert.deepEqual(soundFor({ type: 'saathi', kind: 'rifle' }), { name: 'fire' });
  assert.deepEqual(soundFor({ type: 'saathi', kind: 'gunner' }), { name: 'fire_lmg' });
  assert.equal(soundFor({ type: 'saathi', kind: 'marksman' }), null);
});

test('events: weapon and blast variants', () => {
  for (const [weapon, name] of [
    ['insas', 'fire'], ['lmg', 'fire_lmg'], ['grenade', 'lob'], ['mortar', 'lob'],
    ['bayonet', 'blade'], ['sniper', null], ['bofors', null],
  ] as const) {
    assert.deepEqual(soundFor({ type: 'fire', weapon }), name ? { name } : null);
  }
  const pos = { x: 140, y: 80 };
  for (const tag of ['grenade', 'mortar', 'bofors', 'shell', 'hawai', 'drone'] as const) {
    const cue = soundFor({ type: 'boom', tag, pos, r: 25 });
    assert.deepEqual(cue, { name: tag === 'bofors' || tag === 'hawai' ? 'boom_big' : 'boom', pos });
    assert.notEqual(cue?.pos, pos);
  }
  const b = { x: 180, y: 80 };
  assert.deepEqual(soundFor({ type: 'rail', a: pos, b, side: 'them' }), { name: 'rail', pos });
  for (const kind of ENEMY_KINDS) {
    assert.deepEqual(soundFor({ type: 'kill', kind, pos }), {
      name: kind === 'bhaari' || kind === 'bunker' || kind === 'top' ? 'kill_big' : 'kill', pos,
    });
  }
});

function fresh(id = 1) {
  const mission = missionById(id);
  return createWorld({ ...mission, placed: [], waves: [] }, 7, expectedLoadout(id));
}

test('watch: a new enemy blast warns once', () => {
  const w = fresh();
  const memory = watchNew(w);
  const pos = { x: 140, y: 80 };
  addBlast(w, 'them', pos, 64, 8, 1.5, 'shell');
  addBlast(w, 'us', pos, 64, 8, 1.5, 'mortar');
  addBlast(w, 'us', pos, 64, 8, 1.5, 'bofors');
  addBlast(w, 'us', pos, 64, 8, 1.5, 'grenade');
  const sniper = spawn(w, 'sniper', pos, 0, false);
  sniper.aimAt = { x: 90, y: 60 };

  assert.deepEqual(watch(memory, w), ['warn', 'whistle', 'whistle', 'whistle', 'aim'].map(name => ({ name, pos })));
  assert.deepEqual(watch(memory, w), []);
  assert.deepEqual(watch(watchNew(w), w), []);

  sniper.aimAt = null;
  assert.deepEqual(watch(memory, w), []);
  sniper.aimAt = { x: 90, y: 60 };
  assert.deepEqual(watch(memory, w), [{ name: 'aim', pos }]);
});

test('watch: gussa, josh and a chosen card', () => {
  const w = fresh();
  const memory = watchNew(w);
  w.tick = 1;
  w.p.gussa = 2;
  w.p.tiranga = 6;
  w.stats.joshCollected = 4;
  w.events = [
    { type: 'pickup', kind: 'gussa' }, { type: 'pickup', kind: 'tiranga' },
    { type: 'pickup', kind: 'josh' }, { type: 'pickup', kind: 'hawai' },
    { type: 'pickup', kind: 'dawai' },
  ];
  const names = () => watch(memory, w).map(({ name }) => name);
  assert.deepEqual(names(), ['gussa', 'tiranga', 'josh', 'plane', 'pickup']);
  assert.deepEqual(names(), []);

  w.tick++;
  w.events = [{ type: 'pickup', kind: 'roshni' }, { type: 'flare' }];
  assert.deepEqual(names(), []);
  assert.deepEqual(soundFor({ type: 'flare' }), { name: 'flare' });

  w.tick++;
  w.events = [];
  w.status = 'choosing';
  assert.deepEqual(names(), []);
  w.status = 'playing';
  assert.deepEqual(names(), ['card']);
  assert.deepEqual(names(), []);

  const footsteps: number[] = [];
  for (let i = 1; i <= 32; i++) {
    w.p.pos.x++;
    w.tick++;
    if (names().includes('step_snow')) footsteps.push(i);
  }
  assert.deepEqual(footsteps, [11, 21, 32]);
  for (let i = 0; i < 20; i++) {
    w.tick++;
    assert.deepEqual(names(), []);
  }
});

test('watch: drone hums only within 300 px', () => {
  const w = fresh();
  const memory = watchNew(w);
  const { x, y } = w.p.pos;
  const far = spawn(w, 'drone', { x: x + 301, y }, 0, false);
  const next = () => { w.tick++; return watch(memory, w); };
  assert.deepEqual(next(), []);

  far.pos.x = x + 300;
  assert.deepEqual(next(), [{ name: 'drone', pos: far.pos }]);
  assert.deepEqual(watch(memory, w), []);
  const nearer = spawn(w, 'drone', { x: x + 100, y }, 0, false);
  assert.deepEqual(next(), [{ name: 'drone', pos: nearer.pos }]);

  nearer.hp = 0;
  assert.deepEqual(next(), [{ name: 'drone', pos: far.pos }]);
  far.pos.x++;
  assert.deepEqual(next(), []);
});

test('watch: wind repeats every two seconds in blizzard', () => {
  const w = fresh(8);
  const memory = watchNew(w);
  assert.deepEqual(watch(memory, w), []);
  const hear = (tick: number) => { w.tick = tick; return watch(memory, w); };
  assert.deepEqual(hear(1), [{ name: 'wind' }]);
  assert.deepEqual(hear(1), []);
  assert.deepEqual(hear(59), []);
  assert.deepEqual(hear(60), [{ name: 'wind' }]);
  assert.deepEqual(hear(61), []);
  assert.deepEqual(hear(120), [{ name: 'wind' }]);

  w.status = 'choosing';
  assert.deepEqual(hear(180), []);
  w.status = 'lost';
  assert.deepEqual(hear(240), []);
  w.status = 'won';
  assert.deepEqual(hear(300), []);

  const clear = fresh();
  const clearMemory = watchNew(clear);
  for (const tick of [1, 60, 120]) {
    clear.tick = tick;
    assert.deepEqual(watch(clearMemory, clear), []);
  }
});

test('watch: low beat under thirty percent', () => {
  const w = fresh();
  const memory = watchNew(w);
  w.p.maxHp = 200;
  const hear = (tick: number, hp: number) => { w.tick = tick; w.p.hp = hp; return watch(memory, w); };
  assert.deepEqual(hear(29, 59), []);
  assert.deepEqual(hear(30, 59), [{ name: 'low' }]);
  assert.deepEqual(hear(30, 59), []);
  assert.deepEqual(hear(31, 59), []);
  assert.deepEqual(hear(60, 60), []);
  assert.deepEqual(hear(90, 59), [{ name: 'low' }]);
  assert.deepEqual(hear(120, 0), []);
  w.status = 'lost';
  assert.deepEqual(hear(150, 1), []);
  w.status = 'won';
  assert.deepEqual(hear(180, 1), []);
});

test('watch: leak and shield sound once', () => {
  const w = createWorld(missionById(10), 1999, expectedLoadout(10));
  const memory = watchNew(w);
  const names = () => watch(memory, w).map(cue => cue.name).sort();
  const stone = { side: 'rock' as const, pos: { x: 240, y: 110 }, vel: { x: 0, y: 200 },
    damage: 9, life: 1, pierce: 0, r: 24, hit: [] };
  assert.deepEqual(names(), []);
  w.shots.push(stone, { ...stone, side: 'them' }, { ...stone, side: 'us' });
  w.tick++;
  assert.deepEqual(names(), ['boulder', 'mg']);
  assert.deepEqual(names(), []);
  w.goal.leaks++;
  for (const enemy of w.enemies) if (enemy.kind === 'bunker') enemy.hp = 0;
  stone.life = 0;
  w.shots = [];
  w.tick++;
  assert.deepEqual(names(), ['crack', 'leak', 'shield']);
  assert.deepEqual(names(), []);
  w.shots.push({ ...stone, life: 0.01 });
  assert.deepEqual(names(), ['boulder']);
  w.tick++;
  w.shots = [];
  assert.deepEqual(names(), []);
  const other = createWorld(missionById(1), 1999, expectedLoadout(1));
  spawn(other, 'bunker', { x: 0, y: 0 }, 0, false);
  const normal = watchNew(other);
  other.enemies = [];
  assert.deepEqual(watch(normal, other), []);
});

test('events: main uses the new engine', async () => {
  const { readFileSync } = await import('node:fs');
  const main = readFileSync('src/web/main.ts', 'utf8');
  assert.doesNotMatch(main, /from ['"]\.\/audio\.ts|\bplayEvents\(|\bplayWeather\(/);
  assert.match(main, /watchNew\(world\)/);
  assert.match(main, /step\(world, input\);[\s\S]*?soundFor\(event\)[\s\S]*?watch\(soundMemory, world\)/);
  assert.match(main, /playCue\(liveSfx, cue.name, now, cue.pos, world.p.pos\)/);
  assert.match(main, /setSoundOn\(liveSfx, on\)/);
  assert.equal(main.match(/unlock\(liveSfx\)/g)?.length, 2);
  for (const target of [true, false]) assert.ok(main.includes('setHidden(liveSfx, ' + target + ')'));
});
