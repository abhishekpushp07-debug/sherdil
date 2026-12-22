// Damage, the soldier's weapons, bullets, blasts and the saathi.
import { assertNever } from './assert.ts';
import {
  BLADE_R, DT, PASSIVES, PLAYER, POWERS, SAATHI, SAATHI_SLOTS, SAATHI_SPEED, VIEW, WEAPONS, WEAPON_IDS,
} from './data/arsenal.ts';
import { COVER, ENEMIES } from './data/enemies.ts';
import { angleDiff, angleTo, dist, dist2, must, norm, segDist } from './geom.ts';
import { pick, rnd, rndRange } from './rng.ts';
import type { BlastTag, Enemy, HurtBy, Shot, Vec, WeaponDef, WeaponId, WeaponLevel, World } from './types.ts';

/** How far the soldier can see right now. Weapons cannot aim past it. */
export function vision(w: World): number {
  const mod = w.m.modifiers;
  let r = 9999;
  if (mod.blizzard) r = Math.min(r, mod.blizzard.vision);
  if (mod.night && w.goal.flare <= 0 && w.p.reveal <= 0) r = Math.min(r, mod.night.vision);
  return r;
}

export function hurtEnemy(w: World, e: Enemy, dmg: number, src?: WeaponId): void {
  if (e.hp <= 0) return;
  if (e.kind === 'boss' && w.enemies.some((b) => b.kind === 'bunker' && b.hp > 0)) return; // shielded, see foes.bossShielded
  const a = ENEMIES[e.kind].attack;
  let d = dmg;
  // A bunker is armoured while the soldier stands inside its firing arc. Go round the back.
  if (a.kind === 'mg' && Math.abs(angleDiff(angleTo(e.pos, w.p.pos), e.face)) < a.arc) d *= a.frontArmor;
  e.hp -= d;
  w.stats.damageDealt += d;
  if (src !== undefined) w.stats.byWeapon[src] += d;
  if (e.hp > 0) return;
  w.stats.kills++;
  w.stats.byKind[e.kind]++;
  w.events.push({ type: 'kill', kind: e.kind, pos: { x: e.pos.x, y: e.pos.y } });
  const xp = ENEMIES[e.kind].xp;
  // On a bridge the soldier may not leave his post, so josh comes to him at once.
  if (xp > 0 && w.m.modifiers.march) { w.p.xp += xp; w.stats.joshCollected += xp; }
  else if (xp > 0) w.pickups.push({ kind: 'josh', pos: { x: e.pos.x, y: e.pos.y }, value: xp });
  if (e.kind === 'bhaari' && rnd(w.rng) < 0.08) w.pickups.push({ kind: 'dawai', pos: { x: e.pos.x + 14, y: e.pos.y }, value: 0 });
}

export function hurtPlayer(w: World, dmg: number, by: HurtBy): void {
  if (w.safe > 0) return;
  const p = w.p;
  const d = dmg * w.m.scale.dmg * (1 - PASSIVES.jacket.perLevel * p.passives.jacket);
  p.hp -= d;
  w.stats.damageTaken += d;
  w.stats.hurtBy[by] += d;
  w.events.push({ type: 'hurt', amount: d });
}

export function addBlast(w: World, side: 'us' | 'them', pos: Vec, r: number, damage: number, fuse: number, tag: BlastTag): void {
  w.blasts.push({ side, pos: { x: pos.x, y: pos.y }, r, damage, fuse, total: fuse, tag });
}

function nearest(w: World, from: Vec, range: number): Enemy | null {
  let best: Enemy | null = null;
  let bd = range * range;
  for (const e of w.enemies) {
    if (e.hp <= 0) continue;
    const d = dist2(from, e.pos);
    if (d < bd) { bd = d; best = e; }
  }
  return best;
}
function inRange(w: World, from: Vec, range: number): Enemy[] {
  const r2 = range * range;
  return w.enemies.filter((e) => e.hp > 0 && dist2(from, e.pos) < r2);
}
function toughest(list: readonly Enemy[], n: number): Enemy[] {
  return [...list].sort((a, b) => b.hp - a.hp || a.id - b.id).slice(0, n);
}

/** A straight instant shot that hurts everything on the line. */
export function rail(w: World, a: Vec, target: Vec, range: number, damage: number, src?: WeaponId): void {
  const d = norm(target.x - a.x, target.y - a.y);
  const b = { x: a.x + d.x * range, y: a.y + d.y * range };
  for (const e of w.enemies) {
    if (e.hp > 0 && segDist(e.pos, a, b) <= ENEMIES[e.kind].radius + 6) hurtEnemy(w, e, damage, src);
  }
  w.events.push({ type: 'rail', a: { x: a.x, y: a.y }, b, side: 'us' });
}

