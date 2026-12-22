import { hitTest, SCREENS, type ScreenDef } from './screens.ts';

export type ButtonId = 'again' | 'next' | 'home' | 'double';
export type ResultButtonView = Readonly<{ kind: 'won' | 'lost'; mission: number }>;

const resultButtonIds: ReadonlyMap<string, ButtonId> = new Map([
  ['result.again', 'again'],
  ['result.next', 'next'],
  ['result.home', 'home'],
  ['result.double', 'double'],
]);

export function resultButtonId(content: string): ButtonId | null {
  return resultButtonIds.get(content) ?? null;
}

export function buttonsFor(view: ResultButtonView, hasDoubleHook: boolean): ButtonId[] {
  if (view.kind === 'lost') return ['again', 'home'];

  const buttons: ButtonId[] = ['again'];
  if (view.mission < 20) buttons.push('next');
  buttons.push('home');
  if (hasDoubleHook) buttons.push('double');
  return buttons;
}

function visibleResultScreen(view: ResultButtonView, hasDoubleHook: boolean): ScreenDef {
  const id = view.kind === 'won' ? 'win' : 'lose';
  const screen = SCREENS.find(screen => screen.id === id);
  if (!screen) throw new Error(`Missing result screen: ${id}`);
  const visible = buttonsFor(view, hasDoubleHook);
  const elements = screen.elements.filter(element => {
    if (element.kind !== 'button') return true;
    const button = resultButtonId(element.content);
    return button !== null && visible.includes(button);
  });
  return { ...screen, elements };
}

export function resultTap(view: ResultButtonView, hasDoubleHook: boolean, point: { x: number; y: number }): ButtonId | null {
  const content = hitTest(visibleResultScreen(view, hasDoubleHook), point.x, point.y);
  return content === null ? null : resultButtonId(content);
}

export type ResultScreenOptions = Readonly<{ onDouble?: () => void }>;

export function resultScreen(view: ResultButtonView, options: ResultScreenOptions = {}): ScreenDef {
  return visibleResultScreen(view, typeof options.onDouble === 'function');
}
