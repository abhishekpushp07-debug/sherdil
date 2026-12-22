import { saathiSound, type SfxName } from '../audio/sfx.ts';
import type { Blast, Enemy, GameEvent, Vec, WeaponId, World } from '../core/types.ts';

export type SoundCue = { readonly name: SfxName; readonly pos?: Readonly<Vec> };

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
  readonly blasts: WeakSet<Blast>;
  readonly aimPoints: WeakMap<Enemy, Readonly<Vec>>;
};

export function watchNew(w: Readonly<World>): SoundMemory {
  const aimPoints = new WeakMap<Enemy, Readonly<Vec>>();
  for (const enemy of w.enemies) if (enemy.aimAt) aimPoints.set(enemy, enemy.aimAt);
  return { blasts: new WeakSet(w.blasts), aimPoints };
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

export function watch(memory: SoundMemory, w: Readonly<World>): SoundCue[] {
  const cues: SoundCue[] = [];
  if (w.status === 'won' || w.status === 'lost') return cues;
  watchDanger(memory, w, cues);
  return cues;
}
