import assert from 'node:assert/strict';
import { spawnSync } from 'node:child_process';
import { mkdtempSync, rmSync, writeFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import { test } from 'node:test';
import { keepLastReplay, lastReplay } from '../../src/app/lastReplay.ts';
import { botInput } from '../../src/core/bot.ts';
import { expectedLoadout, missionById } from '../../src/core/data/missions.ts';
import { createPlayer, createRecorder, newLog, nextInput, packLog, playLog, record, unpackLog } from '../../src/core/replay.ts';
import { fingerprint, runMission } from '../../src/core/run.ts';
import { createWorld, revive, step } from '../../src/core/sim.ts';
import { stick } from '../../src/core/stick.ts';
import type { PassiveId, SaathiKind, WeaponId, World } from '../../src/core/types.ts';

test('replay: a new log is empty', () => {
  const weapons: WeaponId[] = ['insas'];
  const passives: PassiveId[] = [];
  const saathi: SaathiKind[] = [];
  const loadout = { weapons, passives, saathi };
  const log = newLog(2, 1999, loadout);
  assert.deepEqual(log, {
    v: 1, mission: 2, seed: 1999, loadout: { weapons: ['insas'], passives: [], saathi: [] },
    end: 0, entries: [],
  });
  assert.notEqual(log.loadout, loadout);
  assert.notEqual(log.entries, newLog(2, 1999, loadout).entries);
  weapons.push('lmg');
  passives.push('helmet');
  saathi.push('rifle');
  assert.deepEqual(log.loadout, { weapons: ['insas'], passives: [], saathi: [] });
  assert.throws(() => newLog(2, Infinity, loadout), /seed/);
  assert.throws(() => newLog(NaN, 1999, loadout), /mission/);
});

test('replay: stick input survives a second pass through the rules', () => {
  function check(x: number, y: number): void {
    const input = stick(x, y);
    assert.deepEqual(stick(input.mx, input.my), input);
  }
  for (let i = -16; i <= 16; i++) for (let j = -16; j <= 16; j++) check(i / 16, j / 16);
  for (let i = 0; i < 4096; i++) {
    const angle = i * Math.PI / 2048;
    check(Math.sin(angle), Math.cos(angle));
  }
});

test('replay: stick steps', () => {
  assert.deepEqual(stick(3, 0), { mx: 1, my: 0 });
  assert.deepEqual(stick(1, 1), { mx: 0.6875, my: 0.6875 });
  assert.deepEqual(stick(3, 4), { mx: 0.625, my: 0.8125 });
  assert.deepEqual(stick(0.03, 0), { mx: 0, my: 0 });
  assert.deepEqual(stick(-0.22, -0.03), { mx: -0.25, my: 0 });
  assert.deepEqual(stick(-0, -0), { mx: 0, my: 0 });
  assert.deepEqual(stick(Number.MAX_VALUE, -Number.MAX_VALUE), { mx: 0.6875, my: -0.6875 });
  assert.deepEqual(stick(Infinity, 1), { mx: 0, my: 0 });
  assert.deepEqual(stick(1, NaN), { mx: 0, my: 0 });
});

test('replay: recorder stores changes only', () => {
  const loadout = { weapons: [], passives: [], saathi: [] };
  const world = createWorld(missionById(1), 1999, loadout);
  const recorder = createRecorder(1, 1999, loadout);
  record(recorder, world, { mx: 0, my: 0, pick: -1 });
  assert.deepEqual(recorder.log.entries, []);

  world.tick = 1;
  record(recorder, world, { mx: 0.51, my: -0.04, pick: -1 });
  world.tick = 2;
  record(recorder, world, { mx: 0.49, my: -0.05, pick: -1 });
  assert.deepEqual(recorder.log.entries, [[1, 0.5, -0.0625, -1]]);
  assert.equal(recorder.log.end, 2);

  world.tick = 3;
  record(recorder, world, { mx: 0.03, my: 0, pick: -1 });
  assert.deepEqual(recorder.log.entries, [[1, 0.5, -0.0625, -1], [3, 0, 0, -1]]);
  assert.equal(recorder.log.end, 3);
});

test('replay: recorder stores picks', () => {
  const loadout = { weapons: [], passives: [], saathi: [] };
  const world = createWorld(missionById(1), 1999, loadout);
  const recorder = createRecorder(1, 1999, loadout);
  const held = { mx: 0.5, my: 0.25, pick: -1 };
  record(recorder, world, held);
  world.tick = 1;
  world.status = 'choosing';
  record(recorder, world, { mx: -1, my: 0, pick: -1 });
  record(recorder, world, { mx: -1, my: 0, pick: 0.5 });
  record(recorder, world, { mx: -1, my: 1, pick: 0 });
  assert.equal(recorder.log.end, 1);

  world.status = 'playing';
  record(recorder, world, held);
  assert.deepEqual(recorder.log.entries, [[0, 0.5, 0.25, -1], [1, 0, 0, 0]]);
});

test('replay: player holds last move', () => {
  const loadout = { weapons: [], passives: [], saathi: [] };
  const world = createWorld(missionById(1), 1999, loadout);
  const log = newLog(1, 1999, loadout);
  log.entries.push([1, 0.9375, 0.4375, -1], [3, 0, 0, -1], [4, -0.25, 0.0625, -1]);
  const player = createPlayer(log);
  assert.deepEqual(nextInput(player, world), { mx: 0, my: 0, pick: -1 });
  world.tick = 1;
  assert.deepEqual(nextInput(player, world), { mx: 0.9375, my: 0.4375, pick: -1 });
  world.tick = 2;
  assert.deepEqual(nextInput(player, world), { mx: 0.9375, my: 0.4375, pick: -1 });
  world.tick = 5;
  assert.deepEqual(nextInput(player, world), { mx: -0.25, my: 0.0625, pick: -1 });
  assert.deepEqual(nextInput(player, world), { mx: -0.25, my: 0.0625, pick: -1 });
});

test('replay: player gives the pick', () => {
  const loadout = { weapons: [], passives: [], saathi: [] };
  const world = createWorld(missionById(1), 1999, loadout);
  const log = newLog(1, 1999, loadout);
  log.entries.push([0, 0.5, 0.25, -1], [1, 0, 0, 0], [1, 0, -0.5, -1], [4, 0, 0, 2]);
  const player = createPlayer(log);
  const initial = { mx: 0.5, my: 0.25, pick: -1 };
  const changed = { mx: 0, my: -0.5, pick: -1 };
  assert.deepEqual(nextInput(player, world), initial);
  world.tick = 1;
  assert.deepEqual(nextInput(player, world), initial, 'playing cannot consume a pick');

  world.status = 'choosing';
  assert.deepEqual(nextInput(player, world), { ...initial, pick: 0 });
  const cursor = player.cursor;
  assert.deepEqual(nextInput(player, world), initial, 'the move at this tick waits for play to resume');
  assert.equal(player.cursor, cursor);
  world.status = 'playing';
  assert.deepEqual(nextInput(player, world), changed);

  world.tick = 3;
  world.status = 'choosing';
  assert.deepEqual(nextInput(player, world), changed, 'a later pick does not advance the cursor');
  world.tick = 4;
  assert.deepEqual(nextInput(player, world), { ...changed, pick: 2 });
  assert.deepEqual(nextInput(player, world), changed, 'each pick is returned once');
});

test('replay: play runs to the end', () => {
  const loadout = { weapons: [], passives: [], saathi: [] };
  const empty = newLog(1, 1999, loadout);
  empty.end = 90;
  assert.equal(playLog(empty).tick, 90);

  empty.end = 5400;
  const ended = playLog(empty);
  assert.equal(ended.status, 'lost');
  assert.ok(ended.tick < empty.end);

  const choice = newLog(8, 1999, loadout);
  choice.end = 5400;
  const waiting = playLog(choice);
  assert.equal(waiting.status, 'choosing');
  choice.end = waiting.tick;
  choice.entries.push([waiting.tick, 0, 0, 0]);
  const picked = playLog(choice);
  assert.equal(picked.tick, waiting.tick);
  assert.equal(picked.status, 'playing');
  assert.deepEqual(picked.choices, []);

  choice.entries[0] = [waiting.tick, 0, 0, 99];
  assert.equal(playLog(choice).status, 'choosing');
  assert.throws(() => playLog({ ...empty, end: Infinity }), /end tick/);
});

function recordBot(mission: number, seed = 1999, observe?: (world: World) => void) {
  const recorder = createRecorder(mission, seed, expectedLoadout(mission));
  const { world } = runMission(mission, seed, 0, (live) => {
    observe?.(live);
    const input = botInput(live);
    record(recorder, live, input);
    return input;
  });
  recorder.log.end = world.tick;
  return { log: recorder.log, world };
}

test('replay: mission 1 matches', () => {
  const { log, world } = recordBot(1);
  assert.ok(log.entries.length > 0);
  assert.ok(world.status === 'won' || world.status === 'lost');
  assert.equal(fingerprint(playLog(log)), fingerprint(world));
});

test('replay: mission 6 matches', () => {
  const { log, world } = recordBot(6, 1999);
  const replay = playLog(log);
  assert.equal(replay.status, world.status);
  assert.equal(replay.stats.kills, world.stats.kills);
  assert.equal(fingerprint(replay), fingerprint(world));
});

test('replay: mission 10 matches', () => {
  const samples: { tick: number; hp: number }[] = [];
  const { log, world } = recordBot(10, 1999, (live) => {
    if (samples.length || live.status !== 'playing') return;
    const boss = live.enemies.find(enemy => enemy.kind === 'boss');
    if (boss && boss.hp < boss.maxHp) samples.push({ tick: live.tick, hp: boss.hp });
  });
  const replay = playLog(log);
  assert.equal(replay.status, world.status);
  assert.equal(replay.stats.kills, world.stats.kills);
  assert.equal(fingerprint(replay), fingerprint(world));
  const sample = samples[0];
  assert.ok(sample, 'the original run damaged a surviving boss');
  const checkpoint = playLog({ ...log, end: sample.tick });
  assert.equal(checkpoint.enemies.find(enemy => enemy.kind === 'boss')?.hp, sample.hp);
  assert.equal(replay.enemies.find(enemy => enemy.kind === 'boss')?.hp, world.enemies.find(enemy => enemy.kind === 'boss')?.hp);
});

test('replay: stops at the end tick', () => {
  const loadout = expectedLoadout(1);
  const recorder = createRecorder(1, 1999, loadout);
  const world = createWorld(missionById(1), 1999, loadout);
  while (world.tick < 300 && (world.status === 'playing' || world.status === 'choosing')) {
    const input = world.status === 'choosing' ? botInput(world) : { mx: world.tick < 120 ? 0.5 : 0, my: 0, pick: -1 };
    record(recorder, world, input);
    step(world, input);
  }
  const { log } = recorder;
  assert.equal(log.end, 299, 'the pre-step recorder keeps updating while movement is unchanged');
  assert.equal(world.tick, 300);
  log.end = world.tick;
  const replay = playLog(log);
  assert.equal(replay.status, 'playing');
  assert.equal(replay.tick, 300);
  assert.equal(fingerprint(replay), fingerprint(world));
});

test('replay: pack round trip', () => {
  const log = newLog(2, 1999, { weapons: ['insas', 'lmg'], passives: ['helmet'], saathi: ['rifle'] });
  log.end = 60;
  const empty = packLog(log);
  assert.deepEqual(unpackLog(empty), { kind: 'ok', log });

  log.entries.push([0, -1, 0, -1], [1, 0.25, -0.5, -1], [2, 0, 1, -1]);
  const packed = packLog(log);
  assert.equal(packed.length - empty.length, 2 * log.entries.length);
  assert.deepEqual(unpackLog(packed), { kind: 'ok', log });
});

test('replay: one health revival round trips', () => {
  const mission = 7;
  const seed = 7;
  const loadout = expectedLoadout(mission);
  const world = createWorld(missionById(mission), seed, loadout);
  const recorder = createRecorder(mission, seed, loadout);
  const { log } = recorder;
  function finish(mx: number): void {
    while ((world.status === 'playing' || world.status === 'choosing') && world.tick < 7200) {
      const input = { mx, my: 0, pick: 0 };
      record(recorder, world, input);
      step(world, input);
    }
    assert.equal(world.status, 'lost');
    assert.equal(world.p.hp, 0);
  }

  finish(0);
  const defeat = structuredClone(world);
  const deathTick = world.tick;
  log.reviveAt = deathTick;
  assert.ok(revive(world));
  const resumed = structuredClone(world);
  finish(0.25);
  log.end = world.tick;
  assert.ok(log.end > deathTick);
  assert.ok(log.entries.some(([tick, mx]) => tick === deathTick && mx === 0.25));

  const packed = packLog(log);
  const decoded = unpackLog(packed);
  assert.equal(decoded.kind, 'ok');
  assert.deepEqual(decoded.log, log);
  assert.deepEqual(playLog(decoded.log), world);
  const checkpoint = { ...log, end: deathTick, entries: log.entries.filter(([tick]) => tick <= deathTick) };
  assert.deepEqual(playLog(checkpoint), resumed, 'reviveAt may equal end');

  const legacy = { ...log };
  delete legacy.reviveAt;
  assert.deepEqual(playLog(legacy), defeat);
  assert.equal(packLog(newLog(1, 7, { weapons: ['insas'], passives: [], saathi: [] })),
    '{"v":1,"seed":7,"mission":1,"loadout":{"weapons":["insas"],"passives":[],"saathi":[]},"end":0,"entries":""}');

  for (const reviveAt of [0, -1, 0.5, log.end + 1, Number.MAX_SAFE_INTEGER + 1, NaN, Infinity]) {
    assert.throws(() => packLog({ ...log, reviveAt }), /invalid revive tick/);
    assert.throws(() => playLog({ ...log, reviveAt }), /invalid revive tick/);
  }
  const header: unknown = JSON.parse(packed);
  assert.ok(typeof header === 'object' && header !== null);
  for (const reviveAt of [0, -1, 0.5, log.end + 1, Number.MAX_SAFE_INTEGER + 1, '1', null]) {
    assert.deepEqual(unpackLog(JSON.stringify({ ...header, reviveAt })), { kind: 'bad', reason: 'Invalid replay revive tick' });
  }
  assert.throws(() => playLog({ ...log, reviveAt: deathTick - 1 }), /health defeat/);
  assert.throws(() => playLog({ ...log, reviveAt: deathTick + 1 }), /health defeat/);

  const bridge = newLog(6, seed, expectedLoadout(6));
  bridge.entries.push([0, 0, 1, -1]);
  bridge.end = 300;
  const outside = playLog(bridge);
  assert.equal(outside.status, 'lost');
  assert.ok(outside.p.hp > 0);
  assert.throws(() => playLog({ ...bridge, reviveAt: outside.tick }), /health defeat/);
});

test('replay: packs gaps and picks', () => {
  const log = newLog(8, 1999, { weapons: ['insas'], passives: [], saathi: [] });
  log.end = 18005;
  const empty = packLog(log);
  log.entries.push(
    [0, 1, 0, -1],
    [1, 0, 0, 0],
    [1, -0.5, 0.5, -1],
    [3, 0, 0, 1],
    [9003, 0, 0, 2],
    [18003, 0, -1, -1],
  );
  const packed = packLog(log);
  assert.equal(packed.length - empty.length, 2 + 5 * (log.entries.length - 1));
  assert.deepEqual(unpackLog(packed), { kind: 'ok', log });
});

test('replay: broken text is refused', () => {
  const log = newLog(8, 1999, { weapons: ['insas'], passives: [], saathi: [] });
  log.end = 12;
  log.entries.push([0, 1, 0, -1], [12, 0, 0, 0]);
  const packed = JSON.parse(packLog(log)) as Record<string, unknown>;
  const entries = packed.entries;
  assert.ok(typeof entries === 'string');

  const broken: [Record<string, unknown>, string][] = [
    [{ v: 2 }, 'Unsupported replay version'],
    [{ mission: 22 }, 'Unknown replay mission'],
    [{ seed: null }, 'Invalid replay seed'],
    [{ end: -1 }, 'Invalid replay end tick'],
    [{ end: 11 }, 'Invalid replay entry tick'],
    [{ loadout: { weapons: ['unknown'], passives: [], saathi: [] } }, 'Invalid replay loadout'],
    [{ loadout: { weapons: [], passives: ['unknown'], saathi: [] } }, 'Invalid replay loadout'],
    [{ loadout: { weapons: [], passives: [], saathi: ['unknown'] } }, 'Invalid replay loadout'],
    [{ entries: [] }, 'Invalid replay entries'],
    [{ entries: '!A' }, 'Invalid replay character'],
    [{ entries: 'A' }, 'Truncated replay entry'],
    [{ entries: entries.slice(0, -1) }, 'Truncated replay tick gap'],
    [{ entries: '__' }, 'Invalid replay entry code'],
  ];
  for (const [changes, reason] of broken) {
    assert.deepEqual(unpackLog(JSON.stringify({ ...packed, ...changes })), { kind: 'bad', reason });
  }
  assert.deepEqual(unpackLog('{'), { kind: 'bad', reason: 'Invalid replay JSON' });
  assert.deepEqual(unpackLog('null'), { kind: 'bad', reason: 'Invalid replay header' });
});

test('replay: five minutes under 20 kB', () => {
  const { log, world } = recordBot(8, 1999);
  assert.ok(log.end >= 9000);
  const packed = packLog(log);
  const bytes = Buffer.byteLength(packed, 'utf8');
  assert.ok(bytes < 20480, `Packed replay measured ${bytes} bytes`);
  const replay = unpackLog(packed);
  assert.equal(replay.kind, 'ok');
  assert.equal(fingerprint(playLog(replay.log)), fingerprint(world));
});

test('replay: tool rejects a bad file', t => {
  const folder = mkdtempSync(join(tmpdir(), 'sherdil-replay-'));
  t.after(() => rmSync(folder, { recursive: true, force: true }));
  const broken = join(folder, 'broken.replay');
  writeFileSync(broken, 'this is not replay data');
  const cases = [
    { args: ['play', broken], reason: 'Invalid replay JSON' },
    { args: ['play', join(folder, 'missing.replay')], reason: 'Replay file is missing' },
    { args: ['unknown'], reason: 'Unknown replay command. Use record or play.' },
  ];
  for (const { args, reason } of cases) {
    const run = spawnSync(process.execPath, ['tools/replay.ts', ...args], { encoding: 'utf8' });
    assert.equal(run.status, 1);
    assert.equal(run.stdout, '');
    assert.equal(run.stderr, `${reason}\n`);
  }
});

test('replay: last replay kept in memory', () => {
  assert.deepEqual(lastReplay(), { kind: 'none' });
  keepLastReplay('first');
  assert.deepEqual(lastReplay(), { kind: 'some', text: 'first' });
  keepLastReplay('second');
  assert.deepEqual(lastReplay(), { kind: 'some', text: 'second' });
});

test('replay: the prototype records its runs', async () => {
  const { readFile } = await import('node:fs/promises');
  const code = await readFile(new URL('../../src/web/main.ts', import.meta.url), 'utf8');
  const start = code.slice(code.indexOf('function start('), code.indexOf('type Btn'));
  assert.match(start, /createWorld\(missionById\(id\), next.seed, loadout\)/);
  assert.match(start, /createRecorder\(id, next.seed, loadout\)/);
  const playTick = code.split('\nfunction playTick(')[1]?.split('\n}\n')[0]?.replace(/\s+/g, ' ');
  assert.ok(playTick?.includes([
    'if (recorder) record(recorder, world, input);',
    "if (perf && was === 'playing') {",
    'const active = world;',
    'const before = active.tick;',
    'perf.tickMs = timed(perf.tickMs, perfClock, () => step(active, input), true);',
    'perf.ticks += active.tick - before;',
    '} else step(world, input);',
  ].join(' ')), 'Record input before both timed and normal simulation steps');

  const finishRun = code.split('\nfunction finishRun(')[1]?.split('\n}\n')[0]?.replace(/\s+/g, ' ');
  assert.ok(finishRun?.includes([
    'if (recorder) {',
    'recorder.log.end = world.tick;',
    'try {',
    'keepLastReplay(packLog(recorder.log));',
  ].join(' ')), 'Set the final tick before saving the packed replay');
});

test('replay: short gaps preserve old logs and the full boss run under 20 KiB', () => {
  const log = newLog(1, 1999, { weapons: ['insas'], passives: [], saathi: [] });
  log.end = 9000;
  log.entries.push([1,-1,-1,-1], [4,-1,-1,-1], [38,1,1,-1], [73,0,0,-1]);
  const packed = packLog(log);
  assert.deepEqual(unpackLog(packed), { kind: 'ok', log });
  // Code 1089 and the three-digit gap 2 from an earlier full-gap writer.
  const old = JSON.stringify({ ...log, entries: 'RBAAC' });
  assert.deepEqual(unpackLog(old), { kind: 'ok', log: { ...log, entries: [log.entries[0]] } });
  // Keep the original seeds after the crowd correction changed their outcomes.
  // Exercise both endings on each mission, including a 13,500+ tick victory.
  for (const [mission, seed, status] of [
    [10, 1999, 'won'], [10, 2001, 'lost'],
    [19, 1999, 'lost'], [19, 2003, 'won'],
  ] as const) {
    const { log: captured, world } = recordBot(mission, seed);
    assert.equal(world.status, status);
    assert.equal(captured.end, world.tick);
    if (mission === 19 && status === 'won') assert.ok(world.tick >= 13500);
    const text = packLog(captured);
    assert.ok(Buffer.byteLength(text) < 20480, String(text.length));
    const read = unpackLog(text);
    assert.equal(read.kind, 'ok');
    assert.deepEqual(read.log, captured);
    assert.equal(fingerprint(playLog(read.log)), fingerprint(world));
  }
  const digits = (JSON.parse(packed) as { entries: string }).entries;
  assert.equal(digits.length, 2 + 3 + 3 + 5);
  const cut = JSON.stringify({ ...log, entries: digits.slice(0, 4) });
  assert.deepEqual(unpackLog(cut), { kind: 'bad', reason: 'Truncated replay short gap' });
});
