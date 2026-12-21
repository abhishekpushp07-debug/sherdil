import { createControls, moveStick, movement, releaseStick, setMovementKey, startStick, toView } from '../app/controls.ts';
import { fitMap, mapMarkers } from '../app/map.ts';
import { getBriefing, type MissionBrief } from '../app/briefing.ts';
import { summarize, type ResultSummary } from '../app/summary.ts';
import { equipmentFor, newUnlocks, type Unlocks } from '../app/unlocks.ts';
import { recordResult, unlocked, wonIds } from '../app/progress.ts';
import { DT, VIEW } from '../core/data/arsenal.ts';
import { ENDLESS, MISSIONS, missionById } from '../core/data/missions.ts';
import { LANG_NAMES, tr, type Lang } from '../core/data/strings.ts';
import { createWorld, step } from '../core/sim.ts';
import type { Choice, Input, World } from '../core/types.ts';
import { PAL, box, drawWorld, fxNew, fxStep, text, type Ctx, type Fx } from '../render/draw.ts';
import { drawLesson } from '../render/training.ts';
import { drawLegend, drawPin, drawTerrain } from '../render/map.ts';
import { drawConditions, drawIntel } from '../render/briefing.ts';
import { chapter, missionTile } from '../render/missions.ts';
import { drawCover, GOLD, NIGHT, PAPER } from '../render/cover.ts';
import { STILL_KEYS, drawStill } from '../render/stills.ts';
import { backPage, drawJournal, type Journal } from './journal.ts';
import { play, playEvents, setSound } from './audio.ts';

import { openProfile } from '../platform/storage.ts';
const lessons = ['tut.move', 'tut.josh', 'tut.cover', 'tut.red'] as const;
type BriefScreen = { at: 'brief'; info: MissionBrief; from: Journal | { at: 'missions' } };
type Guide = { at: 'guide'; page: number; from: BriefScreen | { at: 'paused' } };
type ResultScreen = { at: 'result'; summary: ResultSummary; unlocked: Unlocks };
type Screen =
  | { at: 'title' } | { at: 'story'; line: number } | { at: 'missions' }
  | BriefScreen | Guide | Journal
  | { at: 'play' } | { at: 'paused' } | ResultScreen;

const profile = openProfile(() => localStorage);
const { save, persist } = profile;
setSound(save.sound);
function syncLanguage(): void {
  document.documentElement.lang = ['hi-Latn', 'hi', 'en'][save.lang]!;
}
syncLanguage();
const L = (key: string): string => tr(save.lang)(key);
function clock(seconds: number): string {
  return `${Math.floor(seconds / 60)}:${String(Math.floor(seconds % 60)).padStart(2, '0')}`;
}

const canvas = document.getElementById('game') as HTMLCanvasElement;
const c = canvas.getContext('2d') as Ctx;
let screen: Screen = { at: 'title' };
let world: World | null = null;
let fx: Fx = fxNew(save.blood);
let controls = createControls();
let pick = -1;
let guidePending = false;

function resetInput(): void {
  const id = controls.stick?.pointerId;
  if (id !== undefined && canvas.hasPointerCapture(id)) canvas.releasePointerCapture(id);
  controls = createControls();
  pick = -1;
  focus = -1;
}

function finishIntro(): void {
  if (!save.seen.includes('story.intro')) {
    save.seen.push('story.intro');
    persist();
  }
  screen = { at: 'missions' };
}

function pause(): void {
  if (screen.at !== 'play') return;
  resetInput();
  acc = 0;
  screen = { at: 'paused' };
  buttons = [];
  invalidate();
}
function resume(): void {
  resetInput();
  prev = performance.now();
  screen = { at: 'play' };
  buttons = [];
  invalidate();
}
function objectiveLines(o: MissionBrief['objective']): string[] {
  const label = L('brief.' + o.kind);
  switch (o.kind) {
    case 'survive': return [label + '  ' + clock(o.seconds)];
    case 'deliver': return [label + '  × ' + o.stopCount, L('brief.dropTime') + '  ' + clock(o.holdSeconds)];
    case 'rescue': return [label + '  × ' + o.casualtyCount, L('brief.liftTime') + '  ' + clock(o.liftSeconds)];
    case 'hold': return [label + '  ' + clock(o.seconds), L('brief.leaks').replace('{n}', String(o.failAtLeaks))];
    case 'destroy': return [label + '  × ' + o.targetCount];
    case 'boss':
    case 'climb': return [label];
    case 'endless': return [L('menu.endless')];
  }
}

