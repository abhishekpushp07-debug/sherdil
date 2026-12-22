export const NO_AD_SCREENS: readonly string[] = Object.freeze(['tribute', 'title', 'story', 'flag']);

export function canShowAd(screenId: string): boolean {
  if (typeof screenId !== 'string') return false;
  const id = screenId.trim().toLowerCase();
  return id.length > 0 && !NO_AD_SCREENS.includes(id);
}

export type RewardedResult = { kind: 'earned' } | { kind: 'closed' } | { kind: 'unavailable' };
export type InterstitialResult = { kind: 'shown' } | { kind: 'unavailable' };

export type Ads = {
  showRewarded(): Promise<RewardedResult>;
  showInterstitial(): Promise<InterstitialResult>;
  isReady(): boolean;
};

type Wait = (milliseconds: number) => Promise<void>;
type FakeOptions = {
  readonly rewarded?: RewardedResult['kind'];
  readonly interstitial?: InterstitialResult['kind'];
};

function waitForTimer(milliseconds: number): Promise<void> {
  return new Promise((resolve) => { setTimeout(resolve, milliseconds); });
}

export function fakeAds(
  wait: Wait = waitForTimer,
  { rewarded = 'earned', interstitial = 'shown' }: FakeOptions = {},
): Ads & { readonly interstitialsShown: number } {
  let busy = false;
  let interstitialsShown = 0;

  async function waitForDisplay(): Promise<boolean> {
    if (busy) return false;
    busy = true;
    try {
      await wait(1000);
      return true;
    } catch {
      return false;
    } finally {
      busy = false;
    }
  }

  return {
    get interstitialsShown() { return interstitialsShown; },
    async showRewarded() {
      return { kind: await waitForDisplay() ? rewarded : 'unavailable' };
    },
    async showInterstitial() {
      const kind = await waitForDisplay() ? interstitial : 'unavailable';
      if (kind === 'shown') interstitialsShown++;
      return { kind };
    },
    isReady: () => !busy,
  };
}
