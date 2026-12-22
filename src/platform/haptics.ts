export type Buzz = 'tap' | 'hurt' | 'boom';

export type Haptics = {
  buzz(moment: Buzz): void;
  setEnabled(enabled: boolean): void;
};

export const noHaptics: Haptics = {
  buzz() {},
  setEnabled() {},
};
