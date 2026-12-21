import { createControls, moveStick, movement, releaseStick, setMovementKey, startStick, toView } from '../app/controls.ts';
// The playable prototype: title, mission list, the game, the three cards, the result.
import { DT, VIEW } from '../core/data/arsenal.ts';
import { MISSIONS, loadoutFor, missionById } from '../core/data/missions.ts';
import { LANG_NAMES, tr, type Lang } from '../core/data/strings.ts';
import { createWorld, stars, step } from '../core/sim.ts';
import type { Choice, Input, World } from '../core/types.ts';
import { PAL, box, drawWorld, fxNew, fxStep, text, type Ctx, type Fx } from '../render/draw.ts';
import { drawCover, GOLD, NIGHT, PAPER } from '../render/cover.ts';
import { STILL_KEYS, drawStill } from '../render/stills.ts';
import { play, playEvents, setSound } from './audio.ts';

import { openProfile } from '../platform/storage.ts';
type Screen = { at: 'title' } | { at: 'story'; line: number } | { at: 'missions' } | { at: 'play' } | { at: 'result'; won: boolean; stars: number };

const profile = openProfile(() => localStorage);
const { save, persist } = profile;
setSound(save.sound);
function syncLanguage(): void {
  document.documentElement.lang = ['hi-Latn', 'hi', 'en'][save.lang]!;
}
syncLanguage();
const L = (key: string): string => tr(save.lang)(key);
const wonIds = (): number[] => Object.keys(save.stars).map(Number).filter((id) => (save.stars[id] ?? 0) > 0);
const totalStars = (): number => Object.values(save.stars).reduce((a, b) => a + b, 0);
const unlocked = (id: number): boolean => id === 1 || (save.stars[id - 1] ?? 0) > 0;

const canvas = document.getElementById('game') as HTMLCanvasElement;
const c = canvas.getContext('2d') as Ctx;
let screen: Screen = { at: 'title' };
let world: World | null = null;
let fx: Fx = fxNew(save.blood);
let missionId = 1;
let controls = createControls();
let pick = -1;

function resetInput(): void {
  const id = controls.stick?.pointerId;
  if (id !== undefined && canvas.hasPointerCapture(id)) canvas.releasePointerCapture(id);
  controls = createControls();
  pick = -1;
}

function start(id: number): void {
  resetInput();
  missionId = id;
  world = createWorld(missionById(id), (Date.now() % 1e9) | 0, loadoutFor(wonIds(), totalStars()));
  fx = fxNew(save.blood);
  screen = { at: 'play' };
}

type Btn = { x: number; y: number; w: number; h: number; go: () => void };
let buttons: Btn[] = [];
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

