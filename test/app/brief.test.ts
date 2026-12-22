import type { Ctx } from '../../src/render/primitives.ts';
import { briefAction, createBriefController, rewardPanel, ticks, starGoals, goalText, rewardLine, bestLine } from '../../src/app/brief.ts';
import assert from 'node:assert/strict';
import { test } from 'node:test';
import { createCanvas } from '@napi-rs/canvas';
import { MISSIONS, missionById, expectedLoadout } from '../../src/core/data/missions.ts';
import { planCache, planFit } from '../../src/render/plan.ts';
import { STRINGS, tr } from '../../src/core/data/strings.ts';
import { DT } from '../../src/core/data/arsenal.ts';
import { createWorld, starMarks, stars } from '../../src/core/sim.ts';
import { readFileSync } from 'node:fs';
import { BACKUP_KEY, decodeSave, importText, migrate, newSave, SAVE_KEY, type Save, validate, recordMarks } from '../../src/app/save.ts';
import { memoryStorage, openProfile } from '../../src/platform/storage.ts';
import { clockText, numberText } from '../../src/app/format.ts';

test('brief: plan fits 500 by 560 for every mission', () => {
  assert.equal(MISSIONS.length, 20);
  for (const { id, size } of MISSIONS) {
    const { columns, scale, columnWidth, columnHeight, gap, left, top } = planFit(size, 500, 560);
    const span = columns * columnWidth + (columns - 1) * gap;
    assert.equal(columns, Math.ceil(size.h / 3200));
    assert.ok(scale > 0 && gap > 0);
    assert.equal(columnWidth, size.w * scale);
    assert.equal(columnHeight, Math.min(3200, size.h) * scale);
    assert.ok(left >= 0 && left + span <= 500, `mission ${id} horizontal bounds`);
    assert.ok(top >= 0 && top + columnHeight <= 560, `mission ${id} vertical bounds`);
    assert.ok(Math.abs(2 * left + span - 500) < 1e-8);
    assert.ok(Math.abs(2 * top + columnHeight - 560) < 1e-8);
  }
});

test('brief: plan cache draws once', () => {
  let made = 0;
  const labels: string[] = [];
  const cache = planCache((width, height) => {
    made++;
    const canvas = createCanvas(width, height);
    canvas.getContext('2d').fillText = (s) => { labels.push(s); };
    return canvas as unknown as HTMLCanvasElement;
  });
  assert.equal(made, 0);
  const mission = missionById(2);
  const first = cache.get(mission);
  assert.deepEqual([first.width, first.height], [500, 560]);
  assert.ok(labels.includes('1') && !labels.includes('500'), 'delivery stops without grid numbers');
  assert.notEqual(cache.get(missionById(10)), first);
  labels.length = 0;
  assert.equal(cache.get({ ...mission }), first);
  assert.deepEqual(labels, [], 'the existing plan was not redrawn');
  assert.equal(made, 2);
});

test('m1: brief star goals', () => {
  assert.deepEqual(starGoals(missionById(1)), [{ kind: 'win' }, { kind: 'kills', kills: 280 }, { kind: 'damage', maxDamage: 40 }]);
});

test('m2: brief star goals', () => {
  assert.deepEqual(starGoals(missionById(2)), [{ kind: 'win' }, { kind: 'time', seconds: 300 }, { kind: 'damage', maxDamage: 45 }]);
});

test('m3: brief star goals', () => {
  assert.deepEqual(starGoals(missionById(3)), [{ kind: 'win' }, { kind: 'time', seconds: 180 }, { kind: 'damage', maxDamage: 50 }]);
});

test('m4: brief star goals', () => {
  assert.deepEqual(starGoals(missionById(4)), [{ kind: 'win' }, { kind: 'time', seconds: 300 }, { kind: 'damage', maxDamage: 50 }]);
});

test('m5: brief star goals', () => {
  assert.deepEqual(starGoals(missionById(5)), [{ kind: 'win' }, { kind: 'kills', kills: 520 }, { kind: 'damage', maxDamage: 50 }]);
});

test('m6: brief star goals', () => {
  assert.deepEqual(starGoals(missionById(6)), [{ kind: 'win' }, { kind: 'kills', kills: 350 }, { kind: 'damage', maxDamage: 45 }]);
});

