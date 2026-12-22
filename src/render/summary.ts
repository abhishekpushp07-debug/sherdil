import { GOLD, NIGHT, PAPER } from './cover.ts';
import { drawLocation } from './missions.ts';
import { box, line, text, type Ctx } from './primitives.ts';

type Report = {
  title: string; headline: string; success: boolean; score: string;
  stats: readonly { label: string; value: string }[];
  goals: readonly { label: string; earned: boolean; actual: string }[];
  best: string; rewards: string;
  comparison: { label: string; value: string } | null;
};

export function drawSummary(c: Ctx, report: Report, missionId = 0, atlas?: HTMLImageElement): void {
  box(c, 0, 0, 720, 1280, NIGHT);
  c.save();
  c.imageSmoothingQuality = 'high';
  const headerHeight = 308;
  const illustrated = atlas && drawLocation(c, atlas, missionId, 0, 0, 720, headerHeight);
  const shade = c.createLinearGradient(0, 0, 0, headerHeight);
  shade.addColorStop(0, illustrated ? '#07152191' : '#183140');
  shade.addColorStop(0.38, illustrated ? '#081825aa' : '#132936');
  shade.addColorStop(0.72, illustrated ? '#0b1d29da' : '#0e212e');
  shade.addColorStop(1, NIGHT);
  c.fillStyle = shade;
  c.fillRect(0, 0, 720, headerHeight);
  c.shadowColor = '#06121b';
  c.shadowBlur = 9;
  c.shadowOffsetY = 2;
  text(c, report.title, 360, 53, 25, '#d0e3eb', 'center', true);
  text(c, report.headline, 360, 123, 48, report.success ? PAPER : '#ff9d83', 'center', true);
  text(c, report.score, 360, 218, 80, GOLD, 'center', true);
  c.restore();

  report.stats.forEach(({ label, value }, i) => {
    const x = 36 + i * 220;
    box(c, x, 302, 208, 100, '#193745', undefined, 12);
    text(c, label, x + 104, 329, 22, '#c5d7df', 'center');
    text(c, value, x + 104, 370, 30, PAPER, 'center', true);
  });

  report.goals.forEach(({ label, earned, actual }, i) => {
    const y = 458 + i * 62;
    if (i > 0) line(c, 64, y - 31, 656, y - 31, '#274657', 1);
    text(c, earned ? '★' : '☆', 93, y, 35, earned ? GOLD : '#adc5d0', 'center');
    text(c, label, 143, y, 26, earned ? PAPER : '#adc5d0');
    if (actual) text(c, actual, 642, y, 24, earned ? GOLD : '#adc5d0', 'right', true);
  });
  if (report.comparison) {
    const { label, value } = report.comparison;
    box(c, 36, 540, 648, 143, '#193745', undefined, 12);
    if (label) text(c, label, 360, 577, 23, '#c5d7df', 'center');
    text(c, value, 360, label ? 633 : 612, 34, GOLD, 'center', true);
  }
  if (report.rewards) {
    box(c, 36, 676, 648, 52, '#213e43', undefined, 12);
    c.font = 'bold 25px system-ui, sans-serif';
    c.textAlign = 'center';
    c.textBaseline = 'middle';
    c.fillStyle = GOLD;
    c.fillText(report.rewards, 360, 702, 618);
  }
  c.fillStyle = '#bbd9e3';
  c.font = 'bold 25px system-ui, sans-serif';
  c.textAlign = 'center';
  c.textBaseline = 'middle';
  c.fillText(report.best, 360, report.goals.length ? 647 : 490, 640);
}
