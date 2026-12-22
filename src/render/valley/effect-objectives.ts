import { BoxGeometry, CylinderGeometry, Mesh, MeshBasicMaterial, MeshStandardMaterial, RingGeometry } from 'three';
import type { Group } from 'three';
import { ENEMIES } from '../../core/data/enemies.ts';
import { bossShielded } from '../../core/foes.ts';
import { clamp, dist2 } from '../../core/geom.ts';
import { STOP_R } from '../../core/goals.ts';
import type { World } from '../../core/types.ts';
import { destination } from '../destination.ts';
import { fieldCase } from './case-finish.ts';
import { flatRing, instances, METRES, seen, visibleLine } from './effect-pool.ts';
import type { Sight } from './effect-pool.ts';

const SAFE = 0x8da790;
const AMBER = 0xd0ad6c;
const RUST = 0xbf7867;
const PROGRESS_SEGMENTS = 48;

function commanderShield() {
  // Match the overhead 6 px dash and gap, closed evenly around the last dash.
  const radius = ENEMIES.boss.radius + 12;
  const pairs = Math.round(2 * Math.PI * radius / 12);
  const ring = new RingGeometry((radius - 1.5) * METRES, (radius + 1.5) * METRES, pairs * 2);
  // Each angular panel is two triangles. Keep alternate panels in one draw.
  ring.setIndex(Array.from(ring.index!.array).filter((_, i) => i % 12 < 6));
  const mesh = new Mesh(ring.rotateX(-Math.PI / 2), new MeshBasicMaterial({
    color: 0x345471, transparent: true, opacity: .88, depthWrite: false,
  }));
  mesh.name = 'commander-shield';
  return mesh;
}

