import { dist2 } from '../core/geom.ts';
import { rngNew } from '../core/rng.ts';
import { makeCover } from './cover.ts';
import { FOE_HP, PLAYER2, STARTING_AMMO2, TAKE_DISTANCE2 } from './data/index.ts';
import { cancelReload } from './reload.ts';
import { checkScenario, explicitScenarioIds, type Scenario2 } from './scenario.ts';
import { findGunSlot, selectSlot, startingSlots, storeGun, updateHeavy } from './slots.ts';
import type { Foe, Input2, Item, Soldier, World2 } from './types.ts';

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

type WorldOptions2 = {
  difficulty?: World2['difficulty'];
  settings?: Partial<World2['settings']>;
};

export function resolveWorldOptions(options: WorldOptions2 = {}): Pick<World2, 'difficulty' | 'settings'> {
  const difficulty = options.difficulty ?? 'jawan';
  return {
    difficulty,
    settings: {
      autoReload: options.settings?.autoReload ?? (difficulty === 'rangroot' || difficulty === 'jawan'),
      autoSidearm: options.settings?.autoSidearm ?? false,
    },
  };
}

export function createWorld2(scenario: Scenario2, seed: number, options: WorldOptions2 = {}): World2 {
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

  return {
    tick: 0,
    seed,
    rng: rngNew(seed),
    ...resolveWorldOptions(options),
    nextId,
    scenarioId: scenario.id,
    size: { ...scenario.size },
    soldier: {
      id: soldierId, pos: { ...scenario.soldier }, facing: 0, stance: 'stand',
      hp: PLAYER2.hp, stamina: PLAYER2.stamina, lockTicks: 0,
      ...startingSlots(),
      aim: { target: null, settle: 0 },
      ammo: { ...STARTING_AMMO2 },
    },
    foes: scenario.foes.map(createFoe),
    visible: [],
    civilians: [],
    items: scenario.items.map(copyItem),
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

function copyItem(item: Item): Item {
  return { ...item, pos: { ...item.pos }, ...(item.gun && { gun: { ...item.gun } }) };
}

export function addItem(world: World2, spec: Omit<Item, 'id'>): number {
  const id = nextEntityId(world.nextId);
  world.items.push(copyItem({ ...spec, id }));
  world.nextId = id + 1;
  return id;
}

export function dropHeldGun(world: World2, pressed: Input2['drop']): void {
  const { soldier } = world;
  if (!pressed) {
    if (soldier.dropHeld) delete soldier.dropHeld;
    return;
  }
  if (soldier.dropHeld) return;
  soldier.dropHeld = true;

  const { gun, hand, stowed, action } = soldier;
  if (!gun || gun.id === 'khukri' || !hand || hand === 'khukri' || !stowed || soldier.hp <= 0) return;
  const reloading = typeof action === 'object' && action.k === 'reload';
  if (!reloading && (action ?? 'none') !== 'none') return;
  // Check allocation before cancelling reload or changing gun ownership.
  nextEntityId(world.nextId);
  if (reloading && !cancelReload(world)) return;

  addItem(world, { itemId: gun.id, pos: soldier.pos, count: 1, gun });
  soldier.gun = null;
  const next = (['long0', 'long1', 'side'] as const).find((slot) => slot !== hand && stowed[slot]) ?? 'khukri';
  selectSlot(soldier, next);
  updateHeavy(soldier);
  resetHeldAim(soldier);
}

function resetHeldAim({ aim }: Soldier): void {
  if (!aim) return;
  aim.settle = 0;
  delete aim.settleTarget;
  delete aim.settleWeapon;
}

export function takeItem(world: World2, requested: Input2['take']): void {
  const { soldier, items } = world;
  if ((soldier.lastTake ?? null) === (requested ?? null)) return;
  if (requested == null) {
    delete soldier.lastTake;
    return;
  }
  soldier.lastTake = requested;

  const index = items.findIndex(({ id }) => id === requested);
  const item = items[index];
  if (!item?.gun || item.count !== 1 || soldier.hp <= 0
    || dist2(item.pos, soldier.pos) > TAKE_DISTANCE2 * TAKE_DISTANCE2) return;
  const destination = findGunSlot(soldier, item.gun, true);
  if (!destination) return;

  const { slot, previous } = destination;
  const { action } = soldier;
  const changesHand = slot === soldier.hand;
  const reloading = typeof action === 'object' && action.k === 'reload';
  if (!reloading && (action ?? 'none') !== 'none') return;
  if (previous) nextEntityId(world.nextId);
  if (changesHand && reloading && !cancelReload(world)) return;

  if (previous) addItem(world, { itemId: previous.id, pos: item.pos, count: 1, gun: previous });
  storeGun(soldier, slot, item.gun);
  items.splice(index, 1);
  if (changesHand) resetHeldAim(soldier);
}
