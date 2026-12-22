import { fastForWorld, trackForScreen, trackForWorld } from '../app/music-choice.ts';
import { musicNew, setDuck, setMusicOn, setTrack, startMusic, stopMusic, type MusicState, type MusicTimer } from '../audio/music.ts';
import { fxWatch, setFxLimits } from '../render/fx.ts';
import { replayPlan, afterWin, endingNext, markPart2, part2Due } from '../app/endings.ts';
import ridgeSource from '../../art/valley/ridge.webp';
import climbSource from '../../art/valley/climb.webp';
import { createFlag } from '../app/flag.ts';
import { doubleCoins, settle } from '../app/economy.ts';
import { offerOutcome, offerStart, offerTap, offerTick, recordNow, runRevive, shouldOffer } from '../app/revive.ts';
import { fakeAds } from '../platform/ads.ts';
import { offlineNet } from '../platform/net.ts';
import { drawChance, reviveLayout, type ReviveScreen } from './second-chance.ts';
import { timeScale, tutSeen, tutStart, tutStep } from '../app/tutorial.ts';
import { drawArrow, drawPrompt } from '../render/tutorial.ts';
import { drawUnlock } from '../render/unlock.ts';
import { drawOutcome, outcome, type Outcome } from './outcome.ts';
import { drawPauseButton } from '../render/field-header.ts';
import { cardsShown, togglePauseSetting, leaveMission, pauseStep, tickCountdown, type PauseState } from '../app/pause.ts';
import { gateTicks } from '../app/pause-time.ts';
import { drawPause, pauseAreas, pauseHit, type PauseAction } from '../app/pause-view.ts';
import { choiceViews, keyCard, type CardView } from '../app/cards.ts';
import { drawCards } from '../app/card-face.ts';
import { cardBoxes, cardHit, chooseCard, tickCards, type CardIndex, type CardSelection } from '../app/card-selection.ts';
import { createBriefController } from '../app/brief.ts';
import { createEndlessController, endlessResult, endlessScore, startEndless, submitEndless, trackChange } from '../app/endless.ts';
import { syncDaily } from '../app/daily.ts';
import { createDailyController } from '../app/daily-screen.ts';
import { drawMedalDetail, drawMedalsScreen, medalTap, medalsPointer, medalsScrollNew, scrollMedals, MEDALS_SCROLL_MAX } from '../app/medals-screen.ts';
import { type MedalId, MEDAL_IDS, award, awardClaim, factsFromWorld, medalProgress, newTracker, settleMedals, track } from '../app/medals.ts';
import { createRecordsController } from '../app/records-controller.ts';
import { createShopController } from '../app/shop-controller.ts';
import { createHomeController, homeBack, homeLeave, homeReply, RESULT_EXIT } from '../app/home.ts';
import { systemClock, wallTimeMs, watchIstDay } from '../platform/clock.ts';
import { afterResult, createStoryController, markStory, setFor, type StorySet } from '../app/story.ts';
import kitArt from '../../art/valley/kit.webp';
import epilogueArt from '../../art/valley/epilogue.webp';
import { startupText } from '../app/startup.ts';
import { createTitleController, PLAY_DESTINATION } from '../app/title.ts';
import { drawTribute, touch, START_SCREEN, TRIBUTE_MS, tributeController } from '../app/tribute.ts';
import dawn from '../../art/valley/dawn.webp';
import { createCreditsController } from '../app/credits.ts';
import packageMetadata from '../../package.json' with { type: 'json' };
import { BACKUP_KEY, createSaver, exportText, importText, loadSave, SAVE_KEY, writeSave, type Save } from '../app/save.ts';
import { clockText } from '../app/format.ts';
import { drawNumbers, drawScreen, labelFor } from '../app/drawScreen.ts';
import { buzz } from '../platform/haptics.ts';
import { applyBlood, applyShake, applySettings, createComfortController, createResetGuard, createSettingsController, resetProgress, type SettingsHooks } from '../app/settings.ts';
import { dispatch, tap, type Controller, type RouterState } from '../app/router.ts';
import { SCREENS } from '../app/screens.ts';
import { fadeAlpha, FADE_MS, pop, push, top } from '../app/stack.ts';
import { drawTurnCard } from '../app/turnCard.ts';
import { drawMeter, meterFrame, meterNew, speedForKey } from '../app/devOverlay.ts';
import { backing, fit, isLandscape, toLogical } from '../app/viewport.ts';
import { blockGestures, isDev, padAxes, readScreen, watchBack, watchContext, watchPage, watchPointers, watchSize } from '../platform/page.ts';
import { loopFrame, loopNew, loopPause, loopResume, loopSpeed } from '../app/loop.ts';
import { overlayText, perfFrame, perfNew, summary as perfSummary, timed } from '../app/perf.ts';
import { nextTier, QUALITY, qualityFrame, qualityNew, type Tier } from '../app/quality.ts';
import { stressScene, stressTick } from '../app/stress.ts';
import { keepLastReplay } from '../app/lastReplay.ts';
import { createRecorder, packLog, record } from '../core/replay.ts';
import { fieldViews, prepareValley } from './valley.ts';
import { DEFAULT_LOOK, lookFor } from '../render/look.ts';
import { clearKeys, keyVector, moveFrom, padVector } from '../app/keys.ts';
import { drawStick } from '../app/drawStick.ts';
import { gateStick, releaseAll, stickEvent, stickVector, type Stick } from '../app/stick.ts';
import { fitMap, mapMarkers } from '../app/map.ts';
import { getBriefing, type MissionBrief } from '../app/briefing.ts';
import { startSeed } from '../app/seed.ts';
import { summarize, type ResultSummary } from '../app/summary.ts';
import { endMission, endlessOpen, loadoutForSave, popupNext, unlockKey, type Unlock } from '../app/progress.ts';
import { newUnlocks, type Unlocks } from '../app/unlocks.ts';
import { createMissionsController } from '../app/missions.ts';
import { DT, VIEW } from '../core/data/arsenal.ts';
import { ENDLESS, missionById } from '../core/data/missions.ts';
import { createI18n, readLang } from '../app/i18n.ts';
import { LANG_NAMES, STRINGS, type Lang } from '../core/data/strings.ts';
import { createWorld, step } from '../core/sim.ts';
import type { Input, World } from '../core/types.ts';
import { PAL, box, camera, radioTopFor, drawPreview, drawWorld, fxNew, fxStep, text, type Ctx, type Fx } from '../render/draw.ts';
import { clock, missionClock } from '../render/status.ts';
import { objectiveText } from '../render/field-objective.ts';
import { hudHit } from '../render/hud.ts';
import { drawLesson } from '../render/training.ts';
import { drawLegend, drawPin, drawTerrain } from '../render/map.ts';
import { drawConditions, drawIntel } from '../render/briefing.ts';
import campaignArt from '../../art/valley/missions.webp';
import { briefingView } from '../render/missions.ts';
import { GOLD, NIGHT, PAPER } from '../render/cover.ts';
import prologueArt from '../../art/valley/prologue.webp';
import { drawEndlessResult } from '../render/result.ts';
import { drawReport, goalLabel } from './report.ts';
import { backPage, drawJournal, type Page } from './journal.ts';
import { soundFor, watch, watchNew, type SoundMemory } from '../app/sound-events.ts';
import { play as playCue, setHidden, setSoundOn, uiSound, unlock } from '../audio/sfx.ts';
import { liveSfx, setSound as muteBus, setWind } from './mixer.ts';

import { installSalt } from '../platform/entropy.ts';
import { memoryStorage, openProfile, safeStorage } from '../platform/storage.ts';
const lessons = ['tut.move', 'tut.josh', 'tut.cover', 'tut.red'] as const;
type Journal = { at: 'records'; page: Page; from: { at: 'title' } | ResultScreen };
type BriefScreen = { at: 'brief'; info: MissionBrief; from: Journal | { at: 'missions' } };
type Guide = { at: 'guide'; page: number; from: BriefScreen | { at: 'paused' } };
type ResultScreen = { at: 'result'; endless?: ReturnType<typeof endlessResult>; summary: ResultSummary; unlocked: Unlocks; outcome: Outcome | null; queue: readonly Unlock[] };
type Screen =
  | { at: 'title' } | { at: 'missions' }
  | BriefScreen | Guide | Journal
  | { at: 'play' } | { at: 'paused' } | ReviveScreen | ResultScreen;

