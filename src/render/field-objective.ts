import { ENDLESS } from '../core/data/missions.ts';
import { goalText } from './field-goals.ts';
import type { World } from '../core/types.ts';
import { PAPER } from './cover.ts';
import { AMBER } from './field-ink.ts';
import { DEFAULT_COMFORT, formatNumber, hudSize, type Comfort } from './comfort.ts';
import { box, disc, type Ctx, text } from './primitives.ts';
import { objectiveStatus } from './status.ts';

type Localize = (key: string) => string;

// Round up to a tenth so the last tick of an action never reads as complete early.
function duration(seconds: number, lang: Localize): string {
  return (Math.ceil(seconds * 10 - 1e-8) / 10).toFixed(1) + ' ' + lang('hud.seconds');
}

export function objectiveText(w: World, lang: Localize, compact = false): [action: string, detail: string, urgent?: boolean] {
  const s = objectiveStatus(w);
  switch (s.kind) {
    case 'survive': return [lang('goal.survive'), lang('brief.mission') + ' ' + w.m.id];
    case 'endless': return [lang('goal.survive'), lang('menu.endless')];
    case 'deliver': return [lang('goal.deliver') + '  ' + (s.stop ?? s.total) + '/' + s.total,
      s.stop ? lang('hud.unload') + ' ' + duration(s.holdSeconds, lang) : ''];
    case 'rescue': {
      if (!s.casualty) return [lang('hud.safe'), ''];
      const count = s.casualty + '/' + s.total;
      if (s.phase === 'return') return [lang('pause.return'), count];
      return [lang(s.phase === 'lift' ? 'hud.lift' : 'hud.find') + (compact ? '' : '  ' + count),
        (s.phase === 'lift' ? '' : lang('brief.liftTime') + ' ') + duration(s.liftSeconds, lang)];
    }
    case 'hold': {
      const outside = s.graceSeconds !== null;
      const back = s.graceSeconds === null ? lang('hud.bridge') : lang('hud.back') + '  ' + duration(s.graceSeconds, lang);
      return [back, lang('hud.past') + '  ' + s.leaks + '/' + s.maxLeaks, outside || s.leaks >= s.maxLeaks - 1];
    }
    case 'destroy': return [lang('hud.targets'), String(s.remaining)];
    case 'boss': return s.shielded ? [lang('hud.bunkers'), lang('hud.shield')] : [lang('brief.boss'), lang('hud.exposed')];
    case 'climb': return [lang('hud.summit'), s.meters + ' ' + lang('hud.meters')];
  }
}

export function drawObjective(c: Ctx, w: World, lang: Localize, comfort: Readonly<Comfort> = DEFAULT_COMFORT): void {
  const kind = w.m.objective.kind;
  const [action, detail, urgent] = objectiveText(w, lang, true);
  let left = lang('brief.mission') + ' ' + w.m.id;
  if (kind === 'hold' || kind === 'rescue' || w.m.id === ENDLESS.id) left = action;
  if (kind === 'boss') left = detail;
  const right = goalText(w, lang, true);
  const color = urgent ? '#ffb59e' : AMBER;
  if (urgent) box(c, 14, 113, 691, 44, '#743b32a6', undefined, 5);
  c.save();
  c.translate(32, 135);
  c.rotate(Math.PI / 4);
  box(c, -9, -9, 18, 18, 'transparent', color);
  disc(c, 0, 0, 3, color);
  c.restore();
  const size = hudSize(26, comfort.bigText);
  label(c, formatNumber(left, comfort.numbers), 60, comfort.bigText ? 300 : 295, PAPER, 'left', size);
  label(c, formatNumber(right, comfort.numbers), 697, comfort.bigText ? 333 : 320, color, 'right', size);
}

function label(c: Ctx, value: string, x: number, width: number, color: string, align: CanvasTextAlign, base: number): void {
  c.font = `700 ${base}px system-ui, "Noto Sans Devanagari", "Noto Sans", "Inter", sans-serif`;
  const size = Math.min(base, Math.floor(base * width / Math.max(1, c.measureText(value).width)));
  text(c, value, x, 135, size, color, align, true);
}
