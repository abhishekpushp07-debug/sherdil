import { fileURLToPath } from 'node:url';
import { botPick } from '../src/core/bot.ts';
import { expectedLoadout, missionById } from '../src/core/data/missions.ts';
import { applyChoice, rollChoices } from '../src/core/levelup.ts';
import { createWorld } from '../src/core/sim.ts';
import type { Choice, PassiveId, SaathiKind, WeaponId, World } from '../src/core/types.ts';

export type OfferId = `weapon:${WeaponId}` | `passive:${PassiveId}` | `saathi:${SaathiKind | 'upgrade'}` | 'heal';
export type OfferShares = Partial<Record<OfferId, number>>;

const DEFAULT_ROLLS = 1000;
const DEFAULT_SEED = 1999;

function createOfferWorld(id: number, seed: number): World {
  return createWorld(missionById(id), seed, expectedLoadout(id));
}

function key(choice: Choice): OfferId {
  if (choice.kind === 'saathi') return `saathi:${choice.add ?? 'upgrade'}`;
  if (choice.kind === 'heal') return 'heal';
  return choice.kind === 'weapon' ? `weapon:${choice.id}` : `passive:${choice.id}`;
}

function countOffers(world: World, rolls: number): OfferShares {
  if (!Number.isSafeInteger(rolls) || rolls < 1) throw new Error('Rolls must be a positive integer');
  const sampling = { ...world, rng: { ...world.rng } };
  const counts = new Map<OfferId, number>();
  for (let i = 0; i < rolls; i++) {
    const offered = new Set(rollChoices(sampling).map(key));
    for (const id of offered) counts.set(id, (counts.get(id) ?? 0) + 1);
  }
  return Object.fromEntries([...counts].map(([id, count]) => [id, count / rolls]));
}

export function cardOdds(id: number, rolls = DEFAULT_ROLLS, seed = DEFAULT_SEED): OfferShares {
  return countOffers(createOfferWorld(id, seed), rolls);
}

function main(): void {
  const id = Number(process.argv[2] ?? 10);
  const world = createOfferWorld(id, DEFAULT_SEED);
  let picked = 0;
  console.log(`Mission ${world.m.id} ${world.m.name} · Offers per stage: ${DEFAULT_ROLLS}`);
  for (const [name, target] of [['Early', 0], ['Middle', 4], ['Late', 10]] as const) {
    while (picked < target) {
      world.p.level++;
      world.choices = rollChoices(world);
      applyChoice(world, world.choices[botPick(world)]!);
      picked++;
    }
    console.log(`${name} · Cards applied: ${picked}`);
    console.log('Card                  Share');
    const shares = countOffers(world, DEFAULT_ROLLS);
    for (const [card, share] of Object.entries(shares).sort(([a], [b]) => a.localeCompare(b))) {
      console.log(`${card.padEnd(21)} ${(share * 100).toFixed(1).padStart(5)}%`);
    }
  }
}

if (process.argv[1] === fileURLToPath(import.meta.url)) main();
