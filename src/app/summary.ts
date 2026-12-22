import { seconds, stars } from '../core/sim.ts';
import type { Stats, World } from '../core/types.ts';
import { getBriefing, type MissionBrief } from './briefing.ts';
import { endlessScore } from './endless.ts';
import type { Save } from './save.ts';

type Best = Readonly<{ seconds: number | null; kills: number | null; stars: number }>;
type RecordChange = 'first' | 'improved' | null;
type Criterion = NonNullable<MissionBrief['starCriteria']>[number];
type StarResult = Readonly<Criterion & { earned: boolean }>;

export type ResultSummary = Readonly<{
  missionId: number;
  won: boolean;
  stars: number;
  seconds: number;
  elapsed: number;
  kills: number;
  byKind: Readonly<Stats['byKind']>;
  damageTaken: number;
  level: number;
} & (
  | {
    kind: 'mission'; before: Best; after: Best;
    criteria: readonly StarResult[]; records: Readonly<Record<keyof Best, RecordChange>>;
  }
  | { kind: 'endless'; before: number; after: number; criteria: null; record: RecordChange; delta: number }
)>;

function change(before: number | null, after: number | null): RecordChange {
  if (after === null || before === after) return null;
  return before === null ? 'first' : 'improved';
}

function meets(world: World, criterion: Criterion): boolean {
  switch (criterion.kind) {
    case 'win': return true;
    case 'kills': return world.stats.kills >= criterion.kills;
    case 'time': return seconds(world) <= criterion.seconds;
    case 'damage': return world.stats.damageTaken <= criterion.maxDamage;
  }
}

/** Capture once before recordResult. The snapshot owns all the data needed on a return visit. */
export function summarize(save: Save, world: World): ResultSummary {
  if (world.status !== 'won' && world.status !== 'lost') throw new Error('Run is still active');
  const brief = getBriefing(save, world.m.id);
  if (!brief) throw new Error('Mission is locked');
  const { kills, byKind, damageTaken } = world.stats;
  const elapsed = seconds(world);
  const run = {
    missionId: world.m.id, won: world.status === 'won', elapsed,
    seconds: brief.kind === 'endless' ? endlessScore(world) : Math.floor(elapsed),
    kills, byKind: { ...byKind }, damageTaken, level: world.p.level,
  };
  if (brief.kind === 'endless') {
    const before = brief.endlessBest;
    const after = Math.max(before, run.seconds);
    return {
      ...run, kind: 'endless', stars: 0, before, after, criteria: null,
      record: change(before || null, after || null), delta: run.seconds - before,
    };
  }

  const earned = stars(world);
  const criteria = brief.starCriteria.map(criterion => ({
    ...criterion, earned: run.won && meets(world, criterion),
  }));
  const before = { seconds: brief.best?.seconds || null, kills: brief.best?.kills ?? null, stars: brief.stars };
  const after = {
    seconds: run.won ? Math.min(before.seconds ?? run.seconds, run.seconds) || null : before.seconds,
    kills: Math.max(before.kills ?? 0, kills),
    stars: Math.max(before.stars, earned),
  };
  const records = {
    seconds: change(before.seconds, after.seconds),
    kills: change(before.kills, after.kills),
    stars: change(before.stars || null, after.stars || null),
  };
  return { ...run, kind: 'mission', stars: earned, before, after, criteria, records };
}