test('m7: brief star goals', () => {
  assert.deepEqual(starGoals(missionById(7)), [{ kind: 'win' }, { kind: 'kills', kills: 470 }, { kind: 'damage', maxDamage: 55 }]);
});

test('m8: brief star goals', () => {
  assert.deepEqual(starGoals(missionById(8)), [{ kind: 'win' }, { kind: 'kills', kills: 850 }, { kind: 'damage', maxDamage: 55 }]);
});

test('m9: brief star goals', () => {
  assert.deepEqual(starGoals(missionById(9)), [{ kind: 'win' }, { kind: 'time', seconds: 360 }, { kind: 'damage', maxDamage: 55 }]);
});

test('m10: brief star goals', () => {
  assert.deepEqual(starGoals(missionById(10)), [{ kind: 'win' }, { kind: 'time', seconds: 360 }, { kind: 'damage', maxDamage: 60 }]);
});

test('m11: brief star goals', () => {
  assert.deepEqual(starGoals(missionById(11)), [{ kind: 'win' }, { kind: 'kills', kills: 700 }, { kind: 'damage', maxDamage: 55 }]);
});

test('m12: brief star goals', () => {
  assert.deepEqual(starGoals(missionById(12)), [{ kind: 'win' }, { kind: 'time', seconds: 290 }, { kind: 'damage', maxDamage: 55 }]);
});

test('m13: brief star goals', () => {
  assert.deepEqual(starGoals(missionById(13)), [{ kind: 'win' }, { kind: 'time', seconds: 280 }, { kind: 'damage', maxDamage: 55 }]);
});

test('m14: brief star goals', () => {
  assert.deepEqual(starGoals(missionById(14)), [{ kind: 'win' }, { kind: 'time', seconds: 500 }, { kind: 'damage', maxDamage: 60 }]);
});

test('m15: brief star goals', () => {
  assert.deepEqual(starGoals(missionById(15)), [{ kind: 'win' }, { kind: 'kills', kills: 700 }, { kind: 'damage', maxDamage: 60 }]);
});

test('m16: brief star goals', () => {
  assert.deepEqual(starGoals(missionById(16)), [{ kind: 'win' }, { kind: 'kills', kills: 390 }, { kind: 'damage', maxDamage: 55 }]);
});

test('m17: brief star goals', () => {
  assert.deepEqual(starGoals(missionById(17)), [{ kind: 'win' }, { kind: 'time', seconds: 240 }, { kind: 'damage', maxDamage: 60 }]);
});

test('m18: brief star goals', () => {
  assert.deepEqual(starGoals(missionById(18)), [{ kind: 'win' }, { kind: 'kills', kills: 950 }, { kind: 'damage', maxDamage: 60 }]);
});

test('m19: brief star goals', () => {
  assert.deepEqual(starGoals(missionById(19)), [{ kind: 'win' }, { kind: 'time', seconds: 480 }, { kind: 'damage', maxDamage: 60 }]);
});

test('m20: brief star goals', () => {
  assert.deepEqual(starGoals(missionById(20)), [{ kind: 'win' }, { kind: 'time', seconds: 420 }, { kind: 'damage', maxDamage: 65 }]);
});

test('brief: strings exist in three languages', () => {
  for (const key of ['brief.star.kills', 'brief.star.time', 'brief.star.hp', 'brief.best.time', 'brief.best.kills', 'brief.earned']) {
    const row = STRINGS[key];
    assert.equal(row?.length, 3, key);
    assert.ok(row?.every(label => label.trim()), key);
  }
});

test('brief: star goal text for kills and time', () => {
  const t = tr(2);
  const labels = (id: number) => starGoals(missionById(id)).map(goal => goalText(goal, t));
  assert.deepEqual(labels(1), ['Win', 'Minimum kills 280', 'Damage limit 40']);
  assert.deepEqual(labels(2), ['Win', 'Time limit 5:00', 'Damage limit 45']);
  assert.equal(labels(3)[1], 'Time limit 3:00');
});

