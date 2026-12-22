// The game has one shared WebGL layer for the lifetime of the page.
export function valleySurface(ui: HTMLCanvasElement, source: string, ready: () => void, resize: () => void) {
  const surface = document.createElement('canvas');
  surface.id = 'valley';
  surface.setAttribute('aria-hidden', 'true');
  ui.before(surface);
  const image = new Image();
  image.onload = ready;
  image.src = source;
  window.addEventListener('resize', resize);
  return {
    surface, image,
    visible: () => !document.hidden,
    density: () => window.devicePixelRatio || 1,
    reducedMotion: () => window.matchMedia?.('(prefers-reduced-motion: reduce)').matches ?? false,
  };
}
