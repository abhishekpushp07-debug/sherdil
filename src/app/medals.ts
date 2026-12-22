import table from '../../design/medals.json' with { type: 'json' };
import { MAX_WEAPON_LEVEL, WEAPON_IDS } from '../core/data/arsenal.ts';
import { ENDLESS, MISSIONS } from '../core/data/missions.ts';
import { seconds, starFlags, stars } from '../core/sim.ts';
import { totalStars } from './progress.ts';
import { addCoins, awardMedal, recordMarks, type Save } from './save.ts';
import { toliNow, toliOnWin } from './toli.ts';
import type { EnemyKind, GameEvent, HurtBy, RunResult, SaathiKind, WeaponId, World } from '../core/types.ts';

export const MEDAL_IDS = [
  'pehli_jeet', 'sher_choti', 'tilak', 'taare_15', 'taare_30', 'taare_45', 'taare_60',
  'dher_100', 'dher_1000', 'dher_5000', 'dher_20000', 'dher_run_500', 'dher_run_1000',
  'bunker_20', 'sniper_50', 'top_30', 'drone_100', 'bhaari_100', 'tez_300', 'boss_5',
  'bina_kharonch', 'ek_saans', 'sehatmand_10', 'tezi_10', 'teen_taare_10',
  'insas_8', 'teen_ustaad', 'sirf_insas', 'poori_toli', 'toli_5', 'akela',
  'kandha', 'do_kandhe', 'pul_band', 'patthar_se_bache', 'andhere_ka_raja', 'ghere_se_bahar',
  'endless_5', 'endless_10', 'endless_20', 'roz_7', 'roz_30', 'azaadi', 'gantantra',
  'vijay_diwas', 'shraddhanjali',
] as const;

export type MedalId = typeof MEDAL_IDS[number];
export type Medal = Readonly<{ id: MedalId; name: string; how: string; coins: number }>;
export const MEDALS: readonly Medal[] = table as Medal[];

export type RunFacts = Readonly<Omit<RunResult, 'seed' | 'level'> & {
  kind: 'run';
  quick: boolean;
  healthy: boolean;
  today: string;
  byKind: Readonly<Record<EnemyKind, number>>;
  hurtBy: Readonly<Record<HurtBy, number>>;
  weapons: Readonly<Record<WeaponId, number>>;
  saathi: readonly SaathiKind[];
  saathiLevel: number;
  carryHits: number;
  roshniPickups: number;
}>;

export type MedalFacts = RunFacts | { kind: 'claim' } | { kind: 'tribute' };

type Overrides = Partial<Omit<RunFacts, 'kind' | 'byKind' | 'hurtBy' | 'weapons'>> & {
  byKind?: Partial<RunFacts['byKind']>;
  hurtBy?: Partial<RunFacts['hurtBy']>;
  weapons?: Partial<RunFacts['weapons']>;
};

// Test fixture. Start from an ordinary loss on a day with no date medal.
export function runFacts(overrides: Overrides = {}): RunFacts {
  return {
    kind: 'run', mission: 1, won: false, seconds: 0, kills: 0, damageTaken: 100,
    hpLeft: 0, stars: 0, quick: false, healthy: false, leaks: 0, today: '2000-01-01',
    saathi: [], saathiLevel: 0, carryHits: 0, roshniPickups: 0, ...overrides,
    byKind: { sipahi: 0, tez: 0, bhaari: 0, bunker: 0, sniper: 0, top: 0, drone: 0, boss: 0, ...overrides.byKind },
    hurtBy: { touch: 0, bullet: 0, sniper: 0, shell: 0, rock: 0, ...overrides.hurtBy },
    weapons: { insas: 1, lmg: 0, sniper: 0, grenade: 0, mortar: 0, bofors: 0, bayonet: 0, ...overrides.weapons },
  };
}

