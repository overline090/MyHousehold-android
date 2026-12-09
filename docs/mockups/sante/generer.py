"""Maquettes : le plugin Santé — boire, poids, sport (style C6).

    python3 docs/mockups/sante/generer.py && SOURCE=docs/mockups/sante node docs/mockups/c6/rendre.js
"""
import sys
from pathlib import Path

ICI = Path(__file__).parent
sys.path.insert(0, str(ICI.parent / 'c6'))
import generer as c6  # noqa: E402
from generer import I, ic  # noqa: E402

I['goutte'] = '<path d="M12 3s6 6.5 6 11a6 6 0 0 1-12 0c0-4.5 6-11 6-11z"/>'
I['verre'] = '<path d="M6 4h12l-1.5 16h-9z"/><path d="M6.6 10h10.8"/>'
I['tasse'] = '<path d="M5 8h11v7a4 4 0 0 1-4 4H9a4 4 0 0 1-4-4z"/><path d="M16 10h2a2 2 0 0 1 0 4h-2"/>'
I['bouteille'] = '<path d="M10 2h4v3l2 3v12a2 2 0 0 1-2 2h-4a2 2 0 0 1-2-2V8l2-3z"/><path d="M8 12h8"/>'
I['balance'] = '<rect x="3" y="4" width="18" height="16" rx="3"/><path d="M8 9a5 5 0 0 1 8 0l-3 3"/>'
I['haltere'] = '<path d="M6 7v10M3 9.5v5M18 7v10M21 9.5v5M6 12h12"/>'
I['cloche'] = '<path d="M6 16V11a6 6 0 0 1 12 0v5l2 2H4z"/><path d="M10 21h4"/>'
I['chrono'] = '<circle cx="12" cy="13" r="8"/><path d="M12 9v4l2.5 2.5M10 2h4"/>'
I['oeil'] = '<path d="M2 12s3.5-7 10-7 10 7 10 7-3.5 7-10 7S2 12 2 12z"/><circle cx="12" cy="12" r="3"/>'
I['coeur'] = '<path d="M12 20s-7-4.4-7-10a4 4 0 0 1 7-2.6A4 4 0 0 1 19 10c0 5.6-7 10-7 10z"/>'
I['courbe'] = '<path d="M3 17l5-5 4 3 8-8"/><path d="M15 7h5v5"/>'
I['play'] = '<path d="M7 4v16l13-8z"/>'
I['pause'] = '<path d="M8 5v14M16 5v14"/>'
I['cadenas'] = '<rect x="5" y="11" width="14" height="10" rx="2"/><path d="M8 11V7a4 4 0 0 1 8 0v4"/>'
I['regle'] = '<path d="M3 17 17 3l4 4L7 21z"/><path d="m7 13 2 2M10 10l2 2M13 7l2 2"/>'

