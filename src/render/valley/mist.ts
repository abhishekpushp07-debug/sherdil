import { BoxGeometry, Color, InstancedMesh, Matrix4, ShaderMaterial, Vector2 } from 'three';
import { relief } from './land-relief.ts';

/** Bounded volumes in world metres, in far-to-near blend order. */
export function saddleBanks(width: number, depth: number) {
  return [
    { offset: -3.0, lift: 5.8, z: -119, halfWidth: 29, halfHeight: 3.5, halfDepth: 30 },
    { offset: 4.5, lift: 4.7, z: -83, halfWidth: 24, halfHeight: 2.8, halfDepth: 26 },
    { offset: -3.5, lift: 3.6, z: -46, halfWidth: 24, halfHeight: 3.1, halfDepth: 21 },
  ].map(({ offset, lift, ...bank }) => {
    const x = width / 2 + offset;
    return { ...bank, x, y: relief(x, bank.z, width, depth) + lift };
  });
}

export function makeValleyMist(width: number, depth: number, reducedMotion = false) {
  const banks = saddleBanks(width, depth);
  const wind = new Vector2();
  const material = new ShaderMaterial({
    transparent: true,
    depthWrite: false,
    uniforms: { mistColor: { value: new Color(0xc4d4da) }, wind: { value: wind } },
    vertexShader: /* glsl */ `
      varying vec3 proxyPoint;
      varying vec3 eye;
      varying vec4 bankXZ;
      void main() {
        vec3 radii = vec3(instanceMatrix[0].x, instanceMatrix[1].y, instanceMatrix[2].z);
        vec3 centre = instanceMatrix[3].xyz;
        eye = (cameraPosition - centre) / radii;
        bankXZ = vec4(centre.xz, radii.xz);
        proxyPoint = position;
        gl_Position = projectionMatrix * modelViewMatrix * instanceMatrix * vec4(position, 1.);
      }
    `,
    fragmentShader: /* glsl */ `
      uniform vec3 mistColor;
      uniform vec2 wind;
      varying vec3 proxyPoint;
      varying vec3 eye;
      varying vec4 bankXZ;
      float grain(vec2 p) {
        p = fract(p * vec2(.1031, .1030));
        p += dot(p, p.yx + 33.33);
        return fract(p.x * p.y);
      }
      float billow(vec2 p) {
        vec2 cell = floor(p);
        vec2 f = smoothstep(0., 1., fract(p));
        return mix(mix(grain(cell), grain(cell + vec2(1., 0.)), f.x),
                   mix(grain(cell + vec2(0., 1.)), grain(cell + 1.), f.x), f.y);
      }
      void main() {
        vec3 ray = normalize(proxyPoint - eye);
        vec3 closest = eye - dot(eye, ray) * ray;
        vec2 drift = bankXZ.xy + closest.xz * bankXZ.zw - wind;
        float folds = billow(drift * vec2(.11, .21));
        float lace = billow(drift * vec2(.28, .53) + vec2(17.4, 23.7));
        closest.y += (folds - .5) * .44;
        // Integral of squared radial density along the eye ray through the ellipsoid.
        float inside = max(1. - dot(closest, closest), 0.);
        float opacity = inside * inside * sqrt(inside) * (.17 + .36 * folds + .10 * lace);
        if (opacity < .004) discard;
        float sunward = smoothstep(-.55, .60, closest.y);
        vec3 color = mix(mistColor * vec3(.82, .91, .97), mistColor, sunward);
        gl_FragColor = vec4(color, opacity);
        #include <tonemapping_fragment>
        #include <colorspace_fragment>
      }
    `,
  });
  const mesh = new InstancedMesh(new BoxGeometry(2, 2, 2), material, banks.length);
  const transform = new Matrix4();
  for (const [i, bank] of banks.entries()) {
    transform.makeScale(bank.halfWidth, bank.halfHeight, bank.halfDepth).setPosition(bank.x, bank.y, bank.z);
    mesh.setMatrixAt(i, transform);
  }
  mesh.name = 'Distant saddle mist';
  function update(seconds: number) {
    if (!reducedMotion) wind.set(seconds * .44, seconds * .15);
  }
  return { mesh, update };
}
