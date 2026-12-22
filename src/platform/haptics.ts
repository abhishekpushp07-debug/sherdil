export type Buzz = 'tap' | 'hurt' | 'boom';

export type Haptics = {
  buzz(moment: Buzz): void;
  setEnabled(enabled: boolean): void;
};

export const noHaptics: Haptics = {
  buzz() {},
  setEnabled() {},
};

const DURATION_MS: Readonly<Record<Buzz, number>> = { tap: 10, hurt: 40, boom: 70 };

export function webHaptics(vibrate: (milliseconds: number) => void): Haptics {
  return {
    ...noHaptics,
    buzz(moment) { vibrate(DURATION_MS[moment]); },
  };
}
