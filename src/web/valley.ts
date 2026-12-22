import { DEFAULT_COMFORT, type Comfort } from '../render/comfort.ts';
import sunrise from '../../art/valley/summit.webp';
import { summit } from '../render/valley/summit.ts';
import sentry from '../../art/valley/chowki.webp';
import type { Box } from '../app/screens.ts';
import { fieldRenderUnits } from '../app/quality.ts';
import type { Look } from '../render/look.ts';
import { fitting } from '../render/valley/fitting.ts';
import { chowki } from '../render/valley/chowki.ts';
import type { SoldierLook } from '../render/draw.ts';
import restingSentry from '../../art/valley/portrait.webp';
import { valleySurface } from '../platform/valleySurface.ts';
import { PCFShadowMap, WebGLRenderer } from 'three';
import { renderInset } from '../render/valley/window.ts';
import { surveyShot } from '../render/valley/survey.ts';
import type { MissionDef, World } from '../core/types.ts';
import type { Fx, Stick } from '../render/draw.ts';
import { release } from '../render/valley/release.ts';
import { missionScene } from '../render/valley/mission.ts';
import { overlay } from '../render/valley/overlay.ts';
import { establish } from '../render/valley/portrait.ts';
import type { Ctx } from '../render/primitives.ts';
import dawn from '../../art/valley/dawn.webp';
import { playFootstep, stopFootsteps } from './mixer.ts';

export const fieldViews = ['valley', 'close', 'tactical'] as const;
type FieldView = typeof fieldViews[number];

function rendererFor(canvas: HTMLCanvasElement): WebGLRenderer | null {
  const options = { alpha: false, antialias: true, powerPreference: 'high-performance' } as const;
  const context = canvas.getContext('webgl2', options);
  if (!context || !('texImage3D' in context)) return null;
  const renderer = new WebGLRenderer({ canvas, context, ...options });
  renderer.shadowMap.enabled = true;
  renderer.shadowMap.type = PCFShadowMap;
  return renderer;
}

