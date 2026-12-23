"""Telecharge observations Meteo-France et previsions archivees Open-Meteo.
Usage : python3 collecte.py DOSSIER_CACHE   (reprend ce qui manque)"""
import concurrent.futures, csv, gzip, json, sys, time, urllib.request, urllib.error, pathlib

OUT = pathlib.Path(sys.argv[1]); OUT.mkdir(parents=True, exist_ok=True)
STATIONS = {'59': '59343001', '75': '75114001', '29': '29075001', '67': '67124001', '69': '69029001',
            '33': '33281001', '13': '13054001', '06': '06088001', '31': '31069001', '73': '73054001'}
MODELS = ['meteofrance_seamless', 'best_match', 'ecmwf_ifs025', 'icon_seamless', 'ukmo_seamless', 'gfs_seamless']
LEADS = [1, 2, 3, 5, 7]
VARS = ['temperature_2m', 'precipitation', 'wind_speed_10m']
START, END = '2025-01-01', '2026-12-22'
BASE = 'https://meteofrance.s3.sbg.io.cloud.ovh.net/data/synchro_ftp/BASE/HOR/H_{}_latest-2025-2026.csv.gz'

for dep, poste in STATIONS.items():
    dest = OUT / f'obs_{poste}.json'
    if dest.exists(): continue
    gz = OUT / f'h{dep}.csv.gz'
    if not gz.exists(): urllib.request.urlretrieve(BASE.format(dep), gz)
    obs, meta = {}, None
    for r in csv.DictReader(gzip.open(gz, 'rt', encoding='utf-8'), delimiter=';'):
        if r['NUM_POSTE'].strip() != poste: continue
        h = r['AAAAMMJJHH']
        num = lambda k: float(r[k]) if r[k].strip() else None
        obs[f'{h[:4]}-{h[4:6]}-{h[6:8]}T{h[8:]}:00'] = [num('T'), num('RR1'), num('FF')]
        meta = {'nom': r['NOM_USUEL'], 'lat': r['LAT'], 'lon': r['LON'], 'alt': r['ALTI']}
    dest.write_text(json.dumps({'meta': meta, 'obs': obs}))

hourly = ','.join(f'{v}_previous_day{d}' for v in VARS for d in LEADS)
def prevision(tache):
    poste, model = tache
    meta = json.loads((OUT / f'obs_{poste}.json').read_text())['meta']
    dest = OUT / f'fc_{poste}_{model}.json'
    if dest.exists(): return
    url = ('https://previous-runs-api.open-meteo.com/v1/forecast'
           f"?latitude={meta['lat']}&longitude={meta['lon']}&hourly={hourly}&models={model}"
           f'&start_date={START}&end_date={END}&wind_speed_unit=ms')
    for essai in range(40):
        try:
            data = urllib.request.urlopen(url, timeout=400).read()
            dest.write_bytes(data)
            print('ok', meta['nom'], model, flush=True); break
        except urllib.error.HTTPError as e:
            print('HTTP', e.code, e.read()[:120], flush=True); time.sleep(600 if e.code == 429 else 30)
        except Exception as e:
            print('erreur', e, flush=True); time.sleep(30)

with concurrent.futures.ThreadPoolExecutor(3) as pool:  # 3 en parallele, sous les quotas gratuits
    list(pool.map(prevision, [(p, m) for p in STATIONS.values() for m in MODELS]))
manque = len(STATIONS) * len(MODELS) - len(list(OUT.glob('fc_*.json')))
print('FINI, manquants :', manque)