// Marks already retain both goals across wins. Count only story missions,
// never infer a goal from an older save's undifferentiated star total.
export function medalMissions(save: Pick<Save, 'marks'>) {
  const quickMissions: number[] = [], healthyMissions: number[] = [];
  for (const { id } of MISSIONS) {
    const marks = save.marks[id];
    if (marks?.quick) quickMissions.push(id);
    if (marks?.healthy) healthyMissions.push(id);
  }
  return { quickMissions, healthyMissions };
}

export function countRun(save: Save, facts: MedalFacts): Save {
  if (facts.kind !== 'run' || !facts.won || !MISSIONS.some(m => m.id === facts.mission)) return save;
  return recordMarks(save, facts.mission, { win: true, quick: facts.quick, healthy: facts.healthy });
}

export type MedalTracker = Pick<RunFacts, 'carryHits' | 'roshniPickups'>;

export function newTracker(): MedalTracker {
  return { carryHits: 0, roshniPickups: 0 };
}

export function track(tracker: MedalTracker, events: readonly GameEvent[], carrying: boolean): MedalTracker {
  let { carryHits, roshniPickups } = tracker;
  for (const event of events) {
    if (carrying && event.type === 'hurt') carryHits++;
    if (event.type === 'pickup' && event.kind === 'roshni') roshniPickups++;
  }
  return carryHits === tracker.carryHits && roshniPickups === tracker.roshniPickups
    ? tracker : { carryHits, roshniPickups };
}

export function factsFromWorld(world: World, tracker: MedalTracker, today: string): RunFacts {
  const { stats, p } = world;
  return {
    kind: 'run', mission: world.m.id, won: world.status === 'won', today,
    seconds: seconds(world), kills: stats.kills, leaks: world.goal.leaks,
    damageTaken: stats.damageTaken, hpLeft: p.hp, stars: stars(world), ...starFlags(world),
    byKind: { ...stats.byKind }, hurtBy: { ...stats.hurtBy }, weapons: { ...p.weapons },
    saathi: world.saathi.map(member => member.kind), saathiLevel: world.saathiLevel,
    carryHits: tracker.carryHits, roshniPickups: tracker.roshniPickups,
  };
}

type Counter = { need: number; read: (save: Save) => number };
type Rule = ((save: Save, facts: MedalFacts, squad: readonly MedalId[]) => boolean) & { counter?: Counter };

function onRun(test: (facts: RunFacts, save: Save) => boolean): Rule {
  return (save, facts) => facts.kind === 'run' && test(facts, save);
}

// Keep each threshold with its rule so a progress bar can read the same value.
function counting(need: number, read: Counter['read'], when: MedalFacts['kind'] = 'run'): Rule {
  const rule: Rule = (save, facts) => facts.kind === when && read(save) >= need;
  rule.counter = { need, read };
  return rule;
}

const onDate = (day: string) => onRun(f => /^\d{4}-/.test(f.today) && f.today.slice(5) === day);
const survived = (seconds: number) => onRun(f => f.mission === ENDLESS.id && f.seconds >= seconds);
const careerKills = (need: number) => counting(need, save => save.totals.kills);
const byKind = (kind: EnemyKind, need: number) => counting(need, save => save.totals.byKind[kind]);

