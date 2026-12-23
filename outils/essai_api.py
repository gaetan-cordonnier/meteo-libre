"""Essaie chaque cle sur chaque API Meteo-France et enregistre les reponses, sans jamais afficher de cle.
Usage : python3 essai_api.py DOSSIER_SORTIE   (cles dans ~/.config/meteolibre/cle_NOM)"""
import pathlib, sys, urllib.request, urllib.error
OUT = pathlib.Path(sys.argv[1]); OUT.mkdir(parents=True, exist_ok=True)
BASE = 'https://public-api.meteofrance.fr/public/'
APIS = {'vigilance': 'DPVigilance/v1/cartevigilance/encours',
        'forets': 'DPMeteoForets/v1/carte/encours',
        'avalanche': 'DPBRA/v1/liste-massifs'}
cles = {p.name[4:]: p.read_text().strip() for p in pathlib.Path('~/.config/meteolibre').expanduser().glob('cle_*')}
print('cles differentes :', len(set(cles.values())), 'sur', len(cles))
for api, chemin in APIS.items():
    for nom, cle in cles.items():
        try:
            r = urllib.request.urlopen(urllib.request.Request(BASE + chemin, headers={'apikey': cle, 'accept': '*/*'}), timeout=60)
            corps = r.read(); statut, type_ = r.status, r.headers.get('content-type')
            (OUT / f'{api}.bin').write_bytes(corps)
        except urllib.error.HTTPError as e:
            corps = e.read(); statut, type_ = e.code, e.headers.get('content-type')
        print(f'API {api:10} cle {nom:10} HTTP {statut} {type_} {len(corps)} o', '' if statut == 200 else corps[:160])
