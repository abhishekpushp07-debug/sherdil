import assert from 'node:assert/strict';
import { test } from 'node:test';
import screens from '../../design/screens.json' with { type: 'json' };
import { fastForWorld, trackForMission, trackForScreen, trackForWorld } from '../../src/app/music-choice.ts';
import { makeLoop, musicNew, musicTick, setTrack } from '../../src/audio/music.ts';
import { ENDLESS, expectedLoadout, missionById, MISSIONS } from '../../src/core/data/missions.ts';
import { createWorld } from '../../src/core/sim.ts';
import { fakeAudio } from './fake-music.ts';

test('choice: screens pick their track', () => {
  assert.deepEqual(Object.fromEntries(screens.map(({ id }) => [id, trackForScreen(id)])), {
    tribute: 'silence', title: 'chowki', story: 'chowki', home: 'chowki', missions: 'chowki', brief: 'chowki',
    hud: 'mission', cards: 'mission', pause: 'mission', revive: 'chowki', win: 'jeet', lose: 'silence',
    unlock: 'chowki', shop: 'chowki', medals: 'chowki', records: 'chowki', daily: 'chowki', settings: 'chowki',
    comfort: 'chowki', consent: 'chowki', endless: 'chowki', flag: 'jeet', credits: 'chowki',
  });
  assert.equal(trackForScreen('unknown'), 'silence');
});

test('choice: mission table of tracks', () => {
  const tracks = [
    'ladai', 'ladai', 'ladai', 'ladai', 'raat', 'ladai', 'ladai', 'raat', 'ladai', 'ladai',
    'sarhad', 'raat', 'sarhad', 'raat', 'raat', 'sarhad', 'sarhad', 'raat', 'sarhad', 'sarhad',
    'sarhad',
  ];
  assert.deepEqual([...MISSIONS, ENDLESS].map(mission => [mission.id, trackForMission(mission)]),
    tracks.map((track, index) => [index + 1, track]));
});

test('choice: fast below one third', () => {
  for (const id of [10, 20]) {
    const world = createWorld(missionById(id), 71, expectedLoadout(id));
    const boss = world.enemies.find(enemy => enemy.kind === 'boss');
    assert.ok(boss);
    assert.equal(fastForWorld(world, 'commander'), false);
    boss.hp = boss.maxHp / 3;
    assert.equal(fastForWorld(world, 'commander'), false);
    boss.hp--;
    assert.equal(fastForWorld(world, 'commander'), true);
    assert.equal(fastForWorld(world, 'sarhad'), false);
    boss.hp = 0;
    assert.equal(fastForWorld(world, 'commander'), false);
  }

  const fake = fakeAudio();
  const state = musicNew(fake.context);
  setTrack(state, 'commander', 71);
  fake.clock.now = 12;
  musicTick(state);
  const { startedAt, nextBeat } = state;
  const initial = state.loop!;
  const sources = fake.oscillators.length + fake.noiseSources.length;
  setTrack(state, 'commander', 99, true);
  const fast = state.loop!;
  assert.equal(state.startedAt, startedAt);
  assert.equal(state.nextBeat, nextBeat);
  assert.equal(fake.oscillators.length + fake.noiseSources.length, sources);
  assert.deepEqual(fast, makeLoop('commander', 71, true));
  const plucks = (loop: typeof fast) => loop.events.filter(event => event.kind === 'pluck').length;
  assert.equal(plucks(fast), 2 * plucks(initial));
  setTrack(state, 'commander', 99, false);
  assert.deepEqual(state.loop, initial);
  assert.equal(state.startedAt, startedAt);
  assert.equal(state.nextBeat, nextBeat);
});

test('choice: shield drop picks commander', () => {
  const missions = MISSIONS.filter(m => m.objective.kind === 'boss');
  assert.deepEqual(missions.map(m => m.id), [10, 20]);
  for (const mission of missions) {
    const world = createWorld(mission, 71, expectedLoadout(mission.id));
    assert.equal(trackForWorld(world), trackForMission(mission));
    const bunkers = world.enemies.filter(e => e.kind === 'bunker');
    assert.ok(bunkers.length > 0);
    for (const bunker of bunkers) {
      assert.equal(trackForWorld(world), trackForMission(mission));
      bunker.hp = 0;
    }
    assert.equal(trackForWorld(world), 'commander');
    world.enemies = [];
    assert.equal(trackForWorld(world), trackForMission(mission));
  }
});

test('choice: main plays the chosen music', async () => {
  const { readFileSync } = await import('node:fs');
  const main = readFileSync('src/web/main.ts', 'utf8');
  for (const call of ['trackForScreen', 'trackForWorld', 'setDuck', 'startMusic', 'stopMusic']) {
    assert.ok(main.includes(call + '('), call);
  }
  assert.match(main, /musicNew\(liveSfx.context\)/);
  assert.doesNotMatch(main, /new AudioContext/);
  assert.match(main, /setHidden\(liveSfx, true\);\s*if \(music\) stopMusic\(music\)/);
});
