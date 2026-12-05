"""Maquettes C6 de l'app : le style validé pour le site, porté au téléphone.

    python3 docs/mockups/c6/generer.py && node docs/mockups/c6/rendre.js
"""
from pathlib import Path

ICI = Path(__file__).parent

JETONS = {
    'clair': dict(fond='#ffffff', surface='#ffffff', douce='#f6faf9', encre='#0d1211', encre_douce='#33403c',
                  gris='#6b7773', trait='#e3e7e6', trait_net='#d3d9d7', accent='#0f766e', accent_sombre='#115e59',
                  accent_doux='#e3f3f0', accent_trait='#a7d9d1', accent_encre='#ffffff', alerte='#b45309',
                  alerte_fond='#fdf0e1', alerte_encre='#6b3c09', rouge='#dc2626', rouge_doux='#fdecec',
                  rouge_trait='#f5c2c2', ligne_rouge='#fdf1f1', ligne_ambre='#fdf6ea', rail='#0f3d39',
                  rail_actif='#1f5d56', rail_encre='#9fc9c3', voile='rgba(13,18,17,.4)'),
    'sombre': dict(fond='#121816', surface='#18211f', douce='#1d2725', encre='#e8efed', encre_douce='#c3d0cc',
                   gris='#9bada8', trait='#2a3633', trait_net='#3a4744', accent='#2dd4bf', accent_sombre='#5eead4',
                   accent_doux='#16302c', accent_trait='#1f5d56', accent_encre='#06201d', alerte='#f5a524',
                   alerte_fond='#2e2210', alerte_encre='#f6c97a', rouge='#f87171', rouge_doux='#341818',
                   rouge_trait='#5b2626', ligne_rouge='#2a1a1a', ligne_ambre='#2a2214', rail='#0a0e0d',
                   rail_actif='#16302c', rail_encre='#8fb3ad', voile='rgba(0,0,0,.6)'),
}

I = {
    'menu': '<path d="M4 7h16M4 12h16M4 17h16"/>',
    'maison': '<path d="M3 10.5 12 3l9 7.5"/><path d="M6 9.5V20h12V9.5"/>',
    'accueil': '<path d="M3 10.5 12 3l9 7.5"/><path d="M5 10v10h14V10"/>',
    'taches': '<path d="M9 6h11M9 12h11M9 18h11"/><path d="m3 6 1.5 1.5L7 5M3 12l1.5 1.5L7 11M3 18l1.5 1.5L7 17"/>',
    'agenda': '<rect x="3" y="5" width="18" height="16" rx="2"/><path d="M8 3v4M16 3v4M3 10h18"/>',
    'foyer': '<circle cx="9" cy="9" r="3"/><path d="M3 20a6 6 0 0 1 12 0M16 7a3 3 0 0 1 0 6M18 20a6 6 0 0 0-3-5.2"/>',
    'stock': '<path d="M3 7.5 12 3l9 4.5v9L12 21l-9-4.5z"/><path d="m3 7.5 9 4.5 9-4.5M12 12v9"/>',
    'profil': '<circle cx="12" cy="8" r="4"/><path d="M4 21a8 8 0 0 1 16 0"/>',
    'serveur': '<rect x="3" y="4" width="18" height="7" rx="1.5"/><rect x="3" y="13" width="18" height="7" rx="1.5"/><path d="M7 7.5h.01M7 16.5h.01"/>',
    'reglage': '<circle cx="12" cy="12" r="3"/><path d="M10.3 3h3.4l.5 2.4 1.7 1 2.3-.8 1.7 3-1.8 1.6v2l1.8 1.6-1.7 3-2.3-.8-1.7 1-.5 2.4h-3.4l-.5-2.4-1.7-1-2.3.8-1.7-3 1.8-1.6v-2L3.9 9.6l1.7-3 2.3.8 1.7-1z"/>',
    'apropos': '<circle cx="12" cy="12" r="9"/><path d="M12 11v6M12 7.5h.01"/>',
    'plus': '<path d="M12 5v14M5 12h14"/>',
    'moins': '<path d="M5 12h14"/>',
    'entree': '<path d="M14 4h5v16h-5"/><path d="M9 8l4 4-4 4M13 12H3"/>',
    'sortie': '<path d="M14 4h5v16h-5"/><path d="M10 8l-4 4 4 4M6 12h10"/>',
    'poubelle': '<path d="M4 7h16M10 11v6M14 11v6M6 7l1 13a1 1 0 0 0 1 1h8a1 1 0 0 0 1-1l1-13M9 7V4h6v3"/>',
    'scanner': '<path d="M4 8V5a1 1 0 0 1 1-1h3M16 4h3a1 1 0 0 1 1 1v3M20 16v3a1 1 0 0 1-1 1h-3M8 20H5a1 1 0 0 1-1-1v-3M7 12h10"/>',
    'crayon': '<path d="M4 20h4L19 9l-4-4L4 16z"/>',
    'fermer': '<path d="M6 6l12 12M18 6 6 18"/>',
    'retour': '<path d="M19 12H5M11 6l-6 6 6 6"/>',
    'lien': '<path d="M10 14a5 5 0 0 0 7 0l3-3a5 5 0 0 0-7-7l-1 1"/><path d="M14 10a5 5 0 0 0-7 0l-3 3a5 5 0 0 0 7 7l1-1"/>',
    'barres': '<path d="M4 5v14M7 5v14M10 5v14M14 5v14M16 5v14M20 5v14"/>',
    'coche': '<path d="m5 12 5 5 9-10"/>',
    'chercher': '<circle cx="11" cy="11" r="7"/><path d="m20 20-4-4"/>',
    'pilule': '<path d="m10.5 20.5 10-10a4.95 4.95 0 1 0-7-7l-10 10a4.95 4.95 0 1 0 7 7z"/><path d="m8.5 8.5 7 7"/>',
    'thermometre': '<path d="M14 14.8V4a2 2 0 0 0-4 0v10.8a4 4 0 1 0 4 0z"/>',
    'flacon': '<path d="M10 2v3M14 2v3M9 5h6v3l2 3v9a2 2 0 0 1-2 2H9a2 2 0 0 1-2-2v-9l2-3z"/>',
    'pansement': '<path d="M18.4 5.6a4 4 0 0 0-5.7 0L5.6 12.7a4 4 0 0 0 5.7 5.7l7.1-7.1a4 4 0 0 0 0-5.7z"/><path d="m9 9 6 6"/>',
    'medicament': '<rect x="6" y="4" width="12" height="17" rx="2"/><path d="M9 4V2h6v2M12 9v6M9 12h6"/>',
    'panier': '<path d="M4 9h16l-1.5 11h-13z"/><path d="M9 9V6a3 3 0 0 1 6 0v3"/>',
    'savon': '<path d="M12 3s6 6.5 6 11a6 6 0 0 1-12 0c0-4.5 6-11 6-11z"/>',
}


