import { fakeAds } from '../../src/platform/ads.ts';
import { systemClock } from '../../src/platform/clock.ts';
import { noHaptics } from '../../src/platform/haptics.ts';
import type { Platform } from '../../src/platform/index.ts';
import { scriptedNet } from '../../src/platform/net.ts';
import { memoryStorage } from '../../src/platform/storage.ts';

export function fakePlatform(answers: Parameters<typeof scriptedNet>[0] = {}) {
  let time = 0;
  const clock = {
    ...systemClock(() => time, () => time),
    set(milliseconds: number) { time = milliseconds; },
  };
  return {
    storage: { ...memoryStorage(), persistent: false },
    haptics: noHaptics,
    ads: fakeAds(() => Promise.resolve()),
    net: scriptedNet(answers),
    clock,
  } satisfies Platform;
}
