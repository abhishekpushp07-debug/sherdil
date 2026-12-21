import { PCFShadowMap, WebGLRenderer } from 'three';
import type { World } from '../core/types.ts';
import type { Fx, Stick } from '../render/draw.ts';
import { release } from '../render/valley/release.ts';
import { missionScene } from '../render/valley/mission.ts';
import { overlay } from '../render/valley/overlay.ts';
import { establish } from '../render/valley/portrait.ts';
import { masthead } from '../render/valley/masthead.ts';
import type { Ctx } from '../render/primitives.ts';
import dawn from '../render/valley/dawn.webp';

function rendererFor(canvas: HTMLCanvasElement): WebGLRenderer | null {
  const options = { alpha: false, antialias: true, powerPreference: 'high-performance' } as const;
  const context = canvas.getContext('webgl2', options);
  if (!context || !('texImage3D' in context)) return null;
  const renderer = new WebGLRenderer({ canvas, context, ...options });
  renderer.setSize(720, 1280, false);
  renderer.shadowMap.enabled = true;
  renderer.shadowMap.type = PCFShadowMap;
  return renderer;
}

export function prepareValley(ui: HTMLCanvasElement, invalidate: () => void) {
  const surface = document.createElement('canvas');
  surface.id = 'valley';
  surface.setAttribute('aria-hidden', 'true');
  ui.before(surface);
  const image = new Image();
  image.onload = invalidate;
  image.src = dawn;
  let renderer: WebGLRenderer | null | undefined;
  let portrait: ReturnType<typeof establish> | undefined;

  let field: ReturnType<typeof missionScene> | undefined;
  let tactical = false;

  function dismiss(): void {
    const view = field ?? portrait;
    if (!view) return;
    view.dispose();
    release(view.scene);
    renderer?.renderLists.dispose();
    portrait = undefined;
    field = undefined;
  }
  surface.addEventListener('webglcontextlost', e => {
    e.preventDefault();
    invalidate();
  });
  surface.addEventListener('webglcontextrestored', invalidate);

  function disabled(error: unknown): void {
    console.warn('Using the tactical view', error);
    dismiss();
    renderer?.dispose();
    renderer = null;
  }
  function available(): boolean {
    return !!renderer && !renderer.getContext().isContextLost();
  }
  function switchView(): void {
    if (available()) tactical = !tactical;
  }
  function title(c: Ctx, name: string, operation: string): boolean {
    if (!image.naturalWidth) return false;
    try {
      if (renderer === undefined) renderer = rendererFor(surface);
      if (renderer && available()) {
        if (field) dismiss();
        portrait ??= establish(image);
        renderer.render(portrait.scene, portrait.camera);
      }
    } catch (error) {
      disabled(error);
    }
    if (available()) c.clearRect(0, 0, 720, 1280);
    else c.drawImage(image, 435, 0, 878, 1024, 0, 0, 720, 840);
    masthead(c, name, operation);
    return true;
  }
  function play(c: Ctx, w: World, fx: Fx, lang: (key: string) => string, stick: Stick | null): boolean {
    if (!image.naturalWidth) return false;
    try {
      if (renderer === undefined) renderer = rendererFor(surface);
      if (!renderer || tactical || !available()) return false;
      if (field?.world !== w) {
        dismiss();
        field = missionScene(image, w);
      }
      field.update(fx);
      renderer.render(field.scene, field.camera);
      overlay(c, field.camera, w, fx, lang, stick);
      return true;
    } catch (error) {
      disabled(error);
      return false;
    }
  }
  return { title, play, switchView, available, dismiss, modeLabel: () => tactical ? 'view.valley' : 'view.tactical' };
}