function leaveJournal(journal: Journal): Screen {
  const page = backPage(journal.page);
  return page ? { ...journal, page } : { at: 'title' };
}

function preview(id: number, from: BriefScreen['from'] = { at: 'missions' }): void {
  const info = getBriefing(save, id);
  if (info) screen = { at: 'brief', info, from };
}

function start(id: number): void {
  resetInput();
  acc = 0;
  prev = performance.now();
  world = createWorld(missionById(id), (Date.now() % 1e9) | 0, equipmentFor(save));
  fx = fxNew(save.blood);
  screen = { at: 'play' };
  buttons = [];
  invalidate();
}

type Btn = { x: number; y: number; w: number; h: number; go: () => void };
let buttons: Btn[] = [];
let focus = -1;
function activate(btn: Btn): void {
  focus = -1;
  buttons = [];
  play('pickup');
  btn.go();
  invalidate();
}

function menuKey(e: KeyboardEvent): boolean {
  if (!buttons.length || (screen.at === 'play' && world?.status !== 'choosing')) return false;
  const first = screen.at === 'story' ? 2 : 0;
  if (e.key === 'Enter' || e.key === ' ') {
    const target = buttons[focus < 0 ? first : focus];
    if (target) activate(target);
  } else if (e.key === 'Tab' || e.key.startsWith('Arrow')) {
    const backwards = e.key === 'ArrowLeft' || e.key === 'ArrowUp' || (e.key === 'Tab' && e.shiftKey);
    focus = focus < 0 ? first : (focus + (backwards ? -1 : 1) + buttons.length) % buttons.length;
  } else return false;
  invalidate();
  e.preventDefault();
  return true;
}

function button(label: string, x: number, y: number, w: number, h: number, go: () => void, color: string = PAL.olive): void {
  box(c, x, y, w, h, color, PAL.ink, 14);
  text(c, label, x + w / 2, y + h / 2, 26, PAL.white, 'center', true);
  buttons.push({ x, y, w, h, go });
}
function setting(x: number, name: string, value: string, go: () => void): void {
  box(c, x, 1100, 204, 100, '#193443', '#31505f', 12);
  text(c, name, x + 102, 1130, 22, '#c5d5db', 'center');
  text(c, value, x + 102, 1170, 26, PAPER, 'center', true);
  buttons.push({ x, y: 1100, w: 204, h: 100, go });
}
function wrap(s: string, x: number, y: number, width: number, size: number, color: string): number {
  c.font = `500 ${size}px system-ui, sans-serif`;
  let lineText = '';
  let yy = y;
  for (const word of s.split(' ')) {
    if (c.measureText(`${lineText} ${word}`).width > width && lineText) { text(c, lineText, x, yy, size, color, 'center'); lineText = word; yy += size * 1.45; }
    else lineText = lineText ? `${lineText} ${word}` : word;
  }
  text(c, lineText, x, yy, size, color, 'center');
  return yy + size * 1.45;
}
const cardText = (ch: Choice): [string, string] => {
  switch (ch.kind) {
    case 'weapon': return [L(`card.${ch.id}`), ch.toLevel === 1 ? L('card.new') : `Lv ${ch.toLevel}`];
    case 'passive': return [L(`card.${ch.id}`), `Lv ${ch.toLevel}`];
    case 'saathi': return ch.add ? [L(`card.saathi.${ch.add}`), L('card.new')] : [L('card.saathi.up'), `Lv ${ch.toLevel}`];
    case 'heal': return [L('card.heal'), '+25'];
  }
};

