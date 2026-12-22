import { starsPopping } from '../render/anim.ts';
import { formatCoins, type settle } from '../app/economy.ts';
import { numberText } from '../app/format.ts';
import { howFar, tipKey } from '../app/result-loss.ts';
import { coinsShown, newBest, newStarBonus, resultView, rewardLine, shortName, topWeapons, starCues, starsShown, statRows, type ResultView } from '../app/results.ts';
import { resultButtonId, resultScreen } from '../app/result-buttons.ts';
import type { ResultSummary } from '../app/summary.ts';
import { result } from '../core/sim.ts';
import type { World } from '../core/types.ts';
import { GOLD, NIGHT, PAPER } from '../render/cover.ts';
import { drawLocation } from '../render/missions.ts';
import { box, text, type Ctx } from '../render/primitives.ts';
import { drawCoins, drawStars, drawStatRows, drawLost } from '../render/result.ts';

type Label = (key: string) => string;
type Actions = { star?(step: 0 | 1 | 2): void; coin?(): void; again: () => void; home: () => void; next: () => void; onDouble: (() => void) | undefined; doubleLabel: string };
type Button = (label: string, x: number, y: number, w: number, h: number, go: () => void, color?: string) => void;
export type Outcome = {
  view: ResultView;
  earned: number;
  missionBonus: number;
  double: 'ready' | 'pending' | 'paid' | 'off';
  weapons: ReturnType<typeof topWeapons>;
  reward: readonly string[] | null;
  loss: { progress: number; tip: string } | null;
  started: number | null;
  shown: number;
  lastCoins?: number;
  skippedCoins: boolean;
  best: ReturnType<typeof newBest>;
  bonus: ReturnType<typeof newStarBonus>;
};

export function outcome(world: World, seed: number, summary: ResultSummary,
  earnings: Pick<ReturnType<typeof settle>, 'earned' | 'missionBonus'>, sample = false): Outcome | null {
  const { earned, missionBonus } = earnings;
  if (summary.kind === 'endless') return null;
  const run = { ...result(world, seed), seconds: summary.seconds };
  return {
    double: !sample && run.won && earned > 0 ? 'ready' : 'off',
    earned, missionBonus, weapons: topWeapons(world.stats.byWeapon),
    view: resultView(run, earned), best: newBest(summary.before, run),
    bonus: newStarBonus(summary.before.stars, run.stars),
    reward: run.won ? rewardLine(world.m.reward, summary.before.stars > 0) : null,
    loss: run.won ? null : { progress: howFar(world), tip: tipKey(world.stats.hurtBy) },
    started: null, shown: 0, skippedCoins: false,
  };
}

function header(c: Ctx, atlas: HTMLImageElement, view: ResultView, L: Label): void {
  box(c, 0, 0, 720, 1280, NIGHT);
  c.save();
  c.imageSmoothingQuality = 'high';
  drawLocation(c, atlas, view.mission, 0, 0, 720, 510);
  const shade = c.createLinearGradient(0, 0, 0, 510);
  shade.addColorStop(0, '#06152038');
  shade.addColorStop(.32, '#06152026');
  shade.addColorStop(.54, '#061520bb');
  shade.addColorStop(1, NIGHT);
  c.fillStyle = shade;
  c.fillRect(0, 0, 720, 511);
  c.shadowColor = '#07131d';
  c.shadowBlur = 9;
  c.shadowOffsetY = 2;
  text(c, L('brief.mission') + ' ' + String(view.mission).padStart(2, '0') + '   ·   ' + L('m' + view.mission + '.name'),
    360, 239, 28, PAPER, 'center', true);
  c.restore();
}

export function drawOutcome(c: Ctx, state: Outcome, now: number, reduced: boolean, L: Label,
  atlas: HTMLImageElement, button: Button, actions: Actions): boolean {
  const { view, reward } = state;
  const elements = resultScreen(view, actions.onDouble ? { onDouble: actions.onDouble } : {}).elements;
  const area = (name: string) => elements.find(e => e.content === name)!;
  header(c, atlas, view, L);
  const title = area(view.kind === 'won' ? 'result.won' : 'result.lost');
  text(c, L(title.content), 360, title.y + title.h / 2, 52, view.kind === 'won' ? GOLD : PAPER, 'center', true);
  const best = state.best === 'kills' ? 'result.kills' : state.best === 'seconds' ? 'result.time' : null;
  const rows = statRows(view).map(({ key, value }) => ({
    label: L(key), value, marker: key === best ? L('result.improved') : undefined,
  }));
  const damage = {
    title: L('card.num.damage'),
    rows: state.weapons.map(({ key, value }) => ({ label: shortName(L(key)), value: numberText(value) })),
  };
  let animating = false;
  if (view.kind === 'won') {
    state.started ??= now;
    const elapsed = reduced ? Infinity : (now - state.started) / 1000;
    const filled = starsShown(view.stars, elapsed);
    if (!reduced) for (const cue of starCues(state.shown, filled)) actions.star?.(cue.step);
    state.shown = filled;
    drawStars(c, area('three stars'), view.stars, elapsed);
    drawStatRows(c, area('kills, time, health lost'), rows, damage);
    const coins = area('coins earned; reward.unlocked');
    const amount = coinsShown(view.coins, view.stars, elapsed, state.skippedCoins);
    if (amount > (state.lastCoins ?? 0)) actions.coin?.();
    state.lastCoins = amount;
    drawCoins(c, coins, (state.double === 'paid' ? '2× ' : '') + L('reward.coins'), amount);
    const { count, coins: bonus } = state.bonus;
    if (count && state.earned) text(c, L('result.newstars') + '   ' + count + '   ·   +' + formatCoins(bonus),
      360, coins.y + coins.h - 21, 24, GOLD, 'center', true);
    if (state.missionBonus) text(c, L('brief.mission') + '   +' + formatCoins(state.missionBonus),
      360, coins.y + coins.h + 28, 24, GOLD, 'center', true);
    if (reward?.length) text(c, L('reward.unlocked') + ' ' + reward.map(L).join('  ·  '),
      360, coins.y + coins.h + (count ? 28 : -22), 24, PAPER, 'center', true);
    animating = starsPopping(elapsed, view.stars) || amount < view.coins;
  } else if (state.loss) {
    if (state.earned) drawCoins(c, { x: 110, y: 1040, w: 500, h: 110 }, L('reward.coins'), state.earned);
    rows[2] = { label: L('result.far'), value: state.loss.progress + '%', marker: undefined };
    drawLost(c, { stats: area('kills, time, how far'), tip: area('value:tip') }, rows, L(state.loss.tip), damage);
  }
  for (const { content, x, y, w, h } of elements) {
    const id = resultButtonId(content);
    if (id === 'double') {
      if (actions.onDouble) button(actions.doubleLabel, x, y, w, h, actions.onDouble, '#815721');
    } else if (id) button(L(content), x, y, w, h, actions[id],
      id === 'home' ? '#294558' : id === 'next' ? '#935020' : undefined);
  }
  return animating;
}
