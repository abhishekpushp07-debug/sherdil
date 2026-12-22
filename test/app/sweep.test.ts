import assert from 'node:assert/strict';
import test from 'node:test';
import { botWith } from '../../src/core/bot.ts';
import { cardOdds, neverOffered } from '../../tools/card-odds.ts';
import { sameRows, spread, failures, parseArgs, diffRows, formatTable, fromJson, toJson, runRow, summarise } from '../../tools/sweep-lib.ts';

test('sweep summary: three known runs give the right medians', () => {
  const results = [
    { won: true, seconds: 120, kills: 3, level: 8 },
    { won: false, seconds: 9, kills: 40, level: 2 },
    { won: true, seconds: 30, kills: 25, level: 6 },
  ];
  assert.deepEqual(summarise(7, results), {
    id: 7, taste: 'saathi', wins: 2, seeds: 3, seconds: 30, kills: 25, level: 6, pace: 60 / 9,
  });
  assert.equal(summarise(7, results.slice(0, 2)).seconds, 120);
});

test('sweep pace: level 7 after 180 seconds is 2 per minute', () => {
  const run = { won: false, seconds: 180, kills: 0, level: 7 };
  assert.equal(summarise(1, [run]).pace, 2);
  assert.equal(summarise(1, [{ ...run, seconds: 0 }]).pace, 0);
  assert.equal(summarise(1, [run, { ...run, level: 5, seconds: 60 }, { ...run, level: 4, seconds: 1 }]).pace, 4);
});

test('sweep run: the same seeds give the same row twice', () => {
  const first = runRow(1, 1);
  assert.deepEqual(first, runRow(1, 1));
  assert.equal(first.id, 1);
  assert.equal(first.seeds, 1);
  assert.ok(first.seconds > 0);
});

test('sweep table: a row prints id, name and wins over seeds', () => {
  const row = summarise(1, [{ won: true, seconds: 113, kills: 5, level: 2 }]);
  const other = { ...row, id: 2, wins: 0, kills: 1100 };
  const [heading, first, second] = formatTable([row, other]).split('\n');
  assert.match(heading!, /ID\s+Mission\s+Wins\s+Seconds\s+Kills\s+Level\s+Pace/);
  assert.match(first!, /1\s+Chowki Bachao\s+1\/1\s+113\s+5\s+2\s+0\.53$/);
  assert.equal(first!.indexOf('1/1'), second!.indexOf('0/1'));
  assert.equal(first!.length, second!.length);
});

test('sweep file: a saved table reads back equal', () => {
  const rows = [summarise(1, [{ won: true, seconds: 70, kills: 28, level: 4 }])];
  const serialized = toJson(rows, 1);
  assert.deepEqual(fromJson(serialized), { kind: 'ok', rows, seeds: 1 });
  assert.equal(fromJson('not JSON').kind, 'bad');
  assert.equal(fromJson(serialized.replace('"version": 1', '"version": 2')).kind, 'bad');
  assert.equal(fromJson(toJson([rows[0]!, rows[0]!], 1)).kind, 'bad');
  assert.equal(fromJson(toJson([{ ...rows[0]!, wins: 4 }], 1)).kind, 'bad');
});

test('sweep diff: time from 100 to 130 shows plus 30 percent', () => {
  const old = summarise(1, [{ won: true, seconds: 100, kills: 0, level: 1 }]);
  const next = { ...old, wins: 0, seconds: 130, pace: 1 };
  const [change, added] = diffRows([old], [next, { ...next, id: 2 }]);
  assert.deepEqual(change, { kind: 'diff', id: 1, before: old, after: next,
    wins: -1, secondsPercent: 30, pacePercent: null });
  assert.deepEqual(added, { kind: 'new', id: 2 });
});

test('sweep args: save is off unless --save is given', () => {
  assert.deepEqual(parseArgs([]), { seeds: 10, second: 4, save: false, force: false });
  assert.deepEqual(parseArgs(['--seeds', '1', '--save']), { seeds: 1, second: 4, save: true, force: false });
  assert.deepEqual(parseArgs(['--force-save']), { seeds: 10, second: 4, save: false, force: true });
  assert.throws(() => parseArgs(['--seeds', '0']), /positive integer/);
  assert.throws(() => parseArgs(['--seeds']), /positive integer/);
  assert.throws(() => parseArgs(['--saev']), /Unknown option/);
});

test('sweep rule wins: 2 of 10 fails and 3 of 10 passes', () => {
  const row = { ...summarise(1, []), seeds: 10, wins: 2 };
  const previous = { ...row, wins: 8 };
  const passing = { ...row, id: 2, wins: 3 };
  assert.deepEqual(failures([row, passing], diffRows([previous], [row, passing])), [
    { id: 1, kind: 'wins', before: .8, after: .2, limit: .3 },
  ]);
});

