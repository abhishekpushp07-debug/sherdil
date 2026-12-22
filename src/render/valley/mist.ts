import { BoxGeometry, Color, InstancedMesh, Matrix4, ShaderMaterial } from 'three';
import { relief } from './land-relief.ts';

/** Bounded volumes in world metres, in far-to-near blend order. */
export function saddleBanks(width: number, depth: number) {
  return [
    { offset: 1.5, z: -119, halfWidth: 26, halfHeight: 3.5, halfDepth: 30 },
    { offset: -4.2, z: -83, halfWidth: 22, halfHeight: 2.8, halfDepth: 26 },
    { offset: 3.8, z: -46, halfWidth: 19, halfHeight: 2.5, halfDepth: 20 },
  ].map(({ offset, ...bank }) => {
    const x = width / 2 + offset;
    return { ...bank, x, y: relief(x, bank.z, width, depth) + .7 * bank.halfHeight };
  });
}

export function makeValleyMist(width: number, depth: number) {
  const banks = saddleBanks(width, depth);
  const material = new ShaderMaterial({
    transparent: true,
    depthWrite: false,
    uniforms: { mistColor: { value: new Color(0xc4d4da) } },
    vertexShader: /* glsl */ `
      varying vec3 proxyPoint;
      varying vec3 eye;
      void main() {
        vec3 radii = vec3(instanceMatrix[0].x, instanceMatrix[1].y, instanceMatrix[2].z);
        vec3 centre = instanceMatrix[3].xyz;
        eye = (cameraPosition - centre) / radii;
        proxyPoint = position;
        gl_Position = projectionMatrix * modelViewMatrix * instanceMatrix * vec4(position, 1.);
      }
    `,
    fragmentShader: /* glsl */ `
      uniform vec3 mistColor;
      varying vec3 proxyPoint;
      varying vec3 eye;
      void main() {
        vec3 ray = normalize(proxyPoint - eye);
        vec3 closest = eye - dot(eye, ray) * ray;
        // Integral of squared radial density along the eye ray through the ellipsoid.
        float inside = max(1. - dot(closest, closest), 0.);
        float opacity = inside * inside * sqrt(inside) * .38;
        if (opacity < .004) discard;
        gl_FragColor = vec4(mistColor, opacity);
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
  return { mesh };
}
