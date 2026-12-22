import {
  BoxGeometry, BufferAttribute, CircleGeometry, DodecahedronGeometry, IcosahedronGeometry, Mesh, MeshBasicMaterial, MeshStandardMaterial,
  RingGeometry, Shape, ShapeGeometry, Vector3,
} from 'three';
import type { Group, Object3D } from 'three';
import { mergeGeometries } from 'three/addons/utils/BufferGeometryUtils.js';
import { DT, WEAPONS } from '../../core/data/arsenal.ts';
import { clamp } from '../../core/geom.ts';
import type { World } from '../../core/types.ts';
import type { Fx } from '../draw.ts';
import { warnFill } from '../weather.ts';
import { planePos, PLANE_OUTLINE } from '../hudmath.ts';
import { instances, METRES, seen, visibleLine } from './effect-pool.ts';
import type { Sight } from './effect-pool.ts';

const FRIENDLY = 0xf4d591;
const HOSTILE = 0xe48471;
const RAIL_LIFE = 0.18;
const BOOM_LIFE = 0.4;

function blastRim() {
  // Keep the contrasting bands in the warning batch and inside the damage radius.
  const bands = ([
    [0.90, 0.925, 0.05],
    [0.925, 0.97, 1],
    [0.97, 1, 0.05],
  ] as const).map(([inner, outer, shade]) => {
    const band = new RingGeometry(inner, outer, 48);
    const colour = new Float32Array(band.getAttribute('position').count * 3).fill(shade);
    band.setAttribute('color', new BufferAttribute(colour, 3));
    return band;
  });
  const rim = mergeGeometries(bands).rotateX(-Math.PI / 2);
  for (const band of bands) band.dispose();
  return rim;
}

function makePlaneShadow(): Mesh {
  const outline = new Shape();
  const [[x, z], ...points] = PLANE_OUTLINE;
  outline.moveTo(x * METRES, -z * METRES);
  for (const [px, pz] of points) outline.lineTo(px * METRES, -pz * METRES);
  outline.closePath();
  const mesh = new Mesh(new ShapeGeometry(outline).rotateX(-Math.PI / 2),
    new MeshBasicMaterial({ color: 0x0e1b20, transparent: true, opacity: 0.38, depthWrite: false }));
  mesh.name = 'hawai-shadow';
  mesh.visible = false;
  return mesh;
}

// Centre the broken warning on the same clipped segment as the solid shot.
// Both end faces stay at +/- 0.5 in the instance's longitudinal axis.
function sightDashes() {
  const count = 18, gap = .36;
  const step = 1 / (count - gap), depth = (1 - gap) * step;
  const segments = Array.from({ length: count }, (_, index) =>
    new BoxGeometry(1, 1, depth).translate(0, 0, index * step + depth / 2 - .5));
  const geometry = mergeGeometries(segments);
  for (const segment of segments) segment.dispose();
  return geometry;
}

