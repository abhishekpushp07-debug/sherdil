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

export function webHaptics(vibrate?: (milliseconds: number) => void): Haptics {
  if (!vibrate) return noHaptics;
  let enabled = true;
  return {
    setEnabled(value) { enabled = value; },
    buzz(moment) {
      if (!enabled) return;
      try {
        vibrate(DURATION_MS[moment]);
      } catch {
        // Vibration can be rejected by the device.
      }
    },
  };
}
