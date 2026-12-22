import { InstancedBufferGeometry, Mesh, PlaneGeometry, ShaderMaterial, Vector3, type Object3D } from 'three';
import { DT } from '../../core/data/arsenal.ts';
import { BREATH_RATE } from './soldier-motion.ts';

// Each wisp expands and loses opacity as it leaves the scarf. A single instanced
// draw carries the whole breath. Only the field view has a crosswind.
const vertexShader = `
uniform float elapsed, wind, strength;
varying vec2 local;
varying float density;
varying vec2 eddy;
void main() {
  float id = float(gl_InstanceID);
  float t = clamp((elapsed - id * .052) / 1.32, 0., 1.);
  float forward = .56 * (1. - exp(-2.22 * t));
  float lift = .09 * t + .28 * t * t;
  float spin = 2.4 * id + t * 3.3;
  eddy = vec2(spin, wind);
  vec3 center = vec3(.05 * t * cos(spin), lift + .037 * sin(spin) * t, -forward);
  vec4 view = modelViewMatrix * vec4(center, 1.);
  view.xyz += viewMatrix[0].xyz * wind * t * (1. + .18 * cos(spin));
  view.y += wind * t * (.19 + .23 * sin(1.9 * id + t * 5.5));
  float radius = .031 + .175 * t + .022 * t * sin(spin);
  radius *= 1. + .52 * wind * sin(spin);
  local = position.xy;
  view.xy += local * vec2(1.4, 1.) * radius;
  density = strength * .155 * smoothstep(.0, .15, t) * (1. - smoothstep(.16, 1., t));
  gl_Position = projectionMatrix * view;
}`;
const fragmentShader = `
varying vec2 local;
varying float density;
varying vec2 eddy;
void main() {
  float falloff = max(0., 1. - dot(local, local));
  if (eddy.y > 0.) {
    float curl = sin(local.x * 7. + eddy.x + 2. * local.y);
    falloff *= .94 + .44 * sin(9. * local.y + eddy.x + 2. * curl) * curl;
  }
  gl_FragColor = vec4(.84, .91, .98, density * falloff * falloff);
  #include <colorspace_fragment>
}`;

function cloud(crosswind: number) {
  const geometry = new InstancedBufferGeometry();
  const quad = new PlaneGeometry(2, 2);
  geometry.setAttribute('position', quad.getAttribute('position'));
  geometry.setIndex(quad.index);
  geometry.instanceCount = 12;
  const elapsed = { value: 0 };
  const strength = { value: 1 };
  const material = new ShaderMaterial({
    vertexShader, fragmentShader, uniforms: { elapsed, wind: { value: crosswind }, strength },
    transparent: true, depthWrite: false,
  });
  const mesh = new Mesh(geometry, material);
  mesh.name = 'Cold breath';
  mesh.visible = false;
  return { mesh, elapsed, strength };
}

export function coldBreath(head: Object3D) {
  const { mesh, elapsed } = cloud(0);
  function update(seconds: number): void {
    const time = seconds - .58;
    mesh.visible = time > 0 && time < 1.90;
    if (!mesh.visible) return;
    elapsed.value = time;
    head.localToWorld(mesh.position.set(0, .066, -.135));
    head.getWorldQuaternion(mesh.quaternion);
  }
  return { mesh, update };
}

// The first mission starts halfway through an exhale. Subsequent puffs
// follow the peak of the rig's chest motion. Once released they stay in
// world space, even if the soldier turns, runs or raises the weapon.
export function fieldBreath(head: Object3D, eye: Vector3, opening = true) {
  const { mesh, elapsed, strength } = cloud(.5);
  const mouth = new Vector3();
  let last = -1, source = -1, emitting = false;
  function update(tick: number, resting = false, light = 1): void {
    if (tick < last) source = -1;
    const advance = tick !== last;
    last = tick;
    const seconds = tick * DT;
    const turn = Math.PI * 2;
    const cycle = Math.max(0, Math.floor((seconds * BREATH_RATE - Math.PI / 2) / turn));
    const age = cycle ? seconds - (cycle * turn + Math.PI / 2) / BREATH_RATE : seconds;
    const time = (age + .04) * 1.65;
    mesh.visible = false;
    if ((!cycle && !opening) || time >= 1.7) return;
    if (source !== cycle) {
      // Allow a missed frame at the peak. Never attach an aged puff to a new position.
      if (cycle && (!resting || age > 3 * DT)) return;
      source = cycle;
      emitting = true;
      head.localToWorld(mesh.position.set(0, .066, -.135));
      head.getWorldQuaternion(mesh.quaternion);
    } else if (advance && emitting) {
      head.localToWorld(mouth.set(0, .066, -.135));
      emitting = (!cycle || resting) && mouth.distanceToSquared(mesh.position) <= .035 ** 2;
    }
    if (emitting) {
      mesh.geometry.instanceCount = Math.min(8, Math.ceil(time / .052));
      emitting = mesh.geometry.instanceCount < 8;
    }
    const distanceSquared = eye.distanceToSquared(mesh.position);
    mesh.visible = distanceSquared < 81;
    if (!mesh.visible) return;
    elapsed.value = time;
    strength.value = .95 * light * Math.min(1, (81 - distanceSquared) / 45);
  }
  return { mesh, update };
}