def ic(nom, t=20, epais=2):
    return (f'<svg viewBox="0 0 24 24" width="{t}" height="{t}" fill="none" stroke="currentColor" '
            f'stroke-width="{epais}" stroke-linecap="round" stroke-linejoin="round">{I[nom]}</svg>')


def vig(nom, couleur, t=40, r=8):
    return f'<span class="vig" style="width:{t}px;height:{t}px;border-radius:{r}px;background:{couleur}">{ic(nom, int(t * .5))}</span>'


def css(j):
    v = '\n'.join(f'  --{k.replace("_", "-")}: {x};' for k, x in j.items())
    return f""":root {{
{v}
}}
@import url('https://fonts.googleapis.com/css2?family=Inter:wght@400;500;600;700&display=swap');
* {{ box-sizing: border-box; }}
body {{ margin:0; width:390px; height:844px; overflow:hidden; font-family:Inter,system-ui,sans-serif; color:var(--encre);
  background:var(--fond); display:flex; flex-direction:column; line-height:1.4; position:relative; font-size:15px; }}
.statut {{ flex:none; height:28px; background:var(--rail); color:#fff; font-size:12px; font-weight:600; display:flex; align-items:center; padding:0 18px; justify-content:space-between; }}
.barre {{ flex:none; height:56px; background:var(--rail); color:#fff; display:flex; align-items:center; gap:12px; padding:0 10px 0 6px; }}
.barre .ib {{ width:44px; height:44px; display:flex; align-items:center; justify-content:center; color:#fff; }}
.marque {{ flex:1; display:flex; align-items:center; gap:10px; font-weight:600; font-size:15px; min-width:0; }}
.logo {{ width:30px; height:30px; border-radius:7px; background:var(--accent); color:var(--accent-encre); display:flex; align-items:center; justify-content:center; flex:none; }}
.avatar {{ width:34px; height:34px; border-radius:50%; background:#0d9488; color:#fff; font-size:13px; font-weight:700; display:flex; align-items:center; justify-content:center; flex:none; }}
.tete {{ flex:none; display:flex; align-items:center; gap:10px; padding:16px 16px 10px; }}
.tete h1 {{ flex:1; margin:0; font-size:24px; font-weight:700; letter-spacing:-.01em; display:flex; align-items:center; gap:12px; min-width:0; }}
.carre {{ width:44px; height:44px; border:1px solid var(--trait-net); border-radius:6px; display:flex; align-items:center; justify-content:center; color:var(--encre-douce); background:var(--surface); flex:none; }}
.carre.plein {{ background:var(--accent); border-color:var(--accent); color:var(--accent-encre); }}
.corps {{ flex:1; overflow:hidden; padding:0 16px 16px; display:flex; flex-direction:column; }}
.onglets {{ flex:none; height:64px; display:flex; background:var(--surface); border-top:1px solid var(--trait); }}
.onglets div {{ flex:1; display:flex; flex-direction:column; align-items:center; justify-content:center; gap:3px; font-size:12px; color:var(--gris); position:relative; }}
.onglets div.actif {{ color:var(--accent); font-weight:600; }}
.onglets div.actif::before {{ content:''; position:absolute; top:0; left:28%; right:28%; height:3px; background:var(--accent); border-radius:0 0 2px 2px; }}
.section {{ font-size:12px; font-weight:700; letter-spacing:.08em; text-transform:uppercase; color:var(--gris); margin:14px 0 6px; display:flex; justify-content:space-between; }}
.rang {{ display:flex; align-items:center; gap:12px; padding:11px 10px; border-bottom:1px solid var(--trait); }}
.rang.rouge {{ background:var(--ligne-rouge); box-shadow:inset 3px 0 0 var(--rouge); }}
.rang.ambre {{ background:var(--ligne-ambre); box-shadow:inset 3px 0 0 var(--alerte); }}
.case {{ width:24px; height:24px; border:2px solid var(--trait-net); border-radius:5px; flex:none; display:flex; align-items:center; justify-content:center; }}
.case.cochee {{ background:var(--accent); border-color:var(--accent); color:var(--accent-encre); }}
.titre {{ font-weight:600; }}
.sous {{ font-size:13px; color:var(--gris); }}
.etq {{ display:inline-block; padding:2px 7px; border-radius:4px; font-size:12px; font-weight:600; white-space:nowrap; }}
.etq.rouge {{ background:var(--rouge-doux); color:var(--rouge); }}
.etq.ambre {{ background:var(--alerte-fond); color:var(--alerte); }}
.etq.neutre {{ background:var(--douce); color:var(--encre-douce); border:1px solid var(--trait); }}
.vig {{ flex:none; display:flex; align-items:center; justify-content:center; color:#fff; }}
.bouton {{ height:44px; padding:0 16px; border:1px solid var(--trait-net); border-radius:6px; background:var(--surface); color:var(--encre);
  display:inline-flex; align-items:center; justify-content:center; gap:8px; font-weight:500; white-space:nowrap; }}
.bouton.plein {{ background:var(--accent); border-color:var(--accent); color:var(--accent-encre); font-weight:600; }}
.bouton.contour {{ border-color:var(--accent); color:var(--accent); font-weight:600; }}
.bouton.danger {{ border-color:var(--rouge-trait); background:var(--rouge-doux); color:var(--rouge); }}
.muet {{ color:var(--gris); font-size:13px; }}
.voile {{ position:absolute; inset:0; background:var(--voile); }}
"""


