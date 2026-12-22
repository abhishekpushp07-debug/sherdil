import dailyRewards from '../../design/daily.json' with { type: 'json' };
import medals from '../../design/medals.json' with { type: 'json' };
import shop from '../../design/shop.json' with { type: 'json' };
import { totalStars, wonIds } from '../app/progress.ts';
import { formatPlayTime } from '../app/records.ts';
import type { Save } from '../app/save.ts';
import { MISSIONS } from '../core/data/missions.ts';
import { PAPER } from './cover.ts';
import { box, line, type Ctx } from './primitives.ts';

type Room = 'shop' | 'medals' | 'records' | 'daily';
type Labels = (key: string) => string;

const frame = { x: 38, y: 158, w: 644, h: 950 };
const left = 74, right = 646, span = right - left;
const ledger = '#102631';
const soft = '#d0dce0';
const rule = '#45606a';
const rooms = {
  shop: { column: 2, row: 1, accent: '#f0c67f' },
  medals: { column: 1, row: 0, accent: '#f0c67f' },
  records: { column: 0, row: 1, accent: '#c9e4f4' },
  daily: { column: 1, row: 1, accent: '#d8e5ad' },
} as const;

const labels = {
  wearing: ['Pehna hua saamaan', 'पहना हुआ सामान', 'Equipped gear'],
  owned: ['Apne paas', 'अपने पास', 'Owned'],
  uniform: ['Vardi', 'वर्दी', 'Uniform'],
  gun: ['Bandook ka rang', 'बंदूक का रंग', 'Weapon finish'],
  helmet: ['Helmet', 'हेलमेट', 'Helmet'],
  medalsEarned: ['Jeete hue medal', 'जीते हुए मेडल', 'Medals earned'],
  latestMedal: ['Sabse naya medal', 'सबसे नया मेडल', 'Latest medal'],
  starMilestone: ['Agla sitaara medal', 'अगला सितारा मेडल', 'Next star medal'],
  bestKills: ['Ek mission mein sabse zyada dher', 'एक मिशन में सबसे ज़्यादा ढेर', 'Most kills in one mission'],
  fastest: ['Sabse tez mission jeet', 'सबसे तेज़ मिशन जीत', 'Fastest mission clear'],
  claims: ['Liye gaye inaam', 'लिए गए इनाम', 'Rewards collected'],
  lastClaim: ['Aakhiri inaam ki tareekh', 'आख़िरी इनाम की तारीख़', 'Last collection date'],
  streakDay: ['Darj silsile ka din', 'दर्ज सिलसिले का दिन', 'Saved streak day'],
  cycle: ['Inaam ka chakra', 'इनाम का चक्र', 'Reward cycle'],
  day: ['Din', 'दिन', 'Day'],
} as const;

const counting = new Intl.NumberFormat('en');
const number = (value: number): string => counting.format(value);
const fraction = (value: number, total: number): string => `${number(value)} / ${number(total)}`;
const equipment = [
  ['uniform', 'uniforms'], ['gun', 'guns'], ['helmet', 'helmets'],
] as const;
const starMedals = [15, 30, 45, 60] as const;

function write(c: Ctx, text: string, x: number, y: number, w: number,
  size: number, color: string, align: CanvasTextAlign = 'left', weight = 500): void {
  c.font = `${weight} ${size}px system-ui, "Noto Sans Devanagari", sans-serif`;
  const actual = c.measureText(text).width;
  if (actual > w) c.font = `${weight} ${size * w / actual}px system-ui, "Noto Sans Devanagari", sans-serif`;
  c.fillStyle = color; c.textAlign = align; c.textBaseline = 'middle';
  c.fillText(text, x, y, w);
}

function background(c: Ctx, image: HTMLImageElement, { column, row }: typeof rooms[Room]): void {
  const { x, y, w, h } = frame;
  c.beginPath(); c.roundRect(x, y, w, h, 17); c.clip();
  c.fillStyle = ledger; c.fillRect(x, y, w, h);
  const height = 408;
  if (image.naturalWidth > 0 && image.naturalHeight > 0) {
    const panelW = image.naturalWidth / 3, panelH = image.naturalHeight / 2;
    const sw = Math.min(panelW - 8, (panelH - 8) * w / height), sh = sw * height / w;
    c.drawImage(image, column * panelW + (panelW - sw) / 2, row * panelH + (panelH - sh) * .43,
      sw, sh, x, y, w, height);
  }
  const shade = c.createLinearGradient(0, y, 0, y + height);
  shade.addColorStop(0, '#0b1d2910'); shade.addColorStop(.38, '#0b1d291a');
  shade.addColorStop(.72, '#102631da'); shade.addColorStop(1, ledger);
  c.fillStyle = shade; c.fillRect(x, y, w, height);
}

