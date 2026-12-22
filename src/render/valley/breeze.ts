import { Vector2, type MeshLambertMaterial } from 'three';

// The tree trunks are modelled from height 0 to 1, then rotated and scaled per
// instance. Project the prevailing wind onto each tree's local horizontal axes.
const bend = `
#include <begin_vertex>
float h = max(0.0, position.y);
float phase = dot(instanceMatrix[3].xz, vec2(-.17, -.06));
float gust = .84 + .45 * sin(wind.x * .82 + phase)
                 + .22 * sin(wind.x * 1.97 + phase * 2.3 - h * 1.1);
vec2 axis = vec2(1., .34);
vec2 direction = vec2(dot(instanceMatrix[0].xz, axis), dot(instanceMatrix[2].xz, axis));
transformed.xz += direction * inversesqrt(dot(instanceMatrix[0].xyz, instanceMatrix[0].xyz))
                  * (h * h * wind.y * gust);
transformed.y += wind.y * length(position.xz) * sin(3.1 * wind.x + phase + h * 7.);
`;

export function canopy(material: MeshLambertMaterial) {
  const wind = new Vector2();
  material.onBeforeCompile = shader => {
    shader.uniforms.wind = { value: wind };
    shader.vertexShader = 'uniform vec2 wind;\n' + shader.vertexShader.replace('#include <begin_vertex>', bend);
  };
  return (seconds: number, blizzard: boolean) => wind.set(seconds, blizzard ? .036 : .013);
}
