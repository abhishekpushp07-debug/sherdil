import { heartbeat, pickupSound, saathiSound, type SfxName, type UiSound } from '../audio/sfx.ts';
import { windDue } from '../audio/weather-cues.ts';
import { DT } from '../core/data/arsenal.ts';
import { bossShielded } from '../core/foes.ts';
import { dist2 } from '../core/geom.ts';
import type { Blast, Enemy, GameEvent, Shot, Status, Vec, WeaponId, World } from '../core/types.ts';

export type SoundCue = { readonly name: SfxName; readonly pos?: Readonly<Vec> };

export const EVENT_SOUND_NAMES = [
  'blade', 'boom', 'boom_big', 'fire', 'fire_lmg', 'flare', 'goal', 'hurt',
  'kill', 'kill_big', 'levelup', 'lob', 'lose', 'radio', 'rail', 'win',
] as const satisfies readonly SfxName[];

export const WATCH_SOUND_NAMES = [
  'aim', 'boulder', 'card', 'crack', 'drone', 'flare', 'gussa', 'josh',
  'leak', 'low', 'mg', 'pickup', 'plane', 'shield', 'step_snow', 'tiranga',
  'warn', 'whistle', 'wind',
] as const satisfies readonly SfxName[];

export const UI_SOUND_NAMES = [
  'buy', 'coin', 'locked', 'medal', 'star', 'tap',
] as const satisfies readonly UiSound[];

function weaponCue(weapon: WeaponId): SoundCue | null {
  switch (weapon) {
    case 'insas': return { name: 'fire' };
    case 'lmg': return { name: 'fire_lmg' };
    case 'grenade':
    case 'mortar': return { name: 'lob' };
    case 'bayonet': return { name: 'blade' };
    case 'sniper':
    case 'bofors': return null;
  }
}

export function soundFor(event: GameEvent): SoundCue | null {
  switch (event.type) {
    case 'hurt': return { name: 'hurt' };
    case 'levelup': return { name: 'levelup' };
    case 'flare': return { name: 'flare' };
    case 'radio': return { name: 'radio' };
    case 'goal': return { name: 'goal' };
    case 'end': return { name: event.won ? 'win' : 'lose' };
    case 'saathi': {
      const name = saathiSound(event.kind);
      return name ? { name } : null;
    }
    case 'fire': return weaponCue(event.weapon);
    case 'rail': return { name: 'rail', pos: { ...event.a } };
    case 'boom': return { name: event.tag === 'bofors' || event.tag === 'hawai' ? 'boom_big' : 'boom', pos: { ...event.pos } };
    case 'kill': {
      const heavy = event.kind === 'bhaari' || event.kind === 'bunker' || event.kind === 'top';
      return { name: heavy ? 'kill_big' : 'kill', pos: { ...event.pos } };
    }
    case 'pickup': return null;
  }
}

export type SoundMemory = {
  readonly projectiles: WeakSet<Shot>;
  readonly rocks: Map<Shot, number>;
  leaks: number;
  shield: boolean;
  readonly blasts: WeakSet<Blast>;
  readonly aimPoints: WeakMap<Enemy, Readonly<Vec>>;
  tick: number;
  status: Status;
  gussa: boolean;
  tiranga: boolean;
  josh: number;
  readonly position: Vec;
  walkTicks: number;
};

function shieldUp(w: Readonly<World>): boolean {
  return w.enemies.some(e => e.kind === 'boss' && e.hp > 0) && bossShielded(w);
}

export function watchNew(w: Readonly<World>): SoundMemory {
  const aimPoints = new WeakMap<Enemy, Readonly<Vec>>();
  for (const enemy of w.enemies) if (enemy.aimAt) aimPoints.set(enemy, enemy.aimAt);
  const rocks = new Map<Shot, number>();
  for (const shot of w.shots) if (shot.side === 'rock') rocks.set(shot, shot.life);
  return {
    projectiles: new WeakSet(w.shots), rocks, leaks: w.goal.leaks, shield: shieldUp(w),
    blasts: new WeakSet(w.blasts), aimPoints, tick: w.tick, status: w.status,
    gussa: w.p.gussa > 0, tiranga: w.p.tiranga > 0, josh: w.stats.joshCollected,
    position: { ...w.p.pos }, walkTicks: 0,
  };
}

