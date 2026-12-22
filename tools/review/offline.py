"""Exercise the shipped game with a blank Chromium profile and no network."""
from hashlib import sha256
import json
from pathlib import Path
from shutil import which
import sys

from playwright.sync_api import sync_playwright


SAVE = 'sher-choti-save-v1'
URL = 'https://sherdil.invalid/play'
# Script time and the one game session salt for the recorded input trace.
# The game bundle, the simulation and the browser's save API are unmodified.
INIT = """
let ms = 100;
const frames = [];
window.labels = [];
performance.now = () => ms;
window.requestAnimationFrame = f => frames.push(f);
const entropy = crypto.getRandomValues.bind(crypto);
crypto.getRandomValues = words => {
  if (!(words instanceof Uint32Array) || words.length !== 1) return entropy(words);
  crypto.getRandomValues = entropy;
  return words.fill(1999);
};
const write = CanvasRenderingContext2D.prototype.fillText;
CanvasRenderingContext2D.prototype.fillText = function(text,...args) {
  if (this.canvas.id === 'game') labels.push(text);
  return write.call(this,text,...args);
};
window.step = dt => {
  ms += dt;
  if (frames.length) labels.length = 0;
  frames.splice(0).forEach(cb => cb(ms));
  return labels;
};
window.playKeys = keys => {
  for (const chord of keys) {
    for (const key of chord) dispatchEvent(new KeyboardEvent('keydown',{key}));
    step(100);
    for (const key of chord) dispatchEvent(new KeyboardEvent('keyup',{key}));
  }
  return labels;
};
"""


def run(html, output):
    output.mkdir(parents=True, exist_ok=True)
    content = html.read_bytes()
    blocked, errors, served = [], [], []

    def local_only(route):
        request = route.request
        if request.url == URL and request.resource_type == 'document':
            served.append(URL)
            route.fulfill(body=content, content_type='text/html; charset=utf-8')
        else:
            blocked.append(request.url)
            route.abort()

    with sync_playwright() as engine:
        browser = engine.chromium.launch(executable_path=which('chromium'), args=['--disable-webgl'])
        context = browser.new_context(viewport={'width': 360, 'height': 640}, has_touch=True,
                                      service_workers='block', offline=True, reduced_motion='reduce')
        context.route('**/*', local_only)
        context.add_init_script(INIT)

        def launch():
            page = context.new_page()
            page.on('pageerror', lambda e: errors.append(str(e)))
            page.goto(URL)
            assert not page.evaluate('navigator.onLine')
            assert page.evaluate("document.createElement('canvas').getContext('webgl2')===null")
            return page

        p = launch()

        def advance(dt):
            return p.evaluate('dt => step(dt)', dt)

        def tap(x, y, dt=400):
            p.touchscreen.tap(x, y)
            return advance(dt)

        def capture(name):
            p.screenshot(path=str(output / (name + '.png')))

        def read_save():
            return p.evaluate('k => JSON.parse(localStorage.getItem(k))', SAVE)

        def title():
            advance(0)
            advance(3100)
            return tap(160, 583, 20)

        initial = read_save()
        assert initial is None or not (initial.get('stars') or initial.get('totals', {}).get('runs')), initial
        a = title()
        for _ in range(2):
            if 'Play' in a:
                break
            a = tap(65, 574)
        assert 'Play' in a, a
        a = tap(80, 508)
        assert '1 / 6' in a, a
        for _ in range(6):
            a = tap(175, 552)
        assert 'Missions' in a, a
        advance(150)
        assert 'Save the Post' in tap(140, 333)
        assert 'Play' in tap(94, 80)
        a = tap(249, 588)
        assert '100 / 100' in a, a
        print('Started with empty progress', a[:10], flush=True)
        capture('start')
        moves, choices = [], 0
        trace = Path(__file__).with_name('m1-keys.json')
        for key in json.loads(trace.read_text()):
            if key != '1':
                moves.append(key)
                continue
            a = p.evaluate('keys => playKeys(keys)', moves)
            moves.clear()
            # The level-up ring consumes 300 ms while gameplay remains frozen.
            a = advance(300)
            assert 'Choose one power' in a, (choices, a)
            advance(210)
            tap(133, 248, 120)
            choices += 1
        p.evaluate('keys => playKeys(keys)', moves)
        result = read_save()
        print('Result', choices, result.get('totals'), result.get('best'), flush=True)
        assert choices == 11 and result['totals']['runs'] == 1
        assert result['stars']['1'] == 3 and result['best']['1']['kills'] == 397, result
        a = advance(100)
        print('Awards', a[-12:], flush=True)
        for _ in range(5):
            if 'OK' not in a:
                break
            a = tap(183, 445)
        for _ in range(4):
            a = advance(500)
        print('Summary', a[-16:], flush=True)
        assert 'Mission Complete!' in a and 'Unlocked: LMG' in a and '399' in a, a
        capture('result')
        p.close()
        p = launch()
        assert 'Play' in title()
        a = tap(80, 508)
        assert 'Missions' in a, a
        advance(150)
        assert 'Save the Post' in tap(140, 333)
        a = tap(94, 80)
        print('Reopened', a, flush=True)
        saved = read_save()
        for field in ['totals', 'stars', 'best', 'coins']:
            assert saved[field] == result[field], field
        assert '★★★' in a and 'Most kills 397' in a and 'Reward already earned' in a
        capture('reopened')
        assert len(served) == 2 and not blocked and not errors, (served, blocked, errors)
        receipt = dict(sha256=sha256(content).hexdigest(), browser=browser.version,
                       renderer='overhead', local_documents=len(served), external_requests=blocked,
                       page_errors=errors, runs=saved['totals']['runs'], stars=saved['stars']['1'],
                       kills=saved['best']['1']['kills'], coins=saved['coins'], upgrades=choices, seconds=saved['best']['1']['seconds'])
        (output / 'receipt.json').write_text(json.dumps(receipt, indent=2) + '\n')
        print(receipt, flush=True)
        browser.close()


if __name__ == '__main__':
    if len(sys.argv) != 3:
        raise SystemExit('Usage  python offline.py path/to/sherdil.html output-directory')
    run(Path(sys.argv[1]), Path(sys.argv[2]))
