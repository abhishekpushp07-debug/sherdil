import assert from 'node:assert/strict';
import { test } from 'node:test';
import { soundFor } from '../../src/app/sound-events.ts';
import { ENEMY_KINDS } from '../../src/core/data/enemies.ts';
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
