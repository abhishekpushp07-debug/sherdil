import {
  CylinderGeometry, DataTexture, Float32BufferAttribute, Group, LinearFilter, LinearMipmapLinearFilter,
  Mesh, MeshBasicMaterial, MeshStandardMaterial, PlaneGeometry, SphereGeometry, SRGBColorSpace,
} from 'three';
import { flagBands, GROUND_Y, poleTop } from '../../app/endings.ts';

// Draw the 24-spoke wheel in the same weave as the three equal bands.
// The texture stays fixed to the threads as the folds catch the light.
function weave() {
  const w = 576, h = 384;
  const pixels = new Uint8Array(w * h * 4);
  const sector = Math.PI / 12;
  for (let y = 0; y < h; y++) {
    for (let x = 0; x < w; x++) {
      const dx = x + .5 - w * .5, dy = y + .5 - h * .5;
      const radius = Math.sqrt(dx * dx + dy * dy);
      let hex = y < h / 3 ? 0x138808 : y >= 2 * h / 3 ? 0xff9933 : 0xffffff;
      if (radius <= 58) {
        const angle = Math.abs(Math.atan2(dy, dx) / sector);
        const edge = Math.abs(angle - Math.round(angle)) * sector * radius;
        const spoke = .85 + 1.13 * Math.max(0, 1 - Math.abs(radius - 26) / 20);
        if (radius < 10 || radius > 53 || edge <= spoke ||
          (radius > 50 && edge > sector * radius * .32)) hex = 0x000080;
      }
      const p = (w * y + x) * 4;
      pixels[p] = hex >> 16;
      pixels[p + 1] = (hex >> 8) & 255;
      pixels[p + 2] = hex & 255;
      pixels[p + 3] = 255;
    }
  }
  const texture = new DataTexture(pixels, w, h);
  texture.colorSpace = SRGBColorSpace;
  texture.generateMipmaps = true;
  texture.minFilter = LinearMipmapLinearFilter;
  texture.magFilter = LinearFilter;
  texture.needsUpdate = true;
  return texture;
}

export function summitMast(scale: number, distance: number, height: number) {
  const root = new Group();
  const staff = new Mesh(new CylinderGeometry(.022, .032, 1, 12),
    new MeshStandardMaterial({ color: 0xd4d7d5, roughness: .54, metalness: .38 }));
  const cap = new Mesh(new SphereGeometry(.045, 12, 8),
    new MeshStandardMaterial({ color: 0xf3ba68, roughness: .47, metalness: .32 }));
  staff.castShadow = true;
  const segments = 64;
  const cloth = new PlaneGeometry(1, 1, segments, 8);
  const pos = cloth.getAttribute('position'), uv = cloth.getAttribute('uv');
  const tint = new Float32BufferAttribute(new Float32Array(pos.count * 3), 3);
  cloth.setAttribute('color', tint);
  const flag = new Mesh(cloth, new MeshBasicMaterial({ map: weave(), vertexColors: true }));
  flag.frustumCulled = false;
  flag.castShadow = true;
  staff.name = 'Upright mast';
  flag.name = 'Tiranga';
  root.add(staff, cap, flag);
  function advance(t: number): void {
    const length = (GROUND_Y - poleTop(t)) / scale;
    root.visible = length > 0;
    staff.scale.y = length;
    staff.position.y = length / 2;
    cap.position.y = length;
    const band = flagBands(t)[0];
    flag.visible = !!band;
    if (!band) return;
    const width = band.w / scale;
    for (let i = 0; i <= segments; i++) {
      const u = i / segments;
      const wave = 9 * u - t * 3;
      const depth = width * u * (.036 * Math.sin(wave) + .009 * Math.sin(2.7 * wave));
      const shade = .92 + .08 * Math.cos(wave) + .022 * Math.sin(2.7 * wave);
      // Depth-only billow with perspective compensation keeps all three
      // stripes upright. The bottom edge never dips below the green band.
      const factor = 1 - depth / distance;
      for (let j = i; j < pos.count; j += segments + 1) {
        const vertical = length - 3 * band.h * (1 - uv.getY(j)) / scale;
        pos.setXYZ(j, u * width * factor, height + (vertical - height) * factor, depth);
        tint.setXYZ(j, shade, shade, shade);
      }
    }
    pos.needsUpdate = tint.needsUpdate = true;
  }
  return { root, advance };
}
