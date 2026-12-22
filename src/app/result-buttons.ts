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
  if (view.kind !== 'won') return [];

  const buttons: ButtonId[] = ['again'];
  if (view.mission < 20) buttons.push('next');
  buttons.push('home');
  if (hasDoubleHook) buttons.push('double');
  return buttons;
}