def page(nom, theme, contenu, extra=''):
    html = f"""<!doctype html><html lang="fr"><head><meta charset="utf-8"><title>{nom}</title>
<style>{css(JETONS[theme])}{extra}</style></head><body>{contenu}</body></html>"""
    (ICI / f'{nom}-{theme}.html').write_text(html)


def haut():
    return (f'<div class="statut"><span>9:41</span><span>▲ ● ■</span></div>'
            f'<div class="barre"><span class="ib">{ic("menu", 24)}</span>'
            f'<span class="marque"><span class="logo">{ic("maison", 17)}</span>Maison des Dupont</span>'
            f'<span class="avatar">MD</span></div>')


def onglets(actif):
    out = ''
    for cle, lib in [('accueil', 'Accueil'), ('taches', 'Tâches'), ('agenda', 'Agenda')]:
        out += f'<div class="{"actif" if cle == actif else ""}">{ic(cle, 22)}{lib}</div>'
    return f'<nav class="onglets">{out}</nav>'


# ── Accueil ────────────────────────────────────────────────────────────
def accueil(theme):
    c = haut()
    c += f'<div class="tete"><h1>Accueil</h1><span class="carre plein">{ic("plus", 22)}</span></div>'
    c += '<div class="corps">'
    c += '<div class="section" style="margin-top:2px">En retard <span>2</span></div>'
    c += (f'<div class="rang ambre"><span class="case"></span><div style="flex:1;min-width:0"><div class="titre">Changer les draps</div>'
          f'<div class="sous">Il y a 23 jours — à refaire tous les 14 jours</div></div><span class="etq neutre">De fond</span></div>')
    c += (f'<div class="rang rouge"><span class="case"></span><div style="flex:1;min-width:0"><div class="titre">Changer le fusible</div>'
          f'<div class="sous" style="color:var(--rouge)">Date limite dépassée de 2 jours</div></div><span class="etq rouge">Urgente</span></div>')
    c += '<div class="section">Mes tâches du jour <span>2</span></div>'
    c += (f'<div class="rang"><span class="case"></span><div style="flex:1;min-width:0"><div class="titre">Sortir les poubelles</div>'
          f'<div class="sous"><span style="display:inline-block;width:8px;height:8px;border-radius:50%;background:#0f766e;margin-right:6px"></span>Cuisine · 19 h 00</div></div><span class="etq ambre">Haute</span></div>')
    c += (f'<div class="rang"><span class="case cochee">{ic("coche", 15, 3)}</span><div style="flex:1;min-width:0"><div class="titre" style="text-decoration:line-through;color:var(--gris)">Vider le lave-vaisselle</div>'
          f'<div class="sous">Fait à 8 h 12</div></div></div>')
    c += '<div class="section">Rendez-vous de la semaine</div>'
    for jour, h, t, s, col in [('Aujourd’hui', '15:30', 'Dentiste — Lou', 'Cabinet Martin', '#7c3aed'), ('Lundi 27', '18:00', 'Réunion parents', 'École — Marie, Paul', '#0369a1')]:
        c += (f'<div class="rang" style="gap:14px"><div style="width:62px;flex:none"><div class="muet" style="font-size:11px;font-weight:700;text-transform:uppercase">{jour}</div>'
              f'<div class="titre" style="font-size:17px">{h}</div></div><div style="flex:1;border-left:3px solid {col};padding-left:12px">'
              f'<div class="titre">{t}</div><div class="sous">{s}</div></div></div>')
    c += '<div class="section">À racheter <span>2</span></div>'
    c += (f'<div class="rang rouge">{vig("flacon", "#0369A1", 34)}<div style="flex:1"><div class="titre">Désinfectant</div><div class="sous">Pharmacie</div></div>'
          f'<span style="font-weight:700;color:var(--rouge)">0</span><span class="muet">/ min 1</span></div>')
    c += '</div>' + onglets('accueil')
    page('1-accueil', theme, c)


