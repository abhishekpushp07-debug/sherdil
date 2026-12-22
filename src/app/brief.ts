import { isDev } from '../platform/page.ts';
import { planCache } from '../render/plan.ts';
import { missionById } from '../core/data/missions.ts';
import { GOLD, NIGHT, PAPER } from '../render/cover.ts';
import { drawLocation } from '../render/missions.ts';
import { box, disc, line, text, type Ctx } from '../render/primitives.ts';
import { drawScreen } from './drawScreen.ts';
import type { Controller } from './router.ts';
import { SCREENS, type Box } from './screens.ts';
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

const missionPlans = planCache();
const layout = SCREENS.find(screen => screen.id === 'brief')!;
const story = { ...layout, elements: layout.elements.filter(e => e.content === 'mN.brief') };
const head = layout.elements.find(e => e.content === 'mN.name')!;
const panel = layout.elements.find(e => e.content === 'map plan')!;

const surveyBox = {x:40,y:panel.y,w:640,h:panel.h};

function viewSwitch(c: Ctx, map: boolean) {
  // The folded sheet swaps to the plan. The return button sits entirely
  // outside its 500-unit image so it can never hide a route marker.
  const x = map ? 661 : 617;
  box(c,x-39,598,78,70,'#071b2eef','#e5c08a',12);
  if (map) return text(c,'3D',x,633,28,GOLD,'center',true);
  for (let i=0;i<4;i++) {
    const left = x-21+14*i, top = 619-(i%2)*6;
    line(c,left,top,left,top+33,GOLD,3);
    if (i===3) break;
    const next = 619-((i+1)%2)*6;
    line(c,left,top,left+14,next,GOLD,3);
    line(c,left,top+33,left+14,next+33,GOLD,3);
  }
}

type BriefOptions = {
  survey?(c: Ctx, mission: MissionDef, bounds: Box, now: number): boolean;
  dismiss?(): void;
  selected(): number;
  getSave(): Save;
  t: Translate;
  atlas?: HTMLImageElement;
  plans?: ReturnType<typeof planCache>;
};

export function createBriefController(options: BriefOptions) {
  const { t } = options;
  const plans = options.plans ?? missionPlans;
  const dev = typeof location !== 'undefined' && isDev(location.search);
  let map = false, canSwitch = false;
  let plan: HTMLCanvasElement | undefined;
  let mission: MissionDef;
  let profile: Save;

  return {
    enter() {
      plan = undefined;
      canSwitch = map = false;
      mission = missionById(options.selected());
      profile = options.getSave();
    },
    get id() { return mission.id; },
    leave() { canSwitch = false; options.dismiss?.(); },
    switchPanel(x: number, y: number) {
      if (!canSwitch || x<surveyBox.x || x>704 || y<panel.y || y>panel.y+panel.h) return false;
      map = !map;
      return true;
    },
    action(content: string) {
      const selected = briefAction(content, mission.id);
      if (selected?.kind === 'start') return { kind: 'push', id: 'hud' };
      if (selected?.kind === 'back') return { kind: 'pop' };
      return { kind: 'stay' };
    },
    draw(c,now = 0) {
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
      const live = !map && !!options.survey?.(c,mission,surveyBox,now);
      if (!map) canSwitch = live;
      if (live) {
        box(c, surveyBox.x-3,panel.y-3,surveyBox.w+6,panel.h+6,'transparent','#bf9b62',4);
      } else {
        box(c, panel.x - 9, panel.y - 9, panel.w + 18, panel.h + 18, '#091c2cc5', '#bf9b62', 10);
        if (!plan) {
          const started = dev ? performance.now() : 0;
          plan = plans.get(mission);
          if (dev) console.info('Brief plan', mission.id, performance.now() - started, 'ms');
        }
        c.drawImage(plan, panel.x, panel.y);
        box(c, panel.x, panel.y, panel.w, panel.h, 'transparent', NIGHT);
      }
      if (canSwitch) viewSwitch(c,map);
      drawScreen(c, story, () => t(key + '.brief'));
      const earned = ticks(profile, mission.id);
      box(c, 40, 850, 640, 150, '#112c3c', '#244659', 12);
      starGoals(mission).forEach((goal, i) => {
        const y = 876 + i * 49;
        box(c, 65, y - 13, 26, 26, earned[i] ? GOLD : NIGHT, '#718e9d', 5);
        if (earned[i]) {
          line(c, 70, y, 77, y + 6, NIGHT, 4);
          line(c, 77, y + 6, 86, y - 6, NIGHT, 4);
        }
        text(c, goalText(goal, t), 114, y, 26, earned[i] ? GOLD : PAPER, 'left', true);
      });
      const [reward, best] = rewardPanel(mission, profile, t);
      box(c, 40, 1010, 640, 70, '#17332f', '#34584a', 10);
      text(c, reward!, 360, best ? 1030 : 1045, 25, GOLD, 'center', true);
      if (best) text(c, best, 360, 1061, 22, PAPER, 'center');
      for (const button of layout.elements) {
        if (button.kind !== 'button') continue;
        const primary = button.content === 'menu.play';
        const { x, y, w, h } = button;
        if (button.content === 'brief.hazards') {
          const mid = x + w / 2;
          disc(c, mid, y + 26, 18, NIGHT, GOLD, 3);
          text(c, 'i', mid, y + 26, 26, GOLD, 'center', true);
          text(c, t(button.content), mid, y + 68, 22, PAPER, 'center', true);
          continue;
        }
        box(c, x, y, w, h, primary ? GOLD : '#173543', primary ? '#ffdb9c' : '#406173', 11);
        text(c, t(button.content), x + w / 2, y + h / 2, primary ? 36 : 28, primary ? NIGHT : PAPER, 'center', true);
      }
    },
  } satisfies Controller & { readonly id: number; switchPanel(x:number,y:number): boolean };
}

export function ticks(save: Pick<Save, 'stars' | 'marks'>, id: number): [boolean, boolean, boolean] {
  const marks = save.marks[id];
  const win = (save.stars[id] ?? 0) > 0;
  return [win, win && !!marks?.quick, win && !!marks?.healthy];
}

export function rewardPanel(m: MissionDef, save: Pick<Save, 'stars' | 'best'>, t: Translate): string[] {
  const reward = rewardLine(m, save.stars[m.id] ?? 0, t);
  const best = bestLine(m, save, t);
  return best ? [reward, best] : [reward];
}

export function briefAction(content: string, mission: number) {
  if (content === 'menu.play') return { kind: 'start', mission } as const;
  if (content === 'menu.back' || content === 'Escape' || content === 'GoBack') return { kind: 'back' } as const;
  return null;
}
