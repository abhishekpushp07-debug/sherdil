import type { EnemyKind, Objective, WeaponId } from '../src/core/types.ts';

export const weaponId: WeaponId = 'insas';
export const enemyKind: EnemyKind = 'sipahi';
export const survival: Objective = { kind: 'survive', seconds: 30 };

// @ts-expect-error The unknown weapon ID is outside WeaponId.
export const unknownWeaponId: WeaponId = 'unknown-weapon';

// @ts-expect-error The unknown enemy kind is outside EnemyKind.
export const unknownEnemyKind: EnemyKind = 'unknown-enemy';

// @ts-expect-error A survive goal requires seconds.
export const survivalWithoutSeconds: Objective = { kind: 'survive' };
