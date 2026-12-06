"""Maquettes : ajouter quelqu'un au foyer depuis le téléphone (style C6).

    python3 docs/mockups/inviter/generer.py && SOURCE=docs/mockups/inviter node docs/mockups/c6/rendre.js

`qr.svg` est un exemple de QR code d'invitation, fait une fois avec la
bibliothèque `qrcode` du serveur.
"""
import sys
from pathlib import Path

ICI = Path(__file__).parent
sys.path.insert(0, str(ICI.parent / 'c6'))
import generer as c6  # noqa: E402
from generer import I, haut, ic  # noqa: E402

I['partager'] = '<circle cx="18" cy="5" r="3"/><circle cx="6" cy="12" r="3"/><circle cx="18" cy="19" r="3"/><path d="m8.6 13.5 6.8 4M15.4 6.5l-6.8 4"/>'
I['copier'] = '<rect x="9" y="9" width="12" height="12" rx="2"/><path d="M5 15V5a2 2 0 0 1 2-2h10"/>'
I['invitation'] = '<rect x="3" y="5" width="18" height="14" rx="2"/><path d="m3 7 9 6 9-6"/>'
I['qr'] = '<rect x="4" y="4" width="6" height="6" rx="1"/><rect x="14" y="4" width="6" height="6" rx="1"/><rect x="4" y="14" width="6" height="6" rx="1"/><path d="M14 14h2v2h-2zM18 18h2v2h-2zM14 18h2M18 14h2"/>'

QR = (ICI / 'qr.svg').read_text()

CSS = """
.membre { display:flex; align-items:center; gap:12px; padding:11px 4px; border-bottom:1px solid var(--trait); }
.pastille { width:40px; height:40px; border-radius:50%; color:#fff; font-weight:700; font-size:14px; display:flex; align-items:center; justify-content:center; flex:none; }
.code { font-family:ui-monospace,'SF Mono',Menlo,monospace; font-weight:700; letter-spacing:.06em; }
.g { width:40px; height:40px; border:1px solid var(--trait-net); border-radius:6px; display:flex; align-items:center; justify-content:center; color:var(--encre-douce); background:var(--surface); flex:none; }
.g.poub { border-color:var(--rouge-trait); background:var(--rouge-doux); color:var(--rouge); }
.note { margin-top:14px; font-size:14px; color:var(--gris); }
.feuille { position:absolute; left:0; right:0; bottom:0; background:var(--surface); border-radius:10px 10px 0 0; padding:10px 20px 26px; box-shadow:0 -10px 30px rgba(0,0,0,.2); }
.poignee { width:36px; height:4px; border-radius:2px; background:var(--trait-net); margin:0 auto 14px; }
.ft { font-size:19px; font-weight:700; }
.champ-l { margin:16px 0 6px; font-size:14px; color:var(--encre-douce); }
.choix { display:flex; align-items:center; gap:12px; padding:10px 12px; border:1px solid var(--trait); border-radius:6px; margin-bottom:6px; }
.choix.actif { border:2px solid var(--accent); padding:9px 11px; background:var(--accent-doux); }
.radio { width:20px; height:20px; border-radius:50%; border:2px solid var(--trait-net); flex:none; display:flex; align-items:center; justify-content:center; }
.choix.actif .radio { border-color:var(--accent); }
.choix.actif .radio::after { content:''; width:10px; height:10px; border-radius:50%; background:var(--accent); }
.retour { flex:none; display:flex; align-items:center; gap:6px; padding:12px 8px 0; color:var(--encre-douce); }
.cadre-qr { align-self:center; background:#fff; padding:10px; border-radius:8px; border:1px solid var(--trait); }
.cadre-qr svg { width:196px; height:196px; display:block; }
.grand-code { text-align:center; font-size:30px; margin:12px 0 2px; }
.etapes { margin:14px 0 0; padding:12px 14px; background:var(--douce); border:1px solid var(--trait); border-radius:8px; font-size:14px; color:var(--encre-douce); }
.etapes ol { margin:6px 0 0; padding-left:20px; } .etapes li { margin:3px 0; }
"""

MEMBRES = [('MD', '#0D9488', 'Marie Dupont', 'Administrateur'), ('PD', '#7C3AED', 'Paul Dupont', 'Adulte'),
           ('LD', '#DB2777', 'Léa Dupont', 'Enfant')]


def page(nom, theme, contenu):
    html = f"""<!doctype html><html lang="fr"><head><meta charset="utf-8"><title>{nom}</title>
<style>{c6.css(c6.JETONS[theme])}{CSS}</style></head><body>{contenu}</body></html>"""
    (ICI / f'{nom}-{theme}.html').write_text(html)