export function prepareValley(ui: HTMLCanvasElement, invalidate: () => void, uniform: () => SoldierLook) {
  const display = valleySurface(ui, dawn, invalidate, () => {
    sizeDirty = true;
    invalidate();
  });
  const { surface, image } = display;
  let renderer: WebGLRenderer | null | undefined;
  let crest: ReturnType<typeof summit> | undefined;
  let peaks: HTMLImageElement | undefined;
  let portrait: ReturnType<typeof establish> | undefined;
  let still: HTMLImageElement | undefined;
  let resting: HTMLImageElement | undefined;

  let survey: ReturnType<typeof surveyShot> | undefined;
  let surveyStart = 0, surveySettled = false;
  let sample: ReturnType<typeof fitting> | undefined;
  let sampleStart = 0;
  let quarters: ReturnType<typeof chowki> | undefined;
  let field: ReturnType<typeof missionScene> | undefined;
  let titleStart: number | undefined;
  let titleSettled = false;
  let viewMode: FieldView = 'valley';
  let drawnTick = -1, drawnRing = -1;
  let drawnDown = false, drawnBlood = false;
  let drawnHelmet = false, drawnJacket = false;
  let sizeDirty = true;
  let fittedFieldScale: number | undefined;
  let footstepsActive = false;

  function layout(x: number, y: number, width: number, height: number): void {
    surface.style.position = 'absolute';
    surface.style.left = x + 'px';
    surface.style.top = y + 'px';
    surface.style.width = width + 'px';
    surface.style.height = height + 'px';
    sizeDirty = true;
  }

  function fit(r: WebGLRenderer, fieldScale?: number): boolean {
    if (!sizeDirty && fieldScale === fittedFieldScale) return true;
    const width = surface.clientWidth, density = display.density();
    const units = fieldScale === undefined
      ? Math.max(50, Math.min(80, Math.ceil(width * density / 9)))
      : fieldRenderUnits(width, density, fieldScale);
    if (units < 1) return false;
    r.setSize(units * 9, units * 16, false);
    fittedFieldScale = fieldScale;
    sizeDirty = false;
    drawnTick = -1;
    return true;
  }
  function muteFootsteps(): void {
    if (!footstepsActive) return;
    footstepsActive = false;
    stopFootsteps();
  }

  function dismiss(): void {
    muteFootsteps();
    const view = field ?? portrait ?? quarters ?? crest ?? sample ?? survey;
    if (!view) return;
    view.dispose();
    release(view.scene);
    renderer?.renderLists.dispose();
    survey = undefined;
    sample = undefined;
    crest = undefined;
    portrait = undefined;
    quarters = undefined;
    field = undefined;
    drawnTick = -1;
  }
  surface.addEventListener('webglcontextlost', e => {
    e.preventDefault();
    muteFootsteps();
    invalidate();
  });
  surface.addEventListener('webglcontextrestored', () => {
    sizeDirty = true;
    drawnTick = -1;
    invalidate();
  });

  function disabled(error: unknown): void {
    console.warn('Using the tactical view', error);
    dismiss();
    renderer?.dispose();
    renderer = null;
  }
  function available(): boolean {
    return !!renderer && !renderer.getContext().isContextLost();
  }
  function switchView(next: FieldView): void {
    if (!available() || next === viewMode) return;
    viewMode = next;
    if (next === 'tactical') muteFootsteps();
    // Pause can change the camera without advancing a single simulation tick.
    drawnTick = -1;
    invalidate();
  }
  function title(c: Ctx, now: number, outfit?: () => SoldierLook): boolean {
    if (!image.naturalWidth) return false;
    try {
      if (renderer === undefined) renderer = rendererFor(surface);
      if (renderer && available() && (!titleSettled || !portrait || sizeDirty)) {
        if (field || quarters || crest || sample || survey) dismiss();
        portrait ??= establish(image, outfit?.());
        fit(renderer);
        titleStart ??= now;
        if (display.reducedMotion()) titleSettled = true;
        const moving = portrait.advance(titleSettled ? Infinity : (now - titleStart) / 1000);
        renderer.render(portrait.scene, portrait.camera);
        titleSettled = !moving;
        if (moving) invalidate();
      }
    } catch (error) {
      disabled(error);
    }
    if (available()) c.clearRect(0, 0, 720, 1280);
    else {
      // Only decode the rendered still on devices without live WebGL.
      if (!still) {
        still = new Image();
        still.onload = invalidate;
        still.src = restingSentry;
      }
      if (!still.naturalWidth) {
        if (still.complete) return false;
        c.drawImage(image, 435, 0, 878, 1024, 0, 0, 720, 840);
      } else c.drawImage(still, 0, 0, 720, 1280);
    }
    return true;
  }
  function home(c: Ctx, atlas: HTMLImageElement, seconds: number, angle: number, look: SoldierLook, zoom = 0): boolean {
    if (!atlas.naturalWidth) return false;
    try {
      if (renderer === undefined) renderer = rendererFor(surface);
      if (renderer && available()) {
        if (quarters?.look !== look) {
          dismiss();
          quarters = chowki(atlas, look);
        }
        fit(renderer);
        quarters.focus(zoom);
        quarters.advance(seconds, angle);
        renderer.render(quarters.scene, quarters.camera);
        c.clearRect(0, 0, 720, 600);
        return true;
      }
    } catch (error) {
      disabled(error);
    }
    if (!resting) {
      resting = new Image();
      resting.onload = invalidate;
      resting.src = sentry;
    }
    if (!resting.naturalWidth) return !resting.complete;
    c.drawImage(resting, 0, 0, 720, 640);
    return true;
  }
  function scout(c: Ctx, mission: MissionDef, bounds: Box, now: number): boolean {
    if (!image.naturalWidth) return false;
    try {
      if (renderer === undefined) renderer = rendererFor(surface);
      const r = renderer;
      if (!r || !available()) return false;
      const reduced = display.reducedMotion();
      if (survey?.mission !== mission || survey.reduced !== reduced) {
        dismiss();
        survey = surveyShot(image,mission,reduced,uniform());
        surveyStart = now;
        surveySettled = false;
      }
      const shot = survey;
      if (!surveySettled || sizeDirty) {
        if (!fit(r)) return false;
        surveySettled = !shot.advance((now-surveyStart)/1000);
        renderInset(r,surface.width,surface.height,bounds,() => r.render(shot.scene,shot.camera));
        if (!surveySettled && display.visible()) invalidate();
      }
      c.clearRect(bounds.x,bounds.y,bounds.w,bounds.h);
      return true;
    } catch (error) {
      disabled(error);
      return false;
    }
  }
  function preview(c: Ctx, atlas: HTMLImageElement, bounds: Box, look: Look,
    tab: Parameters<typeof fitting>[2], now: number): boolean {
    if (!atlas.naturalWidth) return false;
    try {
      if (renderer === undefined) renderer = rendererFor(surface);
      if (!renderer || !available()) return false;
      if (!sample || !sample.matches(look,tab)) {
        dismiss();
        sample = fitting(atlas,look,tab);
        sampleStart = now;
      }
      const t = display.reducedMotion() ? 1 : Math.max(0,Math.min(1,(now-sampleStart)/3500));
      sample.inspect(3.5*(t+t*t-t*t*t));
      // Render only a square in the shared context and copy it into the
      // clipped card immediately. The next world frame owns the full surface.
      fit(renderer);
      const side = Math.min(420,surface.width);
      renderer.setViewport(0,0,side,side);
      renderer.setScissor(0,0,side,side);
      renderer.setScissorTest(true);
      try {
        renderer.render(sample.scene,sample.camera);
        c.drawImage(surface,0,surface.height-side,side,side,bounds.x,bounds.y,bounds.w,bounds.h);
      } finally {
        renderer.setScissorTest(false);
        renderer.setViewport(0,0,surface.width,surface.height);
      }
      if (t < 1 && display.visible()) invalidate();
      return true;
    } catch (error) {
      disabled(error);
      return false;
    }
  }
  function play(c: Ctx, w: World, fx: Fx, lang: (key: string) => string, stick: Stick | null, playing: boolean, ringStep = 0,
    comfort: Readonly<Comfort> = DEFAULT_COMFORT, fieldScale = 1): boolean {
    if (!playing) muteFootsteps();
    if (!image.naturalWidth) return false;
    try {
      if (renderer === undefined) renderer = rendererFor(surface);
      if (!renderer || viewMode === 'tactical' || !available()) {
        muteFootsteps();
        return false;
      }
      if (field?.world !== w) {
        dismiss();
        field = missionScene(image, w, (material) => {
          if (footstepsActive) playFootstep(material);
        }, display.reducedMotion(), uniform());
      }
      if (!fit(renderer, fieldScale)) {
        muteFootsteps();
        return false;
      }
      footstepsActive = playing;
      const down = w.status === 'lost' && w.p.hp <= 0;
      // Choosing a card can unlock visible gear on the same tick as the last draw.
      const helmet = w.p.passives.helmet > 0, jacket = w.p.passives.jacket > 0;
      if (drawnTick !== w.tick || drawnRing !== ringStep || drawnBlood !== fx.blood || drawnDown !== down || helmet !== drawnHelmet || jacket !== drawnJacket) {
        field.update(fx, viewMode === 'close');
        renderer.render(field.scene, field.camera);
        drawnTick = w.tick;
        drawnRing = ringStep;
        drawnBlood = fx.blood;
        drawnDown = down;
        drawnHelmet = helmet;
        drawnJacket = jacket;
      }
      overlay(c, field.camera, w, fx, lang, stick, comfort);
      return true;
    } catch (error) {
      disabled(error);
      return false;
    }
  }
  function onPeak(c: Ctx, seconds: number): boolean {
    if (!peaks) {
      peaks = new Image();
      peaks.onload = invalidate;
      peaks.src = sunrise;
    }
    if (!peaks.naturalWidth) return false;
    try {
      if (renderer === undefined) renderer = rendererFor(surface);
      if (!renderer || !available()) return false;
      if (!crest) {
        dismiss();
        crest = summit(peaks, uniform());
      }
      fit(renderer);
      crest.advance(seconds);
      renderer.render(crest.scene, crest.camera);
      c.clearRect(40, 160, 640, 760);
      return true;
    } catch (error) {
      disabled(error);
      return false;
    }
  }
  return { layout, title, home, preview, scout, onPeak, play, switchView, available, dismiss, muteFootsteps,
    mode: () => viewMode, fieldPixelWidth: () => surface.width };
}