function drawGuide(guide: Guide): void {
  const { page, from } = guide;
  const lesson = lessons[page]!;
  const last = page === lessons.length - 1;
  box(c, 0, 0, VIEW.w, VIEW.h, NIGHT);
  text(c, L('guide.open'), 360, 79, 26, GOLD, 'center', true);
  text(c, L(lesson.replace('tut.', 'guide.')), 360, 168, 47, PAPER, 'center', true);
  c.save();
  c.translate(50, 265);
  drawLesson(c, lesson);
  c.restore();
  wrap(L(lesson), 360, 714, 580, 31, PAPER);
  text(c, L(lesson.replace('tut.', 'keys.')), 360, 918, 24, '#adc8d6', 'center');
  text(c, (page + 1) + ' / ' + lessons.length, 360, 1014, 26, GOLD, 'center', true);
  button(L(last ? 'guide.done' : 'guide.next'), 325, 1100, 345, 104, () => {
    if (last && !save.seen.includes('guide.basic')) {
      save.seen.push('guide.basic');
      if (from.at === 'paused') guidePending = true;
      else persist();
    }
    screen = last ? from : { ...guide, page: page + 1 };
  });
  button(L('menu.back'), 50, 1100, 240, 104, () => {
    screen = page ? { ...guide, page: page - 1 } : from;
  }, '#294558');
}

function missionStatus(w: World): string {
  const elapsed = w.tick * DT;
  if (w.m.id === ENDLESS.id) return L('pause.elapsed') + '  ' + clock(elapsed);
  const o = w.m.objective;
  switch (o.kind) {
    case 'survive': return L('pause.remaining') + '  ' + clock(Math.ceil(o.seconds - elapsed));
    case 'deliver': return L('brief.deliver') + '  ' + w.goal.step + ' / ' + o.stops.length;
    case 'hold': return L('goal.hold') + ' ' + w.goal.leaks + ' / ' + o.maxLeaks;
    case 'rescue': return w.p.carrying ? L('pause.return')
      : L('brief.rescue') + '  ' + Math.floor(w.goal.step / 2) + ' / ' + o.casualties.length;
    case 'climb': return L('goal.climb') + ' ' + Math.ceil((w.p.pos.y - o.summitY) / 10) + ' m';
    case 'destroy': return L('goal.destroy') + ' ' + w.enemies.filter(e => e.target && e.hp > 0).length;
    case 'boss': return L('brief.boss');
  }
}

