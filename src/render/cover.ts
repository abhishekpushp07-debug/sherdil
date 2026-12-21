// The opening poster is drawn in logical canvas units. No bitmap or font downloads.
import { disc, hash, line, type Ctx } from './primitives.ts';

export const NIGHT = '#0b1d29';
export const GOLD = '#ffc265';
export const PAPER = '#fff5df';

function shape(c: Ctx, ink: string, path: string): void {
  c.fillStyle = ink;
  c.fill(new Path2D(path));
}

function range(c: Ctx, base: number, relief: number, color: string, seed: number): void {
  c.fillStyle = color;
  c.beginPath();
  c.moveTo(0, 820);
  for (let x = 0; x <= 720; x += 5) {
    const ridge = Math.sin(x / 64 + seed) * 0.42 + Math.cos(x / 22 + seed) * 0.15;
    c.lineTo(x, base + (ridge + hash(x, seed) * 0.25) * relief);
  }
  c.lineTo(720, 820);
  c.fill();
}

function summit(c: Ctx): void {
  // A warm western face and cool broken glaciers on the shadow side.
  shape(c, '#365870', 'M0 593L93 481 134 505 195 449 223 461 263 430 301 452 354 399 372 397 404 350 426 368 449 356 499 415 518 416 567 477 628 439 664 481 720 451V750H0Z');
  shape(c, '#ffe2b4', 'M0 593L93 481 134 505 195 449 223 461 263 430 301 452 354 399 372 397 404 350 382 424 354 438 324 504 310 477 264 516 244 496 170 553 208 494 142 542 95 515Z');
  shape(c, '#f6a06a', 'M209 490L263 430 256 453 228 493 245 458ZM290 483L354 399 372 397 404 350 368 428 367 408 341 445 346 429ZM318 510L354 438 382 424 355 456Z');
  shape(c, '#a5c2c9', 'M404 350L426 368 449 356 499 415 518 416 567 477 628 439 664 481 720 451 690 483 658 491 629 460 580 519 530 484 552 488 502 439 488 445 458 398 448 416 466 463 421 408 438 417Z');
  shape(c, '#ebebda', 'M393 389L404 350 426 368 449 356 440 376 421 378 409 368ZM452 369L499 415 518 416 540 446 502 425 493 429ZM587 471L628 439 617 461 607 461 597 476Z');
  shape(c, '#7298aa', 'M334 568L404 389 420 450 407 429 371 511 399 476 369 546ZM413 487L488 537 454 501 449 463 478 491 498 459 496 506 550 542 470 559Z');
  shape(c, '#294357', 'M0 544L63 504 171 572 245 531 312 576 409 516 451 554 481 526 563 578 623 523 655 529 720 484V778H0Z');
  shape(c, '#5b8294', 'M312 576L409 516 377 553 360 556 325 593ZM530 592L623 523 655 529 720 484 681 528 660 539 629 533 639 549 587 568Z');
}

