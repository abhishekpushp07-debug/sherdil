export function clockText(seconds: number): string {
  const whole = Number.isFinite(seconds) ? Math.max(0, Math.floor(seconds)) : 0;
  const minutes = Math.floor(whole / 60);
  const remainder = String(whole % 60).padStart(2, '0');
  return `${minutes}:${remainder}`;
}

export function numberText(value: number): string {
  if (!Number.isFinite(value)) return '0';
  const sign = value < 0 ? '-' : '';
  const [mantissa = '0', exponent] = String(Math.abs(value)).split('e');
  let [whole = '0', fraction = ''] = mantissa.split('.');
  if (exponent !== undefined) {
    const digits = whole + fraction;
    const point = whole.length + Number(exponent);
    whole = point > 0 ? digits.padEnd(point, '0').slice(0, point) : '0';
    fraction = point > 0 ? digits.slice(point) : '0'.repeat(-point) + digits;
  }

  let grouped = whole.slice(-3);
  for (let end = whole.length - 3; end > 0; end -= 2) {
    grouped = whole.slice(Math.max(0, end - 2), end) + ',' + grouped;
  }
  return sign + grouped + (fraction ? '.' + fraction : '');
}