CSS = """
.retour { flex:none; display:flex; align-items:center; gap:6px; padding:12px 8px 0; color:var(--encre-douce); }
.carte { border:1px solid var(--trait); border-radius:8px; padding:12px 14px; background:var(--surface); }
.ligne { display:flex; align-items:center; gap:12px; }
.inter { width:46px; height:28px; border-radius:14px; background:var(--trait-net); position:relative; flex:none; }
.inter::after { content:''; position:absolute; top:4px; left:4px; width:20px; height:20px; border-radius:50%; background:#fff; }
.inter.oui { background:var(--accent); } .inter.oui::after { left:22px; background:var(--accent-encre); }
.seg { flex:none; display:flex; border:1px solid var(--trait-net); border-radius:8px; overflow:hidden; font-size:14px; font-weight:500; margin:0 0 12px; }
.seg span { flex:1; display:flex; align-items:center; justify-content:center; gap:7px; height:40px; border-right:1px solid var(--trait-net); color:var(--encre-douce); }
.seg span:last-child { border-right:0; }
.seg span.on { background:var(--accent-doux); color:var(--accent-sombre); font-weight:600; }
.feuille { position:absolute; left:0; right:0; bottom:0; background:var(--surface); border-radius:10px 10px 0 0; padding:10px 20px 26px; box-shadow:0 -10px 30px rgba(0,0,0,.2); }
.poignee { width:36px; height:4px; border-radius:2px; background:var(--trait-net); margin:0 auto 14px; }
.ft { font-size:19px; font-weight:700; }
.bandeau { display:flex; gap:10px; padding:10px 12px; border-radius:8px; background:var(--alerte-fond); color:var(--alerte-encre); font-size:14px; }
.bandeau svg { flex:none; margin-top:1px; }
.bandeau.info { background:var(--accent-doux); color:var(--encre-douce); }
.choix { display:flex; align-items:center; gap:12px; padding:9px 12px; border:1px solid var(--trait); border-radius:6px; margin-bottom:6px; }
.choix.actif { border:2px solid var(--accent); padding:8px 11px; background:var(--accent-doux); }
.radio { width:20px; height:20px; border-radius:50%; border:2px solid var(--trait-net); flex:none; display:flex; align-items:center; justify-content:center; }
.choix.actif .radio { border-color:var(--accent); }
.choix.actif .radio::after { content:''; width:10px; height:10px; border-radius:50%; background:var(--accent); }
.rapides { display:grid; grid-template-columns:repeat(4,1fr); gap:8px; }
.rapide { border:1px solid var(--trait-net); border-radius:8px; padding:10px 4px 8px; display:flex; flex-direction:column; align-items:center; gap:4px; font-size:13px; color:var(--encre-douce); background:var(--surface); }
.rapide b { color:var(--encre); font-size:14px; }
.rapide svg { color:var(--eau); }
.jauge { height:14px; border-radius:7px; background:var(--douce); border:1px solid var(--trait); position:relative; overflow:hidden; }
.jauge i { position:absolute; left:0; top:0; bottom:0; background:var(--eau); border-radius:7px; }
.jauge u { position:absolute; top:-3px; bottom:-3px; width:2px; background:var(--encre-douce); }
.barres { display:flex; align-items:flex-end; gap:8px; height:84px; padding-top:6px; }
.barres div { flex:1; display:flex; flex-direction:column; align-items:center; gap:4px; font-size:11px; color:var(--gris); height:100%; justify-content:flex-end; }
.barres i { width:100%; border-radius:4px 4px 0 0; background:var(--eau-doux); }
.barres i.ok { background:var(--eau); }
.semaine { display:flex; gap:6px; }
.semaine div { flex:1; border:1px solid var(--trait); border-radius:8px; padding:6px 0 7px; text-align:center; font-size:12px; color:var(--gris); }
.semaine div b { display:block; font-size:15px; color:var(--encre); margin-bottom:3px; }
.semaine div.seance { border-color:var(--accent-trait); }
.semaine div.fait { background:var(--accent-doux); border-color:var(--accent); }
.semaine div.jour { border:2px solid var(--accent); padding:5px 0 6px; }
.pastille { width:20px; height:20px; margin:0 auto; border-radius:50%; display:flex; align-items:center; justify-content:center; }
.pastille.ok { background:var(--accent); color:var(--accent-encre); }
.pastille.a { border:2px solid var(--accent-trait); }
.exo { display:flex; align-items:center; gap:12px; padding:10px 0; border-bottom:1px solid var(--trait); }
.exo:last-child { border-bottom:0; }
.mini { width:46px; height:46px; border-radius:8px; background:var(--douce); border:1px solid var(--trait); flex:none; display:flex; align-items:center; justify-content:center; }
.chiffre { font-size:30px; font-weight:700; line-height:1.1; letter-spacing:-.01em; }
.chiffre small { font-size:15px; font-weight:500; color:var(--gris); margin-left:4px; }
.champ { border:1px solid var(--trait-net); border-radius:6px; height:48px; display:flex; align-items:center; padding:0 12px; justify-content:space-between; }
.champ.actif { border:2px solid var(--accent); }
.lbl { margin:14px 0 6px; font-size:14px; color:var(--encre-douce); }
.puce-m { display:inline-flex; align-items:center; gap:6px; font-size:13px; padding:3px 9px 3px 3px; border:1px solid var(--trait); border-radius:14px; }
.puce-m .avatar { width:22px; height:22px; font-size:10px; }
.anim { background:var(--douce); border:1px solid var(--trait); border-radius:10px; display:flex; align-items:center; justify-content:center; position:relative; }
.anim .ctl { position:absolute; right:10px; bottom:10px; width:36px; height:36px; border-radius:50%; background:var(--surface); border:1px solid var(--trait-net); display:flex; align-items:center; justify-content:center; color:var(--encre-douce); }
.anim .vit { position:absolute; left:10px; bottom:12px; font-size:12px; color:var(--gris); }
.serie { display:flex; gap:6px; }
.serie span { flex:1; height:8px; border-radius:4px; background:var(--trait); }
.serie span.ok { background:var(--accent); }
.serie span.en { background:var(--accent-trait); }
.ek { position:relative; display:block; width:100%; }
.ek img { position:absolute; inset:0; width:100%; height:100%; object-fit:contain; }
.ek img.b { animation:ek 2.4s steps(1, end) infinite; opacity:0; }
@keyframes ek { 0% { opacity:0; } 50% { opacity:1; } }
.mini.blanc, .anim.blanc { background:#fff; }
.mini.blanc img { display:block; }
.pm { width:12px; height:12px; border-radius:3px; background:var(--muscle); display:inline-block; flex:none; }
.pm.doux { background:var(--muscle-doux); }
/* Écran verrouillé */
.verrou { position:absolute; inset:0; background:linear-gradient(160deg,#1f3b37,#0b1513 70%); color:#fff; display:flex; flex-direction:column; align-items:center; }
.verrou .heure { font-size:76px; font-weight:300; margin-top:90px; letter-spacing:-.02em; }
.verrou .date { font-size:16px; opacity:.85; }
.notif { width:358px; margin-top:40px; background:rgba(255,255,255,.94); color:#0d1211; border-radius:18px; padding:14px 16px 10px; }
.notif .app { display:flex; align-items:center; gap:8px; font-size:12px; color:#4b5754; }
.notif .app span.logo { width:20px; height:20px; border-radius:5px; }
.notif .act { display:flex; gap:22px; margin-top:10px; padding-top:8px; border-top:1px solid #e3e7e6; font-size:14px; font-weight:600; color:#0f766e; }
"""

# Les PNG montrent la position de départ ; le navigateur, l'animation.
FIGER = ('<script>if (navigator.webdriver) document.getAnimations().forEach((a) => '
         '{ a.pause(); a.currentTime = 0; });</script>')

MUSCLE = {'clair': ('#dc2626', '#f6b4b4'), 'sombre': ('#f87171', '#7f2d2d')}
EAU = {'clair': ('#0284c7', '#cfe8f6'), 'sombre': ('#38bdf8', '#163648')}


def page(nom, theme, contenu, heure='9:41'):
    eau, eau_doux = EAU[theme]
    html = f"""<!doctype html><html lang="fr"><head><meta charset="utf-8"><title>{nom}</title>
<style>{c6.css(c6.JETONS[theme])}:root{{--eau:{eau};--eau-doux:{eau_doux};--muscle:{MUSCLE[theme][0]};--muscle-doux:{MUSCLE[theme][1]};}}{CSS}</style></head><body>{contenu}{FIGER}</body></html>"""
    html = html.replace('9:41', heure)
    html = html.replace('« ', '« ').replace(' »', ' »')
    html = html.replace(' × ', '\u00a0×\u00a0')
    (ICI / f'{nom}-{theme}.html').write_text(html)


