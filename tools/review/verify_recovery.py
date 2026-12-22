#!/usr/bin/env python3
"""Verify Canvas fallback and WebGL recovery using an isolated Chromium profile.

Example: taskset -c 1,3 python verify_recovery.py Sherdil.html --output-dir recovery
Requires Python Playwright and Chromium. The browser profile is synthetic and discarded on exit.
"""
from argparse import ArgumentParser
from datetime import datetime, timedelta, timezone
from hashlib import sha256
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
import json
from pathlib import Path
import re
from threading import Thread
from time import monotonic

from playwright.sync_api import sync_playwright

KEY = 'sher-choti-save-v1'
FIXTURE = {
    'lang': 2, 'sound': False, 'music': False, 'blood': False, 'shake': False,
    'stars': {'1': 2}, 'coins': 137,
    'seen': ['story.intro', 'guide.basic', 'tut.move', 'tut.josh', 'tut.cover', 'tut.red'],
}
INSTRUMENT = """
window.qa = {labels: [], draws: 0, plans: 0, boundary: null, losses: [], restores: 0};
const getContext = HTMLCanvasElement.prototype.getContext;
HTMLCanvasElement.prototype.getContext = function(kind, ...args) {
  if (this.id === 'valley' && kind === 'webgl2' && window.qaUnavailable) return null;
  return getContext.call(this, kind, ...args);
};
for (const name of ['drawArrays', 'drawElements', 'drawArraysInstanced', 'drawElementsInstanced']) {
  const original = WebGL2RenderingContext.prototype[name];
  WebGL2RenderingContext.prototype[name] = function(...args) {
    if (this.canvas.id === 'valley') qa.draws++;
    return original.apply(this, args);
  };
}
document.addEventListener('webglcontextlost', event => {
  if (event.target.id === 'valley') qa.losses.push(event);
}, true);
document.addEventListener('webglcontextrestored', event => {
  if (event.target.id === 'valley') qa.restores++;
}, true);
const fillText = CanvasRenderingContext2D.prototype.fillText;
CanvasRenderingContext2D.prototype.fillText = function(text, ...args) {
  if (this.canvas.id === 'game') {
    qa.labels.push(String(text));
    if (qa.labels.length > 160) qa.labels.splice(0, 80);
  }
  return fillText.call(this, text, ...args);
};
const drawImage = CanvasRenderingContext2D.prototype.drawImage;
CanvasRenderingContext2D.prototype.drawImage = function(source, ...args) {
  if (this.canvas.id === 'game' && source instanceof HTMLCanvasElement && !source.id) qa.plans++;
  return drawImage.call(this, source, ...args);
};
const strokeRect = CanvasRenderingContext2D.prototype.strokeRect;
CanvasRenderingContext2D.prototype.strokeRect = function(x, y, w, h) {
  if (this.canvas.id === 'game' && w === 1400 && h === 1800) qa.boundary = [x, y];
  return strokeRect.call(this, x, y, w, h);
};
"""


