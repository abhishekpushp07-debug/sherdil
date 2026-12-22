export function openLink(url: string, browser: Pick<Window, 'open'> | undefined = globalThis.window): boolean {
  if (!url.trim() || !browser) return false;
  try {
    const target = new URL(url);
    if (target.protocol !== 'https:' || target.username || target.password) return false;
    // With noopener the browser can open a tab without returning its handle.
    browser.open(target.href, '_blank', 'noopener,noreferrer');
    return true;
  } catch {
    return false;
  }
}
