import { VIEW } from '../core/data/arsenal.ts';
import { box, text, type Ctx } from '../render/primitives.ts';
import { drawScreen } from './drawScreen.ts';
import { countdownNumber, type PauseState } from './pause.ts';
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
  if (state.kind === 'running' || state.kind === 'confirm') return;
  c.save();
  c.fillStyle = state.kind === 'countdown' ? '#07111c40' : '#07111ca0';
  c.fillRect(0, 0, VIEW.w, VIEW.h);
  if (state.kind === 'countdown') {
    const number = countdownNumber(state);
    if (number !== null) text(c, String(number), VIEW.w / 2, VIEW.h / 2, 160, '#fff', 'center', true);
  } else {
    box(c, panel.x, panel.y, panel.w, panel.h, '#102330f5', '#6e83928c', 22);
    drawScreen(c, secondary, t, { palette, heading: title.content });
    drawScreen(c, primary, t, { palette: primaryPalette });
  }
  c.restore();
}
