type Target = Pick<EventTarget, 'addEventListener'>;

export function watchPage(win: Target, doc: Target & { readonly hidden: boolean }, onAway: () => void, onBack: () => void): void {
  let pageHidden = false;
  const backIfVisible = (): void => {
    if (!pageHidden && !doc.hidden) onBack();
  };

  win.addEventListener('blur', onAway);
  win.addEventListener('focus', backIfVisible);
  win.addEventListener('pagehide', () => {
    pageHidden = true;
    onAway();
  });
  win.addEventListener('pageshow', () => {
    if (!pageHidden) return;
    pageHidden = false;
    backIfVisible();
  });
  doc.addEventListener('visibilitychange', () => {
    if (doc.hidden) onAway();
    else backIfVisible();
  });
}

export function isDev(query: string): boolean {
  return new URLSearchParams(query).get('dev') === '1';
}

export function readScreen(win: Pick<Window, 'innerWidth' | 'innerHeight' | 'devicePixelRatio'>,
  style: Pick<CSSStyleDeclaration, 'getPropertyValue'>) {
  const inset = (key: string): number => {
    const value = Number.parseFloat(style.getPropertyValue(key));
    return Number.isFinite(value) ? value : 0;
  };
  return {
    width: win.innerWidth,
    height: win.innerHeight,
    ratio: win.devicePixelRatio,
    insets: { top: inset('--sat'), right: inset('--sar'), bottom: inset('--sab'), left: inset('--sal') },
  };
}

export function watchSize(win: Target & { readonly visualViewport?: Target | null }, onChange: () => void): void {
  win.addEventListener('resize', onChange);
  win.addEventListener('orientationchange', onChange);
  win.visualViewport?.addEventListener('resize', onChange);
}

export function watchContext(canvas: Target, onLost: () => void, onRestored: () => void): void {
  // Cancelling contextlost on a 2D canvas disables automatic restoration.
  canvas.addEventListener('contextlost', onLost);
  canvas.addEventListener('contextrestored', onRestored);
}

export function blockGestures(target: Target): void {
  const prevent = (event: Event): void => event.preventDefault();
  for (const type of ['contextmenu', 'gesturestart', 'dblclick']) {
    target.addEventListener(type, prevent, { passive: false });
  }
}