const rules: Record<MedalId, Rule> = {
  pehli_jeet: onRun(f => f.won),
  sher_choti: onRun(f => f.won && f.mission === 10),
  tilak: onRun(f => f.won && f.mission === 20),
  taare_15: counting(15, totalStars), taare_30: counting(30, totalStars),
  taare_45: counting(45, totalStars), taare_60: counting(60, totalStars),
  dher_100: careerKills(100), dher_1000: careerKills(1000),
  dher_5000: careerKills(5000), dher_20000: careerKills(20000),
  dher_run_500: onRun(f => f.kills >= 500), dher_run_1000: onRun(f => f.kills >= 1000),
  bunker_20: byKind('bunker', 20), sniper_50: byKind('sniper', 50), top_30: byKind('top', 30),
  drone_100: byKind('drone', 100), bhaari_100: byKind('bhaari', 100), tez_300: byKind('tez', 300),
  boss_5: byKind('boss', 5),
  bina_kharonch: onRun(f => f.won && f.damageTaken === 0),
  ek_saans: onRun(f => f.won && f.hpLeft <= 10),
  sehatmand_10: counting(10, save => medalMissions(save).healthyMissions.length),
  tezi_10: counting(10, save => medalMissions(save).quickMissions.length),
  teen_taare_10: counting(10, save => MISSIONS.filter(m => save.stars[m.id] === 3).length),
  insas_8: onRun(f => f.weapons.insas === MAX_WEAPON_LEVEL),
  teen_ustaad: onRun(f => WEAPON_IDS.filter(id => f.weapons[id] === MAX_WEAPON_LEVEL).length >= 3),
  sirf_insas: onRun(f => f.won && WEAPON_IDS.every(id => id === 'insas' || f.weapons[id] === 0)),
  poori_toli: (_, __, squad) => squad.includes('poori_toli'),
  toli_5: (_, __, squad) => squad.includes('toli_5'),
  akela: (_, __, squad) => squad.includes('akela'),
  kandha: onRun(f => f.won && f.mission === 4 && f.carryHits === 0),
  do_kandhe: onRun(f => f.won && f.mission === 14),
  pul_band: onRun(f => f.won && f.leaks === 0 && MISSIONS.some(m => m.id === f.mission && m.objective.kind === 'hold')),
  patthar_se_bache: onRun(f => f.won && f.hurtBy.rock === 0
    && MISSIONS.some(m => m.id === f.mission && m.objective.kind === 'climb')),
  andhere_ka_raja: onRun(f => f.won && f.mission === 5 && f.roshniPickups === 0),
  ghere_se_bahar: onRun(f => f.won && f.mission === 7 && f.hurtBy.shell === 0),
  endless_5: survived(300), endless_10: survived(600), endless_20: survived(1200),
  roz_7: counting(7, save => save.daily.claims, 'claim'),
  roz_30: counting(30, save => save.daily.claims, 'claim'),
  azaadi: onDate('08-15'), gantantra: onDate('01-26'), vijay_diwas: onDate('07-26'),
  shraddhanjali: (_, facts) => facts.kind === 'tribute',
};

function squadMedals(facts: MedalFacts): MedalId[] {
  if (facts.kind !== 'run') return [];
  const saathi = facts.saathi.map(kind => ({ kind }));
  return [
    ...toliNow({ saathi, saathiLevel: facts.saathiLevel }),
    ...toliOnWin({ saathi, m: { id: facts.mission }, status: facts.won ? 'won' : 'lost' }),
  ];
}

export function check(save: Save, facts: MedalFacts): MedalId[] {
  const squad = squadMedals(facts);
  return MEDAL_IDS.filter(id => !Object.hasOwn(save.medals, id) && rules[id](save, facts, squad));
}

export type MedalAward = { save: Save; earned: MedalId[] };

export function award(save: Save, facts: MedalFacts, today: string): MedalAward {
  const earned = check(save, facts);
  if (!earned.length) return { save, earned };

  // Apply the batch together. A refused credit or invalid date leaves all
  // newly met conditions available to earn on the next eligible event.
  const coins = earned.reduce((sum, id) => sum + MEDALS.find(row => row.id === id)!.coins, 0);
  let next = addCoins(save, coins);
  if (next === save) return { save, earned: [] };
  for (const id of earned) {
    const marked = awardMedal(next, id, today);
    if (marked === next) return { save, earned: [] };
    next = marked;
  }
  return { save: next, earned };
}

// Pass the save after ordinary mission totals and best stars have settled.
export function settleMedals(save: Save, facts: RunFacts, today = facts.today): MedalAward {
  return award(countRun(save, facts), facts, today);
}

export function awardClaim(save: Save, today: string): MedalAward {
  return award(save, { kind: 'claim' }, today);
}

export function medalProgress(save: Save, id: MedalId): { have: number; need: number } | null {
  const counter = rules[id].counter;
  if (!counter) return null;
  const { read, need } = counter;
  const have = Object.hasOwn(save.medals, id) ? need : Math.min(need, read(save));
  return { have, need };
}