def statut():
    return '<div class="statut"><span>9:41</span><span>▲ ● ■</span></div>'


def haut():
    return c6.haut()


def sous_page(titre, retour='Santé'):
    return (statut() + f'<div class="retour">{ic("retour", 22)}<span>{retour}</span></div>'
            f'<div class="tete" style="padding-top:6px"><h1>{titre}</h1></div>')


def tete_sante():
    return (haut() + f'<div class="tete"><h1>Santé</h1><span class="carre">{ic("oeil", 20)}</span>'
            f'<span class="carre">{ic("reglage", 20)}</span></div>')


def seg(actif):
    out = ''
    for cle, icn, lib in [('boire', 'goutte', 'Boire'), ('poids', 'balance', 'Poids'), ('sport', 'haltere', 'Sport')]:
        out += f'<span class="{"on" if cle == actif else ""}">{ic(icn, 17)}{lib}</span>'
    return f'<div class="seg">{out}</div>'


def inter(oui=True):
    return f'<span class="inter{" oui" if oui else ""}"></span>'


# ── Les exercices : dessins Everkinetic (CC BY-SA 4.0) ─────────────────
# Deux dessins par exercice, alternés : le mouvement. Voir everkinetic/CREDITS.md.
EXOS = {
    'squat': ('0130', 'Squat avec haltères', ['quadriceps'], ['ischio-jambiers', 'mollets', 'fessiers']),
    'fente': ('0121', 'Fentes avant', ['ischio-jambiers'], ['quadriceps', 'fessiers', 'mollets']),
    'pompe': ('0077', 'Pompes', ['pectoraux'], ['triceps', 'épaules']),
    'pont': ('0109', 'Pont fessier', ['fessiers'], ['abdominaux', 'lombaires']),
    'gainage': ('0113', 'Gainage latéral', ['obliques'], ['abdominaux']),
}


def dessin(cle, h=200, anime=True):
    n = EXOS[cle][0]
    if not anime:
        return f'<img src="everkinetic/{n}-tension.svg" style="height:{h}px;max-width:100%">'
    return (f'<span class="ek" style="height:{h}px"><img src="everkinetic/{n}-relaxation.svg">'
            f'<img class="b" src="everkinetic/{n}-tension.svg"></span>')


def vignette(cle, t=46):
    return f'<span class="mini blanc" style="width:{t}px;height:{t}px">{dessin(cle, t - 6, anime=False)}</span>'


# Le schéma du corps, dessiné pour MyHousehold : avant et dos, une zone
# par groupe de muscles.
ZONES = {
    'avant': {
        'épaules': ['<ellipse cx="29" cy="40" rx="7" ry="6"/>', '<ellipse cx="71" cy="40" rx="7" ry="6"/>'],
        'pectoraux': ['<ellipse cx="41" cy="48" rx="10" ry="7"/>', '<ellipse cx="59" cy="48" rx="10" ry="7"/>'],
        'biceps': ['<ellipse cx="22" cy="58" rx="4.5" ry="9"/>', '<ellipse cx="78" cy="58" rx="4.5" ry="9"/>'],
        'abdominaux': ['<rect x="43" y="58" width="14" height="28" rx="4"/>'],
        'obliques': ['<ellipse cx="36" cy="72" rx="4" ry="10"/>', '<ellipse cx="64" cy="72" rx="4" ry="10"/>'],
        'quadriceps': ['<ellipse cx="41" cy="122" rx="7" ry="20"/>', '<ellipse cx="59" cy="122" rx="7" ry="20"/>'],
    },
    'dos': {
        'trapèzes': ['<ellipse cx="50" cy="38" rx="13" ry="6"/>'],
        'épaules': ['<ellipse cx="29" cy="40" rx="7" ry="6"/>', '<ellipse cx="71" cy="40" rx="7" ry="6"/>'],
        'triceps': ['<ellipse cx="22" cy="58" rx="4.5" ry="9"/>', '<ellipse cx="78" cy="58" rx="4.5" ry="9"/>'],
        'dorsaux': ['<ellipse cx="39" cy="58" rx="8" ry="13"/>', '<ellipse cx="61" cy="58" rx="8" ry="13"/>'],
        'lombaires': ['<rect x="45" y="68" width="10" height="20" rx="4"/>'],
        'fessiers': ['<ellipse cx="41" cy="99" rx="9" ry="8"/>', '<ellipse cx="59" cy="99" rx="9" ry="8"/>'],
        'ischio-jambiers': ['<ellipse cx="41" cy="126" rx="7" ry="17"/>', '<ellipse cx="59" cy="126" rx="7" ry="17"/>'],
        'mollets': ['<ellipse cx="41" cy="164" rx="5.5" ry="13"/>', '<ellipse cx="59" cy="164" rx="5.5" ry="13"/>'],
    },
}
CORPS = ('<circle cx="50" cy="16" r="10"/><rect x="45" y="24" width="10" height="8" rx="3"/>'
         '<rect x="30" y="32" width="40" height="60" rx="11"/>'
         '<rect x="16" y="35" width="12" height="62" rx="6"/><rect x="72" y="35" width="12" height="62" rx="6"/>'
         '<rect x="32" y="88" width="17" height="104" rx="8"/><rect x="51" y="88" width="17" height="104" rx="8"/>')


def corps(primaires, secondaires, h=150):
    def face(cote, dx):
        g = f'<g transform="translate({dx} 0)"><g fill="var(--douce)" stroke="var(--trait-net)" stroke-width="1.5">{CORPS}</g>'
        for zone, formes in ZONES[cote].items():
            coul = ('var(--muscle)' if zone in primaires else 'var(--muscle-doux)' if zone in secondaires else 'var(--trait)')
            g += f'<g fill="{coul}">{"".join(formes)}</g>'
        g += f'<text x="50" y="200" text-anchor="middle" font-size="11" fill="var(--gris)">{"Avant" if cote == "avant" else "Dos"}</text></g>'
        return g
    return f'<svg viewBox="0 0 210 204" height="{h}">{face("avant", 0)}{face("dos", 110)}</svg>'


