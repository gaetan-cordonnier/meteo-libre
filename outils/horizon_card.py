"""Courbe solaire et lune : portage Python de Horizon Card (HorizonCardGraph.ts, HorizonCard.ts, cardStyles.ts),
commit faed495, https://github.com/rejuvenate/lovelace-horizon-card
MIT License, Copyright (c) 2021 AitorDB, Copyright (c) 2023 rejuvenate/lovelace-horizon-card."""
import math
MOON_RADIUS, SUN_RADIUS, HORIZON_Y = 14, 17, 84
PHASES = [('nouvelle', 'Nouvelle lune'), ('premier-croissant', 'Premier croissant'), ('premier-quartier', 'Premier quartier'),
          ('gibbeuse-croissante', 'Lune gibbeuse croissante'), ('pleine', 'Pleine lune'), ('gibbeuse-decroissante', 'Lune gibbeuse décroissante'),
          ('dernier-quartier', 'Dernier quartier'), ('dernier-croissant', 'Dernier croissant')]

def moon(x, y, fraction, angle, uid, color='hsl(42,47%,82%)', shadow='#5f6b7a'):
    """fraction = part eclairee (0..1) ; angle = orientation du cote eclaire (90 = droite)."""
    r = MOON_RADIUS
    shade = (f'M{x-r},{y}a{r},{r} 0 1,1 {r*2},0a{r},{abs(.5-fraction)*2*r:.2f} 0 1,{1 if fraction > .5 else 0} {-r*2},0Z')
    spot = 'rgba(170,170,170,0.1)' if fraction < .05 else 'rgba(150,120,70,0.16)'
    s, b, h = r / 5, r / 4, r / 3
    spots = ''.join(f'<circle cx="{cx:.2f}" cy="{cy:.2f}" r="{cr:.2f}" fill="{spot}"/>' for cx, cy, cr in
                    [(x-b, y-1.5*b, h), (x+1.5*b, y-2*b, b), (x-b, y+b, b), (x+b*2, y, s)])
    return (f'<defs><filter id="{uid}b" x="-30%" y="-30%" width="160%" height="160%"><feGaussianBlur stdDeviation="{.5-abs(.5-fraction):.3f}"/></filter>'
            f'<mask id="{uid}m" maskUnits="userSpaceOnUse" x="{x-2*r}" y="{y-2*r}" width="{4*r}" height="{4*r}"><path d="{shade}" fill="white" filter="url(#{uid}b)"/></mask></defs>'
            f'<g transform="rotate({angle} {x} {y})"><circle cx="{x}" cy="{y}" r="{r}" fill="{shadow}"/>'
            f'<circle cx="{x}" cy="{y}" r="{r}" fill="{color}" mask="url(#{uid}m)"/></g>{spots}'
            f'<circle cx="{x}" cy="{y}" r="{r}" fill="none" stroke="{shadow}" stroke-width="0.7"/>')

def moon_body(i, uid='m'):
    frac = [0, .25, .5, .75, 1, .75, .5, .25][i]
    return moon(16, 16, frac, 90 if i <= 4 else -90, f'{uid}{i}')

def moon_svg(i, size, uid='m', fraction=None):
    body = moon_body(i, uid) if fraction is None else moon(16, 16, fraction, 90 if i <= 4 else -90, uid)
    return f'<svg width="{size}" height="{size}" viewBox="0 0 32 32" role="img" aria-label="{PHASES[i][1]}" style="flex:none">{body}</svg>'

def _points():
    """Courbe M5,146 C103.334,146 176.666,20 275,20 S446.666,146 545,146, echantillonnee."""
    segs = [((5,146),(103.334,146),(176.666,20),(275,20)), ((275,20),(373.334,20),(446.666,146),(545,146))]
    pts = []
    for p in segs:
        for k in range(401):
            t = k / 400; u = 1 - t
            pts.append(tuple(u*u*u*p[0][j] + 3*u*u*t*p[1][j] + 3*u*t*t*p[2][j] + t*t*t*p[3][j] for j in (0, 1)))
    return pts

def _at(pts, hours_from_noon, scale):
    q = [(x, y * scale) for x, y in pts]
    lengths = [0]
    for a, b in zip(q, q[1:]): lengths.append(lengths[-1] + math.dist(a, b))
    target = lengths[-1] * (.5 + hours_from_noon / 24)
    return next((q[i] for i, l in enumerate(lengths) if l >= target), q[-1])

def graph(sunrise, sunset, noon, now, moon_az, moon_el, fraction, angle, uid, lines='#d7d7d7'):
    """Heures en decimal, angles en degres."""
    pts = _points()
    horizon_in_curve = _at(pts, sunrise - noon, 1)[1] - 20
    scale = 63 / (abs(horizon_in_curve - 63) + 63)
    horizon = _at(pts, sunrise - noon, scale)[1]
    off = HORIZON_Y - horizon
    rx, sx, (x, y) = _at(pts, sunrise - noon, scale)[0], _at(pts, sunset - noon, scale)[0], _at(pts, now - noon, scale)
    curve = f'M5,{146*scale:.2f}C103.334,{146*scale:.2f} 176.666,{20*scale:.2f} 275,{20*scale:.2f}S446.666,{146*scale:.2f} 545,{146*scale:.2f}'
    mx = 5 + MOON_RADIUS + (550 - 2*(MOON_RADIUS + 5)) * moon_az / 360
    k = math.log(abs(moon_el)/2 + 1) / math.log(46)
    my = HORIZON_Y - (HORIZON_Y - MOON_RADIUS) * k * math.copysign(1, moon_el) * scale
    top = min(20*scale + off - SUN_RADIUS, my - MOON_RADIUS) - 2
    bottom = max(146*scale + off, my + MOON_RADIUS) + 2
    return (f'<svg width="100%" viewBox="0 {top:.1f} 550 {bottom-top:.1f}" role="img" aria-label="Position du soleil et de la lune">'
      f'<defs><clipPath id="{uid}up"><path d="{curve}"/></clipPath><clipPath id="{uid}lo"><path d="{curve}V0H0Z"/></clipPath></defs>'
      f'<g stroke="{lines}"><line x1="{rx:.1f}" y1="{top+3:.1f}" x2="{rx:.1f}" y2="72"/><line x1="{sx:.1f}" y1="{top+3:.1f}" x2="{sx:.1f}" y2="72"/></g>'
      f'<g transform="translate(0 {off:.2f})"><path d="{curve}" fill="none" stroke="{lines}"/>'
      f'<path d="M5,{horizon:.2f}H{x:.1f}V150H5Z" clip-path="url(#{uid}lo)" fill="#393b78"/>'
      f'<path d="M{rx:.1f},0H{x:.1f}V{horizon:.2f}H{rx:.1f}Z" clip-path="url(#{uid}up)" fill="#8ebeeb"/>'
      f'<line x1="5" y1="{horizon:.2f}" x2="545" y2="{horizon:.2f}" stroke="{lines}"/>'
      f'<path d="M535 {horizon-5:.2f}L545 {horizon:.2f}L535 {horizon+5:.2f}" stroke="{lines}" fill="none"/>'
      f'<circle cx="{x:.1f}" cy="{y:.2f}" r="{SUN_RADIUS}" fill="hsl(44,93%,67%)"/></g>'
      + moon(round(mx, 1), round(my, 1), fraction, angle, uid + 'moon') + '</svg>')
