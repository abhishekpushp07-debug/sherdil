import assert from 'node:assert/strict';
import { test } from 'node:test';
import screens from '../../design/screens.json' with { type: 'json' };
import { trackForScreen } from '../../src/app/music-choice.ts';

test('choice: screens pick their track', () => {
  assert.deepEqual(Object.fromEntries(screens.map(({ id }) => [id, trackForScreen(id)])), {
    tribute: 'silence', title: 'chowki', story: 'chowki', home: 'chowki', missions: 'chowki', brief: 'chowki',
    hud: 'mission', cards: 'mission', pause: 'mission', revive: 'chowki', win: 'jeet', lose: 'silence',
    unlock: 'chowki', shop: 'chowki', medals: 'chowki', records: 'chowki', daily: 'chowki', settings: 'chowki',
    consent: 'chowki', endless: 'chowki', flag: 'jeet', credits: 'chowki',
  });
  assert.equal(trackForScreen('unknown'), 'silence');
});
