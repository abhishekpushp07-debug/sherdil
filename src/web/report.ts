import { formatCoins } from '../app/economy.ts';
import { shortName, topWeapons } from '../app/results.ts';
import type { World } from '../core/types.ts';
import { drawStatRows } from '../render/result.ts';
import { clockText, numberText } from '../app/format.ts';
import type { MissionBrief } from '../app/briefing.ts';
import type { ResultSummary } from '../app/summary.ts';
import type { Ctx } from '../render/draw.ts';
import type { Unlocks } from '../app/unlocks.ts';
import { cardName } from '../render/collection.ts';
import { drawSummary } from '../render/summary.ts';

type Label = (key: string) => string;
type Criterion = NonNullable<MissionBrief['starCriteria']>[number];

export function goalLabel(criterion: Criterion, L: Label): string {
  switch (criterion.kind) {
    case 'win': return L('brief.win');
    case 'kills': return L('brief.minimumKills').replace('{n}', String(criterion.kills));
    case 'time': return L('brief.timeLimit') + ' ' + clockText(criterion.seconds);
    case 'damage': return L('brief.damageLimit') + ' ' + criterion.maxDamage;
  }
}

export function drawReport(c: Ctx, run: ResultSummary, L: Label, unlocked: Unlocks, atlas?: HTMLImageElement): void {
  const rewards = [
    ...unlocked.weapons.map(id => cardName(L('card.' + id))),
    ...unlocked.passives.map(id => cardName(L('card.' + id))),
    ...unlocked.saathi.map(id => cardName(L('card.saathi.' + id))),
  ];
  if (unlocked.endless) rewards.push(L('menu.endless'));
  const endless = run.kind === 'endless';
  const fraction = Math.round((run.elapsed - run.seconds) * 100);
  const time = clockText(run.seconds) + (fraction && !endless ? '.' + String(fraction).padStart(2, '0') : '');
  const best = endless ? clockText(run.after) : [
    run.after.stars ? '★ ' + run.after.stars : null,
    run.after.seconds === null ? null : clockText(run.after.seconds),
    L('hud.kills') + ' ' + numberText(run.after.kills ?? 0),
  ].filter(Boolean).join('  ·  ');
  const changes = endless ? [run.record] : Object.values(run.records);
  const recordLabel = changes.includes('improved') ? 'result.improved'
    : changes.includes('first') ? 'result.first' : 'result.best';
  drawSummary(c, {
    comparison: endless ? {
      label: run.before > 0 ? L('report.previous') : '',
      value: !run.before ? L('report.firstTime') : run.delta === 0 ? L('report.matched')
        : (run.delta > 0 ? '+' : '−') + clockText(Math.abs(run.delta)),
    } : null,
    title: L(endless ? 'app.operation' : 'm' + run.missionId + '.name'),
    headline: L(endless ? 'menu.endless' : run.won ? 'result.won' : 'result.lost'),
    success: run.won || endless,
    score: endless ? time : '★'.repeat(run.stars) + '☆'.repeat(3 - run.stars),
    stats: [
      { label: L('hud.kills'), value: numberText(run.kills) },
      { label: L('hud.level'), value: String(run.level) },
      endless ? { label: L('result.hurt'), value: String(Math.ceil(run.damageTaken)) }
        : { label: L('brief.time'), value: time },
    ],
    goals: run.criteria?.map(item => ({
      label: goalLabel(item, L), earned: item.earned,
      actual: item.kind === 'damage' ? String(Math.ceil(run.damageTaken * 100) / 100)
        : item.kind === 'time' ? time : item.kind === 'kills' ? numberText(run.kills) : '',
    })) ?? [],
    rewards: rewards.length ? L('reward.unlocked') + ' ' + rewards.join('  ·  ') : '',
    best: L(recordLabel) + '  ·  ' + best,
  }, run.missionId, atlas);
}

export function endlessStats(world: World, earned: number) {
  return { earned, weapons: topWeapons(world.stats.byWeapon) };
}

export function drawEndlessStats(c: Ctx, stats: ReturnType<typeof endlessStats>, L: Label): void {
  drawStatRows(c, { x: 36, y: 748, w: 648, h: 170 },
    [{ label: L('reward.coins'), value: formatCoins(stats.earned) }],
    { title: L('card.num.damage'), rows: stats.weapons.map(({ key, value }) =>
      ({ label: shortName(L(key)), value: numberText(value) })) });
}