# ── Tâches ─────────────────────────────────────────────────────────────
def taches(theme):
    c = haut()
    c += f'<div class="tete"><h1>Tâches</h1><span class="carre">{ic("chercher", 20)}</span><span class="carre plein">{ic("plus", 22)}</span></div>'
    c += '<div class="corps">'
    c += ('<div class="filtres"><span class="actif">Tout <b>6</b></span><span>Récurrentes <b>3</b></span><span>De fond <b>1</b></span><span>Ponctuelles <b>2</b></span></div>')
    rangs = [
        ('Cuisine', '#0f766e', [('Sortir les poubelles', 'Lundi et jeudi, 19 h — tour de rôle', 'Prochaine : lundi — Marie', 'ambre:Haute', ''),
                                ('Vider le lave-vaisselle', 'Tous les jours à 9 h — n’importe qui', 'Aujourd’hui', '', '')]),
        ('Sans groupe', 'var(--trait-net)', [('Changer le fusible du garage', 'Une seule fois — avant le 15 novembre', 'En retard de 2 jours', 'rouge:Urgente', 'rouge'),
                                             ('Changer les draps', 'À refaire tous les 14 jours', 'Il y a 23 jours', 'neutre:De fond', 'ambre'),
                                             ('Trier les cartons du grenier', 'Une seule fois — sans date', '', 'neutre:En dernier', ''),
                                             ('Nettoyer le barbecue', 'Chaque samedi — en pause', '', '', 'pause')]),
    ]
    for g, col, lst in rangs:
        c += f'<div class="groupe"><i style="background:{col}"></i><b>{g}</b><span class="muet">{len(lst)}</span></div>'
        for t, s, p, e, etat in lst:
            etq = f'<span class="etq {e.split(":")[0]}">{e.split(":")[1]}</span>' if e else ''
            pc = 'var(--rouge)' if etat == 'rouge' else ('var(--alerte)' if etat == 'ambre' else 'var(--gris)')
            op = ' style="opacity:.55"' if etat == 'pause' else ''
            cls = etat if etat in ('rouge', 'ambre') else ''
            c += (f'<div class="rang {cls}"{op}><div style="flex:1;min-width:0"><div class="titre">{t}</div><div class="sous">{s}</div>'
                  + (f'<div class="sous" style="color:{pc};font-weight:600">{p}</div>' if p else '') + f'</div>{etq}</div>')
    c += '</div>' + onglets('taches')
    page('2-taches', theme, c, """
.filtres { display:flex; gap:6px; margin:2px 0 6px; overflow:hidden; }
.filtres span { flex:none; height:36px; padding:0 12px; border:1px solid var(--trait-net); border-radius:6px; display:flex; align-items:center; gap:6px; font-size:14px; background:var(--surface); }
.filtres span b { font-weight:600; color:var(--gris); }
.filtres span.actif { background:var(--accent-doux); border-color:var(--accent); color:var(--accent-sombre); font-weight:600; }
.filtres span.actif b { color:var(--accent-sombre); }
.groupe { display:flex; align-items:center; gap:9px; margin:14px 0 4px; font-size:15px; }
.groupe i { width:4px; height:17px; border-radius:2px; }
""")


