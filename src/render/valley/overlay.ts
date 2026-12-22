import { DEFAULT_COMFORT, mirrorX, type Comfort } from '../comfort.ts';
import type { PerspectiveCamera } from 'three';
import { vision } from '../../core/combat.ts';
import type { Vec, World } from '../../core/types.ts';
import { drawPickupLabel, hud, radioTopFor, type Ctx, type Fx, type Stick } from '../draw.ts';
import { drawHudArrow } from '../field-cue.ts';
import { drawStick } from '../field-stick.ts';
import { arrowList } from '../hud-edge.ts';
import { disc, line } from '../primitives.ts';
import { projectGoal, screenPoint } from './camera.ts';
import { inSight } from './cast.ts';

// A north-up locator covers the blind spot behind the fixed camera. Its range is capped by sight.
function locator(c: Ctx, w: World, cx: number): void {
  const sight = Math.min(650, vision(w));
  const cy = 242;
  disc(c, cx, cy, 58, '#081b29b8', '#d7e4dfab', 2);
  line(c, cx, cy - 59, cx, cy - 48, '#ffc265', 3);
  disc(c, cx, cy, 29, 'transparent', '#d7e4df38', 1);
  for (const e of w.enemies) {
    if (e.hp <= 0 || !inSight(w, e.pos, sight)) continue;
    const dx = (e.pos.x - w.p.pos.x) * 53 / sight, dy = (e.pos.y - w.p.pos.y) * 53 / sight;
    disc(c, cx + dx, cy + dy, e.target ? 6 : 4, e.target ? '#ffca65' : '#ff9175', '#401f1a', 1);
  }
  disc(c, cx, cy, 5, '#f3fff9', '#1a3836', 2);
}

export function overlay(c: Ctx, camera: PerspectiveCamera, w: World, fx: Fx, lang: (key: string) => string, stick: Stick | null,
  comfort: Readonly<Comfort> = DEFAULT_COMFORT): void {
  c.clearRect(0, 0, 720, 1280);
  if (fx.hurt > 0) {
    const pulse = c.createRadialGradient(360, 640, 340, 360, 640, 720);
    pulse.addColorStop(0, '#9d292500');
    pulse.addColorStop(1, `rgba(197,61,47,${fx.hurt * 1.8})`);
    c.fillStyle = pulse;
    c.fillRect(0, 0, 720, 1280);
  }
  const player = screenPoint(camera, w.p.pos)!;
  const radioTop = radioTopFor(player.y, !!fx.radio);
  const sight = vision(w);
  const arrows = arrowList(w, radioTop, {
    player, point: pos => projectGoal(camera, w.p.pos, pos, radioTop ?? 1172, sight),
  }, comfort.leftPause);
  // Move only the frame. A contact east of the player stays to their right.
  const cx = mirrorX(77, 0, comfort.leftPause);
  const nearLocator = ({ x, y }: Vec) => Math.hypot(x - cx, y - 242) <= 100;
  const showLocator = !arrows.some(arrow => arrow.kind === 'goal' && nearLocator(arrow));
  if (showLocator) locator(c, w, cx);
  if (stick) drawStick(c, stick, radioTop);
  for (const arrow of arrows) {
    if (!showLocator || !nearLocator(arrow)) drawHudArrow(c, arrow);
  }
  if (fx.pickup) {
    const head = screenPoint(camera, w.p.pos, 2.25);
    if (head) drawPickupLabel(c, fx.pickup, head.x, head.y, lang);
  }
  hud(c, w, fx, lang, radioTop, comfort);
}
