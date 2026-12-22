import assert from 'node:assert/strict';
import { test } from 'node:test';
import { EVENT_SOUND_NAMES, soundFor, UI_SOUND_NAMES, WATCH_SOUND_NAMES, watch, watchNew } from '../../src/app/sound-events.ts';
import { SFX_NAMES, sfxNew, uiSound } from '../../src/audio/sfx.ts';
import { WEAPON_IDS } from '../../src/core/data/arsenal.ts';
import { ENEMY_KINDS } from '../../src/core/data/enemies.ts';
import { expectedLoadout, missionById } from '../../src/core/data/missions.ts';
import { addBlast, hurtEnemy, updateShots } from '../../src/core/combat.ts';
import { spawn, updateEnemies } from '../../src/core/foes.ts';
import { updatePickups, updateScript } from '../../src/core/goals.ts';
import { createWorld } from '../../src/core/sim.ts';
import type { GameEvent } from '../../src/core/types.ts';
import { fakeAudio } from './fake-audio.ts';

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

test('events: all forty names are reachable', () => {
  const pos = { x: 140, y: 80 };
  const events: GameEvent[] = [
    { type: 'hurt', amount: 5 }, { type: 'levelup', level: 2 }, { type: 'flare' },
    { type: 'radio', key: 'm5.mid' }, { type: 'goal', step: 1 },
    { type: 'end', won: true }, { type: 'end', won: false },
    { type: 'rail', a: pos, b: { x: 180, y: 80 }, side: 'us' },
    { type: 'boom', tag: 'grenade', pos, r: 20 }, { type: 'boom', tag: 'bofors', pos, r: 121 },
  ];
  for (const weapon of WEAPON_IDS) events.push({ type: 'fire', weapon });
  for (const kind of ENEMY_KINDS) events.push({ type: 'kill', kind, pos });
  const eventNames = new Set(events.map(event => soundFor(event)?.name).filter(name => name !== undefined));

  const storm = fresh(8);
  storm.status = 'choosing';
  const stormMemory = watchNew(storm);
  storm.status = 'playing';
  storm.tick = 60;
  storm.p.pos.x++;
  const { x, y } = storm.p.pos;
  const supplies = ['gussa', 'tiranga', 'josh', 'hawai', 'dawai', 'roshni'] as const;
  storm.pickups = supplies.map(kind => ({ kind, pos: { x, y }, value: 1 }));
  updatePickups(storm);
  storm.p.hp = 1;
  spawn(storm, 'sniper', { x: x + 180, y }, Math.PI, false).cd = 0;
  spawn(storm, 'bunker', { x: x + 200, y }, Math.PI, false).cd = 0;
  spawn(storm, 'drone', { x: x + 220, y }, Math.PI, false);
  updateEnemies(storm);
  const observed = watch(stormMemory, storm);

  const mountain = fresh(9);
  const mountainMemory = watchNew(mountain);
  const { rockfall } = mountain.m.modifiers;
  assert.ok(rockfall);
  mountain.timers.rock = rockfall.every;
  mountain.tick++;
  updateScript(mountain, 1);
  observed.push(...watch(mountainMemory, mountain));
  const stone = mountain.shots.find(shot => shot.side === 'rock');
  const barrier = mountain.m.obstacles.find(obstacle => obstacle.kind === 'rock');
  assert.ok(stone && barrier);
  stone.pos = { ...barrier.pos };
  mountain.tick++;
  updateShots(mountain);
  observed.push(...watch(mountainMemory, mountain));

  const shelling = fresh(7);
  const shellingMemory = watchNew(shelling);
  const shell = shelling.m.modifiers.shelling;
  assert.ok(shell);
  shelling.timers.shell = shell.every;
  shelling.tick++;
  updateScript(shelling, 1);
  observed.push(...watch(shellingMemory, shelling));

  const bridge = fresh(6);
  const bridgeMemory = watchNew(bridge);
  spawn(bridge, 'sipahi', { x: bridge.p.pos.x, y: bridge.m.size.h - 30 }, Math.PI / 2, false);
  bridge.tick++;
  updateEnemies(bridge);
  observed.push(...watch(bridgeMemory, bridge));

  const command = createWorld(missionById(10), 7, expectedLoadout(10));
  const commandMemory = watchNew(command);
  for (const enemy of command.enemies) if (enemy.kind === 'bunker') hurtEnemy(command, enemy, 1e6);
  command.tick++;
  observed.push(...watch(commandMemory, command));
  const watchNames = new Set(observed.map(cue => cue.name));

  const { context } = fakeAudio();
  const state = sfxNew(() => context);
  for (const name of UI_SOUND_NAMES) assert.equal(uiSound(state, name, name === 'star' ? 2 : undefined), true);
  const uiNames = Object.keys(state.times);

  assert.deepEqual([...eventNames].sort(), [...EVENT_SOUND_NAMES].sort());
  assert.deepEqual([...watchNames].sort(), [...WATCH_SOUND_NAMES].sort());
  assert.deepEqual(uiNames.sort(), [...UI_SOUND_NAMES].sort());
  assert.deepEqual([...new Set([...eventNames, ...watchNames, ...uiNames])].sort(), [...SFX_NAMES].sort());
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