def legende(primaires, secondaires):
    return ('<div style="font-size:14px"><div class="ligne" style="gap:8px"><i class="pm"></i><b style="font-weight:600">'
            + ', '.join(primaires).capitalize() + '</b></div><div class="ligne" style="gap:8px;margin-top:4px"><i class="pm doux"></i>'
            + '<span class="muet" style="font-size:14px">' + ', '.join(secondaires).capitalize() + '</span></div></div>')


CREDIT = '<div class="muet" style="font-size:11px;margin-top:6px">Dessins : Everkinetic, CC BY-SA 4.0</div>'


# ── 1. Accueil : les deux tuiles ───────────────────────────────────────
def accueil(theme):
    c = haut() + f'<div class="tete"><h1>Accueil</h1><span class="carre plein">{ic("plus", 22)}</span></div><div class="corps">'
    c += '<div class="section" style="margin-top:2px">Boire <span style="text-transform:none;letter-spacing:0">dans le rythme</span></div>'
    c += ('<div class="carte"><div class="ligne" style="align-items:baseline"><span class="chiffre">0,25<small>L</small></span>'
          '<span class="muet" style="flex:1">sur 2,1 L aujourd’hui</span></div>'
          '<div class="jauge" style="margin:10px 0 12px"><i style="width:12%"></i><u style="left:13%"></u></div>'
          '<div class="rapides" style="grid-template-columns:1fr 1fr">'
          f'<span class="bouton contour" style="color:var(--eau);border-color:var(--eau)">{ic("verre", 18)}+ 1 verre · 25 cl</span>'
          f'<span class="bouton contour" style="color:var(--eau);border-color:var(--eau)">{ic("bouteille", 18)}+ 50 cl</span></div></div>')
    c += '<div class="section">Séance du jour</div>'
    c += (f'<div class="carte"><div class="ligne">{vignette("squat")}'
          '<div style="flex:1"><div class="titre">Renforcement</div><div class="sous">Remise en forme · 4 exercices · 25 min</div></div></div>'
          f'<div class="ligne" style="margin-top:12px"><span class="bouton plein" style="flex:1">{ic("play", 16)}Commencer</span>'
          f'<span class="bouton" style="flex:1">{ic("coche", 18)}Déjà faite</span></div></div>')
    c += '<div class="section">Mes tâches du jour <span>1</span></div>'
    c += ('<div class="rang"><span class="case"></span><div style="flex:1;min-width:0"><div class="titre">Sortir les poubelles</div>'
          '<div class="sous">Cuisine · 19 h 00</div></div><span class="etq ambre">Haute</span></div>')
    c += '<div class="section">Rendez-vous de la semaine</div>'
    c += ('<div class="rang" style="gap:14px"><div style="width:62px;flex:none"><div class="muet" style="font-size:11px;font-weight:700;text-transform:uppercase">Aujourd’hui</div>'
          '<div class="titre" style="font-size:17px">15:30</div></div><div style="flex:1;border-left:3px solid #7c3aed;padding-left:12px">'
          '<div class="titre">Dentiste — Lou</div><div class="sous">Cabinet Martin</div></div></div>')
    c += '</div>' + c6.onglets('accueil')
    page('1-accueil', theme, c)


# ── 2. Boire ───────────────────────────────────────────────────────────
def boire(theme):
    c = tete_sante() + '<div class="corps">' + seg('boire')
    c += ('<div class="carte"><div class="ligne" style="align-items:baseline"><span class="chiffre">0,70<small>L</small></span>'
          '<span class="muet" style="flex:1">sur 2,1 L · jour de séance</span></div>'
          '<div class="jauge" style="margin:10px 0 8px"><i style="width:33%"></i><u style="left:47%"></u></div>'
          '<div class="ligne" style="font-size:13px;color:var(--encre-douce);gap:6px">'
          '<span style="width:10px;height:10px;border-radius:2px;background:var(--eau)"></span>Bu'
          '<span style="width:2px;height:12px;background:var(--encre-douce);margin-left:10px"></span>Prévu vers 14 h : 1,0 L</div></div>')
    c += ('<div class="bandeau info" style="margin-top:10px">' + ic('goutte', 18) +
          '<div>Un peu en retard sur le rythme : un verre maintenant, et c’est rattrapé.</div></div>')
    c += '<div class="section">Ajouter</div><div class="rapides">'
    for icn, q, lib in [('verre', '25 cl', 'Verre'), ('tasse', '20 cl', 'Tasse'), ('bouteille', '50 cl', 'Bouteille'), ('plus', '…', 'Autre')]:
        c += f'<span class="rapide">{ic(icn, 24)}<b>{q}</b>{lib}</span>'
    c += '</div>'
    c += '<div class="section">Aujourd’hui</div>'
    for h, t in [('13:20', 'Verre · 25 cl'), ('10:05', 'Tasse · 20 cl'), ('7:45', 'Verre · 25 cl'), ('7:30', 'Tasse · 20 cl — Health Connect')][:3]:
        c += f'<div class="ligne" style="padding:6px 0;border-bottom:1px solid var(--trait);font-size:14px"><b style="width:46px">{h}</b><span style="flex:1">{t}</span><span class="muet">{ic("fermer", 16)}</span></div>'
    c += '<div class="section">Les 7 derniers jours</div><div class="barres">'
    for j, v in [('J', 100), ('V', 85), ('S', 100), ('D', 70), ('L', 100), ('M', 90), ('Auj.', 33)]:
        c += f'<div><i class="{"ok" if v >= 100 else ""}" style="height:{v * .62:.0f}px"></i>{j}</div>'
    c += '</div><div class="muet" style="margin-top:6px">Objectif atteint 3 jours sur 6. Les jours de séance, il passe de 1,6 à 2,1 L.</div>'
    c += '</div>'
    page('2-boire', theme, c, heure='14:05')


