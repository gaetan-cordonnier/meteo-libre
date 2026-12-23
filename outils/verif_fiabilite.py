import csv,gzip,io,json,urllib.request,datetime as dt
obs={}
URL='https://meteofrance.s3.sbg.io.cloud.ovh.net/data/synchro_ftp/BASE/HOR/H_59_latest-2025-2026.csv.gz'
raw=gzip.decompress(urllib.request.urlopen(URL,timeout=120).read()).decode('utf-8')
for r in csv.DictReader(io.StringIO(raw),delimiter=';'):
    if r['NUM_POSTE'].strip()=='59343001' and r['AAAAMMJJHH']>='2026120700':
        k=dt.datetime.strptime(r['AAAAMMJJHH'],'%Y%m%d%H').strftime('%Y-%m-%dT%H:00')
        obs[k]={v:(float(r[v]) if r[v].strip() else None) for v in ('T','RR1','FF','FXI')}
        lat,lon,name=r['LAT'],r['LON'],r['NOM_USUEL']
last=max(obs)
print(name,lat,lon,'derniere obs',last)
end=(dt.date.fromisoformat(last[:10])-dt.timedelta(days=0 if last[11:13]=='23' else 1))
start=end-dt.timedelta(days=13)
print('periode',start,end)
V={'temperature_2m':'T','precipitation':'RR1','wind_speed_10m':'FF','wind_gusts_10m':'FXI'}
def get(model,leads):
    hv=','.join(v+(f'_previous_day{d}' if d else '') for v in V for d in leads)
    u=f'https://previous-runs-api.open-meteo.com/v1/forecast?latitude={lat}&longitude={lon}&hourly={hv}&models={model}&start_date={start}&end_date={end}&wind_speed_unit=ms'
    return json.load(urllib.request.urlopen(u,timeout=90))['hourly']
sets=[('Météo-France',get('meteofrance_seamless',range(0,5)),range(0,5)),('Choix auto',get('best_match',range(1,8)),range(1,8))]
def mean(x): return sum(x)/len(x) if x else float('nan')
days=[str(start+dt.timedelta(i)) for i in range(14)]
print('modele;J;n;T_mae;T_biais;T_<=2deg%;vent_mae_kmh;raf_mae_kmh;Tmin_mae;Tmax_mae;pluie_jour_ok;pluie_vue/obs;fausses;cumul_prev/obs')
for name_,h,leads in sets:
    for d in leads:
        s=f'_previous_day{d}' if d else ''
        def pairs(v):
            return [(t,h[v+s][i],obs[t][V[v]]) for i,t in enumerate(h['time']) if t in obs and h[v+s][i] is not None and obs[t][V[v]] is not None]
        T=pairs('temperature_2m'); e=[f-o for _,f,o in T]
        w=mean([abs(f-o)*3.6 for _,f,o in pairs('wind_speed_10m')]); g=mean([abs(f-o)*3.6 for _,f,o in pairs('wind_gusts_10m')])
        mn=[];mx=[]
        for day in days:
            p=[(f,o) for t,f,o in T if t[:10]==day]
            if len(p)>=22:
                mn.append(abs(min(a for a,_ in p)-min(b for _,b in p))); mx.append(abs(max(a for a,_ in p)-max(b for _,b in p)))
        R=pairs('precipitation'); ok=hit=wet=fa=n=0; sf=so=0
        for day in days:
            p=[(f,o) for t,f,o in R if t[:10]==day]
            if len(p)<22: continue
            a=sum(x for x,_ in p); b=sum(y for _,y in p); sf+=a; so+=b; n+=1
            fw=a>=1; ow=b>=1; ok+=fw==ow; wet+=ow; hit+=fw and ow; fa+=fw and not ow
        print(f'{name_};J+{d};{len(T)};{mean([abs(x) for x in e]):.1f};{mean(e):+.1f};{100*mean([abs(x)<=2 for x in e]):.0f};{w:.1f};{g:.1f};{mean(mn):.1f};{mean(mx):.1f};{ok}/{n};{hit}/{wet};{fa};{sf:.0f}/{so:.0f}')
# reference naive: meme heure la veille
e=[]
for t,o in obs.items():
    if str(start)<=t[:10]<=str(end):
        p=(dt.datetime.fromisoformat(t)-dt.timedelta(days=1)).strftime('%Y-%m-%dT%H:00')
        if p in obs and o['T'] is not None and obs[p]['T'] is not None: e.append(abs(o['T']-obs[p]['T']))
print(f'reference "comme hier": T_mae {mean(e):.1f}')
