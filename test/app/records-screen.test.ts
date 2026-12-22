import assert from 'node:assert/strict';
import { test } from 'node:test';
import { newSave } from '../../src/app/save.ts';
import { STRINGS, tr } from '../../src/core/data/strings.ts';
import { drawRecordsScreen, editRecordName, offlineNote, recordsPointer, recordsScreenNew, recordsScroll, recordsTap } from '../../src/app/records-screen.ts';
import { fakeCanvas } from './fake-canvas.ts';

test('records words: every new key has three languages', () => {
  const keys = [
    'tab.time', 'tab.kills', 'tab.endless', 'tab.stars', 'week', 'allTime', 'yourRow',
    'loading', 'noRows', 'offline', 'offlineFrom', 'rank', 'player', 'nameEdit', 'nameLength', 'nameNotAllowed',
  ];
  for (const key of keys) {
    const row = STRINGS[`records.${key}`];
    assert.ok(row, key);
    assert.equal(row.length, 3, key);
    assert.ok(row.every(label => label.trim().length > 0), key);
    assert.match(row[1], /\p{Script=Devanagari}/u, key);
    if (key.startsWith('tab.')) assert.ok(row.every(label => !label.includes(' ') && label.length <= 10), key);
  }
});

test('records screen: fastest tab is selected first', () => {
  const { c, marks } = fakeCanvas();
  const words: string[] = [];
  c.fillText = label => { words.push(label); };
  const state = recordsScreenNew();
  assert.equal(state.tab, 'time');
  drawRecordsScreen(c, state, { source: 'loading', rows: [], time: null }, { name: 'Fauji', place: null, value: null }, tr(2));
  for (const label of ['Leaderboard', 'Fastest', 'Kills', 'Endless', 'Stars', 'Back']) assert.ok(words.includes(label), label);
  assert.ok(marks.some(mark => mark.colour === '#e2bd83' && mark.path.some(shape =>
    shape.kind === 'box' && shape.x === 40 && shape.y === 100)));
});

test('records screen: drag scrolls fifty rows inside the list', () => {
  const rows = Array.from({ length: 50 }, (_, i) => ({ place: i + 1, name: `Guest ${i + 1}`, value: 84 + i * 0.25 }));
  const view = { source: 'fresh', rows, time: 0 } as const;
  const state = recordsScreenNew();
  const own = { name: 'Fauji', place: null, value: null };
  const { c } = fakeCanvas();
  const words: string[] = [];
  c.fillText = label => { words.push(label); };
  drawRecordsScreen(c, state, view, own, tr(2));
  assert.ok(words.includes('Guest 1') && words.includes('1:24.0'));
  assert.ok(!words.includes('Guest 50'));
  const held = recordsPointer(state, { kind: 'down', x: 220, y: 800, id: 1 }, rows.length);
  assert.equal(recordsPointer(held, { kind: 'move', x: 220, y: 600, id: 2 }, rows.length), held);
  const moved = recordsPointer(held, { kind: 'move', x: 220, y: 480, id: 1 }, rows.length);
  const released = recordsPointer(moved, { kind: 'up', x: 220, y: 460, id: 1 }, rows.length);
  assert.equal(released.offset, 340);
  assert.equal(released.drag, null);
  const bottom = recordsScroll(released, 10_000, rows.length);
  assert.equal(recordsScroll(bottom, 100, rows.length), bottom);
  words.length = 0;
  drawRecordsScreen(c, bottom, view, own, tr(2));
  assert.ok(words.includes('Guest 50') && !words.includes('Guest 1'));
  words.length = 0;
  drawRecordsScreen(c, state, { source: 'none', rows: [], time: null }, own, tr(2));
  assert.ok(words.includes('No records yet'));
});

test('records screen: your row is pinned when the board scrolls', () => {
  const rows = Array.from({ length: 50 }, (_, i) => ({ place: i + 1, name: `Guest ${i + 1}`, value: 80 + i }));
  const view = { source: 'fresh', rows, time: 0 } as const;
  const state = recordsScreenNew();
  const { c } = fakeCanvas();
  const pinned: [string, number, number][] = [];
  c.fillText = (label, x, y) => { if (y >= 1090 && y < 1170) pinned.push([label, x, y]); };
  const own = { name: 'Training Fauji', place: null, value: null };
  drawRecordsScreen(c, state, view, own, tr(2));
  const top = pinned.splice(0);
  assert.ok(top.some(([label]) => label === 'Your record') && top.some(([label]) => label === own.name));
  assert.equal(top.filter(([label]) => label === '—').length, 2);
  drawRecordsScreen(c, recordsScroll(state, 10_000, rows.length), view, own, tr(2));
  assert.deepEqual(pinned, top);
});