export function makeObjectives(root: Group): (world: World, sight: Sight) => void {
  let shield: Mesh | undefined;
  const outline = new MeshBasicMaterial({ transparent: true, opacity: 0.82, depthWrite: false });
  const prop = new MeshStandardMaterial({ roughness: 0.68, metalness: 0.12 });
  const blocks = new BoxGeometry();
  const rings = instances('objective-ring', flatRing(0.97), outline, 1);
  const borders = instances('objective-border', blocks, outline, 4);
  const kit = fieldCase();
  const cases = instances('pickup-cases', kit.geometry, kit.material, 96);
  cases.mesh.receiveShadow = true;
  const canisters = instances('pickup-canisters', new CylinderGeometry(0.5, 0.5, 1, 8), prop, 224);
  const progress = new Mesh(flatRing(0.94, PROGRESS_SEGMENTS), new MeshBasicMaterial({
    color: 0xf3d49c, transparent: true, opacity: 0.91, depthWrite: false,
  }));
  progress.name = 'objective-progress';
  progress.visible = false;
  root.add(rings.mesh, borders.mesh, cases.mesh, canisters.mesh, progress);

  function mark(world: World, sight: Sight): void {
    if (world.status === 'won' || world.status === 'lost') return;
    const { objective } = world.m;
    if (objective.kind === 'boss') {
      if (!bossShielded(world)) return;
      const boss = world.enemies.find(e => e.kind === 'boss' && e.hp > 0);
      if (!boss || !seen(sight, boss.pos.x, boss.pos.y)) return;
      if (!shield) {
        shield = commanderShield();
        root.add(shield);
      }
      shield.position.set(boss.pos.x * METRES, .03, boss.pos.y * METRES);
      shield.visible = true;
      return;
    }
    if (objective.kind === 'hold') {
      const { x, y, w, h } = objective.zone;
      const tint = world.goal.outside > 0 ? RUST : SAFE;
      visibleLine(borders, sight, x, y, x + w, y, 0.07, 0.11, tint);
      visibleLine(borders, sight, x + w, y, x + w, y + h, 0.07, 0.11, tint);
      visibleLine(borders, sight, x + w, y + h, x, y + h, 0.07, 0.11, tint);
      visibleLine(borders, sight, x, y + h, x, y, 0.07, 0.11, tint);
      return;
    }
    if (objective.kind === 'climb') {
      if (world.p.pos.y > objective.summitY) {
        visibleLine(borders, sight, 0, objective.summitY, world.m.size.w, objective.summitY, 0.08, 0.18, SAFE);
      }
      return;
    }

    if (objective.kind !== 'deliver' && objective.kind !== 'rescue') return;
    const target = destination(world);
    if (!target || !seen(sight, target.pos.x, target.pos.y)) return;
    const x = target.pos.x * METRES;
    const z = target.pos.y * METRES;
    const returning = target.kind === 'return';
    const radius = (returning ? 50 : STOP_R) * METRES;
    rings.put(x, 0.06, z, radius, 1, radius, target.kind === 'rescue' ? AMBER : SAFE);

    if (returning || world.goal.hold <= 0) return;
    const seconds = objective.kind === 'deliver' ? objective.holdSeconds : objective.liftSeconds;
    const segments = Math.ceil(clamp(world.goal.hold / seconds, 0, 1) * PROGRESS_SEGMENTS);
    progress.geometry.setDrawRange(0, segments * 6);
    progress.position.set(x, 0.07, z);
    progress.scale.set(radius * 0.97, 1, radius * 0.97);
    progress.visible = true;
  }

  function ammoBand(x: number, z: number): void {
    cases.put(x, .335, z, .065, .32, .874, 0xe2b854);
  }

  function fitCase(x: number, z: number, medical: boolean): void {
    // All visible supplies have their two slots already. Fit whole sets only.
    if (cases.mesh.count + 7 > cases.mesh.instanceMatrix.count) return;
    const w = medical ? .76 : .53, d = medical ? .5 : .85, lid = medical ? .36 : .48;
    cases.put(x, .018, z, w + .048, .092, d + .048, 0x303632);
    cases.put(x, lid - .091, z, w + .034, .036, d + .034, 0x434740);
    cases.put(x, lid + .126, z, .36, .066, .102, 0x302e27);
    for (let side = -1; side <= 1; side += 2) {
      cases.put(x + side * .15, lid + .055, z, .06, .13, .094, 0x656453);
      if (medical) cases.put(x + side * .248, lid - .091, z + .258, .084, .124, .064, 0x896435);
      else ammoBand(x + side * .124, z);
    }
  }

  const pools = [rings, borders, cases, canisters];
  return (world, sight) => {
    for (const pool of pools) pool.reset();
    cases.mesh.castShadow = false;
    progress.visible = false;
    if (shield) shield.visible = false;
    mark(world, sight);

    for (const pickup of world.pickups) {
      if (pickup.kind === 'josh' || pickup.value < 0 || !seen(sight, pickup.pos.x, pickup.pos.y)) continue;
      const x = pickup.pos.x * METRES;
      const z = pickup.pos.y * METRES;
      // Sink the cases 3 cm through the uneven crust. Wrap their markings over
      // both faces so the low camera can still distinguish the two supplies.
      switch (pickup.kind) {
        case 'dawai':
          cases.put(x, .165, z, .76, .39, .5, 0xe2dabe);
          cases.put(x, .18, z, .16, .39, .524, 0xb84938);
          break;
        case 'goli':
          cases.put(x, .225, z, .53, .51, .85, 0x536548);
          ammoBand(x, z);
          break;
        case 'hawai':
          cases.put(x, 0.31, z, 0.85, 0.62, 0.58, 0x51646b);
          cases.put(x + 0.25, 0.91, z, 0.05, 0.59, 0.05, 0x999b86);
          break;
        case 'roshni':
          canisters.put(x, 0.09, z, 0.46, 0.18, 0.46, 0x74644a);
          canisters.put(x, 0.4, z, 0.33, 0.44, 0.33, 0xe2ca8f);
          canisters.put(x, 0.65, z, 0.46, 0.1, 0.46, 0x74644a);
          break;
        case 'gussa':
          canisters.put(x, 0.31, z, 0.47, 0.62, 0.47, RUST);
          canisters.put(x, 0.67, z, 0.29, 0.1, 0.29, 0xa8a195);
          break;
        case 'tiranga':
          cases.put(x, 0.22, z, 0.92, 0.44, 0.63, 0x546657);
          cases.put(x, 0.45, z, 0.92, 0.04, 0.2, AMBER);
          break;
      }
    }
    for (const pickup of world.pickups) {
      const { kind, pos, value } = pickup;
      if (kind !== 'josh' && kind !== 'dawai' && kind !== 'goli') continue;
      if (value < 0 || !seen(sight, pos.x, pos.y)) continue;
      if (kind === 'josh') canisters.put(pos.x * METRES, .06, pos.y * METRES, .28, .09, .28, AMBER);
      else {
        // Submit a single shared shadow batch only near a visible supply.
        if (dist2(sight.pos, pos) < (14 / METRES) ** 2) cases.mesh.castShadow = true;
        fitCase(pos.x * METRES, pos.y * METRES, kind === 'dawai');
      }
    }
    for (const pool of pools) pool.commit();
  };
}
