import { VIEW } from '../core/data/arsenal.ts';
import { box, disc, text, type Ctx } from '../render/primitives.ts';
import { drawScreen } from './drawScreen.ts';
import { countdownNumber, type PauseState } from './pause.ts';
import { SCREENS, type Box, type Element, type ScreenDef } from './screens.ts';

type Translate = (key: string) => string;
export type PauseToggles = { readonly sound: boolean; readonly music: boolean };
export type PauseAction = 'resume' | 'restart' | 'leave' | 'yes' | 'no' | keyof PauseToggles;
type PauseArea = { readonly action: PauseAction; readonly box: Box };

const design = SCREENS.find(({ id }) => id === 'pause');
if (!design) throw new Error('Missing pause screen in design/screens.json');
const { elements, ...layout } = design;

function element(content: string): Element {
  const match = elements.find(candidate => candidate.content === content);
  if (!match) throw new Error(`Missing pause element: ${content}`);
  return match;
}

function section(...elements: Element[]): ScreenDef {
  return { ...layout, elements };
}

const panel = element('dim panel');
const title = element('pause.title');
const resume = element('pause.resume');
const restart = element('pause.restart');
const leave = element('pause.leave');
const row = element('sound / music toggles');
const secondary = section(title, restart, leave);
const primary = section(resume);
const confirmTitle = { ...title, content: 'pause.ask' };
const confirmSecondary = section(confirmTitle, { ...leave, content: 'pause.yes' });
const confirmPrimary = section({ ...resume, content: 'pause.no' });

const toggleBoxes = {
  sound: { x: row.x, y: row.y, w: row.w / 2, h: row.h },
  music: { x: row.x + row.w / 2, y: row.y, w: row.w / 2, h: row.h },
};

export function pauseToggleBoxes(): Readonly<Record<keyof PauseToggles, Box>> {
  return toggleBoxes;
}

function area(action: PauseAction, { x, y, w, h }: Box): PauseArea {
  return { action, box: { x, y, w, h } };
}

const pausedAreas = [area('resume', resume), area('restart', restart), area('leave', leave),
  area('sound', toggleBoxes.sound), area('music', toggleBoxes.music)];
const confirmAreas = [area('no', resume), area('yes', leave)];

export function pauseAreas(state: PauseState): readonly PauseArea[] {
  if (state.kind === 'confirm') return confirmAreas;
  return state.kind === 'paused' ? pausedAreas : [];
}

export function pauseHit(state: PauseState, x: number, y: number): PauseAction | null {
  for (const { action, box } of pauseAreas(state)) {
    const pad = action === 'sound' || action === 'music' ? 10 : 0;
    if (x >= box.x && x < box.x + box.w && y >= box.y - pad && y <= box.y + box.h + pad) return action;
  }
  return null;
}

const palette = {
  text: '#fff4de', button: '#213848', buttonEdge: '#74859280', row: '#172e3e', rowEdge: '#74859280',
};
const primaryPalette = { ...palette, text: '#142630', button: '#f0c88b', buttonEdge: '#ffdfad' };

function toggleLabel(action: keyof PauseToggles): Element {
  const { x, y, w, h } = toggleBoxes[action];
  return { kind: 'text', content: `settings.${action}`, x: x + 29, y, w: w - 36, h };
}
const toggleLabels = section(toggleLabel('sound'), toggleLabel('music'));

export function drawPause(c: Ctx, state: PauseState, toggles: PauseToggles, t: Translate): void {
  if (state.kind === 'running') return;
  c.save();
  c.fillStyle = state.kind === 'countdown' ? '#07111c40' : '#07111ca0';
  c.fillRect(0, 0, VIEW.w, VIEW.h);
  if (state.kind === 'countdown') {
    const number = countdownNumber(state);
    if (number !== null) text(c, String(number), VIEW.w / 2, VIEW.h / 2, 160, '#fff', 'center', true);
  } else {
    box(c, panel.x, panel.y, panel.w, panel.h, '#102330f5', '#6e83928c', 22);
    if (state.kind === 'confirm') {
      drawScreen(c, confirmSecondary, t, { palette, heading: confirmTitle.content });
      drawScreen(c, confirmPrimary, t, { palette: primaryPalette });
    } else {
      drawScreen(c, secondary, t, { palette, heading: title.content });
      drawScreen(c, primary, t, { palette: primaryPalette });
      for (const key of ['sound', 'music'] as const) {
        const { x, y, w, h } = toggleBoxes[key];
        const on = toggles[key];
        box(c, x + 3, y, w - 6, h, on ? '#173e35' : palette.row, on ? '#477564' : palette.rowEdge, 10);
        disc(c, x + 20, y + h / 2, 6, on ? '#a0e4ad' : 'transparent', on ? '#a0e4ad' : '#a6b2ba', 2);
      }
      drawScreen(c, toggleLabels, key => {
        const on = key === 'settings.sound' ? toggles.sound : toggles.music;
        return `${t(key)} · ${t(on ? 'settings.on' : 'settings.off')}`;
      }, { palette });
    }
  }
  c.restore();
}
