export type Ads = {
  showRewarded(): Promise<void>;
  showInterstitial(): Promise<void>;
  isReady(): boolean;
};

type Wait = (milliseconds: number) => Promise<void>;

function waitForTimer(milliseconds: number): Promise<void> {
  return new Promise((resolve) => { setTimeout(resolve, milliseconds); });
}

export function fakeAds(wait: Wait = waitForTimer): Ads {
  const show = () => wait(1000);
  return { showRewarded: show, showInterstitial: show, isReady: () => true };
}
