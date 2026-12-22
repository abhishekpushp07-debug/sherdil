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
