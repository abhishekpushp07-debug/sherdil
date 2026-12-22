import {
  DynamicDrawUsage, InstancedBufferAttribute, InstancedBufferGeometry, Mesh, PlaneGeometry,
  ShaderMaterial, UniformsLib, UniformsUtils,
} from 'three';
import { DT, PLAYER } from '../../core/data/arsenal.ts';
import { METRE } from './camera.ts';

const sprintStride = PLAYER.speed * DT / METRE;

// Travel is measured in rendered metres. A stale or discontinuous pose cannot
// establish a recent landing, even if its displacement resembles a sprint.
export function powderTrail(dx: number, dz: number, ticks: number) {
  if (ticks < 1 || ticks > 3 || !Number.isInteger(ticks)) return null;
  const distance = Math.hypot(dx, dz);
  const pace = distance / (ticks * sprintStride);
  if (!Number.isFinite(pace) || pace < 0.58 || pace > 1.35) return null;
  return {
    x: -dx / distance, z: -dz / distance,
    strength: Math.min(1, 0.3 + (pace - 0.58) * (0.7 / 0.42)),
  };
}

const contacts = 6;
const grains = 10;
const settleTicks = 18;

// The CPU writes one contact record per boot. The small grains and diffusing
// clumps share that record but travel on different paths in the same draw.
const vertexShader = `
#include <common>
#include <fog_pars_vertex>
attribute vec4 origin;
attribute vec3 drift;
uniform float tick;
varying vec2 local;
varying vec3 powder;
float random(float seed) { return fract(sin(seed) * 43758.5453); }
void main() {
  float age = (tick - origin.w) * ${DT.toFixed(9)};
  float index = mod(float(gl_InstanceID), ${grains.toFixed(1)});
  float seed = index * 11.2 + mod(origin.w, 257.) + origin.x * 2.7 + origin.z * 5.1;
  float a = random(seed), b = random(seed + 7.8), curl = random(seed + 11.7) - .5;
  float dust = step(5., index);
  float life = mix(.24 + .16 * a, .40 + .17 * b, dust);
  if (age < 0. || age >= life) {
    gl_Position = vec4(2., 2., 2., 1.);
    powder = vec3(0.);
    return;
  }
  float t = age / life;
  float run = (.09 + (1. - exp(-6.2 * age)) * (.25 + .51 * a)) * drift.z;
  float spread = curl * (.10 + .62 * t);
  vec2 offset = drift.xy * run + vec2(-drift.y, drift.x) * spread;
  float hop = max(.007, .013 + (.76 + .94 * b) * age - 4.9 * age * age);
  float lift = mix(hop, .018 + (.16 + .22 * b) * age, dust);
  vec4 mvPosition = modelViewMatrix * vec4(origin.xyz + vec3(offset.x, lift, offset.y), 1.);
  float radius = mix(.007 + .018 * a, .048 + .046 * b + .11 * t, dust);
  mvPosition.xy += position.xy * radius * vec2(1.24, mix(.82, .60, dust));
  local = position.xy;
  float strength = mix(.37, .19, dust) * drift.z;
  powder = vec3(strength * smoothstep(0., .035, age) * pow(1. - t, 1.35), dust, seed);
  gl_Position = projectionMatrix * mvPosition;
  #include <fog_vertex>
}`;

const fragmentShader = `
#include <common>
#include <fog_pars_fragment>
uniform float light;
varying vec2 local;
varying vec3 powder;
void main() {
  float distance2 = dot(local, local);
  float edge = 1. - smoothstep(mix(.39, .09, powder.y), 1., distance2);
  float grain = .80 + .20 * sin(local.x * 12. + powder.z) * sin(local.y * 12. + 2. * powder.z);
  vec3 tint = mix(vec3(.94, .97, .99), vec3(.73, .84, .90), powder.y) * light;
  gl_FragColor = vec4(tint, edge * grain * powder.x);
  #include <tonemapping_fragment>
  #include <colorspace_fragment>
  #include <fog_fragment>
}`;

type Trail = NonNullable<ReturnType<typeof powderTrail>>;

export function footPowder(night = false) {
  const geometry = new InstancedBufferGeometry();
  const quad = new PlaneGeometry(2, 2);
  geometry.setIndex(quad.getIndex());
  geometry.setAttribute('position', quad.getAttribute('position'));
  const origin = new InstancedBufferAttribute(new Float32Array(contacts * 4), 4, false, grains);
  const drift = new InstancedBufferAttribute(new Float32Array(contacts * 3), 3, false, grains);
  geometry.setAttribute('origin', origin.setUsage(DynamicDrawUsage));
  geometry.setAttribute('drift', drift.setUsage(DynamicDrawUsage));
  geometry.instanceCount = 0;
  const uniforms = UniformsUtils.merge([UniformsLib.fog, { tick: { value: 0 }, light: { value: night ? .37 : 1 } }]);
  const material = new ShaderMaterial({ vertexShader, fragmentShader, uniforms, fog: true, transparent: true, depthWrite: false });
  const mesh = new Mesh(geometry, material);
  mesh.name = 'Snow powder at planted boots';
  mesh.visible = false;
  mesh.frustumCulled = false;
  let time = -1, latest = -Infinity, cursor = 0;

  function update(tick: number): void {
    if (tick === time) return;
    if (tick < time || tick - latest >= settleTicks) {
      cursor = 0;
      latest = -Infinity;
      geometry.instanceCount = 0;
      mesh.visible = false;
    }
    uniforms.tick!.value = time = tick;
  }

  function kick(x: number, y: number, z: number, trail: Trail): void {
    origin.setXYZW(cursor, x, y, z, time);
    drift.setXYZ(cursor, trail.x, trail.z, trail.strength);
    cursor = (cursor + 1) % contacts;
    origin.needsUpdate = drift.needsUpdate = true;
    latest = time;
    geometry.instanceCount = Math.min(contacts * grains, geometry.instanceCount + grains);
    mesh.visible = true;
  }

  return { mesh, update, kick };
}
