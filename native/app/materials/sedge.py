"""Two 128×256 coverage fields. Bent sedges and alpine flower stems, tip at v=0."""
from math import cos, hypot, pi, sin
from pathlib import Path
from random import Random


def sedge():
    uniform = Random(1627).uniform
    pixels = bytearray(256 * 256)

    def dab(x, y, r, value, start=0):
        for j in range(max(0, int(y-r)), min(256, int(y+r)+2)):
            for i in range(max(start+2, int(x-r)), min(start+126, int(x+r)+2)):
                distance = hypot(x-i, (y-j)*.34)
                if distance <= r:
                    at = j*256 + i
                    pixels[at] = max(pixels[at], round(value*min(1.0, 2.5*(r-distance))))

    def blade(start, root, h, bow, width, intensity):
        for k in range(round(h)+1):
            t = k/h
            x = root + bow*t*(.18+.82*t)
            r = .43 + width*(1-t**2)
            dab(x, 255-k, r, intensity, start)
        return root+bow, 255-h

    for start in (0,128):
        for i in range(46 if start == 0 else 32):
            x = uniform(21,107)
            reach = uniform(64,250) if start == 0 else uniform(50,113)
            height = reach * (1 - abs(x-64)/140)
            blade(start, start+x, height, uniform(-18,22) + (x-64)*.46, uniform(.40,1.03), uniform(140,244))
    for x, h, dx in ((156,156,-9),(166,196,-5),(174,137,4),(186,222,12),(198,158,13),(212,187,18),(215,135,19)):
        top, y = blade(128, x, h, dx, .73, 214)
        for i in range(6):
            t = 2*pi*i/6
            for j in range(5):
                dab(top+j*cos(t), y+2.5*j*sin(t), 2.12, 246, 128)
        dab(top,y,1.6,255,128)
    return pixels


if __name__ == "__main__":
    mask = sedge()
    assert len(mask) == 65536 and all(mask[i] == 0 for i in range(0,65536,128))
    (Path(__file__).resolve().parents[1] / "src/main/assets/materials/sedge.r8").write_bytes(mask)
