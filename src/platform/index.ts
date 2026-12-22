import { fakeAds, type Ads } from './ads.ts';
import { systemClock, type Clock } from './clock.ts';
import { webHaptics, type Haptics } from './haptics.ts';
import { offlineNet, type Net } from './net.ts';
import { safeStorage } from './storage.ts';

export type Platform = {
  readonly storage: ReturnType<typeof safeStorage>;
  readonly haptics: Haptics;
  readonly ads: Ads;
  readonly net: Net;
  readonly clock: Clock;
};

type Environment = {
  readonly localStorage?: Parameters<typeof safeStorage>[0]['localStorage'];
  readonly vibrate?: (milliseconds: number) => void;
};

export function createPlatform(environment: Environment): Platform {
  const storage = safeStorage({
    get localStorage() {
      const native = environment.localStorage;
      if (!native) throw new Error('browser storage unavailable');
      return native;
    },
  });
  let vibrate: Environment['vibrate'];
  try {
    const native = environment.vibrate;
    if (typeof native === 'function') vibrate = native.bind(environment);
  } catch { /* The browser may deny access to vibration. */ }
  return {
    storage, haptics: webHaptics(vibrate), ads: fakeAds(), net: offlineNet, clock: systemClock(),
  };
}