function scout(c: Ctx): void {
  // Rear three-quarter silhouette, helmet, frame pack and slung rifle.
  c.save();
  c.translate(196, 458);
  c.rotate(0.04);
  shape(c, NIGHT, 'M-19 68L-31 48 -29 27Q-22 -3 7 0Q37 2 37 34L43 41 35 45 31 61 25 67 27 77 52 87 66 107 67 147 85 184 77 199 55 199 53 234 -50 234 -55 191 -82 190 -76 126 -59 87Z');
  shape(c, '#355366', 'M-28 35Q-27 1 7 0Q-18 10 -11 34L21 31 37 35 -31 44ZM7 46L31 42 20 63 16 55Z');
  shape(c, '#ffbd77', 'M6 0Q36 -2 37 34L43 41 26 39 30 29Q28 8 6 0ZM36 46L33 62 26 69 28 56Z');
  shape(c, '#bd5f39', 'M-26 65L27 68 36 79 11 87 -31 76 -76 77 -114 65 -137 70 -106 56 -55 65Z');
  shape(c, '#f9a45c', 'M-26 65L24 66 31 71 -15 71 -58 68 -102 59 -117 62 -106 56 -54 64Z');
  shape(c, '#385264', 'M-63 95L-34 80 10 88 21 103 15 180 -62 173 -68 128Z');
  shape(c, '#162f3d', 'M-54 99L-34 84 8 90 16 109 11 128 -55 122ZM-54 127L11 135 8 172 -56 167Z');
  shape(c, '#dfa76a', 'M29 79L52 87 67 108 68 145 77 166 62 150 57 111 49 95Z');
  for (const x of [-48, -9]) line(c, x, 92, x - 4, 169, NIGHT, 6);
  line(c, 38, 136, 93, 8, NIGHT, 7);
  line(c, 39, 143, 74, 58, NIGHT, 16);
  line(c, 88, 19, 96, 1, NIGHT, 10);
  line(c, 78, 45, 80, 41, '#ebad68', 2);
  c.restore();
}

export function drawCover(c: Ctx, title: string, operation: string): void {
  c.save();
  c.fillStyle = NIGHT;
  c.fillRect(0, 0, 720, 1280);
  const sky = c.createLinearGradient(0, 0, 0, 535);
  sky.addColorStop(0, '#0d2432');
  sky.addColorStop(0.43, '#34596c');
  sky.addColorStop(0.73, '#f08d60');
  sky.addColorStop(1, '#ffd187');
  c.fillStyle = sky;
  c.fillRect(0, 0, 720, 550);
  for (let i = 0; i < 80; i++) disc(c, hash(i, 7) * 720, hash(i, 8) * 305, hash(i, 9) * 1.8, '#fffcdd85');
  disc(c, 514, 398, 120, '#ffc58625');
  disc(c, 514, 398, 98, '#ffcb8535');
  disc(c, 514, 398, 77, '#ffe7ad');
  shape(c, '#ffd9ad80', 'M0 344L93 338 149 347 251 353 115 351 0 364ZM720 371L649 370 592 385 486 391 607 391 720 383Z');
  range(c, 486, 102, '#ad7970', 2);
  summit(c);
  range(c, 612, 62, '#1d3949', 7);
  for (let i = 0; i < 90; i++) {
    const x = hash(i, 10) * 720;
    const h = (0.35 + Math.abs(x - 360) / 270) * (22 + hash(i, 2) * 68);
    const y = 701 - Math.abs(x - 360) * 0.19 + 25 * hash(i, 6);
    c.save(); c.translate(x, y); c.scale(h / 90, h / 90);
    shape(c, '#122b39', 'M0 -90L11 -54 5 -57 17 -30 9 -34 23 0H-23L-9 -34 -17 -30 -5 -57 -11 -54Z');
    c.restore();
  }
  scout(c);
  shape(c, NIGHT, 'M0 599L65 624 123 610 213 639 243 637 407 699 544 681 616 644 675 655 720 631V820H0Z');
  shape(c, '#224051', 'M0 612L72 631 125 620 180 642 110 633 63 650ZM402 704L559 677 654 652 587 684 549 703Z');
  // Operation label and wordmark, kept above the skyline in all three scripts.
  c.textBaseline = 'middle'; c.textAlign = 'center';
  c.fillStyle = GOLD; c.font = 'bold 23px system-ui, sans-serif';
  c.letterSpacing = '5px';
  c.fillText(operation.toUpperCase(), 360, 82, 360);
  line(c, 78, 82, 159, 82, GOLD, 2);
  line(c, 561, 82, 642, 82, GOLD, 2);
  c.letterSpacing = '2px';
  c.font = '1000 150px system-ui, sans-serif';
  c.fillStyle = '#122939'; c.fillText(title.toUpperCase(), 360, 205, 620);
  c.fillStyle = PAPER; c.fillText(title.toUpperCase(), 360, 197, 620);
  c.restore();
}
