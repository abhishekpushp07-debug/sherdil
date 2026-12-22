import { fakeAds, type Ads } from './ads.ts';
import { systemClock, type Clock } from './clock.ts';
import { webHaptics, type Haptics } from './haptics.ts';
import { offlineNet, type Net } from './net.ts';
import { safeStorage } from './storage.ts';

export function askText(current: string, message = 'Edit name'): string | null {
  try {
    return typeof window === 'undefined' ? null : window.prompt(message, current);
  } catch {
    return null;
  }
}

export type Platform = {
  readonly storage: ReturnType<typeof safeStorage>;
  readonly haptics: Haptics;
  readonly ads: Ads;
  readonly net: Net;
  readonly clock: Clock;
};

type Environment = {
  readonly localStorage?: Parameters<typeof safeStorage>[0]['localStorage'] | undefined;
  readonly vibrate?: ((milliseconds: number) => void) | undefined;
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

type BrowserGlobals = {
  readonly window?: Pick<Environment, 'localStorage'>;
  readonly navigator?: Pick<Environment, 'vibrate'>;
};

export function browserPlatform(globals: BrowserGlobals = globalThis): Platform {
  return createPlatform({
    get localStorage() { return globals.window?.localStorage; },
    get vibrate() {
      const navigator = globals.navigator;
      return navigator?.vibrate?.bind(navigator);
    },
  });
}
