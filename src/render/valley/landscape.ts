import { Group, type Material } from 'three';
import type { MissionDef, Obstacle } from '../../core/types.ts';
import { canopy } from './breeze.ts';
import { bakeCoverContact } from './land-contact.ts';
import { floor, scatter } from './land-floor.ts';
import { pines } from './land-pines.ts';
import { ridges } from './land-relief.ts';
import { makeValleyMist } from './mist.ts';

// The distant walls and tree line are decorative. Only these two surfaces
// see the thinner haze above the playable ground. Keep the wind hook.
function highPass(material: Material) {
  const previous = material.onBeforeCompile;
  material.onBeforeCompile = function (shader, renderer) {
    previous.call(this, shader, renderer);
    shader.vertexShader = shader.vertexShader.replace('#include <fog_vertex>',
      `#include <fog_vertex>
#ifdef USE_FOG
float altitude = cameraPosition.y + dot(viewMatrix[1].xyz, mvPosition.xyz);
vFogDepth *= mix(1., .29, smoothstep(.05, 5.5, altitude));
#endif`);
  };
}

// Thin the distant haze above the valley floor. Leave the playable foreground
// at its existing fog depth and keep this adjustment off actors and cues.
function stormHaze(material: Material) {
  const previous = material.onBeforeCompile;
  material.onBeforeCompile = function (shader, renderer) {
    previous.call(this, shader, renderer);
    shader.vertexShader = shader.vertexShader.replace('#include <fog_vertex>',
      `#include <fog_vertex>
#ifdef USE_FOG
float altitude = cameraPosition.y + dot(viewMatrix[1].xyz, mvPosition.xyz);
float basin = 1. - smoothstep(.8, 7., altitude);
float distant = smoothstep(26., 62., vFogDepth);
vFogDepth *= 1. + distant * mix(-.24, .18, basin);
#endif`);
  };
}

/** Static scenery in metres. The mission occupies 0..width on X and 0..depth on Z. */
export function makeLandscape(width: number, depth: number, obstacles: readonly Obstacle[] = [],
  weather?: MissionDef['modifiers'], saddleMist?: { reducedMotion: boolean }) {
  const land = new Group();
  land.name = 'Valley';
  const snow = floor(width, depth);
  bakeCoverContact(snow, obstacles);
  const walls = ridges(width, depth);
  const ground = [walls, snow];
  const trees = pines(width, depth, ground);
  land.add(...ground, scatter(width, depth), trees);
  const mist = saddleMist && !weather?.night && !weather?.blizzard
    ? makeValleyMist(width, depth, saddleMist.reducedMotion) : undefined;
  if (mist) land.add(mist.mesh);
  const breeze = canopy(trees.material);
  // Partial alpha coverage leaves bright pinholes in fogged tree crowns.
  if (weather?.night || weather?.blizzard) trees.material.alphaToCoverage = false;
  if (weather?.blizzard) {
    stormHaze(walls.material);
    stormHaze(trees.material);
  } else if (weather?.night) {
    highPass(walls.material);
    highPass(trees.material);
  }
  return Object.assign(land, { breeze, updateMist: mist?.update });
}