# ── Stock ──────────────────────────────────────────────────────────────
ARTICLES = [
    ('Douleur et fièvre', '#B91C1C', [
        ('pilule', '#DB2777', 'Ibuprofène 400', 'Adulte : 1 comprimé toutes les 6 h', 1, 1, 'ambre', 'Dans 12 jours'),
        ('pilule', '#B91C1C', 'Paracétamol 1 g', 'Boîte de 8 comprimés', 2, 2, '', 'Mars 2027'),
        ('thermometre', '#475569', 'Thermomètre', 'Piles de rechange dans le tiroir', 1, None, '', ''),
    ]),
    ('Pansements', '#0369A1', [
        ('flacon', '#0369A1', 'Désinfectant', '', 0, 1, 'rouge', 'À racheter'),
        ('pansement', '#D97706', 'Pansements assortis', '', 12, 10, '', ''),
    ]),
]

STOCK_CSS = """
.tableaux { display:flex; gap:6px; overflow:hidden; margin:0 -16px; padding:0 16px; flex:none; }
.tableaux span { flex:none; height:42px; display:flex; align-items:center; gap:8px; padding:0 12px 0 5px; border:1px solid var(--trait); border-radius:6px; font-size:14px; background:var(--surface); }
.tableaux span.actif { border-color:var(--accent); background:var(--accent-doux); font-weight:600; }
.compteurs { display:flex; gap:8px; margin:12px 0 4px; flex:none; }
.compteur { flex:1; border:1px solid var(--trait); border-radius:8px; padding:8px 11px; background:var(--surface); font-size:13px; color:var(--encre-douce); }
.compteur b { display:block; font-size:22px; line-height:1.2; color:var(--accent); }
.compteur.rouge b { color:var(--rouge); } .compteur.ambre b { color:var(--alerte); }
.compteur.actif { border:2px solid var(--accent); padding:7px 10px; }
.groupe { display:flex; align-items:center; gap:9px; margin:14px 0 4px; font-size:15px; }
.groupe i { width:4px; height:17px; border-radius:2px; }
.art { padding:10px; border-bottom:1px solid var(--trait); }
.art.rouge { background:var(--ligne-rouge); box-shadow:inset 3px 0 0 var(--rouge); }
.art.ambre { background:var(--ligne-ambre); box-shadow:inset 3px 0 0 var(--alerte); }
.art .l1 { display:flex; align-items:center; gap:12px; }
.art .l2 { display:flex; align-items:center; gap:10px; margin:8px 0 0 52px; }
.qte { color:var(--gris); font-size:13px; white-space:nowrap; } .qte b { font-size:18px; color:var(--encre); margin-right:4px; } .qte.rouge b { color:var(--rouge); }
.gestes { margin-left:auto; display:flex; gap:6px; }
.g { width:40px; height:40px; border:1px solid var(--trait-net); border-radius:6px; display:flex; align-items:center; justify-content:center; color:var(--encre-douce); background:var(--surface); }
.g.entree { border-color:var(--accent); color:var(--accent); }
.g.poub { border-color:var(--rouge-trait); background:var(--rouge-doux); color:var(--rouge); }
.g.off { opacity:.4; }
"""


