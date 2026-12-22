export type RewardedResult = { kind: 'earned' } | { kind: 'closed' } | { kind: 'unavailable' };

export type Ads = {
  showRewarded(): Promise<RewardedResult>;
  showInterstitial(): Promise<void>;
  isReady(): boolean;
};

type Wait = (milliseconds: number) => Promise<void>;
type FakeOptions = { readonly rewarded?: RewardedResult['kind'] };

function waitForTimer(milliseconds: number): Promise<void> {
  return new Promise((resolve) => { setTimeout(resolve, milliseconds); });
}

export function fakeAds(wait: Wait = waitForTimer, { rewarded = 'earned' }: FakeOptions = {}): Ads {
  const show = () => wait(1000);
  return {
    async showRewarded() {
      await show();
      return { kind: rewarded };
    },
    showInterstitial: show,
    isReady: () => true,
  };
}
