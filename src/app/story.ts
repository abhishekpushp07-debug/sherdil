import { skipProgress, skipSeconds, type Comfort } from '../render/comfort.ts';
import { drawTiranga } from '../render/tiranga.ts';
import { drawScreen } from './drawScreen.ts';
import { SCREENS } from './screens.ts';
import { drawStoryPicture, type StoryArt } from '../render/storyPicture.ts';
import { box, text, line, type Ctx } from '../render/primitives.ts';
import { GOLD, NIGHT, PAPER } from '../render/cover.ts';
import type { StillKey } from '../render/stills.ts';
import type { Controller } from './router.ts';
import type { Save } from './save.ts';

export type StorySet = 'intro' | 'part2' | 'end10' | 'end20';

export const STORY_SETS = Object.freeze({
  intro: Object.freeze(['story.1', 'story.2', 'story.3', 'story.4', 'story.5', 'story.6'] as const),
  part2: Object.freeze(['story.p2.1', 'story.p2.2', 'story.p2.3'] as const),
  end10: Object.freeze(['story.end1'] as const),
  end20: Object.freeze(['story.end2'] as const),
} satisfies Record<StorySet, readonly [StillKey, ...StillKey[]]>);

export type StoryEvent =
  | { readonly kind: 'play'; readonly mission: number }
  /** Emit this event when a mission ends in a win. */
  | { readonly kind: 'won'; readonly mission: number };

export function setFor(event: StoryEvent, save: Save): StorySet | null {
  if (event.kind === 'play') {
    if (!save.seen.includes('story.intro')) return 'intro';
    if (event.mission === 11 && !save.seen.includes('story.part2')) return 'part2';
  } else {
    if (event.mission === 10 && !save.seen.includes('story.end10')) return 'end10';
    if (event.mission === 20 && !save.seen.includes('story.end20')) return 'end20';
  }
  return null;
}

export function markStory(save: Save, set: StorySet): Save {
  const key = `story.${set}`;
  return save.seen.includes(key) ? save : { ...save, seen: [...save.seen, key] };
}

export type StoryCard = {
  readonly kind: 'card';
  readonly set: StorySet;
  readonly index: number;
  readonly key: StillKey;
  readonly pressedAt: number | null;
  readonly replay?: readonly StillKey[];
};

type StoryDone = { readonly kind: 'done'; readonly set: StorySet };
export type StoryState = StoryCard | StoryDone;

export function startStory(set: StorySet): StoryCard {
  return { kind: 'card', set, index: 0, key: STORY_SETS[set][0], pressedAt: null };
}

export function next({ set, index, replay }: StoryCard): StoryState {
  const following = index + 1;
  const key = (replay ?? STORY_SETS[set])[following];
  return key ? { kind: 'card', set, index: following, key, pressedAt: null, ...(replay && { replay }) } : { kind: 'done', set };
}

export const STORY_HOLD_MS = 1_000;

export function press(state: StoryState, nowMs: number): StoryState {
  if (state.kind === 'done' || state.pressedAt !== null) return state;
  return { ...state, pressedAt: nowMs };
}

export function tick(state: StoryState, nowMs: number, holdMs = STORY_HOLD_MS): StoryDone | null {
  if (state.kind === 'done' || state.pressedAt === null || nowMs - state.pressedAt < holdMs) return null;
  return { kind: 'done', set: state.set };
}

export function release(state: StoryState, nowMs: number, holdMs = STORY_HOLD_MS): StoryState {
  if (state.kind === 'done' || state.pressedAt === null || nowMs < state.pressedAt) return state;
  return tick(state, nowMs, holdMs) ?? next(state);
}

export function cancel(state: StoryState): StoryState {
  if (state.kind === 'done' || state.pressedAt === null) return state;
  return { ...state, pressedAt: null };
}

export function replayKeys(save: Save): StillKey[] {
  const order: StorySet[] = ['intro', 'end10', 'part2', 'end20'];
  return order.flatMap<StillKey>(set => save.seen.includes('story.' + set) ? STORY_SETS[set] : []);
}

export type StoryController = Controller & {
  readonly musicTrack: 'chowki';
  replay(save: Save, back: () => void): void;
  readonly state: StoryState;
  start(set: StorySet, destination?: () => void, timing?: { readonly waitMs: number; readonly nowMs: number }): void;
  down(nowMs: number): void;
  up(nowMs: number): void;
  cancel(nowMs: number): void;
  tick(nowMs: number): void;
};