# ── 3. Réglages : objectif et rappels ──────────────────────────────────
def boire_reglages(theme):
    c = sous_page('Boire') + '<div class="corps">'
    c += '<div class="section" style="margin-top:0">Objectif par jour</div>'
    for actif, t, s in [(False, 'Repère homme — 2,0 L', 'Boissons seulement : le reste vient des repas'),
                        (True, 'Repère femme — 1,6 L', 'Boissons seulement : le reste vient des repas'),
                        (False, 'Selon l’âge', 'Pour un enfant : de 1,1 à 1,6 L'),
                        (False, 'Mon objectif', 'Celui d’un médecin, par exemple')]:
        c += f'<div class="choix{" actif" if actif else ""}"><span class="radio"></span><div><div class="titre">{t}</div><div class="sous">{s}</div></div></div>'
    c += '<div class="muet" style="margin:2px 0 4px">Repères de l’Agence européenne de sécurité des aliments (EFSA). Personne d’autre ne voit ce choix.</div>'
    c += (f'<div class="carte ligne" style="margin-top:8px"><div style="flex:1"><div>Jours de sport : + 0,5 L</div>'
          f'<div class="sous">Les jours d’une séance du programme</div></div>{inter()}</div>')
    c += '<div class="section">Rappels</div>'
    c += f'<div class="carte" style="padding:4px 14px">'
    c += (f'<div class="ligne" style="padding:9px 0;border-bottom:1px solid var(--trait)"><div style="flex:1"><div>Me rappeler de boire</div>'
          f'<div class="sous">Seulement si je suis en retard sur le rythme</div></div>{inter()}</div>')
    c += ('<div class="ligne" style="padding:11px 0;border-bottom:1px solid var(--trait)"><span style="flex:1">Ma journée</span>'
          '<b style="font-weight:600;color:var(--accent)">8 h – 21 h</b></div>')
    c += ('<div class="ligne" style="padding:11px 0"><span style="flex:1">Au plus souvent</span>'
          '<b style="font-weight:600;color:var(--accent)">toutes les 1 h 30</b></div></div>')
    c += '<div class="section">Health Connect</div>'
    c += (f'<div class="carte ligne"><span style="color:#e11d48">{ic("coeur", 20)}</span><div style="flex:1"><div>Échanger avec Health Connect</div>'
          f'<div class="sous">Ce qu’une autre app enregistre arrive ici, et inversement</div></div>{inter()}</div>')
    c += '</div>'
    page('3-boire-reglages', theme, c)


# ── 4. Le rappel ───────────────────────────────────────────────────────
def rappel(theme):
    c = statut() + '<div class="verrou"><div class="heure">14:05</div><div class="date">mercredi 9 décembre</div>'
    c += ('<div class="notif"><div class="app"><span class="logo">' + ic('maison', 13) + '</span>MyHousehold · Santé<span style="margin-left:auto">maintenant</span></div>'
          '<div style="font-weight:700;margin-top:6px">Un verre d’eau ?</div>'
          '<div style="font-size:14px;color:#33403c">0,70 L bu. Vers 14 h, on en prévoyait 1,0 L.</div>'
          '<div class="act"><span>+ 1 verre</span><span>+ 50 cl</span><span style="color:#6b7773;margin-left:auto">Plus tard</span></div></div>')
    c += ('<div style="margin-top:auto;margin-bottom:40px;width:340px;font-size:13px;opacity:.75;text-align:center">'
          'Pas de rappel quand le rythme est tenu, ni en dehors de la journée réglée.</div></div>')
    page('4-rappel', theme, c, heure='14:05')


# ── 5. Poids ───────────────────────────────────────────────────────────
def courbe(theme):
    pts = [79.6, 79.9, 79.4, 79.2, 79.5, 79.0, 78.8, 79.1, 78.7, 78.6, 78.9, 78.4]
    w, h, x0 = 340, 140, 30
    def y(v):
        return 10 + (80.5 - v) / (80.5 - 74.5) * (h - 30)
    pas = (w - x0 - 6) / (len(pts) - 1)
    trace = ' '.join(f'{"M" if i == 0 else "L"}{x0 + i * pas:.1f} {y(v):.1f}' for i, v in enumerate(pts))
    moy = [sum(pts[max(0, i - 3):i + 1]) / len(pts[max(0, i - 3):i + 1]) for i in range(len(pts))]
    tm = ' '.join(f'{"M" if i == 0 else "L"}{x0 + i * pas:.1f} {y(v):.1f}' for i, v in enumerate(moy))
    pointsv = ''.join(f'<circle cx="{x0 + i * pas:.1f}" cy="{y(v):.1f}" r="2.6" fill="var(--gris)"/>' for i, v in enumerate(pts))
    g = (f'<svg viewBox="0 0 {w} {h}" width="100%" height="{h}">'
         + ''.join(f'<text x="0" y="{y(v) + 4:.1f}" font-size="10" fill="var(--gris)">{v:.0f}</text>'
                   f'<path d="M{x0} {y(v):.1f}H{w}" stroke="var(--trait)" />' for v in (80, 78, 76))
         + f'<path d="M{x0} {y(75):.1f}H{w}" stroke="var(--accent)" stroke-dasharray="5 4" stroke-width="1.5"/>'
         f'<text x="{w - 2}" y="{y(75) - 5:.1f}" font-size="11" text-anchor="end" fill="var(--accent)" font-weight="600">Objectif 75 kg</text>'
         f'{pointsv}<path d="{tm}" stroke="var(--encre)" stroke-width="2.5" fill="none" stroke-linejoin="round"/>'
         f'<text x="{x0}" y="{h - 2}" font-size="10" fill="var(--gris)">sept.</text>'
         f'<text x="{x0 + 5 * pas:.0f}" y="{h - 2}" font-size="10" fill="var(--gris)">oct.</text>'
         f'<text x="{x0 + 9 * pas:.0f}" y="{h - 2}" font-size="10" fill="var(--gris)">nov.</text></svg>')
    return g


