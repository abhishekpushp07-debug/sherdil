import type { Input2, World2 } from './types.ts';

export type Bot2 = (world: World2) => Input2;

export const NEUTRAL: Readonly<Input2> = Object.freeze({
  mx: 0, my: 0, sprint: false, stance: null, holdFire: false, tap: null,
});

export const idleBot: Bot2 = () => ({ ...NEUTRAL });

export function botByName(name: string): Bot2 | null {
  return name === 'idle' || name === 'main' ? idleBot : null;
}