test('brief: star marks match the star count', () => {
  for (const id of [1, 2, 6]) {
    const w = createWorld(missionById(id), 1999, expectedLoadout(id));
    const fixed = w.m.objective.kind === 'hold' || w.m.objective.kind === 'survive';
    w.status = 'won';
    for (const quick of [false, true]) for (const healthy of [false, true]) {
      // The unused threshold is deliberately on the opposite side of par.
      w.tick = Math.round(w.m.par.seconds / DT) + Number(quick === fixed);
      w.stats.kills = w.m.par.kills - Number(quick !== fixed);
      w.stats.damageTaken = w.m.par.hpLoss + Number(!healthy);
      assert.deepEqual(starMarks(w), { win: true, quick, healthy });
      assert.equal(stars(w), 1 + Number(quick) + Number(healthy));
    }
    w.tick = 0;
    w.stats.kills = w.m.par.kills;
    for (const status of ['playing', 'choosing', 'lost'] as const) {
      w.status = status;
      assert.deepEqual(starMarks(w), { win: false, quick: false, healthy: false });
      assert.equal(stars(w), 0);
    }
  }
});

test('brief: old save loads with empty marks', () => {
  const now = '2026-01-02T03:04:05.000Z';
  const { marks, ...old } = { ...newSave(now), coins: 71, stars: { 1: 2, 2: 3, 22: 1 } };
  assert.deepEqual(marks, {});
  assert.notEqual(marks, newSave().marks);
  assert.match(readFileSync(new URL('../../docs/SAVE_FORMAT.md', import.meta.url), 'utf8'), /marks:/);
  const expected = { ...old, marks: {} };
  for (const raw of [old, { ...old, marks: null }, { ...old, marks: [] }, { ...old, marks: true }]) {
    assert.deepEqual(validate(raw, now).marks, {});
    assert.deepEqual(migrate(raw), expected);
    assert.deepEqual(decodeSave(JSON.stringify(raw)), { kind: 'ok', save: expected });
  }
  const good = { quick: true, healthy: false };
  const mixed = { ...old, marks: {
    1: good, 2: { quick: true }, 3: { quick: 1, healthy: false }, 4: null, '01': good, 0: good, '-2': good,
  } };
  const clean: Save = { ...old, marks: { 1: good } };
  assert.deepEqual(validate(mixed, now).marks, clean.marks);
  assert.deepEqual(importText(JSON.stringify(mixed), now), { kind: 'ok', save: clean });
  assert.deepEqual(migrate({ stars: old.stars, blood: false, lang: 1, v: 0 })?.marks, {});

  const store = memoryStorage();
  store.set(SAVE_KEY, JSON.stringify(mixed));
  store.set(BACKUP_KEY, JSON.stringify(newSave()));
  const first = openProfile(() => store), stale = openProfile(() => store);
  assert.deepEqual(first.save, clean);
  first.save.marks[2] = { quick: false, healthy: true };
  assert.equal(first.persist(), true);
  assert.equal(stale.persist(), false);
  assert.deepEqual(openProfile(() => store).save, first.save);
});

test('brief: marks are never forgotten', () => {
  const saved = newSave();
  saved.stars[2] = 2;
  const quick = { win: true, quick: true, healthy: false };
  const healthy = { win: true, quick: false, healthy: true };
  const lost = { win: false, quick: true, healthy: true };
  assert.equal(recordMarks(saved, 2, lost), saved);
  assert.equal(recordMarks(saved, 2, { ...quick, quick: false }), saved);
  for (const id of [0, -1, 1.5, NaN]) assert.equal(recordMarks(saved, id, quick), saved);

  const first = recordMarks(saved, 2, quick);
  assert.deepEqual(saved.marks, {});
  assert.equal(recordMarks(first, 2, lost), first);
  assert.equal(recordMarks(first, 2, quick), first);
  const second = recordMarks(first, 2, healthy);
  assert.deepEqual(first.marks, { 2: { quick: true, healthy: false } });
  assert.deepEqual(second, { ...saved, marks: { 2: { quick: true, healthy: true } } });
  assert.equal(recordMarks(second, 2, healthy), second);
  const other = recordMarks(second, 1, healthy);
  assert.deepEqual(other.marks, { 1: { quick: false, healthy: true }, 2: { quick: true, healthy: true } });
});

