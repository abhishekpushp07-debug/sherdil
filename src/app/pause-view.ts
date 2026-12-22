import { VIEW } from '../core/data/arsenal.ts';
import { box, type Ctx } from '../render/primitives.ts';
import { drawScreen } from './drawScreen.ts';
import type { PauseState } from './pause.ts';
import { SCREENS, type Element, type ScreenDef } from './screens.ts';

type Translate = (key: string) => string;
export type PauseToggles = { readonly sound: boolean; readonly music: boolean };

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
const secondary = section(title, restart, leave);
const primary = section(resume);

const palette = {
  text: '#fff4de', button: '#213848', buttonEdge: '#74859280', row: '#172e3e', rowEdge: '#74859280',
};
const primaryPalette = { ...palette, text: '#142630', button: '#f0c88b', buttonEdge: '#ffdfad' };

export function drawPause(c: Ctx, state: PauseState, _toggles: PauseToggles, t: Translate): void {
  if (state.kind !== 'paused') return;
  c.save();
  c.fillStyle = '#07111ca0';
  c.fillRect(0, 0, VIEW.w, VIEW.h);
  box(c, panel.x, panel.y, panel.w, panel.h, '#102330f5', '#6e83928c', 22);
  drawScreen(c, secondary, t, { palette, heading: title.content });
  drawScreen(c, primary, t, { palette: primaryPalette });
  c.restore();
}
