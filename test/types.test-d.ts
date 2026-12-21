import type { assertNever as coreAssertNever } from '../src/core/assert.ts';
import type { Choice, EnemyDef, EnemyKind, GameEvent, MissionDef, Modifiers, Objective, Obstacle, Status, Wave, WeaponDef, WeaponId, WeaponLevel } from '../src/core/types.ts';

declare const assertNever: typeof coreAssertNever;

export const weaponId: WeaponId = 'insas';
export const enemyKind: EnemyKind = 'sipahi';
export const survival: Objective = { kind: 'survive', seconds: 30 };

// @ts-expect-error The unknown weapon ID is outside WeaponId.
export const unknownWeaponId: WeaponId = 'unknown-weapon';

// @ts-expect-error The unknown enemy kind is outside EnemyKind.
export const unknownEnemyKind: EnemyKind = 'unknown-enemy';

// @ts-expect-error A survive goal requires seconds.
export const survivalWithoutSeconds: Objective = { kind: 'survive' };

export const fireEvent: GameEvent = { type: 'fire', weapon: 'insas' };
export const heal: Choice = { kind: 'heal' };
export const gameStatus: Status = 'playing';

// @ts-expect-error A fire event requires a weapon.
export const fireWithoutWeapon: GameEvent = { type: 'fire' };

// @ts-expect-error A heal choice has no equipment ID.
export const healWithId: Choice = { kind: 'heal', id: 'insas' };

// @ts-expect-error Paused is not a simulation status.
export const unknownStatus: Status = 'paused';

export function incompleteStatus(status: Status): Status {
  switch (status) {
    case 'playing':
    case 'choosing':
    case 'won': return status;
    default:
      // @ts-expect-error The lost status still reaches this branch.
      return assertNever(status);
  }
}

declare const weapon: WeaponDef;

// @ts-expect-error Weapon range is fixed by its definition.
weapon.range = 300;

declare const enemy: EnemyDef;

// @ts-expect-error The definition sets initial HP, independent of live damage.
enemy.hp = 100;

if (enemy.attack.kind === 'mg') {
  // @ts-expect-error Attack damage is fixed by the enemy definition.
  enemy.attack.damage = 10;
}

declare const objective: Objective;
declare const modifiers: Modifiers;

if (objective.kind === 'hold') {
  // @ts-expect-error The hold zone dimensions belong to the static objective.
  objective.zone.w = 200;
}

if (modifiers.night) {
  // @ts-expect-error Night vision belongs to the static weather settings.
  modifiers.night.vision = 250;
}

declare const wave: Wave;
declare const obstacle: Obstacle;

// @ts-expect-error A spawn batch belongs to the authored wave.
wave.batch = 3;

// @ts-expect-error The collision radius belongs to the authored obstacle.
obstacle.r = 25;

declare const mission: MissionDef;

// @ts-expect-error Mission width is fixed.
mission.size.w = 1200;

// @ts-expect-error The kill bonus target is fixed.
mission.par.kills = 100;

// @ts-expect-error Mission HP scaling is fixed.
mission.scale.hp = 1;

// @ts-expect-error The mission start stays fixed as the soldier moves.
mission.start.x = 10;

export const baseLevel: WeaponLevel = { damage: 9, cooldown: .42, count: 1, area: 0, pierce: 0 };
// @ts-expect-error No weapon level fires 15 simultaneous shots.
export const tooMany: WeaponLevel = { ...baseLevel, count: 15 };
// @ts-expect-error The piercing scale jumps from 3 to the unlimited sentinel.
export const badPierce: WeaponLevel = { ...baseLevel, pierce: 4 };
