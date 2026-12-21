import type { Rig } from './soldier.ts';
import { gripPose } from './soldier-rifle.ts';

const unit = (n: number) => Math.max(0, Math.min(1, n));

export function movement(r: Rig) {
  const aim = gripPose(r);
  const { hips, chest, head, limbs } = r;
  return function pose(timeSeconds: number, runAmount: number, recoil: number, carrying: boolean) {
    const run = unit(runAmount), kick = unit(recoil);
    const phase = timeSeconds * (2 * Math.PI / 0.54);
    const stride = Math.sin(phase), swing = Math.cos(phase);
    const breath = Math.sin(timeSeconds * 2.8) * (1 - 0.75 * run);
    hips.position.x = -0.024 * swing * run;
    hips.position.y = 0.962 - run * (0.123 + 0.032 * Math.cos(2 * phase));
    chest.position.y = 0.105 + breath * 0.004;
    chest.rotation.set(-0.04 - 0.2 * run - 0.008 * breath + 0.045 * kick - (carrying ? 0.1 : 0),
      0.136 * stride * run, 0.039 * swing * run);
    head.rotation.set(-0.8 * chest.rotation.x + 0.01 * breath, -0.77 * chest.rotation.y, -0.65 * chest.rotation.z);
    aim(run, kick, carrying);

    for (const { side, thigh, shin, foot } of limbs) {
      // Ankle path in the sagittal plane. Invert the two leg segments to keep stance feet planted.
      const lift = run * Math.max(0, side * swing) * (0.193 - 0.082 * side * stride);
      const height = hips.position.y - 0.08 - lift;
      const reach = side * (0.355 * stride * run - 0.044 * (1 - run));
      const a = -shin.position.y, b = -foot.position.y;
      const d = Math.sqrt(height * height + reach * reach);
      const bend = Math.acos(Math.min(1, (d*d - a*a - b*b) / (2*a*b)));
      thigh.rotation.x = Math.atan2(reach, height) + Math.atan2(b * Math.sin(bend), a + b * Math.cos(bend));
      shin.rotation.x = -bend;
      foot.rotation.x = bend - thigh.rotation.x - lift * 2.95;
    }
  };
}
