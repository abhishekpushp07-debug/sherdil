// Josh (XP), level-ups and the three cards.
import { assertNever } from './assert.ts';
import { MAX_SAATHI_LEVEL, MAX_WEAPON_LEVEL, MAX_WEAPON_SLOTS, PASSIVES, WEAPON_IDS, joshNeed } from './data/arsenal.ts';
import { must } from './geom.ts';
import { rnd } from './rng.ts';
import type { Choice, World } from './types.ts';

export function addJosh(w: World, value: number): void {
  w.p.xp += value;
  w.stats.joshCollected += value;
}

/** At most one level-up per tick. The sim then waits in 'choosing' until a card is picked. */
export function checkLevelUp(w: World): void {
  const p = w.p;
  if (w.status !== 'playing' || p.xp < joshNeed(p.level)) return;
  p.xp -= joshNeed(p.level);
  p.level++;
  w.choices = rollChoices(w);
  w.status = 'choosing';
  w.events.push({ type: 'levelup', level: p.level });
}

/** Three different cards, drawn by weight. Upgrades of owned things weigh more than new things. */
export function rollChoices(w: World): Choice[] {
  const p = w.p;
  const pool: { c: Choice; weight: number }[] = [];
  const owned = WEAPON_IDS.filter((id) => p.weapons[id] > 0).length;
  for (const id of w.loadout.weapons) {
    const lv = p.weapons[id];
    if (lv > 0 && lv < MAX_WEAPON_LEVEL) pool.push({ c: { kind: 'weapon', id, toLevel: lv + 1 }, weight: 3 });
    else if (lv === 0 && owned < MAX_WEAPON_SLOTS) pool.push({ c: { kind: 'weapon', id, toLevel: 1 }, weight: 2 });
  }
  for (const id of w.loadout.passives) {
    const lv = p.passives[id];
    if (lv < PASSIVES[id].maxLevel) pool.push({ c: { kind: 'passive', id, toLevel: lv + 1 }, weight: 2 });
  }
  const next = w.loadout.saathi[w.saathi.length];
  if (next !== undefined) pool.push({ c: { kind: 'saathi', add: next, toLevel: w.saathiLevel }, weight: 3 });
  else if (w.saathi.length > 0 && w.saathiLevel < MAX_SAATHI_LEVEL) pool.push({ c: { kind: 'saathi', add: null, toLevel: w.saathiLevel + 1 }, weight: 2 });

  const out: Choice[] = [];
  while (out.length < 3 && pool.length > 0) {
    let total = 0;
    for (const x of pool) total += x.weight;
    let roll = rnd(w.rng) * total;
    let idx = pool.length - 1;
    for (let i = 0; i < pool.length; i++) {
      roll -= must(pool[i], 'pool item').weight;
      if (roll <= 0) { idx = i; break; }
    }
    out.push(must(pool[idx], 'pool item').c);
    pool.splice(idx, 1);
  }
  while (out.length < 3) out.push({ kind: 'heal' });
  return out;
}

export function applyChoice(w: World, c: Choice): void {
  const p = w.p;
  switch (c.kind) {
    case 'weapon': p.weapons[c.id] = c.toLevel; break;
    case 'passive':
      p.passives[c.id] = c.toLevel;
      if (c.id === 'helmet') { p.maxHp += PASSIVES.helmet.perLevel; p.hp += PASSIVES.helmet.perLevel; }
      break;
    case 'saathi':
      if (c.add) w.saathi.push({ kind: c.add, pos: { x: p.pos.x, y: p.pos.y }, cd: 0 });
      else w.saathiLevel = c.toLevel;
      break;
    case 'heal': p.hp = Math.min(p.maxHp, p.hp + 25); break;
    default: return assertNever(c);
  }
}