function bullet(
  w: World, from: Vec, angle: number, speed: number, damage: number, pierce: number, range: number, src?: WeaponId,
): void {
  const shot: Shot = {
    side: 'us', pos: { x: from.x, y: from.y }, vel: { x: Math.cos(angle) * speed, y: Math.sin(angle) * speed },
    damage, pierce, life: range / speed, r: 4, hit: [],
  };
  if (src !== undefined) shot.src = src;
  w.shots.push(shot);
}

/** Fire one weapon once. Returns false when there was nothing to shoot at. */
function fire(w: World, def: WeaponDef, L: WeaponLevel, mul: number): boolean {
  const p = w.p;
  const see = Math.min(def.range, vision(w));
  const dmg = L.damage * mul;
  switch (def.pattern) {
    case 'aimed': {
      const t = nearest(w, p.pos, see);
      if (!t) return false;
      const a = angleTo(p.pos, t.pos);
      p.face = a;
      for (let i = 0; i < L.count; i++) bullet(w, p.pos, a + (i - (L.count - 1) / 2) * 0.09, def.speed, dmg, L.pierce, def.range, def.id);
      return true;
    }
    case 'radial': {
      if (!nearest(w, p.pos, see * 1.2)) return false;
      for (let i = 0; i < L.count; i++) bullet(w, p.pos, p.orbit * 0.5 + (i * 2 * Math.PI) / L.count, def.speed, dmg, L.pierce, def.range, def.id);
      return true;
    }
    case 'rail': {
      const ts = toughest(inRange(w, p.pos, see), L.count);
      for (const t of ts) rail(w, p.pos, t.pos, def.range, dmg, def.id);
      return ts.length > 0;
    }
    case 'lob': {
      const first = nearest(w, p.pos, see);
      if (!first) return false;
      const near = inRange(w, p.pos, see);
      addBlast(w, 'us', first.pos, L.area, dmg, def.fuse, 'grenade');
      for (let i = 1; i < L.count; i++) addBlast(w, 'us', pick(w.rng, near).pos, L.area, dmg, def.fuse + i * 0.12, 'grenade');
      return true;
    }
    case 'sky': {
      const near = inRange(w, p.pos, see);
      if (near.length === 0) return false;
      for (let i = 0; i < L.count; i++) addBlast(w, 'us', pick(w.rng, near).pos, L.area, dmg, def.fuse + i * 0.15, 'mortar');
      return true;
    }
    case 'barrage': {
      const near = inRange(w, p.pos, see);
      if (near.length === 0) return false;
      for (let i = 0; i < L.count; i++) {
        const c = i % 2 === 0 ? pick(w.rng, near).pos : { x: p.pos.x + rndRange(w.rng, -VIEW.w / 2, VIEW.w / 2), y: p.pos.y + rndRange(w.rng, -VIEW.h / 2, VIEW.h / 2) };
        addBlast(w, 'us', { x: c.x + rndRange(w.rng, -50, 50), y: c.y + rndRange(w.rng, -50, 50) }, L.area, dmg, def.fuse + i * 0.1, 'bofors');
      }
      return true;
    }
    case 'orbit': {
      let cut = false;
      for (let k = 0; k < L.count; k++) {
        const a = p.orbit + (k * 2 * Math.PI) / L.count;
        const blade = { x: p.pos.x + Math.cos(a) * L.area, y: p.pos.y + Math.sin(a) * L.area };
        for (const e of w.enemies) {
          if (e.hp > 0 && dist(blade, e.pos) <= BLADE_R + ENEMIES[e.kind].radius) { hurtEnemy(w, e, dmg, def.id); cut = true; }
        }
      }
      if (cut) w.events.push({ type: 'fire', weapon: 'bayonet' });   // the blades are silent until they touch someone
      return true;
    }
    default: return assertNever(def.pattern);
  }
}

export function fireWeapons(w: World): void {
  const p = w.p;
  const rate = (p.gussa > 0 ? POWERS.gussa.rate : 1) * (p.goli > 0 ? POWERS.goli.rate : 1) * (p.carrying > 0 ? 0.5 : 1);
  const mul = p.gussa > 0 ? POWERS.gussa.damage : 1;
  p.orbit += WEAPONS.bayonet.speed * DT;
  for (const id of WEAPON_IDS) {
    const lv = p.weapons[id];
    if (lv === 0) continue;
    p.cd[id] -= DT * rate;
    if (p.cd[id] > 0) continue;
    const def = WEAPONS[id];
    const L = must(def.levels[lv - 1], `${id} level ${lv}`);
    if (fire(w, def, L, mul)) {
      p.cd[id] = L.cooldown;
      if (def.pattern !== 'orbit') w.events.push({ type: 'fire', weapon: id });
    } else p.cd[id] = 0.1;
  }
}