function draw(): void {
  buttons = [];
  if ((screen.at === 'play' || screen.at === 'paused') && world) {
    drawWorld(c, world, fx, L);
    if (screen.at === 'paused') {
      box(c, 0, 0, VIEW.w, VIEW.h, '#071522d9');
      text(c, L('pause.title'), 360, 220, 54, PAPER, 'center', true);
      text(c, L(`m${world.m.id}.name`), 360, 303, 33, GOLD, 'center', true);
      wrap(L(`m${world.m.id}.brief`), 360, 380, 605, 25, PAPER);
      text(c, missionStatus(world), 360, 534, 26, GOLD, 'center', true);
      button(L('pause.resume'), 110, 604, 500, 108, resume);
      button(L('pause.exit'), 110, 752, 500, 96, () => {
        world = null;
        if (guidePending) { persist(); guidePending = false; }
        screen = { at: 'missions' };
      }, '#34495e');
      button(L('guide.open'), 110, 884, 500, 96, () => {
        screen = { at: 'guide', page: 0, from: { at: 'paused' } };
      }, '#294558');
      return;
    }
    if (world.status === 'playing') {
      box(c, 598, 106, 98, 90, '#0b1d29dc', undefined, 16);
      for (const x of [629, 654]) box(c, x, 132, 11, 38, PAPER, undefined, 2);
      buttons.push({ x: 598, y: 106, w: 98, h: 90, go: pause });
    }
    if (controls.stick) {
      const { origin, handle } = controls.stick;
      box(c, origin.x - 70, origin.y - 70, 140, 140, 'rgba(255,255,255,0.25)', PAL.white, 70);
      box(c, handle.x - 30, handle.y - 30, 60, 60, PAL.white, undefined, 30);
    }
    if (world.status === 'choosing') {
      box(c, 0, 0, VIEW.w, VIEW.h, 'rgba(10,16,24,0.72)');
      text(c, L('card.title'), 360, 300, 40, PAL.white, 'center', true);
      world.choices.forEach((ch, i) => {
        const [body, tag] = cardText(ch);
        const y = 400 + i * 220;
        box(c, 60, y, 600, 190, '#f4f1e8', PAL.josh, 18);
        box(c, 480, y + 20, 150, 44, tag === L('card.new') ? PAL.red : PAL.olive, undefined, 10);
        text(c, tag, 555, y + 42, 22, PAL.white, 'center', true);
        wrap(body, 360, y + 110, 520, 26, PAL.ink);
        buttons.push({ x: 60, y, w: 600, h: 190, go: () => { pick = i; } });
      });
    }
    return;
  }
  box(c, 0, 0, VIEW.w, VIEW.h, '#1c2733');
  if (screen.at === 'title') {
    drawCover(c, L('app.title'), L('app.operation'));
    wrap(L('app.tribute'), 360, 768, 604, 26, PAPER);
    wrap(L('app.fiction'), 360, 883, 600, 21, '#acc0cc');
    const returning = save.seen.includes('story.intro') || save.totals.runs > 0 || wonIds(save).length > 0;
    const width = returning ? 272 : 418;
    const story = (): void => { screen = { at: 'story', line: 1 }; };
    box(c, 36, 963, width, 104, GOLD, undefined, 12);
    text(c, L(returning ? 'menu.missions' : 'menu.play'), 36 + width / 2, 1015, 36, NIGHT, 'center', true);
    buttons.push({ x: 36, y: 963, w: width, h: 104, go: returning ? () => { screen = { at: 'missions' }; } : story });
    button(L('records.title'), 52 + width, 963, returning ? 176 : 214, 104, () => {
      screen = { at: 'records', page: 'overview' };
    }, '#264557');
    if (returning) button(L('menu.story'), 516, 963, 168, 104, story, '#264557');
    setting(36, L('settings.lang'), LANG_NAMES[save.lang], () => {
      save.lang = ((save.lang + 1) % 3) as Lang; syncLanguage(); persist();
    });
    setting(258, L('settings.sound'), L(save.sound ? 'settings.on' : 'settings.off'), () => {
      save.sound = !save.sound; setSound(save.sound); persist();
    });
    setting(480, L('settings.blood'), L(save.blood ? 'settings.on' : 'settings.off'), () => {
      save.blood = !save.blood; persist();
    });
    if (profile.status !== 'ok') text(c, L(`save.${profile.status}`), 360, 1240, 23, GOLD, 'center');
  } else if (screen.at === 'records') {
    const journal = screen;
    drawJournal(c, save, journal.page, L, button,
      page => { screen = { ...journal, page }; },
      () => { screen = leaveJournal(journal); },
      (id, rect) => buttons.push({ ...rect, go: () => preview(id, journal) }));
  } else if (screen.at === 'story') {
    const n = screen.line;
    button(L('menu.back'), 40, 30, 178, 90, () => {
      screen = n === 1 ? { at: 'title' } : { at: 'story', line: n - 1 };
    }, '#294558');
    button(L('menu.skip'), 502, 30, 178, 90, finishIntro, '#294558');
    const key = STILL_KEYS[n - 1];
    if (key) { c.save(); c.translate(40, 150); drawStill(c, key); c.restore(); }
    wrap(L(`story.${n}`), 360, 760, 600, 30, PAL.white);
    text(c, `${n} / 6`, 360, 1000, 20, '#8fa1b3', 'center');
    button(n < 6 ? '›' : L('menu.missions'), 210, 1060, 300, 90, n < 6 ? () => { screen = { at: 'story', line: n + 1 }; } : finishIntro);
  } else if (screen.at === 'missions') {
    box(c, 0, 0, VIEW.w, VIEW.h, NIGHT);
    const chapterStars = (part: number): number => MISSIONS.reduce((sum, m) =>
      sum + (m.part === part ? save.stars[m.id] ?? 0 : 0), 0);
    chapter(c, L('menu.part1'), 42, chapterStars(1));
    chapter(c, L('menu.part2'), 611, chapterStars(2));
    for (const m of MISSIONS) {
      const open = unlocked(save, m.id);
      const tile = missionTile(c, m.id, L(`m${m.id}.name`), L('menu.locked'), open ? save.stars[m.id] ?? 0 : null);
      if (open) buttons.push({ ...tile, go: () => preview(m.id) });
    }
    button(L('menu.back'), 28, 1164, 240, 90, () => { screen = { at: 'title' }; }, '#294558');
    if (unlocked(save, ENDLESS.id)) {
      button(L('menu.endless'), 286, 1164, 406, 90, () => preview(ENDLESS.id), '#935020');
    } else {
      text(c, L('menu.endless'), 490, 1186, 25, '#adc3ce', 'center', true);
      text(c, L('menu.endlessLock'), 490, 1226, 20, '#a1bac8', 'center');
    }
  } else if (screen.at === 'guide') {
    drawGuide(screen);
  } else if (screen.at === 'brief') {
    const briefing = screen;
    const { mission } = screen.info;
    box(c, 0, 0, VIEW.w, VIEW.h, NIGHT);
    const marker = mission.id === ENDLESS.id ? L('app.operation') : L('brief.mission') + ' ' + String(mission.id).padStart(2, '0');
    text(c, marker, 40, 60, 25, GOLD, 'left', true);
    text(c, L(`m${mission.id}.name`), 360, 130, 46, PAPER, 'center', true);
    wrap(L(`m${mission.id}.brief`), 360, 210, 632, 25, '#c5d7df');
    const map = fitMap(mission.size, { x: 56, y: 351, w: 232, h: 344 });
    if (map) {
      drawTerrain(c, mission, map);
      const markers = mapMarkers(mission);
      drawLegend(c, L('map.start'), markers.length > 1 ? L('map.goal') : null);
      for (const marker of markers.reverse()) {
        drawPin(c, map.project(marker.pos), marker.kind === 'start',
          marker.kind === 'delivery' ? marker.order : undefined);
      }
    }
    drawIntel(c, L('brief.objective'), objectiveLines(screen.info.objective),
      L('brief.hazards'), screen.info.hazards.map(key => L('hazard.' + key)));
    const info = screen.info;
    if (info.kind === 'mission') {
      const [, bonus, damage] = info.starCriteria;
      drawConditions(c, [
        L('brief.win'),
        bonus.kind === 'time' ? L('brief.time') + ' ≤ ' + clock(bonus.seconds) : L('brief.kills') + ' ≥ ' + bonus.kills,
        L('brief.damage') + ' ≤ ' + damage.maxDamage,
      ]);
      const earned = '★'.repeat(info.stars) + '☆'.repeat(3 - info.stars);
      text(c, earned, 360, 1009, 40, GOLD, 'center');
      if (info.best) {
        const best = [L('result.best'), info.best.seconds ? clock(info.best.seconds) : '',
          L('brief.kills') + ' ' + info.best.kills].filter(Boolean);
        text(c, best.join('  ·  '), 360, 1067, 24, PAPER, 'center');
      }
    } else {
      drawConditions(c, [L('brief.endless')]);
      if (info.endlessBest) text(c, L('result.best') + '  ·  ' + clock(info.endlessBest), 360, 998, 30, GOLD, 'center');
    }
    button(L('brief.start'), 320, 1126, 364, 104, () => start(mission.id));
    button(L('menu.back'), 36, 1126, 250, 104, () => { screen = briefing.from; }, '#294558');
    const invite = !save.seen.includes('guide.basic');
    button(L(invite ? 'guide.invite' : 'guide.open'), 448, 16, 236, 84, () => {
      screen = { at: 'guide', page: 0, from: briefing };
    }, invite ? '#90461f' : '#294558');
  } else if (screen.at === 'result') {
    const { summary } = screen;
    const { missionId, seconds: secs, won } = summary;
    const endless = missionId === ENDLESS.id;
    const head = endless ? L('menu.endless') : L(won ? 'result.won' : 'result.lost');
    text(c, head, 360, 280, 52, won || endless ? GOLD : '#ff897b', 'center', true);
    const score = endless ? clock(secs) : '★'.repeat(summary.stars) + '☆'.repeat(3 - summary.stars);
    text(c, score, 360, 390, 76, GOLD, 'center');
    const best = summary.kind === 'mission' ? summary.after : null;
    const record = summary.kind === 'endless' ? clock(summary.after)
      : [best?.seconds ? clock(best.seconds) : '', `${L('hud.kills')} ${best?.kills ?? 0}`].filter(Boolean).join('  ·  ');
    text(c, `${L('result.best')}  ·  ${record}`, 360, 475, 25, '#bad3df', 'center');
    text(c, L('hud.kills') + ': ' + summary.kills, 360, 560, 30, PAL.white, 'center');
    text(c, L('hud.level') + ': ' + summary.level, 360, 610, 30, PAL.white, 'center');
    if (won && missionId === 10) wrap(L('story.end1'), 360, 700, 600, 26, '#cfd8e3');
    if (won && missionId === 20) wrap(L('story.end2'), 360, 700, 600, 26, '#cfd8e3');
    if (profile.status === 'future' || profile.status === 'unavailable') {
      text(c, L(`save.${profile.status}`), 360, 820, 23, GOLD, 'center');
    }
    button(L('result.again'), 110, 880, 500, 96, () => start(missionId));
    if (won && missionId < 20) button(L('result.next'), 110, 1000, 500, 96, () => preview(missionId + 1), '#b9770e');
    button(L('menu.missions'), 110, 1120, 500, 80, () => { screen = { at: 'missions' }; }, '#34495e');
  }
}

