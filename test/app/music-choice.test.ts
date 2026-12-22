import assert from 'node:assert/strict';
import { test } from 'node:test';
import screens from '../../design/screens.json' with { type: 'json' };
import { trackForMission, trackForScreen, trackForWorld } from '../../src/app/music-choice.ts';
import { ENDLESS, expectedLoadout, missionById, MISSIONS } from '../../src/core/data/missions.ts';
import { createWorld } from '../../src/core/sim.ts';

test('choice: screens pick their track', () => {
  assert.deepEqual(Object.fromEntries(screens.map(({ id }) => [id, trackForScreen(id)])), {
    tribute: 'silence', title: 'chowki', story: 'chowki', home: 'chowki', missions: 'chowki', brief: 'chowki',
    hud: 'mission', cards: 'mission', pause: 'mission', revive: 'chowki', win: 'jeet', lose: 'silence',
    unlock: 'chowki', shop: 'chowki', medals: 'chowki', records: 'chowki', daily: 'chowki', settings: 'chowki',
    consent: 'chowki', endless: 'chowki', flag: 'jeet', credits: 'chowki',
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
