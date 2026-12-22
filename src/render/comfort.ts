export type Comfort = {
  lessShake: boolean;
  bigText: boolean;
  leftPause: boolean;
  holdSkip: 'short' | 'normal' | 'long';
  numbers: 'latin' | 'hindi';
};

export const DEFAULT_COMFORT: Readonly<Comfort> = Object.freeze({
  lessShake: false,
  bigText: false,
  leftPause: false,
  holdSkip: 'normal',
  numbers: 'latin',
});

export function shakeOffset(shake: number, less: boolean): number {
  return less ? 0 : shake;
}