let acc = 0;
let prev = performance.now();
// Static screens repaint on demand. Multiple events before a frame share one redraw.
let pending = false;
function invalidate(): void {
  if (pending) return;
  pending = true;
  requestAnimationFrame(frame);
}
function frame(now: number): void {
  pending = false;
  acc += Math.max(0, Math.min(0.1, (now - prev) / 1000));
  prev = now;
  if (screen.at === 'play' && world) {
    while (acc >= DT) {
      acc -= DT;
      const { x: mx, y: my } = movement(controls);
      const input: Input = { mx, my, pick };
      const was = world.status;
      step(world, input);
      if (world.status !== was) resetInput();
      if (world.status === 'playing' || world.status === 'won' || world.status === 'lost') { fxStep(fx, world.events); playEvents(world.events, now); world.events = []; }
      if (world.status === 'won' || world.status === 'lost') {
        const summary = summarize(save, world);
        const before = { stars: { ...save.stars } };
        recordResult(save, summary);
        persist();
        guidePending = false;
        screen = { at: 'result', summary, unlocked: newUnlocks(before, save) };
        world = null;
        break;
      }
    }
  } else acc = 0;
  draw();
  const btn = buttons[focus];
  if (btn) box(c, btn.x - 5, btn.y - 5, btn.w + 10, btn.h + 10, 'transparent', GOLD, 14);
  if (screen.at === 'play' && (world?.status === 'playing' || pick >= 0)) invalidate();
}