export function createStoryController(set: StorySet, onDone?: (set: StorySet, nowMs: number) => void,
  view?: {
    t: (key: string) => string; art: StoryArt; reduced: () => boolean; invalidate(): void;
    holdChoice?: () => Comfort['holdSkip'];
  },
): StoryController {
  let state: StoryState = startStory(set);
  let previous: StoryCard | undefined;
  let changedAt = 0;
  let waitMs = 0;
  let destination: (() => void) | undefined;
  const holdChoice = () => view?.holdChoice?.() ?? 'normal';
  const holdMs = () => skipSeconds(holdChoice()) * 1000;
  function update(nextState: StoryState, nowMs: number): void {
    if (nextState === state) return;
    previous = state.kind === 'card' && nextState.kind === 'card' ? state : undefined;
    changedAt = nowMs;
    const replay = state.kind === 'card' && state.replay;
    state = nextState;
    if (state.kind === 'done') {
      const go = destination;
      destination = undefined;
      if (!replay) onDone?.(state.set, nowMs);
      go?.();
    }
  }

  return {
    musicTrack: 'chowki',
    draw(c, now) {
      if (!view || state.kind !== 'card') return;
      text(c, view.t('menu.story'), 360, 81, 34, PAPER, 'center', true);
      line(c, 65, 81, 211, 81, '#a48c63', 1.5);
      line(c, 509, 81, 655, 81, '#a48c63', 1.5);
      const still = view.reduced();
      const alpha = previous && !still ? fadeAlpha(now - changedAt) : 1;
      const flag = state.key === 'story.p2.1' || state.key === 'story.end1';
      const seconds = still ? 0 : now / 1000;
      if (previous && alpha < 1) paint(c, previous, view.art, view.t, seconds, 1);
      else previous = undefined;
      paint(c, state, view.art, view.t, seconds, alpha);
      if (previous || (flag && !still) || state.pressedAt !== null) view.invalidate();
      line(c, 40, 681, 680, 681, GOLD, 2);
      box(c, advance.x, advance.y, advance.w, advance.h, GOLD, undefined, 12);
      text(c, view.t(advance.content), 360, 1115, 32, NIGHT, 'center', true);
      drawScreen(c, hint, view.t);
      if (state.pressedAt !== null) {
        const progress = skipProgress((now - state.pressedAt) / 1000, holdChoice());
        line(c, 221, 1153, 221 + 278 * progress, 1153, '#844918', 4);
      }
    },
    get state() { return state; },
    replay(save, back) {
      const keys = replayKeys(save);
      if (!keys[0]) return back();
      previous = undefined;
      waitMs = 0;
      destination = back;
      state = { ...startStory('intro'), key: keys[0], replay: keys };
    },
    start(nextSet, go, timing) {
      previous = undefined;
      changedAt = timing?.nowMs ?? 0;
      const delay = timing?.waitMs ?? 0;
      waitMs = Number.isFinite(changedAt) && Number.isFinite(delay) ? Math.max(0, delay) : 0;
      destination = go;
      state = startStory(nextSet);
    },
    enter() {},
    leave() { state = cancel(state); },
    action() { return { kind: 'stay' }; },
    down(nowMs) {
      // Only a press that begins on an unlocked card can advance or skip it.
      if (waitMs > 0 && nowMs - changedAt < waitMs) return;
      state = press(state, nowMs);
    },
    up(nowMs) { update(release(state, nowMs, holdMs()), nowMs); },
    cancel() { state = cancel(state); },
    tick(nowMs) {
      const done = tick(state, nowMs, holdMs());
      if (done) update(done, nowMs);
    },
  };
}

function paint(c: Ctx, card: StoryCard, art: StoryArt, t: (key: string) => string, seconds: number, alpha: number): void {
  c.save();
  c.globalAlpha *= alpha;
  c.save();
  c.translate(40, 160);
  drawStoryPicture(c, card.key, art);
  if (art.campaign.naturalWidth && (card.key === 'story.p2.1' || card.key === 'story.end1')) drawTiranga(c, seconds);
  c.restore();
  const words = cardText(card, t);
  if (alpha < 1) box(c, 40, 720, 640, 330, NIGHT);
  drawScreen(c, copy, key => key === 'story.N' ? words.line : words.counter, { heading: 'story.N' });
  c.restore();
}

const layout = SCREENS.find(screen => screen.id === 'story')!;
const advance = layout.elements.find(e => e.content === 'story.next')!;
const hint = { ...layout, elements: layout.elements.filter(e => e.content === 'story.skip') };
const copy = { ...layout, elements: layout.elements.filter(e => e.content === 'story.N' || e.content === 'N / 6') };

export function cardText(card: StoryCard, t: (key: string) => string) {
  return { line: t(card.key), counter: `${card.index + 1} / ${(card.replay ?? STORY_SETS[card.set]).length}` };
}

export const STORY_FADE_MS = 300;

export function fadeAlpha(elapsed: number): number {
  const t = Math.min(1, Math.max(0, elapsed / STORY_FADE_MS));
  return t * t * (3 - 2 * t);
}

export function afterResult<T>(result: { missionId: number; won: boolean }, save: Save, destination: T): T | StorySet {
  if (!result.won) return destination;
  return setFor({ kind: 'won', mission: result.missionId }, save) ?? destination;
}
