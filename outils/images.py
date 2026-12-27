#!/usr/bin/env python3
"""Vérifie que chaque volet a une image, comme le fait l'appli (API de Wikipédia).
Usage : python3 outils/images.py [n° du premier trio]. Il faut un accès à en.wikipedia.org."""
import json, sys, time, urllib.error, urllib.parse, urllib.request
D = json.load(open('assets/trios.json', encoding='utf-8'))
debut = int(sys.argv[1]) if len(sys.argv) > 1 else 1
besoin = {}
for n, t in enumerate(D, 1):
    if n < debut: continue
    for k in 'mph':
        for c in ('w', 'tw') if k == 'p' else ('w',):
            v = t[k].get(c)
            if v: besoin.setdefault(v, []).append(f"n° {n} {t[k]['n']} ({c})")
            else: print(f"VIDE     n° {n} {t[k]['n']} ({c})")
titres, trouve = list(besoin), {}
for i in range(0, len(titres), 40):
    q = urllib.parse.urlencode(dict(action='query', format='json', formatversion=2, redirects=1, prop='pageimages',
        piprop='thumbnail|original', pithumbsize=960, pilimit=50, titles='|'.join(titres[i:i+40])))
    r = urllib.request.Request('https://en.wikipedia.org/w/api.php?' + q, headers={'User-Agent': 'Triptyk/1.0 (github.com/anthonymondon-hub/triptyk)'})
    for essai in range(5):
        try: j = json.load(urllib.request.urlopen(r, timeout=30))['query']; break
        except urllib.error.HTTPError as e:
            if e.code != 429 or essai == 4: raise
            a = e.headers.get('Retry-After', '')
            time.sleep(min(int(a) if a.isdigit() else 30, 100))
    time.sleep(2)
    b = {x['from']: x['to'] for c in ('normalized', 'redirects') for x in j.get(c, [])}
    pages = {p['title']: (p.get('thumbnail') or p.get('original') or {}).get('source') for p in j['pages']}
    for t in titres[i:i+40]:
        f = t
        while f in b: f = b[f]
        trouve[t] = pages.get(f)
manque = [t for t in titres if not trouve.get(t)]
for t in manque: print('SANS IMAGE', t, '←', ', '.join(besoin[t]))
print(len(titres) - len(manque), 'images trouvées sur', len(titres))
sys.exit(bool(manque))
