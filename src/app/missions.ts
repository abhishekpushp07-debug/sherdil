import { ENDLESS, MISSIONS } from '../core/data/missions.ts';

function idsFor(part: 1 | 2): readonly number[] {
  return Object.freeze(MISSIONS.filter(m => m.part === part && m.id !== ENDLESS.id).map(m => m.id));
}

const BLOCKS = Object.freeze([idsFor(1), idsFor(2)] as const);

export function missionBlocks(): readonly [readonly number[], readonly number[]] {
  return BLOCKS;
}
