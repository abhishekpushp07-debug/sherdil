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
  const show = () => wait(1000);
  let interstitialsShown = 0;
  return {
    get interstitialsShown() { return interstitialsShown; },
    async showRewarded() {
      await show();
      return { kind: rewarded };
    },
    async showInterstitial() {
      await show();
      if (interstitial === 'shown') interstitialsShown++;
      return { kind: interstitial };
    },
    isReady: () => true,
  };
}