def stock(theme):
    c = haut()
    c += (f'<div class="tete"><h1>{vig("medicament", "#B91C1C", 36, 7)}Pharmacie</h1>'
          f'<span class="carre">{ic("scanner", 20)}</span><span class="carre">{ic("reglage", 20)}</span><span class="carre plein">{ic("plus", 22)}</span></div>')
    c += '<div class="corps">'
    c += (f'<div class="tableaux"><span>{vig("panier", "#0F766E", 30, 6)}Garde-manger</span>'
          f'<span class="actif">{vig("medicament", "#B91C1C", 30, 6)}Pharmacie</span><span>{vig("savon", "#0369A1", 30, 6)}Salle de bain</span></div>')
    c += ('<div class="compteurs"><div class="compteur actif"><b>6</b>articles</div><div class="compteur rouge"><b>1</b>à racheter</div>'
          '<div class="compteur ambre"><b>1</b>bientôt périmé</div></div>')
    for g, col, lst in ARTICLES:
        c += f'<div class="groupe"><i style="background:{col}"></i><b>{g}</b><span class="muet">{len(lst)}</span></div>'
        for icn, coul, nom, det, q, mn, etat, info in lst:
            c += f'<div class="art {etat}"><div class="l1">{vig(icn, coul, 40)}<div style="flex:1;min-width:0"><div>{nom}</div>'
            if det:
                c += f'<div class="sous" style="white-space:nowrap;overflow:hidden;text-overflow:ellipsis">{det}</div>'
            c += '</div></div><div class="l2">'
            c += f'<span class="qte {"rouge" if etat == "rouge" else ""}"><b>{q}</b>{"/ min " + str(mn) if mn is not None else ""}</span>'
            if etat:
                c += f'<span class="etq {etat}">{info}</span>'
            elif info:
                c += f'<span class="muet" style="font-size:14px;color:var(--encre-douce)">{info}</span>'
            c += (f'<span class="gestes"><span class="g entree">{ic("entree", 18)}</span><span class="g{" off" if q == 0 else ""}">{ic("sortie", 18)}</span>'
                  f'<span class="g poub">{ic("poubelle", 17)}</span></span></div></div>')
    c += '</div>'
    page('3-stock', theme, c, STOCK_CSS)


# ── Fiche d'un article ─────────────────────────────────────────────────
def ean_svg():
    import sys
    sys.path.insert(0, '/home/user/MyHousehold/docs/mockups/style')
    return None


def fiche(theme, code_en_image=True):
    c = '<div class="statut"><span>9:41</span><span>▲ ● ■</span></div>'
    c += (f'<div class="barre-fiche"><span class="ib">{ic("retour", 24)}</span><span style="flex:1"></span>'
          f'<span class="ib">{ic("crayon", 21)}</span><span class="ib" style="color:var(--rouge)">{ic("poubelle", 21)}</span></div>')
    c += '<div class="corps" style="padding-top:4px">'
    c += (f'<div style="display:flex;align-items:center;gap:14px">{vig("pilule", "#DB2777", 56, 10)}<div><div style="font-size:22px;font-weight:700">Ibuprofène 400</div>'
          f'<div class="muet">Pharmacie · Douleur et fièvre</div></div></div>')
    c += ('<div class="stockbox"><b>1</b><span>en stock</span><span class="min">Minimum<b>1</b></span></div>')
    c += (f'<div style="display:flex;gap:8px;margin-top:12px"><span class="bouton plein" style="flex:1">{ic("entree", 18)}Entrée…</span>'
          f'<span class="bouton contour" style="flex:1">{ic("sortie", 18)}Sortie…</span></div>')
    c += '<div class="ligne-info"><span class="muet" style="font-size:14px">Péremption</span><span class="etq ambre" style="font-size:13px">17 déc. 2026 · dans 12 jours</span></div>'
    c += ('<div class="ligne-info" style="display:block"><div style="display:flex;justify-content:space-between;align-items:center"><span class="muet" style="font-size:14px">Code-barres</span>'
          f'<span class="bascule"><span class="{"" if code_en_image else "on"}">123</span><span class="{"on" if code_en_image else ""}">{ic("barres", 15)}</span></span></div>')
    if code_en_image:
        c += f'<div style="margin-top:8px">{EAN}</div>'
    else:
        c += '<div style="margin-top:8px;font-family:ui-monospace,monospace;font-size:19px;letter-spacing:.08em">3400930000007</div>'
    c += '</div>'
    c += f'<div class="ligne-info"><span class="muet" style="font-size:14px">Racheter</span><span style="color:var(--accent);display:flex;gap:6px;align-items:center">{ic("lien", 15)}pharmacie-en-ligne.fr</span></div>'
    c += ('<div class="section" style="margin-top:16px">Détail</div><div class="detail">Adulte : 1 comprimé toutes les 6 heures, 3 par jour au maximum, pendant le repas.<br>'
          'Pas pour Léa (moins de 12 ans) : sirop dans le tiroir du bas.</div>')
    c += '<div class="section" style="margin-top:16px">Entrées et sorties</div>'
    for d, t in [('−1', 'Marie · hier · « mal de tête »'), ('+2', 'Paul · 2 nov. · « courses »'), ('−1', 'Léa · 28 oct.')]:
        c += f'<div style="display:flex;gap:12px;font-size:14px;padding:3px 0;color:var(--encre-douce)"><b style="width:26px;text-align:right;color:{"var(--rouge)" if d[0] == "−" else "var(--accent)"}">{d}</b>{t}</div>'
    c += '</div>'
    page('4-fiche' + ('' if code_en_image else '-chiffres'), theme, c, """
.barre-fiche { flex:none; height:56px; display:flex; align-items:center; padding:0 6px; color:var(--encre); }
.barre-fiche .ib { width:48px; height:48px; display:flex; align-items:center; justify-content:center; }
.stockbox { display:flex; align-items:baseline; gap:12px; border:1px solid var(--trait); border-radius:8px; padding:14px 18px; margin-top:16px; }
.stockbox > b { font-size:36px; line-height:1; } .stockbox > span { color:var(--encre-douce); }
.stockbox .min { margin-left:auto; display:flex; flex-direction:column; align-items:flex-end; font-size:13px; color:var(--gris); }
.stockbox .min b { color:var(--encre); font-size:16px; }
.ligne-info { display:flex; justify-content:space-between; align-items:center; padding:12px 0; border-bottom:1px solid var(--trait); }
.ligne-info:first-of-type { margin-top:8px; }
.bascule { display:inline-flex; border:1px solid var(--trait-net); border-radius:6px; overflow:hidden; font-size:13px; }
.bascule span { height:30px; padding:0 10px; display:flex; align-items:center; color:var(--gris); }
.bascule span.on { background:var(--accent-doux); color:var(--accent-sombre); font-weight:600; }
.detail { background:var(--douce); border-left:3px solid #DB2777; padding:10px 14px; border-radius:0 6px 6px 0; font-size:14px; line-height:1.55; }
""")