def foyer(local=False):
    c = haut()
    c += f'<div class="tete"><h1>Maison des Dupont</h1><span class="carre plein">{ic("plus", 22)}</span></div>'
    c += '<div class="corps"><div class="section">Membres</div>'
    for ini, coul, nom, statut in (MEMBRES[:1] if local else MEMBRES):
        c += f'<div class="membre"><span class="pastille" style="background:{coul}">{ini}</span><div><div class="titre">{nom}</div><div class="sous">{statut}</div></div></div>'
    if not local:
        c += '<div class="section"><span>Invitations en cours</span><span>1</span></div>'
        c += (f'<div class="membre"><span class="g" style="color:var(--accent);border-color:var(--accent)">{ic("invitation", 19)}</span>'
              f'<div style="flex:1"><div class="code">K7QM-2XPA</div><div class="sous">Adulte · expire dans 6 jours</div></div>'
              f'<span class="g">{ic("qr", 18)}</span><span class="g poub">{ic("poubelle", 17)}</span></div>')
        c += '<div class="note">Les statuts et leurs droits se configurent sur l’interface web du serveur.</div>'
        c += '<div class="section">Contributions · 30 derniers jours</div>'
        for ini, coul, nom, _ in MEMBRES:
            n = {'MD': 23, 'PD': 17, 'LD': 9}[ini]
            c += (f'<div style="display:flex;align-items:center;gap:10px;padding:5px 0"><span style="width:56px">{nom.split()[0]}</span>'
                  f'<span style="flex:1;height:6px;border-radius:3px;background:var(--trait)"><span style="display:block;height:6px;border-radius:3px;width:{n * 100 // 23}%;background:{coul}"></span></span>'
                  f'<span class="muet" style="width:22px;text-align:right">{n}</span></div>')
    else:
        c += '<div class="note">Ce foyer est local à ce téléphone.</div>'
    c += '</div>'
    return c


def ajouter(theme):
    c = foyer() + '<div class="voile"></div><div class="feuille"><div class="poignee"></div>'
    c += '<div class="ft">Ajouter quelqu’un au foyer</div>'
    c += '<div class="sous" style="font-size:14px;margin-top:4px">Un code à lui donner : la personne crée son compte avec, dans l’app, sur son téléphone.</div>'
    c += '<div class="champ-l">Son statut</div>'
    for nom, droits, actif in [('Administrateur', 'Tous les droits', False), ('Adulte', 'Gère les tâches et les rendez-vous', True),
                               ('Enfant', 'Fait les tâches', False), ('Invité', 'Consulte seulement', False)]:
        c += f'<div class="choix{" actif" if actif else ""}"><span class="radio"></span><div><div class="titre">{nom}</div><div class="sous">{droits}</div></div></div>'
    c += '<div class="muet" style="margin-top:8px">Le code sert une fois, pendant 7 jours.</div>'
    c += ('<div style="display:flex;gap:10px;margin-top:16px"><span class="bouton" style="flex:1">Annuler</span>'
          f'<span class="bouton plein" style="flex:1.5">{ic("invitation", 18)}Créer le code</span></div></div>')
    page('7-ajouter', theme, c)


def code(theme):
    c = '<div class="statut"><span>9:41</span><span>▲ ● ■</span></div>'
    c += f'<div class="retour">{ic("retour", 22)}<span>Foyer</span></div>'
    c += '<div class="tete" style="padding-top:6px"><h1>Invitation</h1></div>'
    c += '<div class="corps">'
    c += f'<div class="cadre-qr">{QR}</div>'
    c += '<div class="grand-code code">K7QM-2XPA</div>'
    c += '<div class="sous" style="text-align:center">Adulte · jusqu’au 13 décembre · une personne</div>'
    c += ('<div class="etapes"><b style="color:var(--encre)">Sur son téléphone</b><ol>'
          '<li>Installer MyHousehold.</li>'
          '<li>« Scanner le QR code du serveur » et viser celui-ci : le code est déjà rempli.</li></ol>'
          '<div style="margin-top:6px">Pas à côté ? « Partager » lui envoie l’adresse du serveur et le code.</div></div>')
    c += (f'<div style="display:flex;gap:10px;margin-top:16px"><span class="bouton" style="flex:1">{ic("copier", 18)}Copier le code</span>'
          f'<span class="bouton plein" style="flex:1">{ic("partager", 18)}Partager</span></div>')
    c += '</div>'
    page('8-code', theme, c)


def sans_serveur(theme):
    c = foyer(local=True) + '<div class="voile"></div><div class="feuille"><div class="poignee"></div>'
    c += '<div style="display:flex;align-items:center;gap:12px"><span class="g" style="width:44px;height:44px;color:var(--accent);border-color:var(--accent)">' + ic('serveur', 22) + '</span>'
    c += '<div class="ft">Il faut un serveur</div></div>'
    c += ('<div style="margin-top:12px;font-size:15px;color:var(--encre-douce)">Ce foyer n’existe que sur ce téléphone. Pour y ajouter quelqu’un, '
          'il faut un serveur à la maison : chacun a alors son compte, sur son propre téléphone, et voit les mêmes tâches.</div>'
          '<div class="muet" style="margin-top:10px">Ce que vous avez déjà saisi part avec vous sur le serveur.</div>')
    c += ('<div style="display:flex;gap:10px;margin-top:18px"><span class="bouton" style="flex:1">Plus tard</span>'
          f'<span class="bouton plein" style="flex:1.5">{ic("serveur", 18)}Lier un serveur</span></div></div>')
    page('9-sans-serveur', theme, c)


if __name__ == '__main__':
    page('6-foyer', 'clair', foyer())
    ajouter('clair')
    ajouter('sombre')
    code('clair')
    code('sombre')
    sans_serveur('clair')
    print('ok')
