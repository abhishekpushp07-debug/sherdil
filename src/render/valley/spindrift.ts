import { InstancedBufferAttribute, InstancedBufferGeometry, Mesh, PlaneGeometry, ShaderMaterial, Vector2, type Group, type Object3D } from 'three';
import { DT } from '../../core/data/arsenal.ts';
import type { MissionDef, World } from '../../core/types.ts';
import { METRE } from './camera.ts';
import { hash } from './land-noise.ts';

// Tile a volume in world space. A camera crossing only recycles flakes at its far edge.
// Integrating the gust analytically lets paused and restored frames reproduce the same storm.
const vertexShader = `
attribute vec4 initial;
uniform vec2 center;
uniform float elapsed;
varying float alpha;
varying vec2 local;
void main() {
  float t = elapsed;
  float size = initial.w;
  float eddy = t * 1.73 + initial.z * 23.0;
  float gust = t * .82 + initial.y;
  vec3 drift = vec3((2.25 + size) * t - 1.36 * cos(gust) + .12 * sin(eddy),
                    -(1.12 + size * .86) * t + .16 * sin(eddy),
                    t * .77 + .44 * sin(eddy * .35));
  vec3 span = vec3(18., 10., 27.);
  vec3 origin = vec3(center.x - 9., 0., center.y - 17.);
  vec3 p = origin + mod(initial.xyz * span + drift - origin, span);
  vec4 v = viewMatrix * vec4(p, 1.);
  float distanceFade = smoothstep(1.35, 4.2, -v.z) * (1. - smoothstep(18., 26., -v.z));
  float edge = 1. - smoothstep(7., 9., abs(center.x - p.x));
  alpha = distanceFade * edge * smoothstep(0., .24, p.y) * (.32 + size * .55);
  float radius = .006 + .016 * size * size;
  vec2 wind = normalize(vec2(2.25 + size + 1.1 * sin(gust), -1.12 - size * .86));
  local = position.xy;
  v.xy += radius * (wind * local.x * (1.4 + size) + vec2(-wind.y, wind.x) * local.y);
  gl_Position = projectionMatrix * v;
}`;
const fragmentShader = `
uniform float glow;
varying float alpha;
varying vec2 local;
void main() {
  float weight = 1. - smoothstep(.07, 1., dot(local, local));
  gl_FragColor = vec4(.93, .97, 1., weight * alpha * glow);
  #include <colorspace_fragment>
}`;

function field(root: Object3D, reducedMotion: boolean) {
  const count = reducedMotion ? 768 : 2304;
  const quad = new PlaneGeometry(2, 2);
  const geometry = new InstancedBufferGeometry();
  geometry.setAttribute('position', quad.getAttribute('position'));
  geometry.setIndex(quad.index);
  const data = Float32Array.from({ length: count * 4 }, (_, i) => hash(i, 491));
  geometry.setAttribute('initial', new InstancedBufferAttribute(data, 4));
  geometry.instanceCount = count;
  const uniforms = { elapsed: { value: 0 }, center: { value: new Vector2() }, glow: { value: 1 } };
  const material = new ShaderMaterial({ vertexShader, fragmentShader, uniforms, transparent: true, depthWrite: false });
  const mesh = new Mesh(geometry, material);
  mesh.frustumCulled = false;
  mesh.name = 'spindrift';
  root.add(mesh);
  return { mesh, uniforms };
}

export function snowfall(root: Group, reducedMotion = false) {
  let storm: ReturnType<typeof field> | undefined;
  return ({ m, p, goal, tick }: World): void => {
    if (!m.modifiers.blizzard) {
      if (storm) storm.mesh.visible = false;
      return;
    }
    storm ??= field(root, reducedMotion);
    storm.mesh.visible = true;
    if (!reducedMotion) storm.uniforms.elapsed.value = tick * DT;
    storm.uniforms.center.value.set(p.pos.x / METRE, p.pos.y / METRE);
    storm.uniforms.glow.value = m.modifiers.night && goal.flare <= 0 && p.reveal <= 0 ? .5 : 1;
  };
}

// A briefing has neither a simulation clock nor live flares. Anchor the
// weather at the deployment point and use only the short camera clock.
export function briefingSnow(root: Object3D, {start,modifiers}: MissionDef, reduced: boolean) {
  if (!modifiers.blizzard) return;
  const {uniforms} = field(root,reduced);
  uniforms.center.value.set(start.x/METRE,start.y/METRE);
  uniforms.glow.value = modifiers.night ? .5 : 1;
  return (seconds: number) => { uniforms.elapsed.value = reduced ? 0 : seconds; };
}