test('sweep rule time: 25 percent passes and 26 percent fails', () => {
  const row = { ...summarise(1, []), seeds: 10, wins: 6, seconds: 100 };
  for (const seconds of [125, 75]) {
    const changed = { ...row, seconds };
    assert.deepEqual(failures([changed], diffRows([row], [changed])), []);
  }
  for (const seconds of [126, 74]) {
    const changed = { ...row, seconds };
    assert.deepEqual(failures([changed], diffRows([row], [changed])),
      [{ id: 1, kind: 'time', before: 100, after: seconds, limit: 25 }]);
    assert.deepEqual(failures([changed], diffRows([{ ...row, seeds: 8 }], [changed])), []);
    assert.deepEqual(failures([changed], diffRows([{ ...row, seconds: 0 }], [changed])), []);
    assert.deepEqual(failures([changed], diffRows([], [changed])), []);
  }
});

test('sweep rule pace: 20 percent passes and 21 percent fails', () => {
  const row = { ...summarise(1, []), seeds: 10, wins: 6, pace: .8 };
  for (const pace of [.96, .64]) {
    const changed = { ...row, pace };
    assert.deepEqual(failures([changed], diffRows([row], [changed])), []);
  }
  for (const pace of [.968, .632]) {
    const changed = { ...row, pace };
    assert.deepEqual(failures([changed], diffRows([row], [changed])),
      [{ id: 1, kind: 'pace', before: .8, after: pace, limit: 20 }]);
    assert.deepEqual(failures([changed], diffRows([{ ...row, seeds: 9 }], [changed])), []);
    assert.deepEqual(failures([changed], diffRows([{ ...row, pace: 0 }], [changed])), []);
    assert.deepEqual(failures([changed], diffRows([], [changed])), []);
  }
  const roundedToBoundary = { ...row, pace: .96001 };
  assert.equal(failures([roundedToBoundary], diffRows([row], [roundedToBoundary])).length, 1);
});

test('sweep second: rows are tagged with their taste', () => {
  const normal = { ...summarise(1, [{ won: true, seconds: 100, kills: 2, level: 1 }]), wins: 1 };
  const alternate = runRow(1, 1, botWith('weapons'), 'weapons');
  assert.equal(normal.taste, 'saathi');
  assert.equal(alternate.taste, 'weapons');
  assert.equal(alternate.seeds, 1);
  assert.equal(parseArgs([]).second, 4);
  assert.equal(parseArgs(['--second', '0']).second, 0);
  assert.throws(() => parseArgs(['--second', '-1']), /nonnegative integer/);
  assert.deepEqual(fromJson(toJson([normal, alternate], 1)), { kind: 'ok', rows: [normal], seeds: 1 });
  const legacy = toJson([normal], 1).replace(/,\n\s+"taste": "saathi"/, '').replace(/"taste": "saathi",\n\s+/, '');
  assert.deepEqual(fromJson(legacy), { kind: 'ok', rows: [normal], seeds: 1 });
  assert.deepEqual(diffRows([normal], [alternate]), [{ kind: 'new', id: 1 }]);
});

test('sweep spread: the difference is weapons minus saathi', () => {
  const primary = { ...summarise(1, []), seeds: 10, wins: 5, seconds: 100 };
  const second = { ...primary, taste: 'weapons' as const, seeds: 4, wins: 3, seconds: 80 };
  assert.deepEqual(spread([second, { ...primary, id: 2 }, primary]),
    [{ id: 1, winShare: .25, seconds: -20, marked: false }]);
  assert.equal(spread([primary, { ...second, wins: 0 }])[0]?.marked, true);
  assert.equal(spread([{ ...primary, wins: 2 }, { ...second, wins: 2 }])[0]?.marked, false);
});

test('card odds: the same seed gives the same counts', () => {
  const shares = cardOdds(10, 250, 1999);
  assert.deepEqual(shares, cardOdds(10, 250, 1999));
  assert.ok(Object.keys(shares).length > 3);
  for (const share of Object.values(shares)) assert.ok(share >= 0 && share <= 1);
  assert.deepEqual(cardOdds(1, 4), { 'weapon:insas': 1, heal: 1 });
  assert.throws(() => cardOdds(1, 0), /positive integer/);
});

test('card never: a card with zero share is listed', () => {
  const loadout = { weapons: ['insas', 'sniper'], passives: ['helmet', 'jacket'], saathi: ['rifle', 'medic'] } as const;
  const first = {
    eligible: ['weapon:insas', 'passive:helmet', 'saathi:rifle'] as const,
    shares: { 'weapon:insas': .7, 'passive:helmet': 0 },
  };
  const later = {
    eligible: ['passive:helmet', 'saathi:rifle'] as const,
    shares: { 'saathi:rifle': .3 },
  };
  assert.deepEqual(neverOffered(loadout, [first, later]), ['passive:helmet']);
  assert.deepEqual(neverOffered(loadout, [first, { ...later, shares: { ...later.shares, 'passive:helmet': .2 } }]), []);
});

test('sweep same: identical row lists compare equal', () => {
  const a = summarise(12,[]);
  const b = summarise(12,[],'weapons');
  const c = summarise(1,[]);
  const rows = [a,b,c];
  assert.ok(sameRows(rows,[c,b,{...a}]));
  assert.deepEqual(rows,[a,b,c]);
  assert.ok(!sameRows(rows,[a,b]));
  assert.ok(!sameRows(rows,[a,c,{...b, pace: .001}]));
  assert.ok(!sameRows(rows,[a,c,a]));
  assert.throws(() => parseArgs(['--verify','--force-save']),/read-only/);
});