def main():
    args = ArgumentParser(description=__doc__)
    args.add_argument('html', type=Path)
    args.add_argument('--output-dir', type=Path, default=Path('recovery-proof'))
    args.add_argument('--chromium', default='/usr/bin/chromium')
    options = args.parse_args()
    body = options.html.read_bytes()
    digest = sha256(body).hexdigest()
    output = options.output_dir
    output.mkdir(parents=True, exist_ok=True)

    class Artifact(BaseHTTPRequestHandler):
        def do_GET(self):
            if self.path.split('?', 1)[0] != '/sherdil.html':
                self.send_error(404)
                return
            self.send_response(200)
            self.send_header('Content-Type', 'text/html; charset=utf-8')
            self.send_header('Content-Length', str(len(body)))
            self.end_headers()
            self.wfile.write(body)

        def log_message(self, *_):
            pass

    with ThreadingHTTPServer(('127.0.0.1', 0), Artifact) as server:
        Thread(target=server.serve_forever, daemon=True).start()
        url = f'http://127.0.0.1:{server.server_port}/sherdil.html?dev=1&screen=home'
        try:
            with sync_playwright() as tool:
                browser = tool.chromium.launch(executable_path=options.chromium,
                    args=['--no-sandbox', '--enable-unsafe-swiftshader', '--use-angle=swiftshader',
                          '--disable-background-networking', '--num-raster-threads=1'])
                try:
                    proof = {'sha256': digest, 'recovery': verify(browser, url, output),
                             'unavailable': verify(browser, url, output, unavailable=True)}
                finally:
                    browser.close()
        finally:
            server.shutdown()
    assert sha256(options.html.read_bytes()).hexdigest() == digest, 'Artifact changed during verification'
    (output / 'receipt.json').write_text(json.dumps(proof, indent=2) + '\n')
    print(f'PASS {digest}', flush=True)


