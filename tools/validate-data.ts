import { MAX_WEAPON_LEVEL, WEAPONS } from '../src/core/data/arsenal.ts';
import { ENEMIES } from '../src/core/data/enemies.ts';
import { ENDLESS, MISSIONS } from '../src/core/data/missions.ts';
import type { EnemyDef, EnemyKind, MissionDef, WeaponDef, WeaponId } from '../src/core/types.ts';

export type Problem = { table: string; id: string | number; message: string };

function checkRows<Row>(
  table: string, rows: readonly Row[], identify: (row: Row) => Problem['id'],
  check: (row: Row, report: (message: string) => void) => void,
): Problem[] {
  const problems: Problem[] = [];
  for (const row of rows) {
    const id = identify(row);
    check(row, (message) => problems.push({ table, id, message }));
  }
  return problems;
}

export function formatProblem(problem: Problem): string {
  return `${problem.table}[${problem.id}]: ${problem.message}`.replace(/[\r\n]+/g, ' ');
}

export function checkWeapons(weapons: Readonly<Record<WeaponId, WeaponDef>>): Problem[] {
  return checkRows('weapons', Object.values(weapons), (weapon) => weapon.id, (weapon, report) => {
    if (weapon.levels.length !== MAX_WEAPON_LEVEL) {
      report(`expected ${MAX_WEAPON_LEVEL} levels, found ${weapon.levels.length}`);
    }
    for (const [index, level] of weapon.levels.entries()) {
      const previous = weapon.levels[index - 1];
      if (!previous) continue;
      const name = `${weapon.id} level ${index + 1}`;
      for (const stat of ['damage', 'count', 'area', 'pierce'] as const) {
        if (level[stat] < previous[stat]) report(`${name} ${stat} decreased from ${previous[stat]} to ${level[stat]}`);
      }
      if (level.cooldown > previous.cooldown) {
        report(`${name} cooldown increased from ${previous.cooldown} to ${level.cooldown}`);
      }
    }
  });
}

export function checkEnemies(enemies: Readonly<Record<EnemyKind, EnemyDef>>): Problem[] {
  return checkRows('enemies', Object.values(enemies), (enemy) => enemy.kind, (enemy, report) => {
    for (const stat of ['hp', 'radius'] as const) {
      const value = enemy[stat];
      if (!Number.isFinite(value) || value <= 0) report(`${stat} must be positive and finite, found ${value}`);
    }
    if (enemy.speed < 0) report(`speed must be non-negative, found ${enemy.speed}`);
  });
}

function insideMap(point: MissionDef['start'], size: MissionDef['size']): boolean {
  return point.x >= 0 && point.x <= size.w && point.y >= 0 && point.y <= size.h;
}

export function checkMissions(missions: readonly MissionDef[]): Problem[] {
  return checkRows('missions', missions, (mission) => mission.id, (mission, report) => {
    if (!insideMap(mission.start, mission.size)) report('start lies outside the map');
  });
}

export function validateAll(): Problem[] {
  return [...checkWeapons(WEAPONS), ...checkEnemies(ENEMIES), ...checkMissions([...MISSIONS, ENDLESS])];
}

function main(): void {
  const problems = validateAll();
  for (const problem of problems) console.log(formatProblem(problem));
  if (problems.length) process.exitCode = 1;
}

if (import.meta.main) main();