# ── Entrée (feuille du bas) ───────────────────────────────────────────
def entree(theme, sens='entree'):
    import re
    base = (ICI / f'3-stock-{theme}.html').read_text()
    corps = re.search(r'<body>(.*)</body>', base, re.S).group(1)
    e = sens == 'entree'
    c = corps + '<div class="voile"></div>'
    c += (f'<div class="feuille"><div class="poignee"></div><div style="display:flex;align-items:center;gap:12px">{vig("pilule", "#DB2777", 40)}'
          f'<div style="font-size:19px;font-weight:700">{"Entrée" if e else "Sortie"} — Ibuprofène 400</div></div>'
          f'<div class="champ-l">Quantité</div><div class="qchamp"><span>{ic("moins", 20)}</span><b>{"2" if e else "1"}</b><span>{ic("plus", 20)}</span></div>'
          f'<div class="muet" style="margin-top:6px">{"1 en stock, 3 après l’entrée" if e else "1 en stock, 0 après la sortie"}</div>'
          f'<div class="champ-l">Raison <span class="muet">(facultatif)</span></div>'
          f'<div class="zone">{"Courses du samedi" if e else "<span class=muet style=font-size:15px>Pour qui, pourquoi</span>"}</div>'
          + ('' if e else '<div class="avert">Passera sous le minimum : l’article rejoint « À racheter ».</div>')
          + f'<div style="display:flex;gap:10px;margin-top:18px"><span class="bouton" style="flex:1">Annuler</span>'
          f'<span class="bouton plein" style="flex:1.5">{ic("entree" if e else "sortie", 18)}{"Déclarer l’entrée" if e else "Déclarer la sortie"}</span></div></div>')
    page('5-entree' if e else '5-sortie', theme, c, STOCK_CSS + """
.feuille { position:absolute; left:0; right:0; bottom:0; background:var(--surface); border-radius:10px 10px 0 0; padding:10px 20px 26px; box-shadow:0 -10px 30px rgba(0,0,0,.2); }
.poignee { width:36px; height:4px; border-radius:2px; background:var(--trait-net); margin:0 auto 14px; }
.champ-l { margin:16px 0 6px; font-size:14px; color:var(--encre-douce); }
.qchamp { display:inline-flex; border:1px solid var(--trait-net); border-radius:6px; overflow:hidden; }
.qchamp span { width:52px; height:52px; display:flex; align-items:center; justify-content:center; color:var(--encre-douce); }
.qchamp b { width:96px; display:flex; align-items:center; justify-content:center; font-size:22px; border-left:1px solid var(--trait); border-right:1px solid var(--trait); }
.zone { border:2px solid var(--accent); border-radius:6px; min-height:70px; padding:10px 12px; }
.avert { margin-top:12px; background:var(--alerte-fond); color:var(--alerte-encre); border-radius:6px; padding:10px 12px; font-size:14px; }
""")