canvas.addEventListener('pointerdown', (e) => {
  if (e.button !== 0) return;
  const p = toView(e, canvas.getBoundingClientRect(), VIEW);
  if (!p) return;
  const hit = buttons.find((b) => p.x >= b.x && p.x <= b.x + b.w && p.y >= b.y && p.y <= b.y + b.h);
  if (hit) { activate(hit); return; }
  if (screen.at === 'play' && world?.status === 'playing' && !controls.stick) {
    canvas.setPointerCapture(e.pointerId);
    controls = startStick(controls, e.pointerId, p);
  }
});
canvas.addEventListener('pointermove', (e) => {
  if (controls.stick?.pointerId !== e.pointerId) return;
  const p = toView(e, canvas.getBoundingClientRect(), VIEW, true);
  if (p) controls = moveStick(controls, e.pointerId, p);
});
const release = (e: PointerEvent): void => { controls = releaseStick(controls, e.pointerId); };
canvas.addEventListener('pointerup', release);
canvas.addEventListener('pointercancel', release);
canvas.addEventListener('lostpointercapture', release);
addEventListener('keydown', (e) => {
  if (e.repeat || e.ctrlKey || e.altKey || e.metaKey || menuKey(e)) return;
  if (e.key === 'Escape' || e.key.toLowerCase() === 'p') {
    if ((screen.at === 'brief' || screen.at === 'guide' || screen.at === 'records') && e.key === 'Escape') {
      screen = screen.at === 'records' ? leaveJournal(screen) : screen.from;
      focus = -1;
      buttons = [];
      invalidate();
    } else if (screen.at === 'paused') resume();
    else pause();
    return;
  }
  if (screen.at !== 'play') return;
  if (world?.status === 'playing') controls = setMovementKey(controls, e.key, true);
  if (world?.status === 'choosing' && pick < 0 && ['1', '2', '3'].includes(e.key)) {
    pick = Number(e.key) - 1;
    buttons = [];
    invalidate();
  }
});
addEventListener('keyup', (e) => { controls = setMovementKey(controls, e.key, false); });
canvas.addEventListener('contextrestored', invalidate);
invalidate();

// A trip to the lock screen or another tab must never cost the player a mission.
document.addEventListener('visibilitychange', () => { if (document.hidden) pause(); });
addEventListener('pagehide', pause);
addEventListener('blur', pause);