def verify(browser, url, output, unavailable=False):
    context = browser.new_context(viewport={'width': 360, 'height': 640},
        device_scale_factor=1, is_mobile=True, has_touch=True, reduced_motion='reduce')
    page = context.new_page()
    errors = []
    page.on('pageerror', lambda error: errors.append(str(error)))
    context.route('**/*', lambda route: route.continue_() if route.request.url == url else route.abort())
    instant = datetime(2026, 12, 22, 6, tzinfo=timezone.utc)
    page.clock.install(time=instant)
    page.clock.pause_at(instant + timedelta(minutes=2))
    fixture = json.dumps(json.dumps(FIXTURE))
    page.add_init_script(
        f'window.qaUnavailable={str(unavailable).lower()};'
        f'if (!localStorage.getItem("{KEY}")) localStorage.setItem("{KEY}", {fixture});' + INSTRUMENT)
    page.goto(url, wait_until='load', timeout=90000)
    context.set_offline(True)
    receipt = {}
    prefix = 'unavailable-' if unavailable else ''

    def advance(ms=580):
        page.clock.fast_forward(30)
        page.clock.fast_forward(ms - 30)

    def tap(x, y):
        page.evaluate('qa.labels = []')
        page.touchscreen.tap(x / 2, y / 2)
        advance()

    def await_state(js, message):
        end = monotonic() + 40
        while monotonic() < end:
            if errors:
                raise AssertionError(errors)
            if page.evaluate(js):
                return
            advance(50)
            page.wait_for_timeout(40)
        raise AssertionError(f'{message}: {snapshot()}')

    def snapshot():
        state = page.evaluate("""() => ({
          labels: qa.labels.slice(-48), draws: qa.draws, plans: qa.plans, boundary: qa.boundary,
          losses: qa.losses.map(event => event.defaultPrevented), restores: qa.restores
        })""")
        clocks = [s for s in state['labels'] if re.fullmatch(r'\d+:\d{2}', s)]
        state['seconds'] = sum(int(part) * scale for part, scale in
                               zip(clocks[-1].split(':'), (60, 1))) if clocks else None
        return state

    def frame(name):
        state = snapshot()
        page.screenshot(path=output / f'{prefix}{name}.png', timeout=90000)
        assert not errors, errors
        receipt[name] = {key: value for key, value in state.items() if key != 'labels'}
        print(prefix + name, receipt[name], flush=True)
        return state

    def lose(count):
        page.evaluate("""() => {
          const gl = document.querySelector('#valley').getContext('webgl2');
          if (!gl || gl.isContextLost()) throw Error('Expected an active valley context');
          const ext = gl.getExtension('WEBGL_lose_context');
          if (!ext) throw Error('WEBGL_lose_context is unavailable');
          qa.extension = ext;
          ext.loseContext();
        }""")
        await_state(f'qa.losses.length === {count} && qa.losses.at(-1).defaultPrevented',
                    'Context loss was not handled')

    def restore(count, baseline):
        page.evaluate('qa.extension.restoreContext()')
        await_state(f'qa.restores === {count} && qa.draws > {baseline}', 'WebGL did not resume drawing')

    def save():
        return page.evaluate(f'JSON.parse(localStorage.getItem("{KEY}"))')

    try:
        await_state("qa.labels.includes('Missions')", 'Home did not load')
        advance()
        tap(280, 666)
        await_state("qa.labels.includes('Part 1: Sher Choti') && qa.labels.includes('20')", 'Missions board did not load')
        advance()
        tap(188, 160)
        await_state("qa.labels.includes('Play') && qa.labels.includes('Save the Post')", 'Briefing did not load')
        if unavailable:
            fallback = frame('brief-fallback')
            assert fallback['draws'] == 0 and fallback['plans'] > 0
        else:
            await_state('qa.draws > 0', 'No WebGL briefing render')
            before = frame('brief-webgl')
            lose(1)
            await_state(f'qa.plans > {before["plans"]}', 'Briefing did not draw its fallback map')
            fallback = frame('brief-lost')
            assert fallback['draws'] == before['draws'] and 'Play' in fallback['labels']
            restore(1, fallback['draws'])
            frame('brief-restored')

        # Start from the same briefing and confirm the current field's renderer.
        checkpoint = snapshot()['draws']
        page.evaluate('qa.boundary = null')
        tap(498, 1176)
        if unavailable:
            await_state('qa.boundary !== null', 'No tactical field with unavailable WebGL')
        else:
            await_state(f'qa.draws > {checkpoint} && qa.labels.includes("100 / 100")', 'No 3D field')
            live = frame('field-webgl')
            lose(2)
            await_state('qa.boundary !== null', 'Active play did not fall back to Canvas')
            assert snapshot()['draws'] == live['draws']
        stopped = frame('field-fallback')
        assert stopped['seconds'] is not None and stopped['boundary'] is not None
        page.keyboard.down('d')
        page.clock.run_for(1250)
        page.keyboard.up('d')
        moved = frame('field-moved')
        assert moved['boundary'][0] < stopped['boundary'][0] - 5, 'Keyboard movement failed in fallback'
        assert 0 < moved['seconds'] < stopped['seconds'], 'Mission countdown stalled in fallback'

        tap(649, 59)
        await_state("qa.labels.includes('Resume')", 'Touch pause failed in fallback')
        paused = frame('field-paused')
        page.clock.run_for(300)
        assert snapshot()['boundary'] == paused['boundary'], 'Paused field moved'
        assert snapshot()['seconds'] == paused['seconds'], 'Paused countdown changed'
        page.keyboard.press('p')
        advance()
        # Resume follows a real three-second countdown. Finish it while the
        # context is still unavailable so restoration is tested during play.
        page.clock.fast_forward(3700)
        advance()
        page.clock.run_for(1250)
        resumed = frame('field-resumed-canvas')
        assert 0 < resumed['seconds'] < paused['seconds'], 'Canvas play did not resume'
        profile = save()
        assert profile['stars']['1'] == FIXTURE['stars']['1'] and profile['coins'] == FIXTURE['coins']
        if unavailable:
            assert resumed['draws'] == 0
        else:
            restore(2, resumed['draws'])
            restored = snapshot()
            for _ in range(10):
                advance(165)
                if snapshot()['seconds'] < resumed['seconds']:
                    break
            recovered = frame('field-restored')
            assert recovered['draws'] > restored['draws'], 'Recovered field did not continue drawing'
            assert 0 < recovered['seconds'] < resumed['seconds'], 'Recovered run clock stalled or reset'
            assert save() == profile, 'Recovery changed the stored fixture profile'
        receipt['preserved_profile'] = {key: profile[key] for key in ('stars', 'coins')}
        assert not errors, errors
        return receipt
    finally:
        context.close()


if __name__ == '__main__':
    main()
