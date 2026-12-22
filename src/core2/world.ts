import { rngNew } from '../core/rng.ts';
import { FOE_HP, PLAYER2 } from './data/index.ts';
import { checkScenario, type Scenario2 } from './scenario.ts';
import type { Foe, World2 } from './types.ts';

function createFoe({ id, kind, pos, routine }: Scenario2['foes'][number]): Foe {
  if (!Object.hasOwn(FOE_HP, kind)) throw new Error(`Unknown foe kind ${kind}`);

  return {
    id,
    kind,
    pos: { ...pos },
    hp: FOE_HP[kind as keyof typeof FOE_HP],
    facing: 0,
    stance: 'stand',
    posture: 'open',
    aiming: false,
    surrendered: false,
    routine: routine.k === 'patrol'
      ? { k: 'patrol', points: routine.points.map((point) => ({ ...point })) }
      : { k: 'stand' },
  };
}

export function createWorld2(scenario: Scenario2, seed: number): World2 {
  const problems = checkScenario(scenario);
  if (problems.length > 0) throw new Error(`Invalid scenario ${scenario.id}: ${problems.join(', ')}`);

  const soldierId = 0;
  if ([...scenario.cover, ...scenario.items, ...scenario.foes].some(({ id }) => id === soldierId)) {
    throw new Error(`Scenario ${scenario.id} uses reserved soldier id ${soldierId}`);
  }

  return {
    tick: 0,
    seed,
    rng: rngNew(seed),
    scenarioId: scenario.id,
    size: { ...scenario.size },
    soldier: { id: soldierId, pos: { ...scenario.soldier }, facing: 0, stance: 'stand', hp: PLAYER2.hp },
    foes: scenario.foes.map(createFoe),
    civilians: [],
    items: scenario.items.map((item) => ({ ...item, pos: { ...item.pos } })),
    cover: scenario.cover.map((cover) => ({ ...cover, shape: { ...cover.shape } })),
    zones: [],
    objectives: scenario.objectives.map((objective) => ({ ...objective, pos: { ...objective.pos } })),
    events: [],
    status: 'playing',
  };
}
