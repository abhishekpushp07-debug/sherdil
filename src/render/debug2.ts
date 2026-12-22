import { tr, type Lang } from '../core/data/strings.ts';
import { NEUTRAL } from '../core2/bot2.ts';
import { COVER_HEIGHT, FOE_EYES, LOW_MAG_FRACTION2 } from '../core2/data/index.ts';
import { WEAPONS2 } from '../core2/data/weapons.ts';
import { range } from '../core2/scenarios/range.ts';
import { sight } from '../core2/scenarios/sight.ts';
import { step2 } from '../core2/step.ts';
import type { Foe, World2 } from '../core2/types.ts';
import { canSee, visionRange } from '../core2/vision.ts';
import { createWorld2 } from '../core2/world.ts';

const ink = '#0c1922', white = '#f4f7f1', muted = '#abc1ca', cyan = '#87d8fc';
const green = '#5aefa7', red = '#ff706f';
const stone = { low: '#997c58', high: '#d5a563', wall: '#ffe1a4' };
const cone = (foe: Foe) => FOE_EYES[foe.kind as keyof typeof FOE_EYES].cone;

export function drawDebug2(canvas: HTMLCanvasElement, world: World2, ammoLang?: Lang): void {
  const ctx = canvas.getContext('2d')!;
  const { soldier, foes, cover, size } = world;
  const targets = foes.map(foe => ({ foe, visible: canSee(world, soldier, foe) }));
  const count = targets.filter(t => t.visible).length;
  const wide = canvas.width >= canvas.height;
  const width = wide ? 1280 : 720, height = wide ? 720 : 1280;
  const scale = Math.min(canvas.width / width, canvas.height / height);
  ctx.save();
  ctx.fillStyle = ink;
  ctx.fillRect(0, 0, canvas.width, canvas.height);
  ctx.translate((canvas.width - width * scale) / 2, (canvas.height - height * scale) / 2);
  ctx.scale(scale, scale);
  ctx.textBaseline = 'middle';
  ctx.lineJoin = 'round';

  function text(label: string, x: number, y: number, px: number, colour = white, align: CanvasTextAlign = 'left', outlined = false) {
    ctx.font = `bold ${px}px sans-serif`;
    ctx.textAlign = align;
    if (outlined) {
      ctx.lineWidth = 5;
      ctx.strokeStyle = ink;
      ctx.strokeText(label, x, y);
    }
    ctx.fillStyle = colour;
    ctx.fillText(label, x, y);
  }
  function ray(x: number, y: number, u: number, v: number, clear: boolean) {
    ctx.beginPath();
    ctx.moveTo(x, y);
    ctx.lineTo(u, v);
    ctx.setLineDash(clear ? [] : [15, 9]);
    ctx.lineWidth = 9;
    ctx.strokeStyle = ink;
    ctx.stroke();
    ctx.lineWidth = 5;
    ctx.strokeStyle = clear ? green : red;
    ctx.stroke();
    ctx.setLineDash([]);
  }
  function disc(x: number, y: number, r: number) {
    ctx.beginPath();
    ctx.arc(x, y, r, 0, Math.PI * 2);
    ctx.fill();
  }

  const showAmmo = ammoLang !== undefined;
  const panel = wide ? (showAmmo ? 670 : 866) : 44;
  const right = width - 44;
  const location = `${world.weather.toUpperCase()}   ·   ${size.w} × ${size.h} m`;
  text(showAmmo ? 'Firing range' : 'Line of sight', panel, 68, 46);
  text(location, wide ? panel : right, wide ? 116 : 69, 21, muted, wide ? 'left' : 'right');
  for (const [i, label] of ['Visible', 'Blocked'].entries()) {
    const x = wide ? panel : panel + 350 * i;
    const y = wide ? 190 + 56 * i : 144;
    const colour = i === 0 ? green : red;
    ray(x, y, x + 65, y, i === 0);
    text(label, x + 82, y, 26, colour);
    text(String(i === 0 ? count : foes.length - count), wide ? right : x + 229, y, 28, colour, 'right');
  }

  const areaW = wide ? panel - 110 : 632, areaH = wide ? 640 : 540;
  const unit = Math.min(areaW / size.w, areaH / size.h);
  const w = size.w * unit, h = size.h * unit;
  ctx.save();
  ctx.translate(44 + (areaW - w) / 2, (wide ? 46 : 230) + (areaH - h) / 2);
  ctx.fillStyle = '#152b37';
  ctx.fillRect(0, 0, w, h);
  for (let m = 0; m < Math.max(size.w, size.h); m += 5) {
    const p = m * unit;
    ctx.fillStyle = m % 10 === 0 ? '#34505c' : '#253e4b';
    if (m < size.w) ctx.fillRect(p, 0, 1, h);
    if (m < size.h) ctx.fillRect(0, p, w, 1);
    if (m % 10 === 0 && m < size.w) text(String(m), p, -20, 17, muted, 'center');
    if (m % 10 === 0 && m && m < size.h) text(String(m), -9, p, 17, muted, 'right');
  }
  ctx.beginPath();
  ctx.rect(0, 0, w, h);
  ctx.clip();

  for (const foe of foes) {
    const x = foe.pos.x * unit, y = foe.pos.y * unit;
    const half = cone(foe) * Math.PI / 360;
    const radius = visionRange(world, foe) * unit;
    const tint = ctx.createRadialGradient(x, y, 0, x, y, radius);
    tint.addColorStop(0, '#71d0ff55');
    tint.addColorStop(1, '#71d0ff07');
    ctx.beginPath();
    ctx.moveTo(x, y);
    ctx.arc(x, y, radius, foe.facing - half, foe.facing + half);
    ctx.closePath();
    ctx.fillStyle = tint;
    ctx.fill();
    ctx.strokeStyle = '#82d3f980';
    ctx.lineWidth = 2;
    ctx.stroke();
    ctx.beginPath();
    ctx.arc(x, y, Math.min(43, radius), foe.facing - half, foe.facing + half);
    ctx.strokeStyle = cyan;
    ctx.stroke();
  }
  const sx = soldier.pos.x * unit, sy = soldier.pos.y * unit;
  for (const { foe, visible } of targets) ray(sx, sy, foe.pos.x * unit, foe.pos.y * unit, visible);
  for (const { height, shape } of cover) {
    ctx.fillStyle = stone[height];
    ctx.strokeStyle = ink;
    ctx.lineWidth = showAmmo ? 1 : 3;
    const x = shape.x * unit, y = shape.y * unit;
    if (shape.kind === 'circle') {
      disc(x, y, shape.r * unit);
      ctx.stroke();
    } else {
      ctx.fillRect(x, y, shape.w * unit, shape.h * unit);
      ctx.strokeRect(x, y, shape.w * unit, shape.h * unit);
    }
    const left = x < sx;
    const edge = shape.kind === 'circle' ? (left ? -shape.r : shape.r) : left ? 0 : shape.w;
    const mid = shape.kind === 'circle' ? y : y + shape.h * unit / 2;
    text(height.toUpperCase(), x + edge * unit + (left ? -10 : 10), mid, 19, white, left ? 'right' : 'left', true);
  }
  for (const { id, pos, facing } of foes) {
    const x = pos.x * unit, y = pos.y * unit;
    ctx.fillStyle = ink;
    disc(x, y, 16);
    ctx.lineWidth = 3;
    ctx.strokeStyle = cyan;
    ctx.stroke();
    ctx.save();
    ctx.translate(x, y);
    ctx.rotate(facing);
    ctx.fillStyle = cyan;
    ctx.beginPath();
    ctx.moveTo(10, 0);
    ctx.lineTo(-6, 8);
    ctx.lineTo(-6, -8);
    ctx.fill();
    ctx.restore();
    if (showAmmo) text(`Foe ${id}`, x + 29, y, 22, white, 'left', true);
    else text(`Foe ${id}`, x, y + (y < sy ? -37 : 38), 22, white, 'center', true);
  }
  ctx.fillStyle = white;
  disc(sx, sy, 17);
  ctx.fillStyle = ink;
  disc(sx, sy, 12);
  ctx.fillStyle = white;
  disc(sx, sy, 7);
  if (showAmmo) text('You', sx + 29, sy, 22, white, 'left', true);
  else text('You', sx - 30, sy, 22, white, 'right', true);
  ctx.strokeStyle = '#577584';
  ctx.lineWidth = 3;
  ctx.strokeRect(0, 0, w, h);
  ctx.restore();

  const first = foes[0];
  if (first) {
    const same = foes.every(f => cone(f) === cone(first) && visionRange(world, f) === visionRange(world, first));
    const view = same ? `${cone(first)}° cone   ·   ${visionRange(world, first)} m range` : 'Varies by foe';
    text('Foe view', panel, wide ? 331 : 821, 24, cyan);
    text(view, wide ? panel : right, wide ? 370 : 821, 23, cyan, wide ? 'left' : 'right');
  }
  if (showAmmo) {
    const { gun, ammo } = soldier;
    if (gun && gun.mag !== undefined) {
      const t = tr(ammoLang);
      const { mag: capacity, cal } = WEAPONS2[gun.id];
      const low = gun.mag <= Math.floor(capacity * LOW_MAG_FRACTION2);
      const y = wide ? 476 : 935;
      const left = panel + 24, end = right - 24;
      ctx.fillStyle = '#172d38';
      ctx.beginPath();
      ctx.roundRect(panel, y, right - panel, 200, 16);
      ctx.fill();
      const key = `hud.weapon.${gun.id}`;
      text(t(key) === key ? gun.id.toUpperCase() : t(key), left, y + 46, 36);
      text(`${gun.mag} / ${cal ? ammo?.[cal] ?? 0 : 0}`, end, y + 46, 46, white, 'right');
      const pitch = (end - left) / capacity;
      for (let i = 0; i < capacity; i++) {
        ctx.fillStyle = i < gun.mag ? (low ? red : cyan) : '#44606e';
        ctx.fillRect(left + i * pitch, y + 90, pitch * 0.82, 24);
      }
      if (low) {
        ctx.fillStyle = red;
        disc(left + 14, y + 157, 14);
        text('!', left + 14, y + 158, 22, ink, 'center');
        text(t('hud2.lowAmmo'), left + 44, y + 158, 32, red);
      }
    }
    ctx.restore();
    return;
  }
  const key = wide ? 462 : 931;
  text('Cover', panel, key, 29);
  text('Height', right, key, 21, muted, 'right');
  for (const [i, piece] of cover.entries()) {
    const row = wide ? 63 : 82;
    const y = key + (i + 1) * row;
    ctx.fillStyle = '#2c434f';
    ctx.fillRect(panel, Math.floor(y - row / 2), right - panel, 1);
    ctx.fillStyle = stone[piece.height];
    if (piece.shape.kind === 'circle') disc(panel + 16, y, Math.min(14, piece.shape.r * 6));
    else ctx.fillRect(panel, y - 6, 32, 12);
    const name = piece.kind.replaceAll('_', ' ');
    text(name[0]!.toUpperCase() + name.slice(1), panel + 48, y, 23);
    text(piece.height.toUpperCase(), right - 164, y, 18, muted);
    text(`${COVER_HEIGHT[piece.height].toFixed(1)} m`, right, y, 23, white, 'right');
  }
  ctx.restore();
}

function debugFrames(canvas: HTMLCanvasElement, seed: number, start: () => World2, ammoLang?: Lang) {
  let world = start();
  return (tick: number) => {
    if (tick < world.tick) world = start();
    while (world.tick < tick && world.status === 'playing') step2(world, NEUTRAL);
    drawDebug2(canvas, world, ammoLang);
    return { seed, tick: world.tick };
  };
}

export async function sightScene(canvas: HTMLCanvasElement, seed: number) {
  return debugFrames(canvas, seed, () => createWorld2(sight(), seed));
}

export async function lowAmmoScene(canvas: HTMLCanvasElement, seed: number) {
  return debugFrames(canvas, seed, () => {
    const world = createWorld2(range(), seed);
    world.soldier.gun!.mag = 4;
    return world;
  }, 0);
}