def poids(theme):
    c = tete_sante() + '<div class="corps">' + seg('poids')
    c += ('<div class="carte"><div class="ligne" style="align-items:flex-end"><div style="flex:1"><div class="muet">Moyenne de la semaine</div>'
          '<span class="chiffre">78,6<small>kg</small></span></div>'
          '<div style="text-align:right"><div class="muet">Objectif 75 kg</div><div style="font-weight:600;color:var(--accent)">− 1,1 kg en 3 mois</div></div></div>'
          f'<div style="margin-top:8px">{courbe(theme)}</div>'
          '<div class="ligne" style="font-size:12px;color:var(--gris);gap:14px"><span class="ligne" style="gap:6px"><i style="width:14px;height:3px;background:var(--encre);display:inline-block"></i>Moyenne sur 4 pesées</span>'
          '<span class="ligne" style="gap:6px"><i style="width:7px;height:7px;border-radius:50%;background:var(--gris);display:inline-block"></i>Pesées</span></div>'
          '<div class="muet" style="margin-top:8px;padding-top:8px;border-top:1px solid var(--trait)">Dernière : 78,4 kg ce matin, par la balance</div></div>')
    c += '<div class="section">IMC</div>'
    c += ('<div class="carte"><div class="ligne"><span class="chiffre" style="font-size:24px">24,3</span>'
          '<div style="flex:1"><div class="titre">Corpulence normale</div><div class="sous">78,6 kg pour 1,80 m</div></div></div>'
          '<div class="bandeau info" style="margin-top:10px">' + ic('haltere', 18) +
          '<div>Vous suivez un programme de renforcement : l’IMC ne fait pas la différence entre muscle et graisse. '
          'Le tour de taille le complète.</div></div>'
          '<div class="ligne" style="margin-top:10px"><span style="flex:1">Tour de taille</span><b>86 cm</b><span class="muet">− 2 cm</span></div></div>')
    c += '<div style="flex:1"></div>'
    c += f'<span class="bouton plein" style="width:100%;margin-top:10px">{ic("plus", 18)}Me peser</span>'
    c += '</div>'
    page('5-poids', theme, c)


# ── 6. Saisir son poids ────────────────────────────────────────────────
def peser(theme):
    import re
    base = (ICI / f'5-poids-{theme}.html')
    if not base.exists():
        poids(theme)
    corps = re.search(r'<body>(.*)</body>', base.read_text(), re.S).group(1)
    c = corps + '<div class="voile"></div><div class="feuille"><div class="poignee"></div>'
    c += f'<div class="ligne"><span class="vig" style="width:40px;height:40px;border-radius:8px;background:#0f766e">{ic("balance", 20)}</span><div class="ft">Me peser</div></div>'
    c += '<div class="lbl">Poids</div><div class="champ actif"><b style="font-size:22px">78,4</b><span class="muet">kg</span></div>'
    c += '<div class="lbl">Tour de taille <span class="muet">(facultatif)</span></div><div class="champ"><span class="muet" style="font-size:15px">86</span><span class="muet">cm</span></div>'
    c += '<div class="muet" style="margin-top:10px">Aujourd’hui à 7:12 · aussi envoyé à Health Connect</div>'
    c += ('<div style="display:flex;gap:10px;margin-top:18px"><span class="bouton" style="flex:1">Annuler</span>'
          '<span class="bouton plein" style="flex:1.5">Enregistrer</span></div></div>')
    page('6-peser', theme, c)


# ── 7. L'objectif de poids ─────────────────────────────────────────────
def objectif(theme):
    c = sous_page('Objectif de poids') + '<div class="corps">'
    c += '<div class="lbl" style="margin-top:0">Taille</div><div class="champ"><b>1,80</b><span class="muet">m · depuis le profil</span></div>'
    c += '<div class="lbl">Poids visé</div><div class="champ actif"><b style="font-size:20px">75</b><span class="muet">kg · IMC 23,1</span></div>'
    c += '<div class="lbl">Rythme</div>'
    for actif, t, s in [(True, 'Doux — 0,25 kg par semaine', 'Vers mi-mars'), (False, 'Régulier — 0,5 kg par semaine', 'Vers fin janvier'),
                        (False, 'Sans date', 'Juste la courbe et la ligne de l’objectif')]:
        c += f'<div class="choix{" actif" if actif else ""}"><span class="radio"></span><div><div class="titre">{t}</div><div class="sous">{s}</div></div></div>'
    c += (f'<div class="carte ligne" style="margin-top:8px"><div style="flex:1"><div>Je fais du renforcement</div>'
          f'<div class="sous">Déduit du programme de sport. L’IMC s’affiche avec le tour de taille, et prendre du muscle ne compte pas comme un écart.</div></div>{inter()}</div>')
    c += ('<div class="bandeau" style="margin-top:12px">' + ic('cadenas', 18) +
          '<div>Un poids visé sous un IMC de 18,5 n’est pas proposé. Pour les moins de 18 ans, ni objectif ni IMC d’adulte : '
          'seulement la courbe, si un parent l’active.</div></div>')
    c += '<div style="flex:1"></div><span class="bouton plein" style="width:100%">Enregistrer l’objectif</span>'
    c += '</div>'
    page('7-objectif', theme, c)


