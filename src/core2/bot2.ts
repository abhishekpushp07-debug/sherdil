import type { Input2, World2 } from './types.ts';

export type Bot2 = (world: World2) => Input2;

export const NEUTRAL: Readonly<Input2> = Object.freeze({
  mx: 0, my: 0, sprint: false, stance: null, holdFire: false, tap: null,
});

export const idleBot: Bot2 = () => ({ ...NEUTRAL });

type ScriptEntry = readonly [tick: number, input: Readonly<Partial<Input2>>];

export function scriptBot(entries: readonly ScriptEntry[]): Bot2 {
  // Reversing the stable sort also puts later entries first at equal ticks.
  const schedule = entries.map(([tick, input]) => ({ tick, input: { ...input } }))
    .sort((a, b) => a.tick - b.tick).reverse();
  return ({ tick }) => {
    const active = schedule.find((entry) => entry.tick <= tick);
    return { ...NEUTRAL, ...active?.input };
  };
}

export function botByName(name: string): Bot2 | null {
  return name === 'idle' || name === 'main' ? idleBot : null;
}
