# Wyciąga teksty do tłumaczenia: literały JS ('…', "…", `…${x}…`) i tekst HTML; ${…} → {0},{1}…
import re, json, sys
src = open(sys.argv[1], encoding='utf-8').read()
src = re.sub(r'<script>window\.MIXDATA=.*?</script>', '', src, flags=re.S)
src = re.sub(r'<style id="fonts">.*?</style>', '', src, flags=re.S)
src = re.sub(r'<script id="i18n">.*?</script>', '', src, flags=re.S)
i0 = src.rfind('<script>'); html, js = src[:i0], src[i0:]
out = []
def scan(s, i, q):
    """s[i] is after opening quote q; returns (parts, exprs, end)"""
    buf, exprs = '', []
    while i < len(s):
        c = s[i]
        if c == '\\': buf += s[i:i+2]; i += 2; continue
        if c == q: return buf, exprs, i + 1
        if q == '`' and s.startswith('${', i):
            j, depth = i + 2, 1
            while depth:
                ch = s[j]
                if ch in '\'"`':
                    b2, e2, j = scan(s, j + 1, ch); exprs.append(('lit', b2, e2, ch)); continue
                if ch == '{': depth += 1
                elif ch == '}': depth -= 1
                j += 1
            buf += '\x00'; i = j; continue
        if q != '`' and c == '\n': return buf, exprs, i
        buf += c; i += 1
    return buf, exprs, i
lits = []
def walk(s):
    i = 0
    while i < len(s):
        c = s[i]
        if s.startswith('//', i) and (i == 0 or s[i-1] not in ':\\'):
            i = s.find('\n', i); i = len(s) if i < 0 else i; continue
        if s.startswith('/*', i): i = s.find('*/', i) + 2; continue
        if c in '\'"`':
            b, e, i = scan(s, i + 1, c); lits.append((b, c))
            def rec(ex):
                for kind, b2, e2, q2 in ex: lits.append((b2, q2)); rec(e2)
            rec(e); continue
        i += 1
walk(js)
CODE = re.compile(r'(px|rgba?\(|#[0-9a-f]{3}|\.js|=>|\bfunction\b|data-|class=|style=|^[\w.-]+$|^[\w-]+:|^\s*[\[{(]|siatk-|https?:|\.png|var\(|translate)', re.I)
def has_words(t): return re.search(r'[A-Za-zÀ-ž]{2,}', t)
keys = set()
for b, q in lits:
    for frag in re.split(r'<[^>]*>', b):
        if '\x00' in frag and '<' in b and not re.search(r'[A-Za-zÀ-ž]{3,}', frag.replace('\x00', '')): continue
        n = [0]
        def sub(m): r = '{%d}' % n[0]; n[0] += 1; return r
        t = re.sub('\x00', sub, frag).strip()
        t = t.replace("\\'", "'").replace('\\"', '"').replace('\\n', '\n')
        if not has_words(re.sub(r'\{\d\}', '', t)): continue
        if CODE.search(t) and not re.search(r'[ąćęłńóśźż]', t) and ' ' not in t: continue
        if re.search(r'[;{}=]', re.sub(r'\{\d\}', '', t)) and not re.search(r'[ąćęłńóśźż]', t): continue
        keys.add(t)
for frag in re.findall(r'>([^<>]+)<', re.sub(r'<script.*?</script>|<style.*?</style>', '', html, flags=re.S)):
    t = frag.strip()
    if has_words(t): keys.add(t)
for a in re.findall(r'(?:placeholder|title|aria-label)="([^"]+)"', html):
    if has_words(a): keys.add(a.replace('&#10;', '\n'))
json.dump(sorted(keys), open(sys.argv[2], 'w'), ensure_ascii=False, indent=0)
print(len(keys), sum(len(k) for k in keys))