# ── 8. Sport : la semaine ──────────────────────────────────────────────
def sport(theme):
    c = tete_sante() + '<div class="corps">' + seg('sport')
    c += ('<div class="ligne" style="margin-bottom:10px"><div style="flex:1"><div class="titre" style="font-size:17px">Remise en forme</div>'
          '<div class="sous">Semaine 3 sur 8 · 3 séances</div></div>'
          '<span class="puce-m"><span class="avatar" style="background:#7c3aed">PD</span>avec Paul</span></div>')
    c += '<div class="semaine">'
    for j, n, etat in [('Lun', '7', 'fait'), ('Mar', '8', ''), ('Mer', '9', 'jour'), ('Jeu', '10', ''), ('Ven', '11', 'seance'), ('Sam', '12', ''), ('Dim', '13', '')]:
        p = (f'<span class="pastille ok">{ic("coche", 12, 3)}</span>' if etat == 'fait'
             else '<span class="pastille a"></span>' if etat in ('jour', 'seance') else '<span class="pastille"></span>')
        c += f'<div class="{"seance " if etat == "jour" else ""}{etat}"><b>{n}</b>{j}{p}</div>'
    c += '</div>'
    c += '<div class="section">Aujourd’hui · Renforcement</div><div class="carte" style="padding:2px 14px">'
    for cle, s_, fait in [('squat', '3 × 12 · 2 × 5 kg', True), ('fente', '3 × 10 par jambe', True),
                          ('pompe', '3 × 8', False), ('pont', '3 × 15', False)]:
        case = f'<span class="case cochee">{ic("coche", 15, 3)}</span>' if fait else '<span class="case"></span>'
        c += (f'<div class="exo">{case}{vignette(cle)}<div style="flex:1"><div class="titre">{EXOS[cle][1]}</div>'
              f'<div class="sous">{s_} · {EXOS[cle][2][0]}</div></div><span class="muet">›</span></div>')
    c += '</div>'
    c += f'<span class="bouton plein" style="width:100%;margin-top:12px">{ic("play", 16)}Continuer la séance</span>'
    c += ('<div class="section">Vendredi</div><div class="ligne" style="font-size:14px">' + vignette('gainage') +
          '<div style="flex:1"><div class="titre">Tronc et équilibre</div><div class="sous">5 exercices · 30 min</div></div></div>')
    c += '</div>'
    page('8-sport', theme, c)


# ── 9. Pendant la séance ───────────────────────────────────────────────
def seance(theme):
    _, nom, prim, sec = EXOS['pompe']
    c = statut() + f'<div class="retour" style="padding-bottom:4px">{ic("fermer", 22)}<span style="flex:1">Renforcement</span><span class="muet" style="margin-right:8px">3 / 4</span></div>'
    c += '<div class="corps" style="padding-top:8px">'
    c += (f'<div class="anim blanc" style="height:270px;padding:10px">{dessin("pompe", 250)}'
          f'<span class="ctl">{ic("pause", 16)}</span></div>')
    c += (f'<div class="ligne" style="margin-top:12px;align-items:flex-start"><div style="flex:1"><div style="font-size:22px;font-weight:700">{nom}</div>'
          f'<div style="margin-top:6px">{legende(prim, sec)}</div></div>{corps(prim, sec, 118)}</div>')
    c += '<div class="serie" style="margin:12px 0 6px"><span class="ok"></span><span class="en"></span><span></span></div>'
    c += '<div class="muet">Série 2 sur 3</div>'
    c += ('<div class="ligne" style="margin-top:10px;gap:8px"><div class="carte" style="flex:1;text-align:center"><div class="muet">Répétitions</div>'
          '<div class="chiffre" style="font-size:26px">8</div><div class="sous">la dernière fois : 7</div></div>'
          '<div class="carte" style="flex:1;text-align:center;border-color:var(--accent)"><div class="muet">Repos</div>'
          '<div class="chiffre" style="font-size:26px;color:var(--accent)">0:42</div><div class="sous">sur 1:00</div></div></div>')
    c += '<div style="flex:1"></div>'
    c += f'<span class="bouton plein" style="width:100%">{ic("coche", 18)}Série faite</span>'
    c += '<div class="ligne" style="margin-top:8px;gap:8px"><span class="bouton" style="flex:1">Consignes</span><span class="bouton" style="flex:1">Passer</span></div>'
    c += '</div>'
    page('9-seance', theme, c)


# ── 10. Un exercice ────────────────────────────────────────────────────
def exercice(theme):
    _, nom, prim, sec = EXOS['squat']
    c = sous_page(nom, retour='Remise en forme') + '<div class="corps">'
    c += f'<div class="anim blanc" style="height:214px;padding:4px">{dessin("squat", 206)}<span class="ctl">{ic("pause", 16)}</span></div>'
    c += CREDIT
    c += '<div class="section">Muscles travaillés</div>'
    c += f'<div class="ligne" style="gap:16px">{corps(prim, sec, 128)}{legende(prim, sec)}</div>'
    c += '<div class="section">Comment faire</div>'
    for n, t in enumerate(['Debout, un haltère dans chaque main, pieds écartés de la largeur des épaules.',
                           'Descendre comme pour s’asseoir, le dos droit, les genoux dans l’axe des pieds.',
                           'Remonter en poussant dans les talons. Expirer en montant.'], 1):
        c += f'<div class="ligne" style="align-items:flex-start;gap:10px;margin-bottom:5px;font-size:14px"><b style="color:var(--accent);width:14px">{n}</b><span>{t}</span></div>'
    c += '<div class="section">Ma progression <span style="text-transform:none;letter-spacing:0">charge × répétitions</span></div>'
    vals = [(0, 10), (0, 12), (3, 10), (3, 12), (4, 10), (4, 12), (5, 10), (5, 12)]
    c += '<div class="barres" style="height:60px">'
    for i, (kg, rep) in enumerate(vals):
        hgt = 12 + (kg * 12 + rep) / (5 * 12 + 12) * 44
        c += f'<div><i style="height:{hgt:.0f}px;background:{"var(--accent)" if i == len(vals) - 1 else "var(--accent-trait)"}"></i>S{i + 1}</div>'
    c += '</div><div class="muet" style="margin-top:4px">Semaine 1 : sans charge, 3 × 10. Cette semaine : 2 × 5 kg, 3 × 12.</div>'
    c += '</div>'
    page('10-exercice', theme, c)


