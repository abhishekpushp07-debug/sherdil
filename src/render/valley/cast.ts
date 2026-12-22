import { Group, IcosahedronGeometry, MeshBasicMaterial, type Object3D } from 'three';
import { vision } from '../../core/combat.ts';
import { SAATHI } from '../../core/data/arsenal.ts';
import { angleTo, dist2 } from '../../core/geom.ts';
import type { EnemyKind, Saathi, SaathiKind, Vec, World } from '../../core/types.ts';
import { BAND, type SoldierLook } from '../draw.ts';
import { artilleryMotion } from './artillery-motion.ts';
import { METRE, yaw } from './camera.ts';
import { instances } from './effect-pool.ts';
import { performer } from './movement.ts';
import { DRONE_HULL_Y, makeArtillery } from './object-machines.ts';
import { makeSaathi, makeSoldier } from './soldier.ts';
import { makeMachine } from './objects.ts';

type Role = SaathiKind | 'foe' | 'heavy' | 'bunker' | 'top' | 'drone';
type Member = {
  root: Object3D; role: Role; issue?: (kind: EnemyKind) => void;
  motion?: ReturnType<typeof performer>; gun?: ReturnType<typeof artilleryMotion>;
};

function roleFor(kind: EnemyKind): Role {
  if (kind === 'top' || kind === 'bunker' || kind === 'drone') return kind;
  return kind === 'bhaari' || kind === 'boss' ? 'heavy' : 'foe';
}

export function inSight(w: World, point: Vec, limit = vision(w)): boolean {
  const radius = Math.min(2200, limit);
  return (point.x - w.p.pos.x) ** 2 + (point.y - w.p.pos.y) ** 2 <= radius * radius;
}

export function cast(look?: SoldierLook, reducedMotion = false) {
  const root = new Group();
  root.name = 'actors';
  let droneLights: ReturnType<typeof instances> | undefined;
  const active = new Map<number, Member>();
  const idle: Member[] = [];
  const ids = new Set<number>();

  function acquire(role: Role, id: number): Member {
    const index = idle.findIndex(item => item.role === role);
    if (index >= 0) {
      const member = idle.splice(index, 1)[0]!;
      member.motion?.reset();
      return member;
    }
    if (role === 'top' && !reducedMotion) {
      const root = makeArtillery();
      return { root, role, gun: artilleryMotion(root.recoil) };
    }
    if (role === 'bunker' || role === 'top' || role === 'drone') return { root: makeMachine(role), role };
    const soldier = role === 'foe' || role === 'heavy' ? makeSoldier(role) : makeSaathi(BAND[role], look, role);
    const motion = performer(soldier, (id * 0.137) % 2, id < 0 && reducedMotion);
    return { root: motion.root, role, motion, issue: soldier.issue };
  }

  function member(id: number, role: Role, kind?: EnemyKind): Member {
    let current = active.get(id);
    if (!current) {
      current = acquire(role, id);
      if (kind) current.issue?.(kind);
      current.root.visible = true;
      current.root.name = (id < 0 ? 'ally' : role) + '-' + id;
      if (!current.root.parent) root.add(current.root);
      active.set(id, current);
    }
    return current;
  }

  function firingBearing(w: World, ally: Saathi, sight: number): number {
    let reach = Math.min(sight, SAATHI[ally.kind].range) ** 2;
    let contact: Vec | undefined;
    for (const enemy of w.enemies) {
      if (!ids.has(enemy.id)) continue;
      const distance = dist2(ally.pos, enemy.pos);
      if (distance > 0 && distance < reach) {
        reach = distance;
        contact = enemy.pos;
      }
    }
    return contact ? angleTo(ally.pos, contact) : w.p.face;
  }

  function update(w: World): void {
    const limit = vision(w);
    droneLights?.reset();
    ids.clear();
    for (const e of w.enemies) if (e.hp > 0 && inSight(w, e.pos, limit)) ids.add(e.id);
    for (let i = 0; i < w.saathi.length; i++) ids.add(-i - 1);
    for (const [id, actor] of active) {
      // Slots can move, but the band belongs to the saathi. Pool by kind.
      if (ids.has(id) && (id >= 0 || actor.role === w.saathi[-id-1]!.kind)) continue;
      if (id < 0) actor.root.name = '';
      actor.gun?.reset();
      actor.root.visible = false;
      idle.push(actor);
      active.delete(id);
    }
    for (const e of w.enemies) {
      if (!ids.has(e.id)) continue;
      const actor = member(e.id, roleFor(e.kind), e.kind);
      if (actor.motion) {
        const aim = e.aimAt;
        const face = aim && (aim.x !== e.pos.x || aim.y !== e.pos.y)
          ? Math.atan2(aim.y - e.pos.y, aim.x - e.pos.x) : e.face;
        actor.motion.place(w.tick, e.pos, face, e.cd, false, true, 'aim');
        if (e.kind === 'tez') actor.root.scale.set(.855, .94, .94);
        else actor.root.scale.setScalar(e.kind === 'boss' ? 1.14 : 1);
      } else {
        actor.root.position.set(e.pos.x / METRE, e.kind === 'drone' ? 0.12 * Math.sin(w.tick * 0.18) : 0, e.pos.y / METRE);
        actor.root.rotation.y = yaw(e.face);
        actor.gun?.update(w, e);
        if (e.kind === 'drone' && e.aimT > 0) {
          if (!droneLights) {
            droneLights = instances('drone-arming-lights', new IcosahedronGeometry(1), new MeshBasicMaterial(), 40);
            root.add(droneLights.mesh);
          }
          const { x, y, z } = actor.root.position;
          droneLights.put(x, y + DRONE_HULL_Y + 0.105, z, 0.088, 0.078, 0.088, '#ffe7ca');
        }
      }
    }
    droneLights?.commit();
    for (let i = 0; i < w.saathi.length; i++) {
      const ally = w.saathi[i]!;
      // The squad checks again after .2 seconds when it has no target.
      const shotCooldown = ally.cd > .2 ? ally.cd : 0;
      // Look towards nearby visible activity during a volley. Actual shots
      // already belong to the world and can use a different target.
      const face = shotCooldown ? firingBearing(w, ally, limit) : w.p.face;
      member(-i - 1, ally.kind).motion!.place(w.tick, ally.pos, face, shotCooldown, false, true, 'ally');
    }
  }
  return { root, update };
}
