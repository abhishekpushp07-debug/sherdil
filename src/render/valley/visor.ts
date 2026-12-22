import type { MeshStandardMaterial } from 'three';

// The lens is curved in both directions. Trace just its reflection against a
// very distant alpine skyline, in world space. The player and crowd can still
// use the same material, with no auxiliary texture, render target or pass.
export function antiGlare(material: MeshStandardMaterial): void {
  material.onBeforeCompile = shader => {
    shader.fragmentShader = shader.fragmentShader
      .replace('#include <roughnessmap_fragment>', `#include <roughnessmap_fragment>
        float lensH = -vMapUv.y - 8.;
        float glass = smoothstep(.10, .145, lensH) * (1. - smoothstep(.86, .91, lensH));
        float enamel = step(-2.99,vMapUv.y) * step(vMapUv.y,-2.);
        float lip = smoothstep(.11,.88,-vMapUv.y-2.);
        roughnessFactor = mix(roughnessFactor,.53-.18*lip,enamel);
        float opticRadius = -vMapUv.y - 4.;
        float scopeGlass = step(0.,opticRadius) * (1.-smoothstep(.83,.98,opticRadius));
        roughnessFactor = mix(roughnessFactor, .24, glass);
        roughnessFactor = mix(roughnessFactor, .21, scopeGlass);`)
      .replace('#include <opaque_fragment>', `
        if (glass > 0.) {
          vec3 eye = normalize(vViewPosition);
          vec3 ray = inverseTransformDirection(reflect(-eye, nonPerturbedNormal), viewMatrix);
          float grazing = 1.0 - clamp(dot(eye, nonPerturbedNormal), 0., 1.);
          float az = dot(ray.xz, vec2(1., .41));
          float peak = .09 + .065*sin(az*10.) + .037*sin(az*31.) + .024*sin(az*67.);
          float distanceToSnow = ray.y - peak;
          float skyward = smoothstep(-.021, .021, distanceToSnow);
          vec3 peaks = mix(vec3(.011,.020,.028),vec3(.075,.11,.13),smoothstep(-.13,0., distanceToSnow));
          vec3 horizon = mix(vec3(.28,.36,.44),vec3(.03,.075,.13), smoothstep(.01,.65,ray.y));
          float dawn = max(0.,dot(ray, normalize(vec3(-.52,.18,-.86))));
          float lightLevel = clamp(dot(irradiance, vec3(.27,.59,.14)), .035, 1.4);
          float daylight = smoothstep(.43, .89, lightLevel);
          horizon *= mix(vec3(.48,.68,.98),vec3(1.),daylight);
          horizon += vec3(.86,.49,.18)*pow(dawn,24.)*daylight;
          float coating = .51 + .49 * grazing * grazing;
          vec3 reflection = mix(peaks,horizon,skyward) * lightLevel * coating;
          outgoingLight = mix(outgoingLight, reflection + .09 * totalDiffuse + .44 * totalSpecular, glass);
        }
        if (enamel > 0.) {
          vec3 ray = inverseTransformDirection(reflect(-normalize(vViewPosition),nonPerturbedNormal),viewMatrix);
          float edgeSky = smoothstep(-.43,.58,ray.y);
          float fade = clamp(dot(irradiance,vec3(.27,.59,.14)),.01,1.35);
          vec3 worn = mix(vec3(.037,.033,.027),vec3(.072,.091,.104),edgeSky);
          outgoingLight += fade*worn*(.11+.62*lip+.12*edgeSky);
        }
        if (scopeGlass > 0.) {
          vec3 sightEye = normalize(vViewPosition);
          vec3 sightRay = inverseTransformDirection(reflect(-sightEye,nonPerturbedNormal),viewMatrix);
          float facing = clamp(dot(sightEye,nonPerturbedNormal),0.,1.);
          float skyLight = clamp(dot(irradiance,vec3(.27,.59,.14)),.03,1.3);
          float streak = 1.-smoothstep(.012,.115,abs(sightRay.y-.12+.16*sightRay.x));
          float rimLight = smoothstep(.38,.88,opticRadius)*smoothstep(-.55,.7,sightRay.y);
          vec3 body = mix(vec3(.026,.069,.078),vec3(.009,.019,.039),facing);
          vec3 tint = mix(vec3(.36,.24,.22),vec3(.12,.34,.48),facing);
          vec3 film = body + tint*(.27*rimLight+.49*streak+.09*(1.-facing));
          outgoingLight = mix(outgoingLight,film*skyLight + .20*totalDiffuse+.38*totalSpecular,scopeGlass);
        }
        #include <opaque_fragment>`);
  };
}