# ── Le volet ───────────────────────────────────────────────────────────
def volet(theme):
    import re
    base = (ICI / f'1-accueil-{theme}.html').read_text()
    corps = re.search(r'<body>(.*)</body>', base, re.S).group(1)
    c = corps + '<div class="voile"></div><aside class="volet">'
    c += (f'<div class="vt"><span class="logo" style="width:36px;height:36px;border-radius:8px">{ic("maison", 20)}</span>'
          f'<div style="flex:1"><div style="font-weight:700;color:#fff">Maison des Dupont</div><div style="font-size:12px">Lié au serveur</div></div></div>')
    for cle, lib, actif, extra in [('accueil', 'Accueil', True, ''), ('taches', 'Tâches', False, ''), ('agenda', 'Agenda', False, ''),
                                   ('foyer', 'Foyer', False, ''), ('stock', 'Stock', False, '<span class="pas">1</span>'), ('serveur', 'Serveur', False, '')]:
        c += f'<div class="lien{" actif" if actif else ""}">{ic(cle, 21)}<span style="flex:1">{lib}</span>{extra}</div>'
    c += '<div style="flex:1"></div><div class="sep"></div>'
    for cle, lib in [('reglage', 'Réglages'), ('apropos', 'À propos')]:
        c += f'<div class="lien">{ic(cle, 21)}{lib}</div>'
    c += ('<div class="moi"><span class="avatar" style="width:40px;height:40px">MD</span><div><div style="color:#fff;font-weight:600">Marie Dupont</div>'
          '<div style="font-size:12px">Administrateur</div></div></div></aside>')
    page('6-volet', theme, c, """
.volet { position:absolute; top:0; bottom:0; left:0; width:300px; background:var(--rail); color:var(--rail-encre); display:flex; flex-direction:column; padding:40px 12px 16px; }
.vt { display:flex; align-items:center; gap:12px; padding:0 8px 18px; }
.lien { display:flex; align-items:center; gap:14px; height:48px; padding:0 12px; border-radius:6px; font-size:15px; color:#d6e7e4; }
.lien.actif { background:var(--rail-actif); color:#fff; font-weight:600; box-shadow:inset 3px 0 0 var(--accent); }
.pas { min-width:20px; height:20px; border-radius:10px; background:var(--rouge); color:#fff; font-size:11px; font-weight:700; display:flex; align-items:center; justify-content:center; }
.sep { height:1px; background:rgba(255,255,255,.12); margin:8px 4px; }
.moi { display:flex; align-items:center; gap:12px; padding:12px 8px 0; margin-top:6px; border-top:1px solid rgba(255,255,255,.12); }
""")


def ean13_svg(code='3400930000007'):
    L = ['0001101', '0011001', '0010011', '0111101', '0100011', '0110001', '0101111', '0111011', '0110111', '0001011']
    G = [x[::-1].translate(str.maketrans('01', '10')) for x in L]
    G = [''.join('1' if b == '0' else '0' for b in x)[::-1] for x in L]
    R = [''.join('1' if b == '0' else '0' for b in x) for x in L]
    P = ['LLLLLL', 'LLGLGG', 'LLGGLG', 'LLGGGL', 'LGLLGG', 'LGGLLG', 'LGGGLL', 'LGLGLG', 'LGLGGL', 'LGGLGL'][int(code[0])]
    m = '101' + ''.join((L if P[i] == 'L' else G)[int(ch)] for i, ch in enumerate(code[1:7])) + '01010' + ''.join(R[int(ch)] for ch in code[7:]) + '101'
    gardes = {0, 1, 2, 45, 46, 47, 48, 49, 92, 93, 94}
    rects = ''.join(f'<rect x="{i + 11}" y="2" width="1" height="{52 if i in gardes else 46}"/>' for i, b in enumerate(m) if b == '1')
    t = (f'<text x="5" y="58">{code[0]}</text><text x="35" y="58" text-anchor="middle">{code[1:7]}</text>'
         f'<text x="82" y="58" text-anchor="middle">{code[7:]}</text>')
    return (f'<svg viewBox="0 0 117 62" style="width:230px;display:block;border-radius:4px"><rect width="117" height="62" fill="#fff"/>'
            f'<g fill="#000">{rects}</g><g font-size="10" font-family="ui-monospace,monospace" fill="#000">{t}</g></svg>')


EAN = ean13_svg()

if __name__ == '__main__':
    for th in ('clair', 'sombre'):
        accueil(th)
        taches(th)
        stock(th)
        fiche(th, code_en_image=(th == 'clair'))
        entree(th, 'entree' if th == 'clair' else 'sortie')
        volet(th)
    print('ok')
