// Bundle as BriefFrames with esbuild --bundle --global-name=BriefFrames
// --loader:.webp=dataurl. A browser can step the live scene at known times
// for a contact sheet or a film. This module is outside the game bundle.
import { PCFShadowMap, WebGLRenderer } from 'three';
import dawn from '../art/valley/dawn.webp';
import { missionById } from '../src/core/data/missions.ts';
import { surveyShot } from '../src/render/valley/survey.ts';
import { release } from '../src/render/valley/release.ts';
import { DEFAULT_LOOK } from '../src/render/look.ts';

export async function studio(height = 560) {
  const sky = new Image();
  sky.src = dawn;
  await sky.decode();
  const r = new WebGLRenderer({ antialias:true });
  r.setSize(Math.round(height*8/7),height,false);
  r.shadowMap.enabled = true;
  r.shadowMap.type = PCFShadowMap;
  let current: ReturnType<typeof surveyShot> | undefined;
  function closeShot() {
    if (!current) return;
    current.dispose();
    release(current.scene);
    current = undefined;
    r.renderLists.dispose();
  }
  function sample(id: number, seconds: number, reduced=false) {
    const mission = missionById(id);
    if (!current || current.mission!==mission || current.reduced!==reduced) {
      closeShot();
      current = surveyShot(sky,mission,reduced,DEFAULT_LOOK);
    }
    const moving = current.advance(seconds);
    r.render(current.scene,current.camera);
    return {
      image:r.domElement.toDataURL('image/png'), moving,
      calls:r.info.render.calls, triangles:r.info.render.triangles,
    };
  }
  return { sample, dispose() { closeShot(); r.dispose(); } };
}