const dev = isDev(location.search);
let perf = dev && new URLSearchParams(location.search).get('perf') === '1' ? perfNew() : null;
const perfClock = () => performance.now();
let quality = qualityNew();
let forcedTier: Tier | null = null;
let qualityLabel = '';
let labelledField = false;
const fieldTier = (): Tier => forcedTier ?? quality.decision?.tier ?? 'high';
const fieldQuality = () => QUALITY[fieldTier()];
// A fresh developer run lives only in this tab. It cannot overwrite either real save slot.
const fresh = dev && new URLSearchParams(location.search).get('fresh') === '1';
const storage = fresh ? { ...memoryStorage(), persistent: true } : safeStorage(window);
const profile = openProfile(() => storage);
const sessionSalt = installSalt();
const ads = fakeAds();
let attempts: Record<number, number> = {};
const { save } = profile;
if (fresh && new URLSearchParams(location.search).get('screen') === 'endless') save.stars[10] = 1;
let resetAcknowledged = false;
let resetPending = false;
const saver = createSaver(() => {
  const status = profile.status;
  const saved = profile.persist(resetPending ? 'confirmed-reset' : undefined);
  if (saved) resetPending = false;
  if (profile.status !== status) invalidate();
  return { kind: saved ? 'ok' : 'failed' };
}, (run, ms) => {
  const id = window.setTimeout(run, ms);
  return () => window.clearTimeout(id);
});
function persist(): void {
  saver.change(save);
  saver.flush();
}
function syncLanguage(): void {
  document.documentElement.lang = ['hi-Latn', 'hi', 'en'][save.lang]!;
}
syncLanguage();
const i18n = createI18n(STRINGS, readLang(save.lang), key => console.warn('Missing translation', key));
const L = i18n.t;
const title = createTitleController(L);
i18n.onChange(lang => {
  if (inspected) {
    document.documentElement.lang = ['hi-Latn', 'hi', 'en'][lang]!;
    invalidate();
    return;
  }
  save.lang = lang;
  syncLanguage();
  saver.change(save);
  invalidate();
});
const canvas = document.getElementById('game') as HTMLCanvasElement;
const c = canvas.getContext('2d') as Ctx;
const titleOutfit = () => lookFor(profile.save.wearing);
let missionLook = DEFAULT_LOOK;
const valley = prepareValley(canvas, invalidate, () => missionLook);
let view = fit(0, 0);
let landscape = false;
let pageAway = false;
let surfaceLost = false;
function layout(): void {
  const { width, height, ratio, insets } = readScreen(window, getComputedStyle(document.documentElement));
  landscape = isLandscape(width, height, window.matchMedia?.('(pointer: coarse)').matches ?? false);
  syncAvailability();
  view = fit(width, height, insets);
  const pixels = backing(width, height, ratio, insets);
  if (canvas.width !== pixels.width) canvas.width = pixels.width;
  if (canvas.height !== pixels.height) canvas.height = pixels.height;
  canvas.style.position = 'absolute';
  canvas.style.inset = '0';
  canvas.style.width = width + 'px';
  canvas.style.height = height + 'px';
  c.setTransform(pixels.scale, 0, 0, pixels.scale, pixels.x, pixels.y);
  c.imageSmoothingQuality = 'high';
  valley.layout(view.x, view.y, view.scale * VIEW.w, view.scale * VIEW.h);
  invalidate();
}
let screen: Screen = { at: 'title' };
const stills = new Image();
const epilogue = new Image();
stills.onload = stills.onerror = epilogue.onload = epilogue.onerror = invalidate;
epilogue.src = epilogueArt;
stills.src = prologueArt;
const campaign = new Image();
campaign.onload = () => { if (screen.at === 'missions' || screen.at === 'result' || screen.at === 'brief' || (route && ['settings', 'missions', 'brief', 'daily', 'records'].includes(top(route.stack)))) invalidate(); };
campaign.src = campaignArt;
let world: World | null = null;
let stressRun = false;
let soundMemory: SoundMemory;
let plantedSteps = false;

function setSound(on: boolean): void {
  setSoundOn(liveSfx, on);
  muteBus(on);
}

let routeAnnounced = false;
function routeSound(name: string): void {
  routeAnnounced = true;
  if (name === 'buy') uiSound(liveSfx, 'buy');
  else if (name === 'locked') uiSound(liveSfx, 'locked');
  else uiSound(liveSfx, 'tap');
}

function play(name: string): void {
  playCue(liveSfx, name, performance.now());
}
let lastEndlessTrack: ReturnType<typeof trackChange> = null;
let recorder: ReturnType<typeof createRecorder> | null = null;
let fx: Fx = fxNew(save.blood);
const held = clearKeys();
const neutral = { x: 0, y: 0 };
let stick: Stick = releaseAll();

let pick = -1;
let cardViews: CardView[] = [];
let selection: CardSelection = { kind: 'idle' };
let cardsOpenedAt = 0;
// Keep input and the card overlay on the same clock. Only effects advance during the ring.
const ringDuration = 300;
const ringSteps = Math.round(ringDuration / (DT * 1000));
let ringStep = ringSteps;
function showLevelRing(now: number): void {
  const age = ringDuration + now - cardsOpenedAt;
  const target = now >= cardsOpenedAt ? ringSteps : Math.floor(age / (1000 * DT));
  while (ringStep < target) {
    fxStep(fx, []);
    ringStep++;
  }
}
let tutorial = tutStart(save.seen);
let arrowTimer = 0;
const hintArea = SCREENS.find(s => s.id === 'hud')!.elements.find(e => e.content === 'tutorial prompt')!;
let choiceAt = 0;

function selectUpgrade(index: CardIndex | null): void {
  if (ringStep < ringSteps || index === null || !cardViews[index] || selection.kind !== 'idle' || pick >= 0) return;
  const now = performance.now();
  const next = chooseCard(selection, index, now - cardsOpenedAt);
  if (next === selection) return;
  selection = next;
  choiceAt = now;
  focus = -1;
  invalidate();
}
let guidePending = false;

function resetInput(preserveChoice = false): void {
  const id = stick.kind === 'on' ? stick.id : undefined;
  stick = releaseAll();
  if (id !== undefined && canvas.hasPointerCapture(id)) canvas.releasePointerCapture(id);
  held.clear();
  if (!preserveChoice) {
    ringStep = ringSteps;
    pick = -1;
    selection = { kind: 'idle' };
  }
  focus = -1;
}

function toHome(): void {
  resetInput();
  buttons = [];
  screen = { at: 'title' };
  valley.dismiss();
  setWind(null);
  route = { stack: [PLAY_DESTINATION], controllers, changedAt: performance.now() };
  home.enter();
  invalidate();
}

function openStory(set: StorySet, destination: () => void): void {
  resetInput();
  buttons = [];
  storyPointer = undefined;
  const win = screen.at === 'result' && (set === 'end20' || set === 'part2');
  storyCards.start(set, destination, win ? { waitMs: 2000, nowMs: performance.now() } : undefined);
  valley.dismiss();
  route = { controllers, stack: ['story'], changedAt: performance.now() };
  invalidate();
}

let medalList = medalsScrollNew();
let medalOpen: MedalId | null = null;
function inspectMedal(id: MedalId | null): void {
  medalOpen = id;
  medalList = { ...medalList, drag: null };
  uiSound(liveSfx, 'tap');
  invalidate();
}
let pauseState: PauseState = { kind: 'running' };
function syncAvailability(): void {
  if (screen.at === 'revive') {
    screen.last = null;
    if (!landscape && !pageAway && !surfaceLost) invalidate();
  }
  if (pageAway || landscape || surfaceLost) {
    quality = qualityFrame(quality, 0, null);
    resetGuard.cancel();
    medalList = { ...medalList, drag: null };
    flag.resume();
    storyPointer = undefined;
    storyCards.cancel(performance.now());
    if (route && top(route.stack) === 'records') recordsBoard.cancelPointer();
    if (route && top(route.stack) === 'home') home.inspect.cancel();
    if (screen.at === 'play') pause();
    else if (screen.at === 'paused') pauseState = pauseStep(pauseState, 'open');
  }
  if (screen.at === 'paused') invalidate();
}

function pauseBack(): void {
  const next = pauseStep(pauseState, 'back');
  if (next.kind === 'countdown') return resume();
  if (screen.at === 'play') return pause();
  pauseState = next;
  focus = -1;
  buttons = [];
  invalidate();
}

function pause(): void {
  if (screen.at !== 'play') return;
  resetInput(true);
  pauseState = pauseStep(pauseState, 'open');
  loop = loopPause(loop);
  screen = { at: 'paused' };
  setWind(null);
  valley.muteFootsteps();
  buttons = [];
  invalidate();
}
let countdownAt = 0;
function resume(): void {
  if (pauseState.kind !== 'paused') return;
  pauseState = pauseStep(pauseState, 'resume');
  countdownAt = performance.now();
  focus = -1;
  buttons = [];
  invalidate();
}

function updateCountdown(now: number): void {
  if (pauseState.kind !== 'countdown') return;
  pauseState = tickCountdown(pauseState, (now - countdownAt) / 1000);
  countdownAt = now;
  if (pauseState.kind === 'running') {
    // Preserve the amount of growth seen on the last frame before the interruption.
    if (selection.kind === 'chosen') choiceAt = now;
    if (ringStep < ringSteps) cardsOpenedAt = now + ringDuration - ringStep * (DT * 1000);
    loop = loopResume(loop);
    screen = { at: 'play' };
  } else invalidate();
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
  return page ? { ...journal, page } : journal.from;
}

function preview(id: number, from: BriefScreen['from'] = { at: 'missions' }): void {
  const info = getBriefing(save, id);
  if (info) screen = { at: 'brief', info, from };
}

function storyBeforePlay(mission: number): StorySet | null {
  return setFor({ kind: 'play', mission }, save);
}

let runRecorded = false;
let medalTracker = newTracker();
function start(id: number, stress = false): void {
  if (stress && !dev) return;
  const endless = id === ENDLESS.id;
  if (endless && !endlessOpen(save)) return;
  const set = endless || stress ? null : storyBeforePlay(id);
  if (set) return openStory(set, () => start(id));
  const next = stress ? null : startSeed(attempts, id, sessionSalt);
  if (next) saver.flush();
  resetInput();
  loop = loopSpeed(loopNew(), loop.speed);
  pauseState = { kind: 'running' };
  cardViews = [];
  if (dev) meter = meterNew();
  if (perf) perf = perfNew();
  tutorial = tutStart(save.seen);
  const loadout = loadoutForSave(save);
  missionLook = lookFor(save.wearing);
  world = next ? (endless ? startEndless(save, next.seed) : createWorld(missionById(id), next.seed, loadout)) : stressScene();
  stressRun = stress;
  soundMemory = watchNew(world);
  plantedSteps = false;
  lastEndlessTrack = null;
  recorder = next ? createRecorder(id, next.seed, loadout) : null;
  runRecorded = false;
  medalTracker = newTracker();
  if (next) attempts = next.counts;
  quality = qualityFrame(quality, 0, null);
  fx = fxNew(save.blood, fieldQuality());
  fxWatch(fx, world);
  applyShake(fx, save.shake);
  screen = { at: 'play' };
  buttons = [];
  invalidate();
}

function startStress(): void {
  if (!dev) return;
  route = undefined;
  perf = perfNew();
  start(6, true);
}

function forceFieldQuality(tier: Tier | null): void {
  if (!dev || !perf || !plantedSteps) return;
  forcedTier = tier;
  setFxLimits(fx, fieldQuality());
  perf = perfNew();
  invalidate();
}

type Btn = { x: number; y: number; w: number; h: number; go: () => void };
let buttons: Btn[] = [];
let focus = -1;
function activate(btn: Btn): void {
  if (screen.at === 'title' && profile.status === 'reset') resetAcknowledged = true;
  focus = -1;
  buttons = [];
  // Acknowledging a popup and claiming coins both stay on the report.
  // Do not advance the story or leak a press to the retry button below.
  if (screen.at === 'result' && (screen.queue.length || btn.go === doubleReward)) {
    btn.go();
    invalidate();
    return;
  }
  if (screen.at !== 'play') uiSound(liveSfx, 'tap');
  const destination = btn.go === toHome ? RESULT_EXIT : btn.go;
  const step = screen.at === 'result' ? afterResult(screen.summary, save, destination) : btn.go;
  if (typeof step === 'function') step();
  else if (step === RESULT_EXIT) toHome();
  else openStory(step, btn.go);
  invalidate();
}

