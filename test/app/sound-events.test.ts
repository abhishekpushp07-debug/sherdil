import assert from 'node:assert/strict';
import { test } from 'node:test';
import { soundFor } from '../../src/app/sound-events.ts';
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
