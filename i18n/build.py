# Składa słowniki (keys.json + <język>.tsv + meta.json) i wstawia je do index.html jako window.I18N
import json, re, os, sys
D = os.path.dirname(os.path.abspath(__file__))
keys = json.load(open(f'{D}/keys.json', encoding='utf-8'))
meta = json.load(open(f'{D}/meta.json', encoding='utf-8'))
out, bad = {}, []
for lang, m in meta.items():
    f = f'{D}/{lang}.tsv'
    if not os.path.exists(f): continue
    tr = {}
    for line in open(f, encoding='utf-8'):
        line = line.rstrip('\n')
        if not line.strip(): continue
        i, t = line.split('\t', 1); tr[int(i)] = t.replace('⏎', '\n')
    dict_, pats = {}, {}
    for i, k in enumerate(keys):
        if i not in tr: bad.append(f'{lang}: brak {i} {k[:40]}'); continue
        t = tr[i]
        if sorted(re.findall(r'\{\d\}', k)) != sorted(re.findall(r'\{\d\}', t)): bad.append(f'{lang}: {i} placeholdery {k[:40]} -> {t[:40]}')
        (pats if re.search(r'\{\d\}', k) else dict_)[k] = t
    names = dict(m['names']); names.update({k.upper(): v.upper() for k, v in m['names'].items()})
    out[lang] = {'dict': dict_, 'pats': pats, 'names': names, 'to': m['to'], 'roles': m['roles']}
if bad: print('\n'.join(bad)); sys.exit(1)
p = f'{D}/../index.html'; s = open(p, encoding='utf-8').read()
js = 'window.I18N=' + json.dumps(out, ensure_ascii=False, separators=(',', ':')) + ';'
s2 = re.sub(r'<script id="i18n">.*?</script>', lambda _: '<script id="i18n">' + js.replace('</', '<\\/') + '</script>', s, count=1, flags=re.S)
open(p, 'w', encoding='utf-8').write(s2)
print('języki:', ', '.join(out), '· rozmiar', len(js))
