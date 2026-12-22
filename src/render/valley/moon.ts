import { type Color, Mesh, PlaneGeometry, ShaderMaterial, type Texture } from 'three';

// Only the clear night sky needs this pass. The existing panorama supplies
// the same snow line. Haze converges on the live fog colour behind the pass.
export function moonlitPass(plate: Texture, haze: Color, aspect = 9/16) {
  const flare = { value: 0 };
  const mesh = new Mesh(new PlaneGeometry(2, 1), new ShaderMaterial({
    uniforms: { skyWidth: { value: 1280*aspect }, ridge: { value: plate }, haze: { value: haze }, flare,
      offset: { value: plate.offset }, span: { value: plate.repeat } },
    depthWrite: false,
    vertexShader: `
      varying vec2 screen;
      void main() {
        screen = vec2(uv.x, .5 * (1. - uv.y));
        gl_Position = vec4(position.x, position.y + .5, 1., 1.);
      }`,
    fragmentShader: `
      varying vec2 screen;
      uniform sampler2D ridge;
      uniform vec2 offset, span;
      uniform vec3 haze;
      uniform float flare, skyWidth;
      float noiseAt(vec2 p) {
        vec3 a = fract(p.xyx * vec3(.1031, .103, .0973));
        a += dot(a, a.yzx + 33.33);
        return fract((a.x + a.y) * a.z);
      }
      void main() {
        float y = screen.y;
        vec2 coord = offset + vec2(screen.x, 1.066 - y) * span;
        vec3 rock = texture2D(ridge, coord).rgb;
        float snow = dot(rock, vec3(.35, .55, .10));
        vec3 pass = vec3(.003, .008, .02) + vec3(.095, .17, .265) * snow;
        vec3 sky = mix(vec3(.002, .004, .015), vec3(.021, .049, .095), smoothstep(.06, .25, y));
        vec2 p = screen * vec2(skyWidth, 1280.);
        vec2 cell = floor(p / 13.);
        float seed = noiseAt(cell);
        vec2 star = fract(p / 13.) - .14 - .72 * vec2(noiseAt(cell + 2.), noiseAt(cell + 5.));
        sky += smoothstep(.8, 1., seed) * (1. - smoothstep(.0, .09, length(star))) * .39;
        float d = length(p - vec2(273. * skyWidth / 720., 219.));
        sky += vec3(.38, .51, .65) * (.10 * exp(-d / 49.) + .23 * exp(-d / 13.));
        sky = mix(sky, vec3(.79, .89, .94), 1. - smoothstep(11., 12.7, d));
        vec3 colour = mix(sky, pass, smoothstep(.18, .211, y));
        colour = mix(colour, haze, smoothstep(.23, .42, y) + (1. - smoothstep(.23, .42, y)) * .26 * flare);
        gl_FragColor = vec4(colour, 1.);
        #include <colorspace_fragment>
      }`,
  }));
  mesh.name = 'Moonlit pass';
  mesh.frustumCulled = false;
  mesh.renderOrder = -100;
  return { mesh, flare };
}