test('records note: cached shows the IST time', () => {
  const t = tr(2);
  const time = Date.UTC(2026, 11, 21, 20, 45);
  assert.equal(offlineNote({ source: 'cached', rows: [], time }, t), 'Offline list from 2026-12-22 02:15 IST');
  assert.equal(offlineNote({ source: 'none', rows: [], time: null }, t), 'Offline');
  assert.equal(offlineNote({ source: 'fresh', rows: [], time }, t), null);
  assert.equal(offlineNote({ source: 'loading', rows: [], time: null }, t), null);
  assert.equal(offlineNote({ source: 'cached', rows: [], time: Number.POSITIVE_INFINITY }, t), 'Offline');
});

test('records screen: tabs and arrows reload only when the board changes', () => {
  const state = { ...recordsScreenNew(), offset: 120 };
  const calls: string[] = [];
  const hooks = { reload: (tab: string, choice: string | number) => calls.push(`${tab}:${choice}`),
    play: (sound: string) => calls.push(sound) };
  assert.equal(recordsTap(state, 100, 136, hooks).state, state);
  const endless = recordsTap(state, 400, 136, hooks);
  assert.equal(endless.action, 'reload');
  assert.equal(endless.state.offset, 0);
  const allTime = recordsTap(endless.state, 632, 205, hooks);
  assert.equal(allTime.state.choices.endless, 'all');
  const stars = recordsTap(allTime.state, 620, 130, hooks);
  assert.equal(recordsTap(stars.state, 630, 200, hooks).action, 'none');
  assert.equal(recordsTap(stars.state, 90, 1218, hooks).action, 'back');
  assert.equal(recordsTap(stars.state, 620, 1132, hooks).action, 'edit');
  const held = recordsPointer(stars.state, { kind: 'down', x: 420, y: 400, id: 1 }, 50);
  assert.equal(recordsTap(held, 420, 140, hooks).action, 'none');
  const again = recordsTap(stars.state, 418, 136, hooks);
  assert.equal(again.state.choices.endless, 'all');
  assert.deepEqual(calls, ['tap', 'endless:week', 'tap', 'endless:all', 'tap', 'stars:0', 'tap', 'endless:all']);
});

test('records screen: name prompt rejects invalid text', () => {
  const t = tr(2);
  const current = 'Fauji';
  assert.deepEqual(editRecordName(current, t, (value, message) => {
    assert.equal(value, current);
    assert.equal(message, t('records.nameEdit'));
    return null;
  }), { kind: 'cancel' });
  assert.deepEqual(editRecordName(current, t, () => 'ab'), {
    kind: 'refused', reason: 'length', notice: 'Use 3 to 16 characters.',
  });
  assert.deepEqual(editRecordName(current, t, () => 'admin'), {
    kind: 'refused', reason: 'notAllowed', notice: 'This name is not allowed.',
  });
  assert.deepEqual(editRecordName(current, t, () => '  Hill  Watch  '), { kind: 'accepted', name: 'Hill Watch' });
});

test('records screen: personal history fills an empty board without simulating a rank', () => {
  const { c } = fakeCanvas(), local = newSave(), words: string[] = [];
  local.stars[2] = 2;
  local.best[2] = { seconds: 94.5, kills: 71 };
  const self = { name: 'Fauji', value: 94.5, place: null };
  const blank = { source: 'none' as const, rows: [], time: null };
  c.fillText = value => words.push(value);
  const state = recordsScreenNew();
  drawRecordsScreen(c, state, blank, self, tr(2), { local });
  assert.ok(words.includes('1:34.5') && words.includes('2 / 3') && words.includes('71'));
  assert.ok(words.includes('No records yet') && words.includes('—'));
  words.length = 0;
  drawRecordsScreen(c, state, { source: 'fresh', rows: [{ name: 'Fauji', place: 1, value: 94.5 }], time: 1 }, self, tr(2), { local });
  assert.ok(!words.includes('2 / 3') && !words.includes('71'));
});
