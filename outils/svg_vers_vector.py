"""Convertit les icones SVG des maquettes en VectorDrawable. Usage : python3 svg_vers_vector.py"""
import pathlib, re, xml.etree.ElementTree as ET
ROOT = pathlib.Path(__file__).resolve().parent.parent
OUT = ROOT / 'app/src/main/res/drawable'
NS = '{http://www.w3.org/2000/svg}'

def n(v): return f'{float(v):g}'

def chemin(e):
    tag = e.tag.removeprefix(NS)
    if tag == 'path': return e.get('d')
    if tag == 'circle':
        x, y, r = (float(e.get(k)) for k in ('cx', 'cy', 'r'))
        return f'M{n(x-r)} {n(y)}a{n(r)} {n(r)} 0 1 0 {n(2*r)} 0a{n(r)} {n(r)} 0 1 0 {n(-2*r)} 0z'
    x, y, w, h, r = (float(e.get(k, 0)) for k in ('x', 'y', 'width', 'height', 'rx'))
    a = f'a{n(r)} {n(r)} 0 0 1 '
    return (f'M{n(x+r)} {n(y)}h{n(w-2*r)}{a}{n(r)} {n(r)}v{n(h-2*r)}{a}{n(-r)} {n(r)}'
            f'h{n(2*r-w)}{a}{n(-r)} {n(-r)}v{n(2*r-h)}{a}{n(r)} {n(-r)}z')

def groupe(transform):
    """Ordre SVG "translate(..) scale(..)" et rotation autour d'un point : identiques a <group>."""
    a = {}
    for nom, args in re.findall(r'(\w+)\(([^)]*)\)', transform):
        v = [float(x) for x in re.split(r'[ ,]+', args.strip())]
        if nom == 'translate': a.update(translateX=v[0], translateY=v[1] if len(v) > 1 else 0)
        elif nom == 'scale': a.update(scaleX=v[0], scaleY=v[-1])
        elif nom == 'rotate':
            if v[0]: a.update(rotation=v[0], pivotX=v[1], pivotY=v[2])
        else: raise ValueError(nom)
    return a

def convertir(e, herite, retrait):
    style = {**herite, **{k: e.get(k) for k in ('fill', 'stroke', 'stroke-width', 'stroke-linecap') if e.get(k)}}
    tag = e.tag.removeprefix(NS)
    if tag == 'title': return []
    if tag in ('svg', 'g'): lignes = [l for f in e for l in convertir(f, style, retrait)]
    else:
        attrs = [f'android:pathData="{chemin(e)}"']
        if style.get('fill', 'none') != 'none': attrs.append(f'android:fillColor="{style["fill"]}"')
        if style.get('stroke'):
            attrs += [f'android:strokeColor="{style["stroke"]}"', f'android:strokeWidth="{style.get("stroke-width", "1")}"',
                      f'android:strokeLineCap="{style.get("stroke-linecap", "butt")}"']
        lignes = [f'{retrait}<path {" ".join(attrs)} />']
    g = groupe(e.get('transform', ''))
    if g:
        attrs = ' '.join(f'android:{k}="{n(v)}"' for k, v in g.items())
        lignes = [f'{retrait}<group {attrs}>', *['    ' + l for l in lignes], f'{retrait}</group>']
    return lignes

OUT.mkdir(parents=True, exist_ok=True)
for svg in sorted((ROOT / 'maquettes/icones').glob('*.svg')):
    if svg.name.startswith('lune-'): continue
    corps = convertir(ET.parse(svg).getroot(), {'fill': '#000000'}, '    ')
    (OUT / f'ic_meteo_{svg.stem.replace("-", "_")}.xml').write_text('\n'.join([
        '<vector xmlns:android="http://schemas.android.com/apk/res/android"',
        '    android:width="48dp" android:height="48dp" android:viewportWidth="48" android:viewportHeight="48">',
        *corps, '</vector>', '']))
