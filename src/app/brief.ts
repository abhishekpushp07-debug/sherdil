import { missionById } from '../core/data/missions.ts';
import { GOLD, NIGHT, PAPER } from '../render/cover.ts';
import { drawLocation } from '../render/missions.ts';
import { box, text } from '../render/primitives.ts';
import { drawScreen } from './drawScreen.ts';
import type { Controller } from './router.ts';
import { SCREENS } from './screens.ts';
import type { MissionDef } from '../core/types.ts';
import { cardName } from '../render/collection.ts';
import { clockText, numberText } from './format.ts';
import type { Save } from './save.ts';

type Translate = (key: string) => string;

export type StarGoals = [
  { kind: 'win' },
  { kind: 'time'; seconds: number } | { kind: 'kills'; kills: number },
  { kind: 'damage'; maxDamage: number },
];
export type StarGoal = StarGoals[number];

function usesKillTarget(objective: MissionDef['objective']): boolean {
  return objective.kind === 'survive' || objective.kind === 'hold';
}

export function starGoals({ objective, par }: MissionDef): StarGoals {
  return [
    { kind: 'win' },
    usesKillTarget(objective) ? { kind: 'kills', kills: par.kills } : { kind: 'time', seconds: par.seconds },
    { kind: 'damage', maxDamage: par.hpLoss },
  ];
}

export function goalText(goal: StarGoal, t: Translate): string {
  switch (goal.kind) {
    case 'win': return t('star.win');
    case 'kills': return `${t('brief.star.kills')} ${numberText(goal.kills)}`;
    case 'time': return `${t('brief.star.time')} ${clockText(goal.seconds)}`;
    case 'damage': return `${t('brief.star.hp')} ${numberText(goal.maxDamage)}`;
  }
}

export function rewardLine({ reward }: Pick<MissionDef, 'reward'>, stars: number, t: Translate): string {
  if (stars > 0) return t('brief.earned');
  switch (reward.kind) {
    case 'weapon':
    case 'passive': return cardName(t(`card.${reward.id}`));
    case 'saathi': return reward.kinds.map(kind => cardName(t(`card.saathi.${kind}`))).join(' · ');
    case 'mode': return t('menu.endless');
    case 'coins': return `${numberText(reward.amount)} ${t('reward.coins')}`;
  }
}

export function bestLine(mission: MissionDef, save: Pick<Save, 'best' | 'stars'>, t: Translate): string | null {
  const best = save.best[mission.id];
  if (!best) return null;
  const hasTime = best.seconds > 0;
  if (usesKillTarget(mission.objective)) {
    const won = hasTime || (save.stars[mission.id] ?? 0) > 0;
    return won ? `${t('brief.best.kills')} ${numberText(best.kills)}` : null;
  }
  return hasTime ? `${t('brief.best.time')} ${clockText(best.seconds)}` : null;
}

const layout = SCREENS.find(screen => screen.id === 'brief')!;
const story = { ...layout, elements: layout.elements.filter(e => e.content === 'mN.brief') };
const head = layout.elements.find(e => e.content === 'mN.name')!;

type BriefOptions = {
  selected(): number;
  getSave(): Save;
  t: Translate;
  atlas?: HTMLImageElement;
};

export function createBriefController(options: BriefOptions) {
  const { t } = options;
  let mission: MissionDef;
  let profile: Save;

  return {
    enter() {
      mission = missionById(options.selected());
      profile = options.getSave();
    },
    get id() { return mission.id; },
    leave() {},
    action() { return { kind: 'stay' }; },
    draw(c) {
      const key = 'm' + mission.id;
      if (options.atlas) drawLocation(c, options.atlas, mission.id, 0, 0, 720, 760);
      const fade = c.createLinearGradient(0, 0, 0, 760);
      fade.addColorStop(0, '#061725e8');
      fade.addColorStop(.4, '#09213855');
      fade.addColorStop(1, NIGHT);
      c.fillStyle = fade;
      c.fillRect(0, 0, 720, 760);
      const stars = profile.stars[mission.id] ?? 0;
      box(c, 40, head.y + 3, 72, 60, '#102937e0', '#af915e', 10);
      text(c, String(mission.id).padStart(2, '0'), 76, 74, 30, GOLD, 'center', true);
      text(c, t(key + '.name'), 360, 74, 40, PAPER, 'center', true);
      text(c, '★'.repeat(stars) + '☆'.repeat(3 - stars), 632, 74, 24, GOLD, 'center');
      drawScreen(c, story, () => t(key + '.brief'));
    },
  } satisfies Controller & { readonly id: number };
}
