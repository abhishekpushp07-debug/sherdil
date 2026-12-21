import { PCFShadowMap, WebGLRenderer } from 'three';
import type { World } from '../core/types.ts';
import type { Fx, Stick } from '../render/draw.ts';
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

  function title(c: Ctx, name: string, operation: string): boolean {
    if (!image.naturalWidth) return false;
    try {
      if (renderer === undefined) renderer = rendererFor(surface);
      if (renderer && !renderer.getContext().isContextLost()) {
        portrait ??= establish(image);
        renderer.render(portrait.scene, portrait.camera);
        c.clearRect(0, 0, 720, 1280);
      } else {
        c.drawImage(image, 435, 0, 878, 1024, 0, 0, 720, 840);
      }
    } catch (error) {
      console.warn('Unable to render the valley', error);
      renderer = null;
      c.drawImage(image, 435, 0, 878, 1024, 0, 0, 720, 840);
    }
    masthead(c, name, operation);
    return true;
  }
  let field: ReturnType<typeof missionScene> | undefined;
  function play(c: Ctx, w: World, fx: Fx, lang: (key: string) => string, stick: Stick | null): boolean {
    if (!image.naturalWidth) return false;
    try {
      if (renderer === undefined) renderer = rendererFor(surface);
      if (!renderer || renderer.getContext().isContextLost()) return false;
      if (field?.world !== w) field = missionScene(image, w);
      field.update(fx);
      renderer.render(field.scene, field.camera);
      overlay(c, field.camera, w, fx, lang, stick);
      return true;
    } catch (error) {
      console.warn('Using the tactical view', error);
      renderer = null;
      return false;
    }
  }
  return { title, play };
}
