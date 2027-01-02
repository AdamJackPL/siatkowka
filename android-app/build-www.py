#!/usr/bin/env python3
"""Buduje folder www/ dla aplikacji z ../index.html (wersji przeglądarkowej):
biblioteka 3D i czcionki lokalnie (gra działa bez internetu) + obsługa przycisku Wstecz."""
import os, re, shutil
H = os.path.dirname(os.path.abspath(__file__))
SRC = os.path.join(H, '..', 'index.html')
W = os.path.join(H, 'www')
NM = os.path.join(H, 'node_modules')
os.makedirs(os.path.join(W, 'lib'), exist_ok=True)
os.makedirs(os.path.join(W, 'fonts'), exist_ok=True)
shutil.copy(os.path.join(NM, 'three', 'build', 'three.min.js'), os.path.join(W, 'lib', 'three.min.js'))
shutil.copy(os.path.join(NM, 'peerjs', 'dist', 'peerjs.min.js'), os.path.join(W, 'lib', 'peerjs.min.js'))
LATIN = 'U+0000-00FF,U+0131,U+0152-0153,U+02BB-02BC,U+02C6,U+02DA,U+02DC,U+0304,U+0308,U+0329,U+2000-206F,U+20AC,U+2122,U+2191,U+2193,U+2212,U+2215,U+FEFF,U+FFFD'
EXT = 'U+0100-02BA,U+02BD-02C5,U+02C7-02CC,U+02CE-02D7,U+02DD-02FF,U+0304,U+0308,U+0329,U+1D00-1DBF,U+1E00-1E9F,U+1EF2-1EFF,U+2020,U+20A0-20AB,U+20AD-20C0,U+2113,U+2C60-2C7F,U+A720-A7FF'
css = []
for fam, pkg, slug, weights in [('Lilita One', 'lilita-one', 'lilita-one', [400]), ('Nunito', 'nunito', 'nunito', [600, 800])]:
    for wgt in weights:
        for sub, rng in [('latin', LATIN), ('latin-ext', EXT)]:
            fn = f'{slug}-{sub}-{wgt}-normal.woff2'
            shutil.copy(os.path.join(NM, '@fontsource', pkg, 'files', fn), os.path.join(W, 'fonts', fn))
            css.append(f"@font-face{{font-family:'{fam}';font-style:normal;font-display:swap;font-weight:{wgt};src:url(fonts/{fn}) format('woff2');unicode-range:{rng}}}")
open(os.path.join(W, 'fonts.css'), 'w').write('\n'.join(css) + '\n')

s = open(SRC, encoding='utf-8').read()
s = re.sub(r'<meta name="claude:search"[^>]*>\n?', '', s)
s = s.replace('<link rel="preconnect" href="https://fonts.googleapis.com">\n', '')
s = re.sub(r'<link href="https://fonts\.googleapis\.com/[^"]*" rel="stylesheet">', '<link href="fonts.css" rel="stylesheet">', s)
s = s.replace('https://cdnjs.cloudflare.com/ajax/libs/three.js/r128/three.min.js', 'lib/three.min.js')
s = s.replace('https://cdn.jsdelivr.net/npm/peerjs@1.5.5/dist/peerjs.min.js', 'lib/peerjs.min.js')
assert 'googleapis' not in s and 'cdnjs' not in s and 'jsdelivr' not in s, 'zostały odnośniki do internetu'
ANDROID = """<script>
// Android: przycisk Wstecz — w menu zamyka aplikację, w grze pauzuje / wznawia
(function () {
  const App = window.Capacitor && window.Capacitor.Plugins && window.Capacitor.Plugins.App;
  if (!App) return;
  const vis = id => { const e = document.getElementById(id); return e && !e.hidden; };
  App.addListener('backButton', () => {
    if (vis('subs')) document.getElementById('subsOk').click();
    else if (vis('stats')) document.getElementById('statsBack').click();
    else if (vis('settings')) document.getElementById('setBack').click();
    else if (vis('help')) document.getElementById('helpBack').click();
    else if (vis('setup')) document.getElementById('setupBack').click();
    else if (vis('teams')) document.getElementById('edBack').click();
    else if (vis('net')) document.getElementById('netBack').click();
    else if (vis('hub')) document.getElementById('hubMenu').click();
    else if (vis('over')) document.getElementById('toMenu2').click();
    else if (vis('pause')) document.getElementById('resume').click();
    else if (vis('menu')) App.exitApp();
    else dispatchEvent(new KeyboardEvent('keydown', {key: 'Escape'}));
  });
})();
</script>
</body>"""
assert s.count('</body>') == 1
# PRÓBA nowego modelu zawodnika (tylko APK TEST, zmienna GLB=1): model .glb + wczytywanie i przeniesienie ruchu
GP = os.path.join(W, 'glb-proba')
if os.environ.get('GLB') == '1':
    os.makedirs(GP, exist_ok=True)
    for f in ['zawodnik-lekki.glb', 'zawodniczka-lekka.glb', 'zawodnik-edytor.glb', 'zawodniczka-edytor.glb', 'wyglad.js', 'glb-proba.js', 'obsluga-m.glb', 'obsluga-k.glb', 'obsluga.js', 'obsluga-gra.js', 'kibice.js', 'siatka.js', 'pilka.js', 'radosc-gra.js']: shutil.copy(os.path.join(H, 'glb-proba', f), os.path.join(GP, f))
    shutil.copy(os.path.join(NM, 'three', 'examples', 'js', 'loaders', 'GLTFLoader.js'), os.path.join(W, 'lib', 'GLTFLoader.js'))
    shutil.copy(os.path.join(NM, 'three', 'examples', 'js', 'utils', 'SkeletonUtils.js'), os.path.join(W, 'lib', 'SkeletonUtils.js'))
    ANDROID = '<script src="lib/GLTFLoader.js"></script><script src="lib/SkeletonUtils.js"></script><script src="glb-proba/wyglad.js"></script><script src="glb-proba/obsluga.js"></script><script src="glb-proba/radosc-gra.js"></script><script src="glb-proba/glb-proba.js"></script>\n' + ANDROID
    s = s.replace('<script src="lib/three.min.js"></script>', '<script src="lib/three.min.js"></script><script src="glb-proba/kibice.js"></script><script src="glb-proba/siatka.js"></script><script src="glb-proba/pilka.js"></script>', 1) # kibice przed kodem gry (trybuny budują się od razu)
    # obsługa meczu: kod wklejony w kod gry przed benchTick (gra jest w bloku – jej zmienne nie są globalne)
    og = open(os.path.join(H, 'glb-proba', 'obsluga-gra.js'), encoding='utf-8').read() + '\nwindow.__OBS = OBS; window.__MV = () => MV;\n'
    assert s.count('function benchTick(dt) {') == 1
    s = s.replace('function benchTick(dt) {', og + 'function benchTick(dt) {', 1)
    print('PRÓBA: nowy model zawodnika dołączony')
else:
    shutil.rmtree(GP, ignore_errors=True)
    for f in ['GLTFLoader.js', 'SkeletonUtils.js']:
        if os.path.exists(os.path.join(W, 'lib', f)): os.remove(os.path.join(W, 'lib', f))
s = s.replace('</body>', ANDROID)
open(os.path.join(W, 'index.html'), 'w', encoding='utf-8').write(s)
print('www/ gotowe:', os.path.getsize(os.path.join(W, 'index.html')) // 1024, 'KB')