function watchField(memory: SoundMemory, w: Readonly<World>, cues: SoundCue[]): void {
  for (const shot of w.shots) {
    if (shot.side === 'us' || shot.life <= 0) continue;
    if (!memory.projectiles.has(shot)) {
      memory.projectiles.add(shot);
      cues.push({ name: shot.side === 'rock' ? 'boulder' : 'mg', pos: { ...shot.pos } });
    }
    if (shot.side === 'rock') memory.rocks.set(shot, shot.life);
  }
  // Collisions set life to zero before removal. Compare against the preceding
  // sample so natural expiry at the end of the flight remains silent.
  for (const [rock, life] of memory.rocks) {
    if (w.shots.includes(rock)) continue;
    if (life > DT * Math.max(1, w.tick - memory.tick)) cues.push({ name: 'crack', pos: { ...rock.pos } });
    memory.rocks.delete(rock);
  }
  if (w.goal.leaks > memory.leaks) cues.push({ name: 'leak' });
  memory.leaks = w.goal.leaks;
  const shield = shieldUp(w);
  if (memory.shield && !shield) cues.push({ name: 'shield' });
  memory.shield = shield;
}

function watchDanger(memory: SoundMemory, w: Readonly<World>, cues: SoundCue[]): void {
  for (const blast of w.blasts) {
    if (memory.blasts.has(blast) || blast.fuse <= 0) continue;
    memory.blasts.add(blast);
    if (blast.side === 'them') cues.push({ name: 'warn', pos: { ...blast.pos } });
    if (blast.tag === 'shell' || blast.tag === 'mortar' || blast.tag === 'bofors') {
      cues.push({ name: 'whistle', pos: { ...blast.pos } });
    }
  }
  for (const enemy of w.enemies) {
    if (!enemy.aimAt || enemy.hp <= 0) {
      memory.aimPoints.delete(enemy);
    } else if (memory.aimPoints.get(enemy) !== enemy.aimAt) {
      memory.aimPoints.set(enemy, enemy.aimAt);
      cues.push({ name: 'aim', pos: { ...enemy.pos } });
    }
  }
}

const WALK_TICKS_PER_SOUND = 0.35 / DT;

function droneCue(w: Readonly<World>): SoundCue | null {
  let nearest: Enemy | undefined;
  let limit = 300 * 300;
  for (const enemy of w.enemies) {
    if (enemy.kind !== 'drone' || enemy.hp <= 0) continue;
    const distance = dist2(w.p.pos, enemy.pos);
    if (distance > limit || (nearest && distance === limit)) continue;
    nearest = enemy;
    limit = distance;
  }
  return nearest ? { name: 'drone', pos: { ...nearest.pos } } : null;
}

function watchProgress(memory: SoundMemory, w: Readonly<World>, cues: SoundCue[]): void {
  if (memory.status === 'choosing' && w.status === 'playing') cues.push({ name: 'card' });
  memory.status = w.status;
  const elapsed = w.tick - memory.tick;
  if (elapsed <= 0) return;
  memory.tick = w.tick;

  const { p } = w;
  const gussa = p.gussa > 0;
  const tiranga = p.tiranga > 0;
  if (gussa && !memory.gussa) cues.push({ name: 'gussa', pos: { ...p.pos } });
  if (tiranga && !memory.tiranga) cues.push({ name: 'tiranga', pos: { ...p.pos } });
  if (w.stats.joshCollected > memory.josh) cues.push({ name: 'josh', pos: { ...p.pos } });
  memory.gussa = gussa;
  memory.tiranga = tiranga;
  memory.josh = w.stats.joshCollected;
  for (const event of w.events) {
    if (event.type !== 'pickup') continue;
    const name = pickupSound(event.kind);
    if (name === 'gussa' || name === 'tiranga' || name === 'josh') continue;
    if (name === 'flare' && w.events.some(({ type }) => type === 'flare')) continue;
    cues.push({ name, pos: { ...p.pos } });
  }

  if (w.status === 'playing') {
    const hum = droneCue(w);
    if (hum) cues.push(hum);
    if (w.m.modifiers.blizzard && (w.tick === 1 || windDue(w.tick))) cues.push({ name: 'wind' });
    if (heartbeat(p.hp > 0 && p.hp < p.maxHp * 0.3, w.tick)) cues.push({ name: 'low' });
  }

  const moved = p.pos.x !== memory.position.x || p.pos.y !== memory.position.y;
  memory.position.x = p.pos.x;
  memory.position.y = p.pos.y;
  if (w.status !== 'playing' || !moved) {
    memory.walkTicks = 0;
    return;
  }
  memory.walkTicks += elapsed;
  if (memory.walkTicks >= WALK_TICKS_PER_SOUND) {
    memory.walkTicks %= WALK_TICKS_PER_SOUND;
    cues.push({ name: 'step_snow', pos: { ...p.pos } });
  }
}

export function watch(memory: SoundMemory, w: Readonly<World>): SoundCue[] {
  const cues: SoundCue[] = [];
  if (w.status === 'won' || w.status === 'lost') return cues;
  watchDanger(memory, w, cues);
  watchField(memory, w, cues);
  watchProgress(memory, w, cues);
  return cues;
}
