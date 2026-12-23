"""Choisit la meilleure combinaison de modeles gratuits sur 2025 et la juge sur 2026.
Usage : python3 analyse.py DOSSIER_CACHE  (rempli par collecte.py)"""
import json, sys, pathlib, itertools, random, datetime as dt

D = pathlib.Path(sys.argv[1])
MODELS = ['meteofrance_seamless', 'best_match', 'ecmwf_ifs025', 'icon_seamless', 'ukmo_seamless', 'gfs_seamless']
SHORT = dict(zip(MODELS, ['MF', 'Auto', 'ECMWF', 'ICON', 'UKMO', 'GFS']))
LEADS = [1, 2, 3, 5, 7]
STATIONS = sorted(p.stem[4:] for p in D.glob('obs_*.json'))
NAMES, DATA = {}, {}
for s in STATIONS:
    o = json.loads((D / f'obs_{s}.json').read_text())
    NAMES[s] = o['meta']['nom']
    fc = {m: json.loads((D / f'fc_{s}_{m}.json').read_text())['hourly'] for m in MODELS}
    DATA[s] = (o['obs'], fc, fc[MODELS[0]]['time'])

def mean(x): return sum(x) / len(x) if x else float('nan')
def subsets(ms): return [c for n in range(1, len(ms) + 1) for c in itertools.combinations(ms, n)]

def samples(var, idx, lead):
    """Heures ou l'observation et tous les modeles disponibles a cette echeance existent."""
    key = f'{var}_previous_day{lead}'
    def cover(m):
        v = [x for s in STATIONS for x in DATA[s][1][m].get(key, [])]
        n = len(v)
        return min(sum(x is not None for x in part) / len(part) for part in (v[:n // 2], v[n // 2:])) if n else 0
    ms = [m for m in MODELS if cover(m) > 0.85]
    rows = []
    for s in STATIONS:
        obs, fc, times = DATA[s]
        for i, t in enumerate(times):
            o = obs.get(t)
            if not o or o[idx] is None: continue
            f = [fc[m][key][i] for m in ms]
            if None in f: continue
            rows.append((s, t, o[idx], f))
    return ms, rows

def bootstrap(rows, ea, eb, n=1000):
    """Intervalle a 95 % de l'ecart moyen a-b, en reechantillonnant des jours entiers."""
    day = {}
    for r, a, b in zip(rows, ea, eb):
        c = day.setdefault(r[1][:10], [0.0, 0]); c[0] += a - b; c[1] += 1
    v = list(day.values()); rng = random.Random(1); res = []
    for _ in range(n):
        p = rng.choices(v, k=len(v))
        res.append(sum(x[0] for x in p) / sum(x[1] for x in p))
    res.sort()
    return res[int(.025 * n)], res[int(.975 * n)]

def continuous(var, idx, scale, unit, label):
    print(f'\n## {label} (erreur absolue moyenne, {unit}, test 2026)\n')
    print('| J+ | MF | Auto | Combinaison choisie sur 2025 | son erreur | avec correction de biais | gain sur Auto (IC 95 %) | n |')
    print('|---|---|---|---|---|---|---|---|')
    chosen = {}
    for lead in LEADS:
        ms, rows = samples(var, idx, lead)
        train = [r for r in rows if r[1] < '2026']; test = [r for r in rows if r[1] >= '2026']
        def pred(r, c): return sum(r[3][j] for j in c) / len(c)
        def mae(rs, c): return mean([abs(pred(r, c) - r[2]) * scale for r in rs])
        sc = {c: mae(train, c) for c in subsets(range(len(ms)))}
        best = min(sc.values())
        c = min((c for c in sc if sc[c] <= best * 1.01), key=lambda c: (len(c), sc[c]))  # la plus simple a 1 % pres
        bias = {}
        for r in train: bias.setdefault(r[1][11:13], []).append(pred(r, c) - r[2])
        bias = {h: mean(v) for h, v in bias.items()}
        e_c = [abs(pred(r, c) - r[2]) * scale for r in test]
        e_b = [abs(pred(r, c) - bias[r[1][11:13]] - r[2]) * scale for r in test]
        ia = ms.index('best_match'); e_a = [abs(r[3][ia] - r[2]) * scale for r in test]
        mf = f'{mae(test, (ms.index(MODELS[0]),)):.2f}' if MODELS[0] in ms else '-'
        lo, hi = bootstrap(test, e_a, e_c)
        print(f'| {lead} | {mf} | {mean(e_a):.2f} | {" + ".join(SHORT[ms[j]] for j in c)} | {mean(e_c):.2f} | {mean(e_b):.2f} | {mean(e_a) - mean(e_c):.2f} ({lo:.2f} a {hi:.2f}) | {len(test)} |')
        chosen[lead] = (ms, c, test)
    print(f'\nPar station, J+2 (Auto -> combinaison) :')
    ms, c, test = chosen[2]; ia = ms.index('best_match')
    for s in STATIONS:
        rs = [r for r in test if r[0] == s]
        print(f'- {NAMES[s]} : {mean([abs(r[3][ia]-r[2])*scale for r in rs]):.2f} -> {mean([abs(sum(r[3][j] for j in c)/len(c)-r[2])*scale for r in rs]):.2f}')

def rain():
    print('\n## Jours de pluie (>= 1 mm), test 2026\n')
    print('| J+ | Methode | pluie vue | fausses annonces | score de reussite (CSI) |')
    print('|---|---|---|---|---|')
    for lead in LEADS:
        ms, rows = samples('precipitation', 1, lead)
        days = {}
        for s, t, o, f in rows:
            d = days.setdefault((s, t[:10]), [0, 0.0, [0.0] * len(ms)])
            d[0] += 1; d[1] += o
            for j, x in enumerate(f): d[2][j] += x
        days = [(k[1], d[1] >= 1, d[2]) for k, d in days.items() if d[0] >= 22]
        train = [d for d in days if d[0] < '2026']; test = [d for d in days if d[0] >= '2026']
        def score(rs, c, th):
            h = m = fa = 0
            for _, o, f in rs:
                p = sum(f[j] for j in c) / len(c) >= th
                h += p and o; m += o and not p; fa += p and not o
            return h / (h + m), fa / max(h + fa, 1), h / (h + m + fa)
        c, th = max(itertools.product(subsets(range(len(ms))), [0.5, 1, 1.5, 2, 3]), key=lambda a: score(train, *a)[2])
        lines = [(SHORT[m], (ms.index(m),), 1) for m in (MODELS[0], 'best_match') if m in ms]
        lines.append((f'{" + ".join(SHORT[ms[j]] for j in c)}, seuil {th} mm', c, th))
        for name, cc, t in lines:
            pod, far, csi = score(test, cc, t)
            print(f'| {lead} | {name} | {100*pod:.0f} % | {100*far:.0f} % | {csi:.2f} |')
        # probabilite = part des modeles qui annoncent au moins 1 mm
        bins = {}
        for _, o, f in test:
            k = sum(x >= 1 for x in f); bins.setdefault(k, []).append(o)
        print(f'| {lead} | accord des {len(ms)} modeles : ' + ', '.join(f'{k}->{100*mean(v):.0f}%' for k, v in sorted(bins.items())) + ' | | | |')

print('Stations :', ', '.join(NAMES.values()))
continuous('temperature_2m', 0, 1, 'degres C', 'Temperature')
continuous('wind_speed_10m', 2, 3.6, 'km/h', 'Vent moyen')
rain()
