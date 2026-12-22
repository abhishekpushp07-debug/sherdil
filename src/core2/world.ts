import { rngNew } from '../core/rng.ts';
import { makeCover } from './cover.ts';
import { FOE_HP, PLAYER2, STARTING_AMMO2 } from './data/index.ts';
import { defaultFireMode2 } from './data/weapons.ts';
import { checkScenario, explicitScenarioIds, type Scenario2 } from './scenario.ts';
import type { Foe, Item, World2 } from './types.ts';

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
  let nextId = soldierId + 1;
  for (const id of explicitScenarioIds(scenario)) {
    if (id === soldierId) throw new Error(`Scenario ${scenario.id} uses reserved soldier id ${soldierId}`);
    if (!Number.isSafeInteger(id)) throw new Error(`Scenario ${scenario.id} has invalid entity id ${id}`);
    nextId = Math.max(nextId, id + 1);
  }
  const cover = scenario.cover.map(({ id, kind, shape }) => {
    if (id !== undefined) return makeCover(kind, shape, id);
    const coverId = nextEntityId(nextId);
    nextId = coverId + 1;
    return makeCover(kind, shape, coverId);
  });

  const gunId = 'insas';
  const mode = defaultFireMode2(gunId);
  if (mode === null) throw new Error('Starting gun requires a fire mode');

  return {
    tick: 0,
    seed,
    rng: rngNew(seed),
    nextId,
    scenarioId: scenario.id,
    size: { ...scenario.size },
    soldier: {
      id: soldierId, pos: { ...scenario.soldier }, facing: 0, stance: 'stand',
      hp: PLAYER2.hp, stamina: PLAYER2.stamina, lockTicks: 0,
      gun: { id: gunId, mode, bloom: 0, cooldown: 0 },
      aim: { target: null, settle: 0 },
      ammo: { ...STARTING_AMMO2 },
    },
    foes: scenario.foes.map(createFoe),
    visible: [],
    civilians: [],
    items: scenario.items.map((item) => ({ ...item, pos: { ...item.pos } })),
    cover,
    zones: [],
    weather: scenario.weather ?? 'clear',
    lights: scenario.lights?.map(({ pos }) => ({ pos: { ...pos } })) ?? [],
    objectives: scenario.objectives.map((objective) => ({ ...objective, pos: { ...objective.pos } })),
    events: [],
    status: 'playing',
  };
}

function nextEntityId(id: number): number {
  if (!Number.isSafeInteger(id) || id <= 0) throw new Error('World has no available entity ids');
  return id;
}

export function addFoe(world: World2, spec: Omit<Scenario2['foes'][number], 'id'>): number {
  const id = nextEntityId(world.nextId);
  world.foes.push(createFoe({ ...spec, id }));
  world.nextId = id + 1;
  return id;
}

export function addItem(world: World2, { itemId, pos, count }: Omit<Item, 'id'>): number {
  const id = nextEntityId(world.nextId);
  world.items.push({ id, itemId, pos: { ...pos }, count });
  world.nextId = id + 1;
  return id;
}
