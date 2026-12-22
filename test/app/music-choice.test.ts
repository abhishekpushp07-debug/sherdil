import assert from 'node:assert/strict';
import { test } from 'node:test';
import screens from '../../design/screens.json' with { type: 'json' };
import { trackForMission, trackForScreen } from '../../src/app/music-choice.ts';
import { ENDLESS, MISSIONS } from '../../src/core/data/missions.ts';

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
