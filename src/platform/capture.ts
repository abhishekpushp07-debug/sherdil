// Only the standalone capture page installs this API.
export function installCapture(api: (canvas: HTMLCanvasElement) => object): void {
  document.body.style.cssText = 'margin:0;overflow:hidden;cursor:none';
  const canvas = document.createElement('canvas');
  canvas.id = 'game';
  canvas.width = window.innerWidth;
  canvas.height = window.innerHeight;
  canvas.style.cssText = 'position:absolute;inset:0';
  document.body.append(canvas);
  Object.assign(window, { capture: api(canvas) });
}