function hero(c: Ctx, caption: string, value: string, accent: string, large = true): void {
  write(c, caption, left, 422, span, 28, PAPER, 'left', 650);
  write(c, value, left, 493, span, large ? 72 : 48, accent, 'left', 750);
}

function heading(c: Ctx, label: string, y: number, accent: string): void {
  line(c, left, y, right, y, accent, 2);
  write(c, label, left, y + 45, span, 30, PAPER, 'left', 700);
}

function row(c: Ctx, caption: string, value: string, y: number, detail?: string): void {
  line(c, left, y + 52, right, y + 52, rule, 1);
  write(c, caption, left, detail ? y - 13 : y, 284, 27, PAPER);
  if (detail) write(c, detail, left, y + 22, 284, 22, soft);
  write(c, value, right, y, 270, 32, PAPER, 'right', 680);
}

export function drawRoom(c: Ctx, id: Room, save: Save, t: Labels, image: HTMLImageElement): void {
  const L = (key: keyof typeof labels) => labels[key][save.lang];
  const style = rooms[id];
  const unknown = t('records.unrecorded');
  c.save();
  background(c, image, style);

  switch (id) {
    case 'shop': {
      hero(c, t('reward.coins'), number(save.coins), style.accent);
      heading(c, L('wearing'), 574, style.accent);
      equipment.forEach(([slot, list], index) => {
        const gear = shop[list];
        const equipped = gear.find(({ id }) => id === save.wearing[slot]);
        const owned = gear.filter(({ id }) => save.owned[list].includes(id)).length;
        row(c, L(slot), equipped?.name ?? unknown, 712 + index * 128,
          `${L('owned')}: ${fraction(owned, gear.length)}`);
      });
      break;
    }
    case 'medals': {
      let earned = 0;
      let latest: { name: string; date: string } | undefined;
      for (const { id, name } of medals) {
        const date = save.medals[id];
        if (!date) continue;
        earned++;
        if (!latest || date > latest.date) latest = { name, date };
      }
      hero(c, L('medalsEarned'), fraction(earned, medals.length), style.accent);
      box(c, left, 563, span, 8, rule, undefined, 4);
      if (earned) box(c, left, 563, span * earned / medals.length, 8, style.accent, undefined, 4);
      const stars = totalStars(save);
      const next = starMedals.find(target => stars < target);
      row(c, L('latestMedal'), latest?.name ?? unknown, 680, latest?.date.slice(0, 10));
      row(c, t('records.stars'), fraction(stars, MISSIONS.length * 3), 812);
      if (next) row(c, L('starMilestone'), fraction(stars, next), 944);
      break;
    }
    case 'records': {
      let peak: { kills: number; id: number } | undefined;
      let fastest: { seconds: number; id: number } | undefined;
      for (const { id } of MISSIONS) {
        const result = save.best[id];
        if (!result) continue;
        if (!peak || result.kills > peak.kills) peak = { kills: result.kills, id };
        if (result.seconds > 0 && (!fastest || result.seconds < fastest.seconds)) {
          fastest = { seconds: result.seconds, id };
        }
      }
      hero(c, L('bestKills'), peak ? number(peak.kills) : unknown, style.accent, !!peak);
      if (peak) write(c, t(`m${peak.id}.name`), left, 551, span, 23, soft);
      line(c, left, 598, right, 598, style.accent, 2);
      row(c, L('fastest'), formatPlayTime(fastest?.seconds ?? null) ?? unknown, 669,
        fastest ? t(`m${fastest.id}.name`) : undefined);
      row(c, t('menu.endless'), formatPlayTime(save.endlessBest || null) ?? unknown, 797,
        t('records.bestTime'));
      row(c, t('records.missionsWon'), fraction(wonIds(save).length, MISSIONS.length), 925);
      break;
    }
    case 'daily': {
      const { claims, lastDay, streakDay } = save.daily;
      hero(c, L('claims'), number(claims), style.accent);
      line(c, left, 571, right, 571, style.accent, 2);
      row(c, L('lastClaim'), lastDay ?? unknown, 636);
      row(c, L('streakDay'), number(streakDay), 749);
      write(c, L('cycle'), left, 859, span - 146, 30, PAPER, 'left', 690);
      write(c, t('reward.coins'), right, 859, 135, 24, soft, 'right');
      const cell = span / dailyRewards.length;
      dailyRewards.forEach(({ day, coins }, i) => {
        const x = left + cell * i, current = day === streakDay;
        line(c, x + 4, 916, x + cell - 4, 916, current ? style.accent : rule, current ? 4 : 1);
        write(c, `${L('day')} ${day}`, x + cell / 2, 953, cell - 8, 20, current ? style.accent : soft, 'center');
        write(c, number(coins), x + cell / 2, 994, cell - 8, 27, PAPER, 'center', 700);
      });
      break;
    }
  }

  c.restore();
  c.save();
  box(c, frame.x, frame.y, frame.w, frame.h, '#00000000', '#526873', 17);
  c.restore();
}