export function updateShots(w: World): void {
  const p = w.p;
  for (const s of w.shots) {
    s.pos.x += s.vel.x * DT;
    s.pos.y += s.vel.y * DT;
    s.life -= DT;
    if (s.side === 'us') {
      for (const e of w.enemies) {
        if (e.hp <= 0 || s.hit.includes(e.id)) continue;
        const rr = s.r + ENEMIES[e.kind].radius;
        if (dist2(s.pos, e.pos) > rr * rr) continue;
        hurtEnemy(w, e, s.damage, s.src);
        s.hit.push(e.id);
        if (s.pierce-- <= 0) { s.life = 0; break; }
      }
      continue;
    }
    if (s.side === 'them') {
      // Cover works one way: it stops their bullets, never ours.
      let i = 0;
      for (const o of w.m.obstacles) {
        const c = COVER[o.kind];
        const key = -1 - i++;
        if (c === 0 || s.hit.includes(key) || dist2(s.pos, o.pos) > o.r * o.r) continue;
        s.hit.push(key);
        if (rnd(w.rng) < c) s.life = 0;
      }
      if (s.life <= 0) continue;
    }
    if (s.side === 'rock') {
      // A rolling boulder breaks on anything big: stand behind a rock, a post or a truck.
      for (const o of w.m.obstacles) if (COVER[o.kind] === 1 && dist2(s.pos, o.pos) <= (o.r + s.r * 0.5) ** 2) { s.life = 0; break; }
      if (s.life <= 0) continue;
    }
    const rr = s.r + PLAYER.r;
    if (dist2(s.pos, p.pos) <= rr * rr && !s.hit.includes(0)) {
      hurtPlayer(w, s.damage, s.side === 'rock' ? 'rock' : 'bullet');
      if (s.side === 'rock') s.hit.push(0); else s.life = 0;
    }
  }
  w.shots = w.shots.filter((s) => s.life > 0);
}

export function updateBlasts(w: World): void {
  for (const b of w.blasts) {
    b.fuse -= DT;
    if (b.fuse > 0) continue;
    w.events.push({ type: 'boom', pos: b.pos, r: b.r, tag: b.tag });
    if (b.side === 'us') {
      const src = b.tag === 'grenade' || b.tag === 'mortar' || b.tag === 'bofors' ? b.tag : undefined;
      for (const e of w.enemies) {
        if (e.hp > 0 && dist(b.pos, e.pos) <= b.r + ENEMIES[e.kind].radius) hurtEnemy(w, e, b.damage, src);
      }
    } else if (dist(b.pos, w.p.pos) <= b.r) hurtPlayer(w, b.damage, 'shell');
  }
  w.blasts = w.blasts.filter((b) => b.fuse > 0);
}

/** Saathi walk in fixed slots beside the soldier and fire on their own. They cannot be hurt. */
export function updateSaathi(w: World): void {
  const p = w.p;
  const boost = 1 + 0.25 * (w.saathiLevel - 1);
  const tirangaActive = p.tiranga > 0;
  const rate = tirangaActive ? POWERS.tiranga.saathiRate : 1;
  const expiryTolerance = tirangaActive ? 1e-12 : 0;
  let i = 0;
  for (const s of w.saathi) {
    const slot = must(SAATHI_SLOTS[i++], 'saathi slot');
    const want = { x: p.pos.x + slot.x, y: p.pos.y + slot.y };
    const d = dist(s.pos, want);
    if (d > 2) {
      const step = Math.min(d, SAATHI_SPEED * DT);
      s.pos.x += ((want.x - s.pos.x) / d) * step;
      s.pos.y += ((want.y - s.pos.y) / d) * step;
    }
    const def = SAATHI[s.kind];
    if (def.heal > 0) p.hp = Math.min(p.maxHp, p.hp + def.heal * boost * DT);
    s.cd -= DT * rate;
    // Accelerated cooldowns can leave a positive rounding residue on the expiry tick.
    if (s.cd > expiryTolerance) continue;
    const see = Math.min(def.range, vision(w));
    const dmg = def.damage * boost * (p.gussa > 0 ? POWERS.gussa.damage : 1);
    if (s.kind === 'marksman') {
      const t = toughest(inRange(w, s.pos, see), 1)[0];
      if (!t) { s.cd = 0.2; continue; }
      rail(w, s.pos, t.pos, def.range, dmg);
    } else {
      const t = nearest(w, s.pos, see);
      if (!t) { s.cd = 0.2; continue; }
      const a = angleTo(s.pos, t.pos);
      for (let k = 0; k < def.shots; k++) bullet(w, s.pos, a + (k - (def.shots - 1) / 2) * 0.12, 600, dmg, 0, def.range);
    }
    w.events.push({ type: 'saathi', kind: s.kind });
    s.cd = def.cooldown;
  }
}
