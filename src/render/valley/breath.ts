import { InstancedBufferGeometry, Mesh, PlaneGeometry, ShaderMaterial, type Object3D } from 'three';

// One breath on the downward half of the sentry's chest movement. Each wisp
// expands and loses opacity as it leaves the scarf. All twelve share a draw.
const vertexShader = `
uniform float elapsed;
varying vec2 local;
varying float density;
void main() {
  float id = float(gl_InstanceID);
  float t = clamp((elapsed - id * .052) / 1.32, 0., 1.);
  float forward = .56 * (1. - exp(-2.22 * t));
  float lift = .09 * t + .28 * t * t;
  float spin = 2.4 * id + t * 3.3;
  vec3 center = vec3(.05 * t * cos(spin), lift + .037 * sin(spin) * t, -forward);
  vec4 view = modelViewMatrix * vec4(center, 1.);
  float radius = .031 + .175 * t + .022 * t * sin(spin);
  local = position.xy;
  view.xy += local * vec2(1.4, 1.) * radius;
  density = .155 * smoothstep(.0, .15, t) * (1. - smoothstep(.16, 1., t));
  gl_Position = projectionMatrix * view;
}`;
const fragmentShader = `
varying vec2 local;
varying float density;
void main() {
  float falloff = max(0., 1. - dot(local, local));
  gl_FragColor = vec4(.84, .91, .98, density * falloff * falloff);
  #include <colorspace_fragment>
}`;

export function coldBreath(head: Object3D) {
  const geometry = new InstancedBufferGeometry();
  const quad = new PlaneGeometry(2, 2);
  geometry.setAttribute('position', quad.getAttribute('position'));
  geometry.setIndex(quad.index);
  geometry.instanceCount = 12;
  const elapsed = { value: 0 };
  const material = new ShaderMaterial({ vertexShader, fragmentShader, uniforms: { elapsed },
    transparent: true, depthWrite: false });
  const mesh = new Mesh(geometry, material);
  mesh.name = 'Cold breath';
  mesh.visible = false;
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