function draw(): void {
  buttons = [];
  if (screen.at === 'play' && world) {
    drawWorld(c, world, fx, L);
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
    box(c, 80, 963, 560, 104, GOLD, undefined, 12);
    text(c, L('menu.play'), 360, 1015, 36, NIGHT, 'center', true);
    buttons.push({ x: 80, y: 963, w: 560, h: 104, go: () => { screen = { at: 'story', line: 1 }; } });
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
  } else if (screen.at === 'story') {
    const n = screen.line;
    const key = STILL_KEYS[n - 1];
    if (key) { c.save(); c.translate(40, 150); drawStill(c, key); c.restore(); }
    wrap(L(`story.${n}`), 360, 760, 600, 30, PAL.white);
    text(c, `${n} / 6`, 360, 1000, 20, '#8fa1b3', 'center');
    button(n < 6 ? '›' : L('menu.missions'), 210, 1060, 300, 90, () => { screen = n < 6 ? { at: 'story', line: n + 1 } : { at: 'missions' }; });
  } else if (screen.at === 'missions') {
    text(c, L('menu.part1'), 360, 70, 30, PAL.josh, 'center', true);
    text(c, L('menu.part2'), 360, 650, 30, PAL.josh, 'center', true);
    if ((save.stars[10] ?? 0) > 0) button(L('menu.endless'), 460, 1214, 240, 56, () => start(21), '#b9770e');
    for (const m of MISSIONS) {
      const col = (m.id - 1) % 2, row = Math.floor(((m.id - 1) % 10) / 2);
      const x = 40 + col * 330, y = (m.part === 1 ? 110 : 690) + row * 102;
      const open = unlocked(m.id);
      box(c, x, y, 310, 90, open ? PAL.olive : '#3a4652', PAL.ink, 12);
      text(c, `${m.id}. ${L(`m${m.id}.name`)}`, x + 16, y + 32, 22, open ? PAL.white : '#8fa1b3', 'left', true);
      text(c, open ? '★'.repeat(save.stars[m.id] ?? 0) + '☆'.repeat(3 - (save.stars[m.id] ?? 0)) : L('menu.locked'), x + 16, y + 66, open ? 24 : 16, open ? '#f9ca24' : '#8fa1b3');
      if (open) buttons.push({ x, y, w: 310, h: 90, go: () => start(m.id) });
    }
  } else if (screen.at === 'result') {
    const secs = world ? Math.floor(world.tick * DT) : 0;
    const head = missionId === 21 ? `${L('menu.endless')}: ${Math.floor(secs / 60)}:${String(secs % 60).padStart(2, '0')}` : L(screen.won ? 'result.won' : 'result.lost');
    text(c, head, 360, 330, 54, screen.won || missionId === 21 ? '#f9ca24' : PAL.red, 'center', true);
    text(c, '★'.repeat(screen.stars) + '☆'.repeat(3 - screen.stars), 360, 440, 80, '#f9ca24', 'center');
    if (world) { text(c, `${L('hud.kills')}: ${world.stats.kills}`, 360, 560, 30, PAL.white, 'center'); text(c, `${L('hud.level')}: ${world.p.level}`, 360, 610, 30, PAL.white, 'center'); }
    if (screen.won && missionId === 10) wrap(L('story.end1'), 360, 700, 600, 26, '#cfd8e3');
    if (screen.won && missionId === 20) wrap(L('story.end2'), 360, 700, 600, 26, '#cfd8e3');
    if (profile.status === 'future' || profile.status === 'unavailable') {
      text(c, L(`save.${profile.status}`), 360, 820, 23, GOLD, 'center');
    }
    button(L('result.again'), 110, 880, 500, 96, () => start(missionId));
    if (screen.won && missionId < 20) button(L('result.next'), 110, 1000, 500, 96, () => start(missionId + 1), '#b9770e');
    button(L('menu.missions'), 110, 1120, 500, 80, () => { screen = { at: 'missions' }; }, '#34495e');
  }
}

let acc = 0;
let prev = performance.now();
function frame(now: number): void {
  acc += Math.min(0.1, (now - prev) / 1000);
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
        const s = stars(world);
        if (s > (save.stars[missionId] ?? 0)) { save.stars[missionId] = s; persist(); }
        screen = { at: 'result', won: world.status === 'won', stars: s };
        break;
      }
    }
  } else acc = 0;
  draw();
  requestAnimationFrame(frame);
}

canvas.addEventListener('pointerdown', (e) => {
  if (e.button !== 0) return;
  const p = toView(e, canvas.getBoundingClientRect(), VIEW);
  if (!p) return;
  const hit = buttons.find((b) => p.x >= b.x && p.x <= b.x + b.w && p.y >= b.y && p.y <= b.y + b.h);
  if (hit) { buttons = []; play('pickup'); hit.go(); return; }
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
  if (screen.at !== 'play' || e.repeat) return;
  if (world?.status === 'playing') controls = setMovementKey(controls, e.key, true);
  if (world?.status === 'choosing' && pick < 0 && ['1', '2', '3'].includes(e.key)) pick = Number(e.key) - 1;
});
addEventListener('keyup', (e) => { controls = setMovementKey(controls, e.key, false); });
requestAnimationFrame(frame);