export function makeCombatEffects(root: Group, flash?: Object3D): (world: World, fx: Fx, sight: Sight) => void {
  const box = new BoxGeometry();
  const fragments = new IcosahedronGeometry(1, 0);
  const glow = new MeshBasicMaterial({ transparent: true, opacity: 0.86, depthWrite: false });
  const warning = new MeshBasicMaterial({ transparent: true, opacity: 0.72, depthWrite: false });
  const wash = new MeshBasicMaterial({ transparent: true, opacity: 0.20, depthWrite: false });
  const dust = new MeshStandardMaterial({ roughness: 1, transparent: true, opacity: 0.42, depthWrite: false });
  const solid = new MeshStandardMaterial({ roughness: 0.63, metalness: 0.12 });
  const tracers = instances('shot-tracers', box, glow, 192);
  const rocks = instances('rockfall', new DodecahedronGeometry(1, 0), solid, 24);
  const rim = new MeshBasicMaterial({ vertexColors: true, transparent: true, opacity: 0.94, depthWrite: false });
  const hazards = instances('blast-warning', blastRim(), rim, 40);
  const charge = instances('blast-charge', new CircleGeometry(1, 36).rotateX(-Math.PI / 2), wash, 40);
  const aim = instances('aim-warning', sightDashes(), warning, 36);
  const rails = instances('rail-streaks', box, glow, 32);
  const sparks = instances('impact-sparks', fragments, glow, 192);
  const smoke = instances('blast-plumes', fragments, dust, 64);
  const blades = instances('bayonet-orbit', box, solid, 24);
  const planeShadow = makePlaneShadow();
  const pools = [tracers, rocks, hazards, charge, aim, rails, sparks, smoke, blades];
  root.add(...pools.map((pool) => pool.mesh), planeShadow);

  const muzzle = flash && new Vector3();
  const rifleLife = WEAPONS.insas.range / WEAPONS.insas.speed;
  function projectiles(world: World, sight: Sight): void {
    let sampled = false;
    for (const shot of world.shots) {
      const { x, y } = shot.pos;
      if (shot.life <= 0 || !seen(sight, x, y)) continue;
      if (shot.side === 'rock') {
        const radius = shot.r * METRES;
        rocks.put(x * METRES, radius + 0.18, y * METRES, radius, radius * 0.86, radius, 0x586168, world.tick * 0.12);
        continue;
      }
      const speed = Math.hypot(shot.vel.x, shot.vel.y);
      if (!speed) continue;
      const friendly = shot.side === 'us';
      const length = friendly ? 18 : 13;
      let height = 1.08;
      if (flash && muzzle && friendly && shot.src === 'insas') {
        const age = (rifleLife - shot.life) / DT;
        // The first step only reaches the bore. The flash replaces the line
        // through the soldier's arm, then the tracer keeps its simulated X/Z.
        if (age < 1.5 && flash.visible) continue;
        if (age < 6) {
          if (!sampled) flash.getWorldPosition(muzzle);
          sampled = true;
          const t = clamp((age - 2) / 4, 0, 1);
          height += (muzzle.y - height) * (1 - t * t * (3 - 2 * t));
        }
      }
      visibleLine(tracers, sight, x - shot.vel.x * length / speed, y - shot.vel.y * length / speed,
        x, y, height, 0.07, friendly ? FRIENDLY : HOSTILE);
    }
  }

  function warnings(world: World, sight: Sight): void {
    for (const blast of world.blasts) {
      const { x, y } = blast.pos;
      if (blast.fuse <= 0 || !seen(sight, x, y)) continue;
      const radius = blast.r * METRES;
      const tint = blast.side === 'us' ? FRIENDLY : HOSTILE;
      hazards.put(x * METRES, 0.1, y * METRES, radius, 1, radius, tint);
      const growth = radius * warnFill(blast);
      if (growth > 0) charge.put(x * METRES, 0.085, y * METRES, growth, 1, growth, tint);
    }
    for (const enemy of world.enemies) {
      const { x, y } = enemy.pos;
      if (enemy.hp <= 0 || !enemy.aimAt || !seen(sight, x, y)) continue;
      const dx = enemy.aimAt.x - x;
      const dz = enemy.aimAt.y - y;
      const distance = Math.hypot(dx, dz);
      if (!distance) continue;
      const scale = 560 / distance;
      visibleLine(aim, sight, x, y, x + dx * scale, y + dz * scale, 0.91, 0.083, HOSTILE);
    }
  }

  function bursts(fx: Fx, sight: Sight): void {
    for (const rail of fx.rails) {
      if (rail.age >= RAIL_LIFE) continue;
      const width = 0.1 * (1 - rail.age / RAIL_LIFE);
      visibleLine(rails, sight, rail.a.x, rail.a.y, rail.b.x, rail.b.y, 1.14, width,
        rail.side === 'us' ? FRIENDLY : HOSTILE);
    }
    for (const boom of fx.booms) {
      if (boom.age >= BOOM_LIFE || !seen(sight, boom.x, boom.y)) continue;
      const age = boom.age / BOOM_LIFE;
      const x = boom.x * METRES;
      const z = boom.y * METRES;
      const size = Math.min(2.6, boom.r * METRES * 0.25);
      const spread = size * (0.52 + 0.48 * age);
      const rise = 0.21 + spread * (0.38 + age * 0.45);
      smoke.put(x - spread * 0.36, rise, z, spread, spread * 0.62, spread * 0.83, 0x63584d, age);
      smoke.put(x + spread * 0.44, rise * 0.8, z + spread * 0.17,
        spread * 0.72, spread * 0.55, spread * 0.72, 0x807264, -age);
      if (age < 0.42) {
        const flash = size * (0.5 - 0.55 * age);
        sparks.put(x, 0.2 + flash * 0.53, z, flash, flash * 0.68, flash, 0xf0b766);
      }
    }
    for (const spark of fx.sparks) {
      if (spark.life <= 0 || !seen(sight, spark.x, spark.y)) continue;
      const age = clamp(spark.life / 0.35, 0, 1);
      const r = spark.r * METRES * (0.23 + age * 0.30);
      sparks.put(spark.x * METRES, 0.2 + 0.64 * age, spark.y * METRES, r, r * 0.55, r, spark.color);
    }
  }

  function orbit(world: World): void {
    const { p } = world;
    const level = WEAPONS.bayonet.levels[p.weapons.bayonet - 1];
    if (!level) return;
    for (let i = 0; i < level.count; i++) {
      const angle = p.orbit + i * 2 * Math.PI / level.count;
      const x = (p.pos.x + Math.cos(angle) * level.area) * METRES;
      const z = (p.pos.y + Math.sin(angle) * level.area) * METRES;
      blades.put(x, 0.84, z, 0.08, 0.04, 0.82, 0xb8c1c0, -angle);
      blades.put(x + Math.sin(angle) * 0.36, 0.84, z - Math.cos(angle) * 0.36,
        0.11, 0.06, 0.24, 0x69584a, -angle);
    }
  }

  return (world, fx, sight) => {
    for (const pool of pools) pool.reset();
    planeShadow.visible = false;
    if (world.status === 'won' || world.status === 'lost') return;
    const pass = fx.plane;
    if (pass) {
      const point = planePos(pass.center, pass.angle, pass.age);
      if (point && seen(sight, point.x, point.y)) {
        planeShadow.position.set(point.x * METRES, 0.065, point.y * METRES);
        planeShadow.rotation.y = -pass.angle;
        planeShadow.visible = true;
      }
    }
    projectiles(world, sight);
    warnings(world, sight);
    bursts(fx, sight);
    orbit(world);
    for (const pool of pools) pool.commit();
  };
}