function menuKey(e: KeyboardEvent): boolean {
  if (!buttons.length || (screen.at === 'play' && world?.status !== 'choosing')) return false;
  const first = 0;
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

function keepLessons(next: typeof save): void {
  if (next.seen.length === save.seen.length && !guidePending) return;
  save.seen = next.seen;
  persist();
  guidePending = false;
}

function pauseOption(x: number, key: 'blood' | 'shake'): void {
  const y = 1040, w = 196, h = 88;
  box(c, x, y, w, h, '#193443', '#446576', 12);
  text(c, L('settings.' + key), x + w / 2, y + 25, 21, '#c5d5db', 'center');
  text(c, L(save[key] ? 'settings.on' : 'settings.off'), x + w / 2, y + 60, 25, PAPER, 'center', true);
  buttons.push({ x, y, w, h, go() {
    togglePauseSetting(save, key, settingsHooks, persist);
    invalidate();
  } });
}

function pauseAction(action: PauseAction): void {
  if (screen.at !== 'paused' || !world) return;
  uiSound(liveSfx, 'tap');
  focus = -1;
  buttons = [];
  if (action === 'resume') return resume();
  if (action === 'sound' || action === 'music') {
    togglePauseSetting(save, action, settingsHooks, persist);
  }
  if (action === 'restart' || action === 'no' || action === 'yes') {
    const next = pauseStep(pauseState, action);
    if (pauseState.kind === 'confirm' && next.kind === 'running') {
      if (!stressRun) keepLessons(tutSeen(tutorial, save));
      return start(world.m.id, stressRun);
    }
    pauseState = next;
  }
  if (action === 'leave') {
    recorder = null;
    world = null;
    cardViews = [];
    resetInput();
    pauseState = { kind: 'running' };
    valley.dismiss();
    if (!stressRun) keepLessons(tutSeen(tutorial, save));
    stressRun = false;
    screen = leaveMission(save).screen;
  }
  invalidate();
}

function pausedObjective(w: World): void {
  const [action, detail, urgent] = objectiveText(w, L);
  const time = missionClock(w);
  const caption = time.kind === 'remaining' ? 'pause.remaining' : w.m.id === ENDLESS.id ? 'pause.elapsed' : 'brief.time';
  box(c, 40, 248, 640, 110, '#102b3cf5', '#385269', 12);
  text(c, action, 62, 283, 24, PAPER, 'left', true);
  text(c, detail, 658, 283, 24, urgent ? '#ffb59e' : GOLD, 'right', true);
  text(c, L(caption), 62, 327, 23, '#adcedc');
  text(c, clock(time.seconds), 658, 327, 27, PAPER, 'right', true);
}

const awardElements = SCREENS.find(s => s.id === 'unlock')!.elements;
const awardArea = (content: string) => awardElements.find(e => e.content === content)!;
const awardBoxes = {
  panel: awardArea('panel with rays behind the item'), title: awardArea('reward.unlocked'),
  icon: awardArea('item picture, 6x'), copy: awardArea('value:cardText'),
};
const awardOk = awardArea('menu.ok');
function drawAward(result: ResultScreen, item: Unlock): void {
  drawUnlock(c, awardBoxes, L('reward.unlocked'), L(unlockKey(item)), item);
  const { x, y, w, h } = awardOk;
  button(L(awardOk.content), x, y, w, h, () => {
    const popup = popupNext(result.queue);
    if (!popup) return;
    screen = { ...result, queue: popup.rest };
    uiSound(liveSfx, 'medal');
  });
}

function draw(now: number): void {
  buttons = [];
  if ((screen.at === 'play' || screen.at === 'paused' || screen.at === 'revive') && world) {
    const playing = screen.at === 'play' && world.status === 'playing' && !document.hidden;
    const drawn3d = valley.play(c, world, fx, L, null, playing, ringStep, save.comfort, fieldQuality().renderScale);
    plantedSteps = drawn3d;
    const wind = drawn3d && playing;
    setWind(wind ? (world.m.modifiers.blizzard ? 'blizzard' : 'calm') : null);
    if (!drawn3d) drawWorld(c, world, fx, L, null, true, missionLook, save.comfort);
    if (screen.at === 'revive') {
      drawChance(c, screen, dev, L);
      if (screen.offer.kind === 'waiting') {
        for (const area of [reviveLayout.accept, reviveLayout.refuse]) {
          const { x, y, w, h } = area;
          buttons.push({ x, y, w, h, go: () => tapChance(x + w / 2, y + h / 2) });
        }
        if (!pageAway) invalidate();
      }
      return;
    }
    if (playing && tutorial.active) {
      // The valley camera and lower pickup markers share the foot of the screen.
      const nearPrompt = !drawn3d && world.p.pos.y - camera(world).y > hintArea.y - 55;
      const area = drawn3d ? { ...hintArea, y: 315 } : nearPrompt ? { ...hintArea, y: 695 } : hintArea;
      drawPrompt(c, area, L(tutorial.active));
    }
    if (playing && stick.kind === 'on') {
      // The valley view keeps the boots above the lower radio panel.
      const playerY = drawn3d ? 0 : world.p.pos.y - camera(world).y;
      drawStick(c, stick, radioTopFor(playerY, !!fx.radio));
    }
    if (screen.at === 'paused') {
      drawPause(c, pauseState, save, L);
      for (const { action, box: area } of pauseAreas(pauseState)) {
        buttons.push({ ...area, go: () => pauseAction(action) });
      }
      if (pauseState.kind !== 'paused') return;
      text(c, L(`m${world.m.id}.name`), 360, 204, 33, GOLD, 'center', true);
      pausedObjective(world);
      wrap(L(`m${world.m.id}.brief`), 360, 950, 605, 24, PAPER);
      pauseOption(43, 'blood');
      pauseOption(481, 'shake');
      button(L('guide.open'), 251, 1040, 218, 88, () => {
        screen = { at: 'guide', page: 0, from: { at: 'paused' } };
      }, '#294558');
      if (valley.available()) {
        for (const [i, mode] of fieldViews.entries()) {
          const active = mode === valley.mode();
          const x = 76 + i * 192;
          button(L(`view.${mode}`), x, 1148, 184, 88, () => valley.switchView(mode), active ? '#305963' : '#1b3342');
          if (active) box(c, x + 48, 1222, 88, 5, GOLD);
        }
      }
      return;
    }
    if (ringStep === ringSteps && cardsShown(world.status, pauseState)) {
      const chosen = selection.kind === 'chosen' ? selection.index : pick;
      const elapsed = selection.kind === 'chosen' ? selection.elapsed : Infinity;
      drawCards(c, cardViews, L, chosen, reducedMotion?.matches ? 0 : elapsed);
      drawPauseButton(c, save.comfort.leftPause);
      if (selection.kind === 'idle' && pick < 0) {
        if (tutorial.cardArrow) {
          const still = reducedMotion?.matches;
          drawArrow(c, cardBoxes()[cardViews[1] ? 1 : 0], still ? 0 : (now - cardsOpenedAt) / 1000);
          if (!still && !pageAway && !arrowTimer) {
            arrowTimer = window.setTimeout(() => {
              arrowTimer = 0;
              if (screen.at === 'play' && tutorial.cardArrow && !pageAway && !document.hidden) invalidate();
            }, 50);
          }
        }
        for (const i of [0, 1, 2] as const) {
          if (cardViews[i]) buttons.push({ ...cardBoxes()[i], go: () => selectUpgrade(i) });
        }
      }
    }
    return;
  }
  setWind(null);
  if (screen.at !== 'title' && !world) valley.dismiss();
  box(c, 0, 0, VIEW.w, VIEW.h, '#1c2733');
  if (screen.at === 'title') {
    title.draw(c, reducedMotion?.matches ? 0 : now / 1000, valley.title(c, now, titleOutfit));
    const intro = storyBeforePlay(1);
    const returning = !intro;
    const width = returning ? 272 : 418;
    const begin = (): void => {
      if (title.action('menu.play').kind !== 'play') return;
      if (intro) openStory(intro, toHome);
      else toHome();
    };
    box(c, 36, 963, width, 104, GOLD, undefined, 12);
    text(c, L('menu.play'), 36 + width / 2, 1015, 36, NIGHT, 'center', true);
    buttons.push({ x: 36, y: 963, w: width, h: 104, go: begin });
    button(L('records.title'), 52 + width, 963, returning ? 176 : 214, 104, () => {
      screen = { at: 'records', page: 'overview', from: { at: 'title' } };
    }, '#264557');
    if (returning) button(L('menu.story'), 516, 963, 168, 104, () => openStory('intro', toHome), '#264557');
    setting(36, L('settings.lang'), LANG_NAMES[save.lang], () => {
      const result = title.action('settings.lang', save);
      if (result.kind === 'language') i18n.setLang(result.save.lang);
    });
    setting(258, L('settings.sound'), L(save.sound ? 'settings.on' : 'settings.off'), () => {
      save.sound = !save.sound; setSound(save.sound); saver.change(save);
    });
    button(L('menu.settings'), 480, 1100, 204, 100, () => {
      const result = title.action('menu.settings');
      if (result.kind !== 'push') return;
      route = { controllers, stack: push(['title'], result.id), changedAt: performance.now() };
      controllers.settings?.enter();
      valley.dismiss();
    }, '#244239');
    if (profile.status !== 'ok' && !(profile.status === 'reset' && resetAcknowledged)) {
      text(c, L(profile.status === 'future' ? 'save.update' : `save.${profile.status}`), 360, 1240, 23, GOLD, 'center');
    }
  } else if (screen.at === 'records') {
    const journal = screen;
    drawJournal(c, save, journal.page, L, button,
      page => { screen = { ...journal, page }; },
      () => { screen = leaveJournal(journal); },
      (id, rect) => buttons.push({ ...rect, go: () => preview(id, journal) }));
  } else if (screen.at === 'guide') {
    drawGuide(screen);
  } else if (screen.at === 'brief') {
    const briefing = screen;
    const { mission } = screen.info;
    briefingView(c, campaign, mission.id);
    c.save();
    c.shadowColor = NIGHT;
    c.shadowBlur = 7;
    c.shadowOffsetY = 2;
    const marker = mission.id === ENDLESS.id ? L('app.operation') : L('brief.mission') + ' ' + String(mission.id).padStart(2, '0');
    text(c, marker, 40, 60, 25, GOLD, 'left', true);
    text(c, L(`m${mission.id}.name`), 360, 130, 46, PAPER, 'center', true);
    wrap(L(`m${mission.id}.brief`), 360, 210, 632, 25, '#c5d7df');
    c.restore();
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
      drawConditions(c, info.starCriteria.map(item => goalLabel(item, L)));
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
    const result = screen;
    const { missionId } = result.summary;
    const again = () => start(missionId);
    const records = () => { screen = { at: 'records', page: 'overview', from: result }; };
    if (result.outcome) {
      const item = result.queue[0];
      // Hold the first frame behind the award. Reveal the stars only when the player can see them.
      const front = item ? { ...result.outcome, started: now } : result.outcome;
      const active = drawOutcome(c, front, now, !!reducedMotion?.matches, L, campaign, item ? () => {} : button,
        { again, home: toHome, next: () => preview(missionId + 1),
          star: step => { if (!item) uiSound(liveSfx, 'star', step); },
          coin: () => { if (!item) uiSound(liveSfx, 'coin'); },
          onDouble: !item && front.double === 'ready' && Number.isSafeInteger(save.coins + front.earned) && ads.isReady() ? doubleReward : undefined,
          doubleLabel: dev ? L('result.double') : '2× ' + L('reward.coins') });
      if (item) return drawAward(result, item);
      if (active && !pageAway) invalidate();
      if (result.outcome.view.kind === 'won') {
        button(L('records.title'), 460, 44, 220, 72, records, '#132a38e8');
        if (result.outcome.double === 'pending') text(c, '…', 490, 1160, 36, GOLD, 'center', true);
      }
    } else {
      if (result.endless) drawEndlessResult(c, result.endless, L, campaign);
      else drawReport(c, result.summary, L, result.unlocked, campaign);
      button(L('result.again'), 70, 954, 580, 96, again);
      button(L('menu.home'), 70, 1120, 280, 94, toHome, '#294558');
      button(L('records.title'), 370, 1120, 280, 94, records, '#294558');
    }
    if (profile.status === 'future' || profile.status === 'unavailable') {
      text(c, L(profile.status === 'future' ? 'save.update' : 'save.unavailable'), 360, 1243, 22, GOLD, 'center');
    }
  }
}

const sampleResult = dev ? new URLSearchParams(location.search).get('result') : null;
const fontSample = dev && new URLSearchParams(location.search).get('font') === '1';
const inspectedId = dev ? new URLSearchParams(location.search).get('screen') : null;
const inspected = inspectedId ? SCREENS.find(item => item.id === inspectedId) : undefined;
const reducedMotion = window.matchMedia?.('(prefers-reduced-motion: reduce)');
const mountain = new Image();
mountain.addEventListener('load', invalidate, { once: true });
mountain.src = dawn;
let tributeStart: number | undefined;
let showNumbers = false;
let route: RouterState | undefined;
function getPressed(nowMs: number) {
  const press = route?.pressed;
  return press ? { content: press.content, elapsedMs: nowMs - press.at } : undefined;
}
const haptics = navigator.vibrate?.bind(navigator);
const settingsHooks: SettingsHooks = {
  setSound,
  setBlood: on => applyBlood(fx, on),
  setShake: on => applyShake(fx, on),
  setLang: lang => i18n.setLang(lang),
  buzz: () => buzz(haptics, preferences.vibrate, 10),
};
const preferences = inspected && inspected.id !== 'settings' ? { ...save } : save;
const resetGuard = createResetGuard(() => {
  if (profile.status === 'future') return;
  Object.assign(save, resetProgress(save, new Date().toISOString()));
  resetPending = true;
  persist();
  invalidate();
});
applySettings(null, preferences, settingsHooks);
let storyPointer: number | undefined;
const storyCards = createStoryController('intro', set => {
  storyPointer = undefined;
  if (!inspected) {
    const marked = set === 'part2' ? markPart2(save) : markStory(save, set);
    if (marked !== save) {
      Object.assign(save, marked);
      persist();
    }
  }
  route = undefined;
  invalidate();
}, {
  t: L, art: { intro: stills, campaign: epilogue },
  holdChoice: () => preferences.comfort.holdSkip,
  reduced: () => !!reducedMotion?.matches,
  invalidate: () => { if (!pageAway) invalidate(); },
});
const home = createHomeController({
  getSave: () => save, today: systemClock().today, t: L, getPressed,
  update(next) { Object.assign(save, next); persist(); },
  sound: routeSound,
  portrait: (ctx, seconds, angle, look, zoom) => valley.home(ctx, epilogue, seconds, angle, look, zoom),
  live: valley.available,
  reduced: () => !!reducedMotion?.matches,
  dismiss: valley.dismiss,
});

const missionList = createMissionsController(() => save, L, campaign, routeSound, () => !!reducedMotion?.matches);
let missionFocus = -1;
const briefing = createBriefController({
  survey: valley.scout, dismiss: valley.dismiss,
  selected: () => missionList.chosen ?? 1, getSave: () => save, atlas: campaign, t: L,
});
const idleController: Controller = { enter() {}, leave() {}, action: () => ({ kind: 'stay' }) };
const flag = createFlag(play, {
  t: L,
  reduced: () => !!reducedMotion?.matches,
  live: valley.onPeak,
  leave: valley.dismiss,
  art() {
    const ridge = new Image(), climb = new Image();
    ridge.onload = climb.onload = invalidate;
    ridge.src = ridgeSource;
    climb.src = climbSource;
    return { ridge, climb };
  },
});

const credits = createCreditsController({ t: L, getPressed, getSave: () => save });

function changePreferences(next: Save): void {
  Object.assign(preferences, next);
  if (preferences === save) saver.change(save);
  invalidate();
}

let pending = false;
let kitSheet: HTMLImageElement | undefined;
const recordsBoard = createRecordsController({
  getSave: () => save, t: L, net: offlineNet, storage, now: wallTimeMs, invalidate, routeSound, campaign, backdrop: mountain,
  writeName: profile.persistName,
});
const controllers: RouterState['controllers'] = {
  [inspected?.id ?? 'title']: idleController,
  tribute: tributeController,
  story: storyCards,
  flag,
  home,
  missions: missionList,
  brief: briefing,
  hud: idleController,
  win: idleController,
  endless: createEndlessController({ getSave: () => save, t: L, backdrop: mountain, net: offlineNet, invalidate }),
  shop: createShopController({
    getSave: () => save, t: L, routeSound, invalidate, backdrop: mountain, dismiss: valley.dismiss,
    sheet() {
      if (!kitSheet) {
        kitSheet = new Image();
        kitSheet.onload = invalidate;
        kitSheet.src = kitArt;
      }
      return kitSheet;
    },
    write(next) {
      const saved = profile.persistKit(next);
      invalidate();
      return { kind: saved ? 'ok' : 'failed' };
    },
    preview(ctx, bounds, look, tab, now) {
      if (valley.preview(ctx, epilogue, bounds, look, tab, now)) return;
      box(ctx, bounds.x, bounds.y, bounds.w, bounds.h, '#c6d9e0');
      drawPreview(ctx, bounds.x + bounds.w / 2, bounds.y + bounds.h / 2 + 20, look);
    },
  }),
  medals: {
    enter() { medalList = medalsScrollNew(); },
    leave() { medalList = medalsScrollNew(); medalOpen = null; },
    action: content => content === 'menu.back' ? { kind: 'pop' } : { kind: 'stay' },
    draw(ctx) {
      drawMedalsScreen(ctx, save, L, {
        scroll: medalList.offset, backdrop: mountain, progress: id => medalProgress(save, id),
      });
      if (medalOpen) drawMedalDetail(ctx, medalOpen, save, L, medalProgress(save, medalOpen));
    },
  },
  daily: createDailyController({
    net: offlineNet, getSave: () => save, t: L, today: systemClock().today, backdrop: campaign,
    invalidate: () => { if (!pageAway) invalidate(); },
    reducedMotion: () => !!reducedMotion?.matches,
    write(next, today, before, paid) {
      const result = paid ? awardClaim(next, today) : { save: next, earned: [] };
      if (!profile.persistDaily(before, result.save)) return { kind: 'failed' };
      if (result.earned.length) uiSound(liveSfx, 'medal');
      return { kind: 'ok' };
    },
    routeSound(name) { routeAnnounced = true; uiSound(liveSfx, name); },
  }),
  records: recordsBoard,
  credits,
  settings: createSettingsController({
    version: packageMetadata.version, campaign,
    getSave: () => ({ ...preferences, lang: i18n.lang }), t: L, getPressed, hooks: settingsHooks,
    changeSave: changePreferences,
  }),
  comfort: createComfortController({
    getSave: () => preferences, t: L, campaign, getPressed, changeSave: changePreferences,
  }),
};
if (inspected) {
  route = { stack: [inspected.id], controllers };
  controllers[inspected.id]?.enter();
} else if (sampleResult === 'won' || sampleResult === 'lost') {
  const sample = createWorld(missionById(1), 42, loadoutForSave(save));
  sample.status = sampleResult;
  const won = sampleResult === 'won';
  sample.tick = won ? 5400 : 3510;
  sample.stats.byWeapon.insas = 500;
  sample.stats.kills = won ? 320 : 175;
  sample.stats.damageTaken = won ? 18 : 100;
  sample.stats.hurtBy.touch = sample.stats.damageTaken;
  const summary = summarize(save, sample);
  const queue: Unlock[] = won && new URLSearchParams(location.search).get('unlock') === '1'
    ? [{ kind: 'weapon', id: 'lmg' }, { kind: 'weapon', id: 'grenade' }] : [];
  screen = { at: 'result', summary, unlocked: newUnlocks(save, save), queue, outcome: outcome(sample, 42, summary, { earned: won ? 1250 : 0, missionBonus: 0 }, true) };
} else if (!fontSample) {
  route = { stack: [START_SCREEN], controllers };
  controllers[START_SCREEN]?.enter();
}
let meter = meterNew();
let loop = loopNew();
// Static screens repaint on demand. Multiple events before a frame share one redraw.
let snowTimer = 0;
let homeTimer = 0;
function invalidate(): void {
  if (pending) return;
  pending = true;
  requestAnimationFrame(frame);
}
const musicTimer: MusicTimer = (tick, ms) => {
  const id = window.setInterval(tick, ms);
  return () => window.clearInterval(id);
};
let music: MusicState | undefined;
function syncScore(): void {
  if (!liveSfx.unlocked || pageAway || !liveSfx.context) return;
  const place = route ? top(route.stack)
    : screen.at === 'result' ? (screen.summary.won ? 'win' : 'lose')
    : screen.at === 'play' ? 'hud' : screen.at === 'paused' ? 'pause' : screen.at;
  const choice = place === 'guide' ? (world ? 'mission' : 'chowki') : trackForScreen(place);
  const inField = choice === 'mission';
  if (choice === 'silence' || (inField && !world) || !preferences.music) {
    if (music?.enabled) {
      setMusicOn(music, false);
      stopMusic(music);
    }
    return;
  }
  if (!music) {
    music = musicNew(liveSfx.context);
    setMusicOn(music, preferences.music);
  }
  if (choice === 'mission') {
    if (!world) return;
    const track = world.m.id === ENDLESS.id ? lastEndlessTrack ?? 'ladai' : trackForWorld(world);
    setTrack(music, track, recorder?.log.seed ?? 1999, fastForWorld(world, track));
  } else setTrack(music, choice, 1999);
  setDuck(music, inField && (world?.status === 'choosing' || screen.at === 'paused'));
  if (!music.enabled) setMusicOn(music, true);
  startMusic(music, musicTimer);
}

function frame(now: number): void {
  pending = false;
  if (world) stick = gateStick(stick, world.status, screen.at !== 'play');
  if (surfaceLost || !view.scale) return;
  syncScore();
  // Cover the bars in backing pixels. Only the fitted rectangle may reveal WebGL.
  c.save();
  c.resetTransform();
  c.fillStyle = PAL.voidBlue;
  c.fillRect(0, 0, canvas.width, canvas.height);
  c.restore();
  c.save();
  c.beginPath();
  c.rect(0, 0, VIEW.w, VIEW.h);
  c.clip();
  if (landscape) {
    drawTurnCard(c, L('screen.turn'));
    c.restore();
    return;
  }
  if (fontSample) {
    box(c, 0, 0, VIEW.w, VIEW.h, NIGHT);
    const samples = ['कश्मीर की सुबह', 'बर्फ़ीली चोटियाँ', 'सुरक्षा चौकी', 'श्रद्धांजलि', 'दृढ़ निश्चय'];
    for (const [row, size] of [24, 34, 48].entries()) {
      for (const [i, sample] of samples.entries()) {
        text(c, sample, 360, 80 + row * 410 + i * 76, size, i === 0 ? GOLD : PAPER, 'center');
      }
    }
    c.restore();
    return;
  }
  if (route && top(route.stack) === 'story') storyCards.tick(now);
  if (route && top(route.stack) === 'credits') {
    const fromEnding = route.stack.at(-2) === 'win';
    const roll = fromEnding ? credits.tick((now - (route.changedAt ?? now)) / 1000) : null;
    if (roll?.done) finishCredits();
    else if (roll && !pageAway) invalidate();
  }
  if (!route && screen.at === 'missions') {
    route = { controllers, stack: ['home', 'missions'], changedAt: now };
    screen = { at: 'title' };
    buttons = [];
    missionFocus = -1;
    missionList.enter();
  }
  if (route) {
    const id = top(route.stack);
    const layout = SCREENS.find(item => item.id === id)!;
    const draw = route.controllers[id]?.draw;
    const start = route.changedAt ?? now;
    if (route.changedAt === undefined) route = { ...route, changedAt: start };
    const elapsed = now - start;
    const press = route.pressed;
    box(c, 0, 0, VIEW.w, VIEW.h, NIGHT);
    c.globalAlpha = fadeAlpha(elapsed);
    if (id === 'tribute') {
      const firstFrame = tributeStart === undefined;
      tributeStart ??= performance.now();
      drawTribute(c, tributeStart, now, L, mountain, !!reducedMotion?.matches);
      if (dev && firstFrame) console.info(startupText(0, performance.now()));
      if (!pageAway && (!reducedMotion?.matches || now - tributeStart < TRIBUTE_MS)) invalidate();
    } else if (draw) {
      const lamp = id === 'credits';
      draw(c, lamp && reducedMotion?.matches ? 0 : now);
      if (id === 'flag' && !flag.done && !pageAway) invalidate();
      if (lamp && !pageAway && !reducedMotion?.matches) invalidate();
    }
    else {
      const samples = {
        clock: clockText(180), goal: L('goal.survive'), tip: L('tut.move'), cardText: L('card.insas'),
        shopAction: L('menu.shop'), info: 'v0.1.0', consent: L('settings.privacy'),
      };
      drawScreen(c, layout, content => {
        if (content === 'N / 6') return '1 / 6';
        if (content === 'dim panel') return '';
        if (content === 'sound / music toggles') return L('settings.sound') + '  ·  ' + L('settings.music');
        const key = content === 'story.N' ? 'story.1' : content.replace(/^mN\./, 'm1.');
        // The design also describes non-text items such as the map and radio inset.
        return Object.hasOwn(STRINGS, key) || key.startsWith('value:') ? labelFor(key, L, samples) : content;
      }, {
        inspect: true,
        ...(press && { pressed: { content: press.content, elapsedMs: now - press.at } }),
      });
    }
    if (id === 'missions') {
      if (missionList.moving && !pageAway) invalidate();
      const tile = missionList.views[missionFocus]?.box;
      if (tile) box(c, tile.x - 4, tile.y - 4, tile.w + 8, tile.h + 8, 'transparent', GOLD, 12);
    }
    if (id === 'settings') {
      resetGuard.step(performance.now());
      resetGuard.draw(c, L);
      if (resetGuard.active) invalidate();
    }
    if (id === 'story' && storyCards.state.kind === 'card' && storyCards.state.pressedAt !== null) invalidate();
    const selected = id === 'home' && !home.asking ? homeItems[homeFocus]
      : id === 'endless' ? endlessItems[endlessFocus] : undefined;
    if (selected) box(c, selected.x - 6, selected.y - 6, selected.w + 12, selected.h + 12, 'transparent', GOLD, 12);
    if (id === 'home' && valley.available() && !home.asking && !pageAway && !reducedMotion?.matches && !homeTimer) {
      homeTimer = window.setTimeout(() => {
        homeTimer = 0;
        if (route && top(route.stack) === 'home' && !pageAway) invalidate();
      }, 32);
    }
    if (showNumbers) drawNumbers(c, layout);
    c.restore();
    if (elapsed < FADE_MS || (press && now - press.at < 120)) invalidate();
    return;
  }
  if (screen.at === 'revive') tickChance(now);
  if (screen.at === 'paused') updateCountdown(now);
  if (screen.at === 'play' && world) {
    if (world.status === 'choosing' && ringStep < ringSteps) showLevelRing(now);
    if (world.status === 'choosing' && selection.kind === 'chosen') {
      const update = tickCards(selection, now - choiceAt);
      choiceAt = now;
      selection = update.state;
      if (update.pick !== null) pick = update.pick;
    }
    const scale = timeScale(tutorial);
    const frameTime = loopFrame(loop, now, scale);
    loop = frameTime.loop;
    const ticks = gateTicks(frameTime.ticks, pauseState);
    for (let tick = 0; tick < ticks; tick++) {
      if (world.status === 'choosing' && pick < 0) break;
      // One fixed step consumes more wall time during the first warning.
      const realStep = loop.speed > 0 ? DT / (scale * loop.speed) : 0;
      if (playTick(now, realStep) === 'stop') break;
    }
    if (ticks > 0 && world?.m.id === ENDLESS.id && screen.at === 'play') {
      const change = trackChange(lastEndlessTrack, endlessScore(world), world.enemies.some(enemy => enemy.kind === 'boss' && enemy.hp > 0));
      if (change) lastEndlessTrack = change;
    }
  } else if (!loop.paused) loop = loopSpeed(loopNew(), loop.speed);
  const playing = screen.at === 'play' && world?.status === 'playing' && !pageAway;
  const measure = playing ? perf : null;
  const calibrating = playing && plantedSteps && !quality.decision && forcedTier === null;
  let cpuMs: number | null = null;
  if (measure) {
    measure.drawMs = timed(measure.drawMs, perfClock, () => draw(now), true);
    cpuMs = measure.drawMs.at(-1) ?? null;
  } else if (calibrating) {
    const start = perfClock();
    draw(now);
    cpuMs = perfClock() - start;
  } else draw(now);
  if (calibrating || quality.last !== null) {
    quality = qualityFrame(quality, now, calibrating && plantedSteps ? cpuMs : null);
    if (quality.decision) setFxLimits(fx, fieldQuality());
  }
  if (measure) {
    if (perfFrame(measure, now) || !measure.labels || labelledField !== plantedSteps) {
      measure.labels = overlayText(perfSummary(measure.tickMs), perfSummary(measure.drawMs), measure.tps, measure.fps);
      labelledField = plantedSteps;
      if (plantedSteps) {
        const mode = forcedTier ? 'forced' : quality.decision ? 'auto' : 'measuring';
        qualityLabel = `${fieldTier()} · ${mode} · ${valley.fieldPixelWidth()} px`;
      }
    }
    box(c, 15, 164, 385, 113, '#081620ed', '#6c8895', 8);
    for (let row = 0; row < measure.labels.length; row++) {
      text(c, measure.labels[row]!, 27, 182 + 24 * row, row === 0 ? 23 : 18, row === 0 ? GOLD : PAPER, 'left', true);
    }
    if (plantedSteps) {
      box(c, 21, 244, 373, 28, '#203e50', undefined, 7);
      text(c, qualityLabel, 27, 258, 20, PAPER, 'left', true);
      buttons.push({ x: 15, y: 239, w: 385, h: 38, go: () => forceFieldQuality(nextTier(fieldTier())) });
    } else text(c, 'Tactical · native', 27, 258, 20, PAPER, 'left', true);
    if (!tutorial.active) {
      button(stressRun ? 'Restart 200 foes' : '200-enemy scene', 15, 282, 265, 52, startStress, '#203e50');
      if (plantedSteps && forcedTier) button('Auto', 286, 282, 114, 52, () => forceFieldQuality(null), '#203e50');
    }
  } else if (perf) perf.since = null;
  if (dev && !perf) {
    meter = meterFrame(meter, now);
    drawMeter(c, meter);
  }
  const btn = buttons[focus];
  if (btn) box(c, btn.x - 5, btn.y - 5, btn.w + 10, btn.h + 10, 'transparent', GOLD, 14);
  c.restore();
  if (screen.at === 'title' && !pageAway && !reducedMotion?.matches && !snowTimer) {
    snowTimer = window.setTimeout(() => {
      snowTimer = 0;
      if (screen.at === 'title' && !route && !pageAway) invalidate();
    }, 50);
  }
  if (screen.at === 'play' && (world?.status === 'playing' || ringStep < ringSteps || pick >= 0 || selection.kind === 'chosen')) invalidate();
}

function playTick(now: number, realStep: number): 'go' | 'stop' {
  if (!world) return 'stop';
  const thumb = stick.kind === 'on' ? stickVector(stick) : null;
  const keyboard = held.size ? keyVector(held) : neutral;
  const pad = dev && !thumb && world.status === 'playing' ? padVector(padAxes(navigator)) : neutral;
  const { x: mx, y: my } = moveFrom(thumb ? { x: thumb.mx, y: thumb.my } : null, keyboard, pad);
  const input: Input = { mx, my, pick };
  const was = world.status;
  // Combat runs before the goal can lift or set down a casualty this tick.
  const carrying = world.p.carrying > 0;
  if (recorder) record(recorder, world, input);
  if (perf && was === 'playing') {
    const active = world;
    const before = active.tick;
    perf.tickMs = timed(perf.tickMs, perfClock, () => step(active, input), true);
    perf.ticks += active.tick - before;
  } else step(world, input);
  if (stressRun) stressTick(world);
  else medalTracker = track(medalTracker, world.events, carrying);
  for (const event of world.events) {
    const cue = soundFor(event);
    if (cue) playCue(liveSfx, cue.name, now, cue.pos, world.p.pos);
  }
  for (const cue of watch(soundMemory, world)) {
    // The 3D rig triggers the actual boot contacts on timber and snow.
    if (cue.name === 'step_snow' && plantedSteps) continue;
    playCue(liveSfx, cue.name, now, cue.pos, world.p.pos);
  }
  if (!stressRun) tutorial = tutStep(tutorial, world, mx !== 0 || my !== 0, was === 'choosing' ? 0 : realStep);
  if (was === 'playing') {
    fxStep(fx, world.events, world.p.pos, world.blasts);
    fxWatch(fx, world);
  }
  if (world.status !== was) {
    resetInput();
    const current = world;
    if (current.status === 'choosing') {
      cardsOpenedAt = now + ringDuration;
      ringStep = 0;
    }
    cardViews = current.status === 'choosing' ? choiceViews(current) : [];
  }
  world.events = [];
  if (world.status !== 'won' && world.status !== 'lost') return 'go';
  completeOrOffer(now);
  return 'stop';
}

function completeOrOffer(now: number): void {
  if (!world) return;
  if (stressRun) return finishRun();
  if (shouldOffer(world, ads.isReady())) {
    resetInput();
    setWind(null);
    valley.muteFootsteps();
    buttons = [];
    const offer = offerStart();
    screen = { at: 'revive', offer, last: now, frozen: offer.left };
    invalidate();
  } else finishRun();
}

function tickChance(now: number): void {
  if (screen.at !== 'revive' || pageAway || screen.offer.kind !== 'waiting') return;
  const elapsed = Math.max(0, now - (screen.last ?? now));
  screen.last = now;
  screen.offer = offerTick(screen.offer, elapsed / 1000);
  if (screen.offer.kind === 'waiting') screen.frozen = screen.offer.left;
  if (offerOutcome(screen.offer) === 'lose') finishRun();
}

function tapChance(x: number, y: number): void {
  if (screen.at !== 'revive' || !world) return;
  const current = screen;
  tickChance(performance.now());
  if (screen !== current || current.offer.kind !== 'waiting') return;
  const choice = offerTap(current.offer, { x, y });
  if (choice === current.offer) return;
  uiSound(liveSfx, 'tap');
  current.offer = choice;
  buttons = [];
  focus = -1;
  if (choice.kind === 'refused') finishRun();
  if (choice.kind === 'playing') {
    const stopped = world;
    void runRevive(ads, stopped).then(answer => {
      if (screen !== current || world !== stopped) return;
      current.offer = answer;
      if (offerOutcome(answer) === 'resume') {
        if (recorder) recorder.log.reviveAt = stopped.tick;
        resetInput();
        loop = loopSpeed(loopNew(), loop.speed);
        pauseState = { kind: 'running' };
        screen = { at: 'play' };
        if (pageAway || landscape || surfaceLost) pause();
        else play('pickup');
      } else finishRun();
      invalidate();
    });
  }
  invalidate();
}

async function doubleReward(): Promise<void> {
  if (screen.at !== 'result' || screen.queue.length) return;
  const current = screen;
  const report = current.outcome;
  if (!report || report.view.kind !== 'won' || report.double !== 'ready') return;
  report.double = 'pending';
  invalidate();
  try {
    const reward = await ads.showRewarded('win');
    if (screen !== current || reward.kind !== 'earned') return;
    const paid = doubleCoins(save, report.earned, false);
    if (!paid.doubled) return;
    Object.assign(save, paid.save);
    report.view = { ...report.view, coins: report.earned * 2 };
    report.double = 'paid';
    persist();
    uiSound(liveSfx, 'coin');
  } catch {
    // A failed request leaves the original payout intact.
  } finally {
    if (report.double === 'pending') report.double = 'ready';
    invalidate();
  }
}

function finishRun(): void {
  if (!world || runRecorded) return;
  if (stressRun) {
    world = null;
    stressRun = false;
    return toHome();
  }
  const decision = screen.at === 'revive' ? offerOutcome(screen.offer) : 'lose';
  if (world.status !== 'won' && !recordNow(world, decision, runRecorded)) return;
  runRecorded = true;
  if (recorder) {
    recorder.log.end = world.tick;
    try {
      keepLastReplay(packLog(recorder.log));
    } catch {
      // A very long input gap can exceed the format. Still grant the result.
      console.warn('Unable to keep this replay in memory.');
    }
  }
  const summary = summarize(save, world);
  const earnings = settle(save, world.m, summary.won, summary.stars, summary.kills, summary.seconds);
  const endless = summary.kind === 'endless' ? { ...endlessResult(save, summary.seconds), coins: earnings.earned } : undefined;
  const report = outcome(world, recorder?.log.seed ?? 0, summary, earnings);
  const before = { stars: { ...save.stars } };
  const run = { ...summary, mission: summary.missionId };
  const settled = endMission(earnings.save, run, summary.byKind);
  Object.assign(save, tutSeen(tutorial, settled.save));
  const medals = settleMedals(save, factsFromWorld(world, medalTracker, systemClock().today()));
  Object.assign(save, medals.save);
  const ending = afterWin(summary.missionId, summary.won, save);
  Object.assign(save, ending.save);
  persist();
  if (medals.earned.length) uiSound(liveSfx, 'medal');
  if (summary.kind === 'endless') void submitEndless(offlineNet, summary.seconds);
  guidePending = false;
  screen = { at: 'result', summary, unlocked: newUnlocks(before, save), queue: settled.unlocked, outcome: report };
  if (endless) screen.endless = endless;
  recorder = null;
  world = null;
  buttons = [];
  focus = -1;
  if (ending.show === 'flag') {
    resetInput();
    valley.dismiss();
    flag.enter();
    route = { controllers, stack: ['win', 'flag'], changedAt: performance.now() };
  } else if (ending.show === 'end20') {
    openStory('end20', rollCredits);
  }
  invalidate();
}

function rollCredits(): void {
  if (endingNext('homecoming') !== 'credits') return;
  credits.enter();
  credits.startRoll();
  route = { controllers, stack: ['win', 'credits'], changedAt: performance.now() };
  invalidate();
}

function finishCredits(): void {
  if (endingNext('credits') !== 'result') return;
  credits.leave();
  route = undefined;
  invalidate();
}

function leaveFlag(): void {
  if (!route || !flag.tap()) return;
  flag.leave();
  if (route.stack.at(-2) === 'credits') return leaveReplay();
  if (part2Due(save)) {
    openStory('part2', invalidate);
    return;
  }
  route = undefined;
  invalidate();
}

function leaveReplay(): void {
  if (!route) return;
  storyPointer = undefined;
  storyCards.leave();
  route = { ...route, stack: pop(route.stack), changedAt: performance.now(), pressed: null };
  controllers.credits?.enter();
  invalidate();
}

function leaveTribute(): void {
  if (tributeStart === undefined || touch(tributeStart, performance.now()).kind !== 'replace') return;
  const tribute = award(save, { kind: 'tribute' }, systemClock().today());
  if (tribute.earned.length) {
    Object.assign(save, tribute.save);
    persist();
    uiSound(liveSfx, 'medal');
  }
  route = undefined;
  showNumbers = false;
  invalidate();
}

const homeItems = SCREENS.find(item => item.id === 'home')!.elements.filter(item => item.kind === 'button');
const endlessItems = SCREENS.find(item => item.id === 'endless')!.elements.filter(item => item.kind === 'button');
let homeFocus = -1;
let endlessFocus = -1;
function tapRoute(x: number, y: number): void {
  if (!route || route.changedAt === undefined) return;
  const now = performance.now();
  routeAnnounced = false;
  if (top(route.stack) === 'shop') {
    if (now - route.changedAt < FADE_MS) return;
    // Tabs, grid cells and modal buttons share one authored shop panel.
    const next = dispatch(route,'shop.touch',x,y,now);
    if (route.stack !== next.stack) {
      if (!routeAnnounced) uiSound(liveSfx,'tap');
      route = { ...next, changedAt: now, pressed: null };
      invalidate();
    }
    return;
  }
  if (top(route.stack) === 'brief' && now-route.changedAt>=FADE_MS && briefing.switchPanel(x,y)) {
    uiSound(liveSfx,'tap');
    invalidate();
    return;
  }
  const next = tap(route, x, y, now);
  if (!routeAnnounced && next !== route && (next.pressed || next.stack !== route.stack)) uiSound(liveSfx, 'tap');
  if (top(route.stack) === 'credits' && top(next.stack) === 'win') return finishCredits();
  if (next !== route && top(route.stack) === 'brief' && next.pressed?.content === 'brief.hazards') {
    briefing.leave();
    route = undefined;
    preview(briefing.id);
    invalidate();
    return;
  }
  if (top(route.stack) === 'brief' && top(next.stack) === 'hud') {
    route = undefined;
    start(briefing.id);
    return;
  }
  missionFocus = -1;
  if (top(route.stack) === 'credits' && top(next.stack) !== 'credits') {
    storyPointer = undefined;
    const button = credits.takeReplay();
    if (button === 'story') storyCards.replay(save, leaveReplay);
    else if (button) {
      const plan = replayPlan(button);
      if (plan.show === 'story') storyCards.replay({ ...save, seen: ['story.' + plan.set] }, leaveReplay);
    }
  }
  if (top(route.stack) === 'endless' && top(next.stack) === 'hud') {
    route = undefined;
    start(ENDLESS.id);
    return;
  }
  if (top(route.stack) !== top(next.stack)) endlessFocus = -1;
  if (next !== route) invalidate();
  route = !inspected && top(next.stack) === 'title' ? undefined : next;
}

canvas.addEventListener('wheel', event => {
  if (!route || landscape || pageAway || surfaceLost || event.ctrlKey) return;
  const id = top(route.stack);
  if (id !== 'records' && (id !== 'medals' || medalOpen)) return;
  const unit = event.deltaMode === 1 ? 36 : event.deltaMode === 2 ? 910 : VIEW.h / canvas.clientHeight;
  if (id === 'records') recordsBoard.scroll(unit * event.deltaY);
  else medalList = scrollMedals(medalList, unit * event.deltaY);
  event.preventDefault();
  invalidate();
}, { passive: false });
function tapRecords(x: number, y: number, now: number): void {
  if (!route) return;
  const next = dispatch(route, 'records.touch', x, y, now);
  if (next === route) return;
  route = { ...next, changedAt: now, pressed: null };
  invalidate();
}

watchPointers(canvas, (x, y) => toLogical(view, x, y), event => {
  if (event.kind === 'down') void unlock(liveSfx);
  if (landscape || pageAway || surfaceLost) return;
  if (route && top(route.stack) === 'home' && !home.asking) {
    const now = performance.now();
    if (route.changedAt !== undefined && now - route.changedAt >= FADE_MS && home.inspect.pointer(event,now)) {
      homeFocus = -1;
      invalidate();
      return;
    }
  }
  if (route && top(route.stack) === 'records') {
    const now = performance.now();
    if (route.changedAt !== undefined && now - route.changedAt < FADE_MS) return;
    recordsBoard.pointer(event);
    if (event.kind === 'down') tapRecords(event.x, event.y, now);
    return;
  }
  if (route && top(route.stack) === 'tribute') {
    if (event.kind === 'down' && event.x >= 0 && event.x <= VIEW.w && event.y >= 0 && event.y <= VIEW.h) leaveTribute();
    return;
  }
  if (route && top(route.stack) === 'medals') {
    if (route.changedAt === undefined || performance.now() - route.changedAt < FADE_MS) return;
    if (medalOpen) {
      if (event.kind === 'down') inspectMedal(null);
      return;
    }
    const selected = medalTap(medalList, event);
    if (selected) return inspectMedal(selected);
    const next = medalsPointer(medalList, event);
    if (next !== medalList) {
      medalList = next;
      invalidate();
      return;
    }
  }
  if (route && top(route.stack) === 'flag') {
    if (event.kind === 'down' && event.x >= 0 && event.x <= VIEW.w && event.y >= 0 && event.y <= VIEW.h) leaveFlag();
    return;
  }
  if (route && top(route.stack) === 'story') {
    if (event.kind === 'down' && storyPointer === undefined
        && event.x >= 0 && event.x <= VIEW.w && event.y >= 0 && event.y <= VIEW.h) {
      storyPointer = event.id;
      storyCards.down(performance.now());
    } else if (event.id === storyPointer && (event.kind === 'up' || event.kind === 'cancel')) {
      storyPointer = undefined;
      if (event.kind === 'up') storyCards.up(performance.now());
      else storyCards.cancel(performance.now());
    }
    invalidate();
    return;
  }
  if (route && top(route.stack) === 'home' && home.asking) {
    if (event.kind === 'down') {
      const yes = homeReply(event.x, event.y);
      if (yes !== undefined) {
        home.ask(homeLeave(home.asking, yes, { flush: saver.flush, exit() {} }));
        invalidate();
      }
    }
    return;
  }
  if (route && top(route.stack) === 'settings') {
    const now = performance.now();
    if (route.changedAt === undefined || now - route.changedAt < FADE_MS) return;
    if (resetGuard.input(event, now)) {
      invalidate();
      return;
    }
  }
  if (event.kind === 'down') {
    const { x, y } = event;
    if (x < 0 || y < 0 || x > VIEW.w || y > VIEW.h) return;
    if (route) {
      homeFocus = -1;
      endlessFocus = -1;
      return tapRoute(x, y);
    }
    if (screen.at === 'paused') {
      const action = pauseHit(pauseState, x, y);
      if (action) return pauseAction(action);
    }
    if (screen.at === 'revive') return tapChance(x, y);
    if (screen.at === 'play' && world && hudHit(x, y, save.comfort.leftPause) === 'pause') {
      uiSound(liveSfx, 'tap');
      return pause();
    }
    if (screen.at === 'play' && world && cardsShown(world.status, pauseState)) return selectUpgrade(cardHit(x, y));
    if (screen.at === 'result' && !screen.queue.length && screen.outcome?.view.kind === 'won' && !screen.outcome.skippedCoins) {
      screen.outcome.skippedCoins = true;
      invalidate();
    }
    const hit = buttons.find(b => x >= b.x && x <= b.x + b.w && y >= b.y && y <= b.y + b.h);
    if (hit) { activate(hit); return; }
  }
  if (screen.at === 'play' && world?.status === 'playing') stick = stickEvent(stick, event);
});
if (dev) {
  let touchProbe: { start: number; points: Touch[] } | null = null;
  function trackTouch(touches: TouchList): void {
    if (!touchProbe) return;
    for (const point of Array.from(touches)) {
      const start = touchProbe.points.find(initial => initial.identifier === point.identifier);
      if (!start || Math.hypot(point.clientX - start.clientX, point.clientY - start.clientY) > 16) {
        touchProbe = null;
        return;
      }
    }
  }
  canvas.addEventListener('touchstart', event => {
    touchProbe = !touchProbe && event.touches.length === 3
      ? { start: event.timeStamp, points: Array.from(event.touches) } : null;
  }, { passive: true });
  canvas.addEventListener('touchmove', event => trackTouch(event.changedTouches), { passive: true });
  canvas.addEventListener('touchcancel', () => { touchProbe = null; }, { passive: true });
  canvas.addEventListener('touchend', event => {
    trackTouch(event.changedTouches);
    if (event.touches.length) return;
    const ended = touchProbe;
    touchProbe = null;
    if (!ended || event.timeStamp - ended.start > 270 || route || screen.at !== 'play' || landscape || pageAway) return;
    perf = perf ? null : perfNew();
    stick = releaseAll();
    invalidate();
  }, { passive: true });
}
watchBack(window, () => {
  if (landscape || pageAway || surfaceLost) return;
  if (!route && screen.at === 'revive') return tapChance(reviveLayout.refuse.x + 10, reviveLayout.refuse.y + 10);
  if (!route && (screen.at === 'play' || screen.at === 'paused')) return pauseBack();
  if (route && top(route.stack) === 'home' && !landscape && !pageAway && !surfaceLost) {
    if (!home.inspect.back(performance.now())) home.ask(homeBack(home.asking));
    invalidate();
  }
});
addEventListener('keydown', (e) => {
  void unlock(liveSfx);
  if ((e.key === 'Escape' || e.key === 'GoBack') && (screen.at === 'play' || screen.at === 'paused')) {
    e.preventDefault();
    return;
  }
  if (route && top(route.stack) === 'home' && (home.asking || e.key === 'Escape' || e.key === 'GoBack')) {
    e.preventDefault();
    return;
  }
  if (route && top(route.stack) === 'records' && !landscape && !pageAway && !surfaceLost &&
      !e.repeat && !e.ctrlKey && !e.altKey && !e.metaKey) {
    const now = performance.now();
    if (route.changedAt === undefined || now - route.changedAt >= FADE_MS) {
      const action = recordsBoard.key(e.key, e.shiftKey);
      if (action) {
        e.preventDefault();
        if (action !== 'handled') tapRecords(action.x, action.y, now);
        return;
      }
    }
  }
  if (route && top(route.stack) === 'home' && !landscape && !pageAway && !surfaceLost &&
      !e.repeat && !e.ctrlKey && !e.altKey && !e.metaKey) {
    if (home.inspect.key(e.key,performance.now())) {
      homeFocus = -1;
      e.preventDefault();
      invalidate();
      return;
    }
    if (e.key === 'Enter' || e.key === ' ') {
      const chosen = homeItems[Math.max(0, homeFocus)]!;
      homeFocus = -1;
      tapRoute(chosen.x + chosen.w / 2, chosen.y + chosen.h / 2);
      e.preventDefault();
      return;
    }
    if (e.key === 'Tab' || e.key.startsWith('Arrow')) {
      const back = e.shiftKey || e.key === 'ArrowLeft' || e.key === 'ArrowUp';
      const count = homeItems.length;
      homeFocus = homeFocus < 0 ? (back ? count - 1 : 0) : (homeFocus + (back ? -1 : 1) + count) % count;
      e.preventDefault();
      invalidate();
      return;
    }
  }
  if (route && top(route.stack) === 'medals' && !landscape && !pageAway && !surfaceLost &&
      !e.ctrlKey && !e.altKey && !e.metaKey) {
    if (medalOpen) {
      e.preventDefault();
      if (e.repeat) return;
      if (e.key.startsWith('Arrow')) {
        const delta = e.key === 'ArrowLeft' || e.key === 'ArrowUp' ? -1 : 1;
        const next = MEDAL_IDS.indexOf(medalOpen) + delta;
        return inspectMedal(MEDAL_IDS[(next + MEDAL_IDS.length) % MEDAL_IDS.length]!);
      }
      if (['Enter', ' ', 'Escape', 'GoBack'].includes(e.key)) inspectMedal(null);
      return;
    }
    if (!e.repeat && (e.key === 'Enter' || e.key === ' ')) {
      e.preventDefault();
      return inspectMedal(MEDAL_IDS[Math.ceil(medalList.offset / 130) * 2]!);
    }
    const motions: Record<string, number> = {
      ArrowDown: 130, ArrowUp: -130, PageDown: 910, PageUp: -910, Home: -MEDALS_SCROLL_MAX, End: MEDALS_SCROLL_MAX,
    };
    if (Object.hasOwn(motions, e.key)) {
      e.preventDefault();
      medalList = scrollMedals(medalList, motions[e.key]!);
      invalidate();
      return;
    }
  }
  if (route && top(route.stack) === 'brief' && !landscape && !pageAway && !surfaceLost &&
      !e.repeat && !e.ctrlKey && !e.altKey && !e.metaKey && ['Enter', ' ', 'i', 'I', 'm', 'M'].includes(e.key)) {
    e.preventDefault();
    if (e.key.toLowerCase() === 'm') tapRoute(360,410);
    else tapRoute(e.key.toLowerCase() === 'i' ? 310 : 530, 1175);
    return;
  }
  if (route && top(route.stack) === 'endless' && !landscape && !pageAway && !surfaceLost &&
      !e.repeat && !e.ctrlKey && !e.altKey && !e.metaKey) {
    if (e.key === 'Enter' || e.key === ' ') {
      const item = endlessItems[Math.max(0, endlessFocus)]!;
      tapRoute(item.x + item.w / 2, item.y + item.h / 2);
      e.preventDefault();
      return;
    }
    if (e.key === 'Tab' || e.key.startsWith('Arrow')) {
      const previous = e.shiftKey || e.key === 'ArrowLeft' || e.key === 'ArrowUp';
      const count = endlessItems.length;
      endlessFocus = endlessFocus < 0 ? (previous ? count - 1 : 0)
        : (endlessFocus + (previous ? -1 : 1) + count) % count;
      e.preventDefault();
      invalidate();
      return;
    }
  }
  if (route && top(route.stack) === 'missions' && !landscape && !pageAway && !surfaceLost &&
      !e.repeat && !e.ctrlKey && !e.altKey && !e.metaKey) {
    if (e.key === 'Enter' || e.key === ' ') {
      const tile = missionList.views[Math.max(0, missionFocus)]?.box;
      if (tile) tapRoute(tile.x + tile.w / 2, tile.y + tile.h / 2);
      e.preventDefault();
      return;
    }
    if (e.key === 'Tab' || e.key.startsWith('Arrow')) {
      const step = e.key === 'ArrowDown' ? 2 : e.key === 'ArrowUp' ? -2 : e.key === 'ArrowLeft' || e.shiftKey ? -1 : 1;
      const count = missionList.views.length;
      missionFocus = missionFocus < 0 ? 0 : (missionFocus + step + count) % count;
      e.preventDefault();
      invalidate();
      return;
    }
  }
  if (route && top(route.stack) === 'tribute') {
    if (!e.repeat && !landscape && !pageAway && !surfaceLost && (e.key === 'Enter' || e.key === ' ')) leaveTribute();
    return;
  }
  if (route && top(route.stack) === 'flag') {
    if (!e.repeat && !landscape && !pageAway && !surfaceLost && ['Enter', ' ', 'Escape', 'GoBack'].includes(e.key)) {
      e.preventDefault();
      leaveFlag();
    }
    return;
  }
  if (route && top(route.stack) === 'story' && (e.key === 'Escape' || e.key === 'GoBack')) {
    if (route.stack.length > 1) return leaveReplay();
    if (screen.at === 'result') {
      e.preventDefault();
      if (!e.repeat && storyPointer === undefined && !landscape && !pageAway && !surfaceLost) {
        const time = performance.now();
        storyCards.down(time);
        storyCards.up(time);
        invalidate();
      }
      return;
    }
    storyPointer = undefined;
    storyCards.leave();
    route = undefined;
    invalidate();
    return;
  }
  if (route && top(route.stack) === 'story' && (e.key === ' ' || e.key === 'Enter')) {
    if (!e.repeat && !landscape && !pageAway && !surfaceLost && storyPointer === undefined) {
      const time = performance.now();
      storyCards.down(time);
      storyCards.up(time);
      invalidate();
    }
    return;
  }
  if (route && (e.key === 'Escape' || e.key === 'GoBack') && !e.repeat) {
    e.preventDefault();
    if (top(route.stack) !== 'settings' || resetGuard.back().kind === 'pop') {
      const next = dispatch(route, 'menu.back');
      if (top(route.stack) === 'shop' && next === route) return;
      if (top(next.stack) === 'win') return finishCredits();
      if (top(route.stack) === 'credits' && top(next.stack) === 'credits') return;
      route = !inspected && top(next.stack) === 'title' ? undefined
        : { ...next, changedAt: performance.now(), pressed: null };
    }
    invalidate();
    return;
  }
  if (route && !(dev && !resetGuard.asking && !resetGuard.active && ['e', 'i'].includes(e.key.toLowerCase()))) {
    if (e.repeat || e.ctrlKey || e.altKey || e.metaKey) return;
    if (!dev || resetGuard.asking || resetGuard.active) return;
    if (e.key.toLowerCase() === 'l') i18n.setLang(((i18n.lang + 1) % 3) as Lang);
    if (e.key.toLowerCase() === 'n') {
      showNumbers = !showNumbers;
      invalidate();
    }
    return;
  }
  if (landscape || pageAway || surfaceLost || e.repeat || e.ctrlKey || e.altKey || e.metaKey || menuKey(e)) return;
  if (!route && screen.at === 'play' && world?.status === 'playing' && e.key.toLowerCase() === 'c' && valley.available()) {
    valley.switchView(valley.mode() === 'close' ? 'valley' : 'close');
    return;
  }
  if (dev) {
    const key = e.key.toLowerCase();
    if (key === 'v' && !route && screen.at === 'play' && world?.status === 'playing') {
      recorder = null;
      world.status = 'won';
      finishRun();
      return;
    }
    if (key === 'k' && !route && screen.at === 'play' && world?.status === 'playing') {
      recorder = null;
      world.p.hp = 0;
      world.status = 'lost';
      completeOrOffer(performance.now());
      return;
    }
    if (key === 'e' || key === 'i') {
      saver.flush();
      if (!storage.persistent) return;
      const now = new Date().toISOString();
      const stored = loadSave(storage, now);
      if (!storage.persistent || stored.kind === 'newer') return;
      if (key === 'e') window.prompt('Export Sherdil save', exportText(stored.save));
      else {
        const main = storage.get(SAVE_KEY), backup = storage.get(BACKUP_KEY);
        const raw = window.prompt('Import Sherdil save');
        if (!raw) return;
        const next = importText(raw, now);
        if (next.kind !== 'ok' || storage.get(SAVE_KEY) !== main || storage.get(BACKUP_KEY) !== backup) return;
        if (storage.persistent && writeSave(storage, next.save, now).kind === 'ok' && storage.persistent) location.reload();
      }
      return;
    }
    const speed = speedForKey(e.key);
    if (speed !== null) {
      loop = loopSpeed(loop, speed);
      return;
    }
  }
  if (e.key === 'Escape' || e.key.toLowerCase() === 'p') {
    if (screen.at === 'missions' && e.key === 'Escape') return toHome();
    if ((screen.at === 'brief' || screen.at === 'guide' || screen.at === 'records') && e.key === 'Escape') {
      screen = screen.at === 'records' ? leaveJournal(screen) : screen.from;
      focus = -1;
      buttons = [];
      invalidate();
    } else if (screen.at === 'paused' || screen.at === 'play') pauseBack();
    return;
  }
  if (screen.at !== 'play') return;
  if (world?.status === 'playing') held.add(e.key.toLowerCase());
  if (world && cardsShown(world.status, pauseState)) selectUpgrade(keyCard(e.key, dev));
});
addEventListener('keyup', (e) => { held.delete(e.key.toLowerCase()); });
watchContext(canvas, () => {
  surfaceLost = true;
  syncAvailability();
}, () => {
  surfaceLost = false;
  layout();
});
blockGestures(canvas);
watchSize(window, layout);
layout();
if (dev && new URLSearchParams(location.search).get('stress') === '1') startStress();

let syncingDaily = false;
async function reconnectDaily(): Promise<void> {
  if (syncingDaily || !save.daily.unsentDay || profile.status === 'future') return;
  syncingDaily = true;
  const before = { ...save, daily: { ...save.daily }, medals: { ...save.medals } };
  try {
    const next = await syncDaily(before, systemClock().today(), offlineNet);
    // Acknowledgement is bookkeeping only. A later kit change, reward or
    // imported save takes precedence over an older answer.
    if (next !== before && profile.persistDaily(before, next)) invalidate();
  } finally {
    syncingDaily = false;
  }
}
void reconnectDaily();
window.addEventListener('online', reconnectDaily);

const calendar = watchIstDay(() => {
  if (!route) return;
  const id = top(route.stack);
  if (id === 'home') home.enter();
  if (id === 'home' || id === 'daily') invalidate();
});

// A trip to the lock screen or another tab must never cost the player a mission.
watchPage(window, document, () => {
  saver.flush();
  pageAway = true;
  calendar.pause();
  void setHidden(liveSfx, true);
  if (music) stopMusic(music);
  resetInput(true);
  syncAvailability();
}, () => {
  pageAway = false;
  calendar.refresh();
  void setHidden(liveSfx, false).then(syncScore);
  syncAvailability();
});