# ── 11. Le programme ───────────────────────────────────────────────────
def programme(theme):
    c = sous_page('Remise en forme', retour='Sport') + '<div class="corps">'
    c += '<div class="section" style="margin-top:0">La semaine</div>'
    for j, s, d in [('Lundi', 'Renforcement', '4 exercices · 25 min'), ('Mercredi', 'Renforcement', '4 exercices · 25 min'),
                    ('Vendredi', 'Haut du corps', '5 exercices · 30 min')]:
        c += (f'<div class="rang" style="padding:9px 4px"><b style="width:76px;font-weight:600">{j}</b><div style="flex:1"><div>{s}</div>'
              f'<div class="sous">{d}</div></div><span class="muet">{ic("crayon", 16)}</span></div>')
    c += f'<div class="ligne" style="color:var(--accent);font-weight:600;padding:10px 4px">{ic("plus", 18)}Ajouter une séance</div>'
    c += ('<div class="ligne" style="padding:4px"><span style="flex:1">Durée</span><b style="color:var(--accent);font-weight:600">8 semaines</b></div>')
    c += '<div class="section">Qui le suit</div>'
    c += ('<div class="choix"><span class="radio"></span><div><div class="titre">Moi seulement</div></div></div>'
          '<div class="choix actif"><span class="radio"></span><div style="flex:1"><div class="titre">Partagé</div>'
          '<div class="sous">Même programme, chacun coche ses séances et suit sa progression</div>'
          '<div class="ligne" style="gap:6px;margin-top:8px;flex-wrap:wrap"><span class="puce-m"><span class="avatar">MD</span>Marie</span>'
          '<span class="puce-m"><span class="avatar" style="background:#7c3aed">PD</span>Paul</span>'
          f'<span class="puce-m" style="padding-right:9px;color:var(--accent)">{ic("plus", 14)}Ajouter</span></div></div></div>')
    c += (f'<div class="carte ligne" style="margin-top:8px"><div style="flex:1"><div>Montrer aux autres que j’ai fait ma séance</div>'
          f'<div class="sous">Juste « fait » ou « pas encore », jamais de comparaison</div></div>{inter(False)}</div>')
    c += '<div class="section">Rappel</div>'
    c += f'<div class="carte ligne"><span style="color:var(--accent)">{ic("cloche", 20)}</span><span style="flex:1">Les jours de séance</span><b style="color:var(--accent);font-weight:600">18:30</b>{inter()}</div>'
    c += '</div>'
    page('11-programme', theme, c)


# ── 12. Qui voit quoi ──────────────────────────────────────────────────
def confidentialite(theme):
    c = sous_page('Qui voit quoi') + '<div class="corps">'
    c += '<div class="muet" style="margin-bottom:8px">Tout est privé au départ. Chacun choisit ce qui est montré au foyer.</div>'
    for icn, t, v in [('goutte', 'Ce que je bois', 'Moi seulement'), ('balance', 'Mon poids et mon objectif', 'Moi seulement'), ('haltere', 'Mes séances de sport', 'Le foyer')]:
        c += (f'<div class="carte ligne" style="margin-bottom:6px"><span style="color:var(--accent)">{ic(icn, 20)}</span><span style="flex:1">{t}</span>'
              f'<b style="font-weight:600;color:{"var(--accent)" if v == "Le foyer" else "var(--encre-douce)"}">{v}</b></div>')
    c += '<div class="section">Les enfants</div>'
    c += ('<div class="carte"><div class="ligne"><span class="avatar" style="background:#db2777">LD</span><div style="flex:1"><div class="titre">Lou · 12 ans</div>'
          '<div class="sous">Suivi par : Marie, Paul</div></div></div>'
          f'<div class="ligne" style="margin-top:10px;font-size:14px"><span style="flex:1">Boire</span>{inter()}</div>'
          f'<div class="ligne" style="margin-top:8px;font-size:14px"><span style="flex:1">Sport</span>{inter()}</div>'
          f'<div class="ligne" style="margin-top:8px;font-size:14px"><div style="flex:1">Poids<div class="sous">Courbe seulement, sans IMC ni objectif</div></div>{inter(False)}</div></div>')
    c += '<div class="section">Health Connect</div>'
    c += ('<div class="carte" style="font-size:14px">'
          + ''.join(f'<div class="ligne" style="padding:4px 0"><span style="flex:1">{t}</span><span class="muet">{v}</span></div>'
                    for t, v in [('Hydratation', 'lire et écrire'), ('Poids, tour de taille', 'lire et écrire'), ('Séances d’exercice', 'lire et écrire'), ('Taille', 'lire')])
          + '<div class="muet" style="margin-top:6px">Rien d’autre. Ça reste sur le téléphone, et sur le serveur du foyer s’il y en a un.</div></div>')
    c += '</div>'
    page('12-qui-voit', theme, c)


if __name__ == '__main__':
    for f in ICI.glob('*.html'):
        f.unlink()
    accueil('clair')
    boire('clair')
    boire('sombre')
    boire_reglages('clair')
    rappel('clair')
    poids('clair')
    peser('clair')
    objectif('clair')
    sport('clair')
    sport('sombre')
    seance('clair')
    seance('sombre')
    exercice('clair')
    programme('clair')
    confidentialite('clair')
    print('ok')