test('brief: app records marks', () => {
  const main = readFileSync(new URL('../../src/web/main.ts', import.meta.url), 'utf8');
  const result = main.search(/endMission\(earnings\.save, run, summary\.byKind\)/);
  assert.ok(result >= 0);
  const flush = main.indexOf('persist();', result);
  assert.ok(flush > result);
  assert.match(main.slice(result, flush), /settleMedals\(save, factsFromWorld\(world, medalTracker,/);
});

test('brief: reward or already earned', () => {
  const t = tr(2);
  assert.equal(rewardLine(missionById(1), 0, t), 'LMG');
  assert.equal(rewardLine(missionById(8), 0, t), 'Bulletproof Jacket');
  assert.equal(rewardLine(missionById(4), 0, t), 'Saathi');
  assert.equal(rewardLine(missionById(9), 0, t), 'LMG Saathi · Medic Saathi');
  assert.equal(rewardLine(missionById(10), 0, t), 'Endless Mode');
  assert.equal(rewardLine(missionById(11), 0, t), '400 Coins');
  assert.equal(rewardLine(missionById(9), 1, t), 'Reward already earned');
});

test('brief: best time or kills by kind', () => {
  const t = tr(2);
  const empty = newSave();
  const save = { ...empty, stars: { 1: 3, 2: 1 }, best: {
    1: { seconds: 180, kills: 1234 }, 2: { seconds: 183.8, kills: 650 }, 6: { seconds: 210, kills: 360 },
  } };
  assert.equal(bestLine(missionById(1), save, t), 'Most kills 1,234');
  assert.equal(bestLine(missionById(2), save, t), 'Best time 3:03');
  assert.equal(bestLine(missionById(6), save, t), 'Most kills 360');
  assert.equal(bestLine(missionById(1), empty, t), null);

  const loss = { ...empty, best: { 1: { seconds: 0, kills: 30 }, 2: { seconds: 0, kills: 10 } } };
  assert.equal(bestLine(missionById(1), loss, t), null);
  assert.equal(bestLine(missionById(2), { ...loss, stars: { 2: 1 } }, t), null);
});

function briefCanvas() {
  return createCanvas(720, 1280).getContext('2d') as unknown as Ctx;
}

test('brief: controller fills name and text', () => {
  let reads = 0;
  const controller = createBriefController({
    plans: planCache((w,h) => createCanvas(w, h) as unknown as HTMLCanvasElement),
    selected: () => 2, getSave: () => { reads++; return newSave(); }, t: k => k,
  });
  controller.enter();
  const c = briefCanvas();
  const lines: string[] = [];
  c.fillText = key => { lines.push(key); };
  controller.draw(c);
  assert.ok(lines.includes('m2.name') && lines.includes('m2.brief'));
  assert.equal(controller.id, 2);
  assert.equal(reads, 1);
});

test('brief: plan drawn in panel', () => {
  const sheet = createCanvas(500, 560) as unknown as HTMLCanvasElement;
  const controller = createBriefController({
    selected: () => 6, getSave: newSave, t: tr(2), plans: { get(m) {
      assert.equal(m.id, 6);
      return sheet;
    } },
  });
  controller.enter();
  const c = briefCanvas();
  let draws = 0;
  c.drawImage = (image, x, y) => {
    assert.equal(image, sheet);
    assert.deepEqual([x, y], [110, 130]);
    draws++;
  };
  controller.draw(c);
  assert.equal(draws, 1);
});

test('brief: ticks follow stars and marks', () => {
  const save = newSave();
  assert.deepEqual(ticks(save, 5), [false, false, false]);
  save.stars[5] = 1;
  assert.deepEqual(ticks(save, 5), [true, false, false]);
  save.stars[5] = 2;
  save.marks[5] = { quick: false, healthy: true };
  assert.deepEqual(ticks(save, 5), [true, false, true]);
  save.marks[5].quick = true;
  assert.deepEqual(ticks(save, 5), [true, true, true]);
  assert.equal(save.stars[5], 2);
});

test('brief: reward panel lines', () => {
  const save = newSave();
  const m = missionById(1);
  const english = tr(2);
  assert.deepEqual(rewardPanel(m, save, english), [rewardLine(m, 0, english)]);
  save.stars[1] = 1;
  save.best[1] = { kills: 124, seconds: 180 };
  assert.deepEqual(rewardPanel(m, save, english), [english('brief.earned'), english('brief.best.kills') + ' 124']);
});

test('brief: play and back give actions', () => {
  assert.deepEqual(briefAction('menu.play', 11), { kind: 'start', mission: 11 });
  for (const key of ['menu.back', 'GoBack', 'Escape']) assert.deepEqual(briefAction(key, 11), { kind: 'back' });
  assert.equal(briefAction('m11.name', 11), null);
  const controller = createBriefController({ selected: () => 11, getSave: newSave, t: tr(2) });
  controller.enter();
  assert.deepEqual(controller.action('menu.play'), { kind: 'push', id: 'hud' });
  assert.deepEqual(controller.action('menu.back'), { kind: 'pop' });
});

test('brief: every mission has three clear goals', () => {
  assert.equal(MISSIONS.length, 20);
  for (const mission of MISSIONS) {
    const fixedClock = mission.objective.kind === 'survive' || mission.objective.kind === 'hold';
    const key = fixedClock ? 'brief.star.kills' : 'brief.star.time';
    const target = fixedClock ? numberText(mission.par.kills) : clockText(mission.par.seconds);
    const goals = starGoals(mission);
    for (const lang of [0, 1, 2] as const) {
      const t = tr(lang);
      const lines = goals.map(goal => goalText(goal, t));
      const description = `mission ${mission.id}, language ${lang}`;
      assert.deepEqual(lines, [t('star.win'), `${t(key)} ${target}`, `${t('brief.star.hp')} ${mission.par.hpLoss}`], description);
      for (const line of lines) {
        assert.ok(line.trim().length > 0, description);
        assert.doesNotMatch(line, /^(?:brief|star)\.|\bundefined\b/, description);
      }
    }
  }
});

test('brief scout: the selected location opens without a map allocation and can fall back mid-shot', () => {
  let show = true, made = 0, left = 0;
  const c = briefCanvas();
  const controller = createBriefController({
    selected: () => 6, getSave: newSave, t: tr(2),
    plans: planCache((w,h) => { made++; return createCanvas(w,h) as unknown as HTMLCanvasElement; }),
    survey(ctx,m,area,now) {
      assert.equal(ctx,c);
      assert.equal(m.id,6);
      assert.deepEqual(area,{x:40,y:130,w:640,h:560});
      assert.ok(now>=12);
      return show;
    },
    dismiss() { left++; },
  });
  controller.enter();
  controller.draw(c,12);
  assert.equal(made,0);
  show = false;
  controller.draw(c,20);
  controller.draw(c,30);
  assert.equal(made,1);
  controller.leave();
  assert.equal(left,1);
});

test('brief toggle: map and 3D share one large touch target above the text and actions', () => {
  const c = briefCanvas(), frames: number[] = [];
  let live = true, made = 0;
  const ctl = createBriefController({
    selected: () => 4, getSave:newSave, t:tr(1),
    plans:planCache((w,h) => { made++; return createCanvas(w,h) as unknown as HTMLCanvasElement; }),
    survey(_c,_m,_bounds,t) { frames.push(t); return live; },
  });
  ctl.enter();
  assert.equal(ctl.switchPanel(600,625),false);
  ctl.draw(c,12);
  assert.equal(ctl.switchPanel(530,1175),false);
  assert.equal(ctl.switchPanel(312,762),false);
  assert.equal(ctl.switchPanel(618,620),true);
  ctl.draw(c,16);
  assert.equal(made,1);
  assert.deepEqual(frames,[12]);
  assert.equal(ctl.switchPanel(661,640),true);
  ctl.draw(c,56);
  assert.deepEqual(frames,[12,56]);
  assert.equal(ctl.switchPanel(340,245),true);
  ctl.draw(c,75);
  assert.equal(made,1);
  ctl.leave();
  assert.equal(ctl.switchPanel(340,245),false);
  ctl.enter();
  live = false;
  ctl.draw(c,88);
  assert.deepEqual(frames,[12,56,88]);
  assert.equal(ctl.switchPanel(340,245),false);
});
