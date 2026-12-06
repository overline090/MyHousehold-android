"""Maquettes : lier l'agenda du foyer à l'agenda du téléphone (style C6).

    python3 docs/mockups/agenda-telephone/generer.py && SOURCE=docs/mockups/agenda-telephone node docs/mockups/c6/rendre.js
"""
import sys
from pathlib import Path

ICI = Path(__file__).parent
sys.path.insert(0, str(ICI.parent / 'c6'))
import generer as c6  # noqa: E402
from generer import I, haut, ic  # noqa: E402

I['echange'] = '<path d="M4 8h14l-3-3M20 16H6l3 3"/>'
I['telephone'] = '<rect x="6" y="2" width="12" height="20" rx="2.5"/><path d="M11 18h2"/>'
I['cadenas'] = '<rect x="5" y="11" width="14" height="10" rx="2"/><path d="M8 11V7a4 4 0 0 1 8 0v4"/>'
I['attention'] = '<path d="M12 3 2 20h20z"/><path d="M12 10v4M12 17h.01"/>'
I['haut'] = '<path d="M12 19V5M6 11l6-6 6 6"/>'
I['bas'] = '<path d="M12 5v14M6 13l6 6 6-6"/>'
I['actualiser'] = '<path d="M20 11a8 8 0 1 0-2.3 5.7M20 4v7h-7"/>'
I['repete'] = '<path d="M17 2l3 3-3 3"/><path d="M4 11V9a4 4 0 0 1 4-4h12M7 22l-3-3 3-3"/><path d="M20 13v2a4 4 0 0 1-4 4H4"/>'

CSS = """
.retour { flex:none; display:flex; align-items:center; gap:6px; padding:12px 8px 0; color:var(--encre-douce); }
.carte { border:1px solid var(--trait); border-radius:8px; padding:12px 14px; background:var(--surface); }
.ligne { display:flex; align-items:center; gap:12px; }
.inter { width:46px; height:28px; border-radius:14px; background:var(--trait-net); position:relative; flex:none; }
.inter::after { content:''; position:absolute; top:4px; left:4px; width:20px; height:20px; border-radius:50%; background:#fff; }
.inter.oui { background:var(--accent); } .inter.oui::after { left:22px; background:var(--accent-encre); }
.schema { display:flex; align-items:center; justify-content:center; gap:14px; margin:10px 0 18px; }
.boite { width:112px; padding:14px 8px; border:1px solid var(--trait); border-radius:10px; text-align:center; font-size:13px; font-weight:600; background:var(--douce); }
.boite .g { margin:0 auto 8px; width:44px; height:44px; border-radius:10px; display:flex; align-items:center; justify-content:center; color:#fff; }
.puce { display:flex; gap:12px; margin:0 0 12px; }
.puce .n { flex:none; width:26px; height:26px; border-radius:50%; background:var(--accent-doux); color:var(--accent); display:flex; align-items:center; justify-content:center; }
.puce div { font-size:14px; color:var(--encre-douce); }
.puce b { color:var(--encre); font-weight:600; }
.feuille { position:absolute; left:0; right:0; bottom:0; background:var(--surface); border-radius:10px 10px 0 0; padding:10px 20px 26px; box-shadow:0 -10px 30px rgba(0,0,0,.2); }
.poignee { width:36px; height:4px; border-radius:2px; background:var(--trait-net); margin:0 auto 14px; }
.ft { font-size:19px; font-weight:700; }
.etat { display:flex; align-items:center; gap:10px; }
.point { width:10px; height:10px; border-radius:50%; background:#16a34a; flex:none; box-shadow:0 0 0 4px rgba(22,163,74,.15); }
.journal { font-size:14px; }
.journal .e { display:flex; gap:10px; padding:8px 0; border-bottom:1px solid var(--trait); }
.journal .e:last-child { border-bottom:0; }
.journal .i { flex:none; width:24px; height:24px; border-radius:6px; display:flex; align-items:center; justify-content:center; background:var(--douce); color:var(--encre-douce); }
.journal .i.att { background:var(--alerte-fond); color:var(--alerte); }
.journal .h { color:var(--gris); font-size:12px; }
.bandeau { display:flex; gap:10px; padding:10px 12px; border-radius:8px; background:var(--alerte-fond); color:var(--alerte-encre); font-size:14px; }
.bandeau svg { flex:none; margin-top:1px; }
.bandeau.info { background:var(--accent-doux); color:var(--encre-douce); }
.choix { display:flex; align-items:center; gap:12px; padding:10px 12px; border:1px solid var(--trait); border-radius:6px; margin-bottom:6px; }
.choix.actif { border:2px solid var(--accent); padding:9px 11px; background:var(--accent-doux); }
.radio { width:20px; height:20px; border-radius:50%; border:2px solid var(--trait-net); flex:none; display:flex; align-items:center; justify-content:center; }
.choix.actif .radio { border-color:var(--accent); }
.choix.actif .radio::after { content:''; width:10px; height:10px; border-radius:50%; background:var(--accent); }
.dialogue { position:absolute; left:24px; right:24px; top:210px; background:var(--surface); border-radius:12px; padding:22px 22px 14px; box-shadow:0 20px 50px rgba(0,0,0,.3); }
.dialogue .actions { display:flex; justify-content:flex-end; gap:6px; margin-top:16px; }
.lien { color:var(--accent); font-weight:600; padding:10px 12px; }
/* Une app d'agenda quelconque, pour l'aperçu. */
.ag-tete { flex:none; display:flex; align-items:center; gap:14px; padding:12px 16px; border-bottom:1px solid var(--trait); font-size:18px; font-weight:600; }
.ag-jour { display:flex; gap:12px; padding:10px 16px 4px; }
.ag-date { width:44px; flex:none; text-align:center; }
.ag-date .j { font-size:11px; color:var(--gris); text-transform:uppercase; font-weight:600; }
.ag-date .n { font-size:22px; font-weight:600; }
.ag-ev { border-radius:6px; padding:7px 10px; margin-bottom:6px; color:#fff; font-size:14px; }
.ag-ev .s { font-size:12px; opacity:.9; }
.legende { display:flex; flex-wrap:wrap; gap:12px; padding:12px 16px; border-top:1px solid var(--trait); font-size:13px; color:var(--encre-douce); }
.legende span { display:inline-flex; align-items:center; gap:6px; }
.legende i { width:12px; height:12px; border-radius:3px; display:inline-block; }
"""

TEAL = '#0F766E'


def page(nom, theme, contenu):
    html = f"""<!doctype html><html lang="fr"><head><meta charset="utf-8"><title>{nom}</title>
<style>{c6.css(c6.JETONS[theme])}{CSS}</style></head><body>{contenu}</body></html>"""
    # Les guillemets ne se séparent pas de leur mot.
    html = html.replace('« ', '«\u00a0').replace(' »', '\u00a0»')
    (ICI / f'{nom}-{theme}.html').write_text(html)


def statut():
    return '<div class="statut"><span>9:41</span><span>▲ ● ■</span></div>'


def sous_page(titre, retour='Réglages'):
    return (statut() + f'<div class="retour">{ic("retour", 22)}<span>{retour}</span></div>'
            f'<div class="tete" style="padding-top:6px"><h1>{titre}</h1></div>')


# ── 1. Réglages : la nouvelle entrée ───────────────────────────────────
def reglages(theme, lie=False):
    c = haut() + '<div class="tete"><h1>Réglages</h1></div><div class="corps" style="gap:10px">'
    c += ('<div class="carte ligne"><span class="avatar" style="width:44px;height:44px;font-size:15px">MD</span>'
          '<div style="flex:1"><div class="titre">Marie Dupont</div><div class="sous" style="font-size:14px">Administrateur</div></div>'
          '<span style="color:var(--accent);font-weight:600;font-size:14px">Modifier</span></div>')
    c += '<div class="section" style="margin:8px 0 0">Apparence</div>'
    c += ('<div style="display:flex;border:1px solid var(--trait-net);border-radius:20px;overflow:hidden;font-size:14px;font-weight:500">'
          '<span style="flex:1;text-align:center;padding:9px;background:var(--accent-doux);border-right:1px solid var(--trait-net)">✓ Automatique</span>'
          '<span style="flex:1;text-align:center;padding:9px;border-right:1px solid var(--trait-net)">Clair</span>'
          '<span style="flex:1;text-align:center;padding:9px">Sombre</span></div>')
    c += '<div class="section" style="margin:8px 0 0">Rappels et accueil</div>'
    c += '<div class="carte ligne"><span style="flex:1">Rappels de tâches</span><span class="muet" style="font-weight:600">1 h avant</span></div>'
    c += '<div class="section" style="margin:8px 0 0">Agenda</div>'
    valeur = ('<span style="color:var(--accent);font-weight:600;font-size:13px">Lié · à jour</span>' if lie
              else '<span class="muet" style="font-weight:600">Non lié</span>')
    c += (f'<div class="carte ligne" style="border-color:var(--accent);box-shadow:0 0 0 1px var(--accent)">'
          f'<span style="color:var(--accent)">{ic("echange", 20)}</span>'
          f'<div style="flex:1"><div>Agenda du téléphone</div><div class="sous">Les rendez-vous du foyer dans Google Agenda, Samsung, Outlook…</div></div>{valeur}</div>')
    c += '<div class="section" style="margin:8px 0 0">Application</div>'
    c += '<div class="carte ligne"><span style="flex:1">Mise à jour</span><span class="muet" style="font-weight:600">À jour</span></div>'
    c += '</div>'
    page('1-reglages', theme, c)


# ── 2. Avant de lier ───────────────────────────────────────────────────
def presentation(theme):
    c = sous_page('Agenda du téléphone') + '<div class="corps">'
    c += (f'<div class="schema"><div class="boite"><div class="g" style="background:{TEAL}">{ic("maison", 22)}</div>Agenda du foyer</div>'
          f'<span style="color:var(--accent)">{ic("echange", 30)}</span>'
          f'<div class="boite"><div class="g" style="background:#475569">{ic("telephone", 22)}</div>Agenda du téléphone</div></div>')
    for n, (t, s) in enumerate([
        ('Un agenda « Maison des Dupont » apparaît sur le téléphone',
         'Dans l’app d’agenda que vous utilisez déjà : Google Agenda, Samsung, Outlook…'),
        ('Ce que vous y ajoutez ou changez revient au foyer',
         'Un rendez-vous ajouté dans cet agenda-là est un rendez-vous du foyer, comme si vous l’aviez créé ici.'),
        ('Vos autres agendas ne sont pas touchés',
         'MyHousehold ne lit et ne modifie que le sien. Rien ne part chez Google ni ailleurs.'),
    ], 1):
        c += f'<div class="puce"><span class="n" style="font-weight:700;font-size:13px">{n}</span><div><b>{t}</b><br>{s}</div></div>'
    c += '<div style="flex:1"></div>'
    c += f'<span class="bouton plein" style="width:100%">{ic("echange", 18)}Lier l’agenda du téléphone</span>'
    c += '<div class="muet" style="text-align:center;margin-top:10px">Se retire à tout moment : les rendez-vous du foyer, eux, ne bougent pas.</div>'
    c += '</div>'
    page('2-presentation', theme, c)


# ── 3. Juste avant la demande d'Android ────────────────────────────────
def permission(theme):
    c = sous_page('Agenda du téléphone') + '<div class="corps"></div><div class="voile"></div>'
    c += '<div class="feuille"><div class="poignee"></div>'
    c += (f'<div class="ligne"><span class="vig" style="width:44px;height:44px;border-radius:10px;background:{TEAL}">{ic("agenda", 22)}</span>'
          '<div class="ft">Android va vous demander l’accès à l’agenda</div></div>')
    c += ('<div style="margin-top:12px;font-size:15px;color:var(--encre-douce)">Android ne sait pas donner l’accès à un seul agenda : '
          'il demande pour tous. MyHousehold, lui, ne s’occupe que du sien, « Maison des Dupont ».</div>')
    c += '<div class="muet" style="margin-top:10px">Sans cet accès, rien ne change : le foyer garde son agenda dans l’app.</div>'
    c += ('<div style="display:flex;gap:10px;margin-top:18px"><span class="bouton" style="flex:1">Annuler</span>'
          '<span class="bouton plein" style="flex:1.5">Continuer</span></div></div>')
    page('3-permission', theme, c)


def options(lecture_seule=False):
    c = '<div class="section">Ce que j’ajoute sur le téléphone</div>'
    if lecture_seule:
        c += ('<div class="bandeau">' + ic('cadenas', 18) + '<div>Votre statut ne permet pas de créer ni de changer les rendez-vous : '
              'l’agenda du téléphone est en lecture seule.</div></div>')
        return c
    c += ('<div class="choix actif"><span class="radio"></span><div><div class="titre">Visible par le foyer</div>'
          '<div class="sous">Sauf si vous le marquez « privé » dans l’agenda du téléphone.</div></div></div>')
    c += ('<div class="choix"><span class="radio"></span><div><div class="titre">Privé</div>'
          '<div class="sous">Le foyer voit que vous êtes pris, pas pourquoi.</div></div></div>')
    return c


# ── 4. Lié ─────────────────────────────────────────────────────────────
def lie(theme, lecture_seule=False, nom='4-lie'):
    c = sous_page('Agenda du téléphone') + '<div class="corps">'
    c += ('<div class="carte"><div class="etat"><span class="point"></span><div style="flex:1"><div class="titre">À jour</div>'
          '<div class="sous">Il y a 2 min · 38 rendez-vous dans « Maison des Dupont »</div></div>'
          f'<span class="carre" style="width:40px;height:40px">{ic("actualiser", 18)}</span></div></div>')
    c += options(lecture_seule)
    c += '<div class="section">Derniers échanges</div><div class="journal">'
    entrees = [('haut', '', '« Kiné — Paul » ajouté depuis le téléphone', 'Aujourd’hui, 10:42'),
               ('bas', '', '3 rendez-vous du foyer mis à jour sur le téléphone', 'Aujourd’hui, 10:40'),
               ('attention', 'att', '« Réunion parents » fait partie d’une série : elle se change sur le site. Le téléphone a été remis comme avant.', 'Hier, 18:05'),
               ('repete', 'att', '« Piscine » se répète : les répétitions restent sur le téléphone, sans aller au foyer.', 'Lundi, 09:12')]
    if lecture_seule:
        entrees = [entrees[1], ('attention', 'att', '« Dentiste — Lou » changé sur le téléphone : remis comme avant, faute de droit.', 'Hier, 18:05')]
    for icone, cls, t, h in entrees:
        c += f'<div class="e"><span class="i {cls}">{ic(icone, 15)}</span><div><div>{t}</div><div class="h">{h}</div></div></div>'
    c += '</div><div style="flex:1"></div>'
    c += '<span class="bouton danger" style="width:100%">Retirer l’agenda du téléphone</span>'
    c += '</div>'
    page(nom, theme, c)


# ── 5. Ce qu'on voit dans l'agenda du téléphone ────────────────────────
def apercu(theme):
    c = statut() + f'<div class="ag-tete">{ic("menu", 22)}<span style="flex:1">Mai</span>{ic("chercher", 20)}</div>'
    c += '<div class="corps" style="padding:0">'
    c += '<div class="muet" style="padding:8px 16px;background:var(--douce);border-bottom:1px solid var(--trait)">Aperçu : n’importe quelle app d’agenda du téléphone</div>'
    jours = [('Lun', '26', [(TEAL, 'Dentiste — Lou', '15:30 – 16:15 · Cabinet Martin'), ('#2563eb', 'Point équipe', '17:00 – 17:30 · agenda du travail')]),
             ('Mar', '27', [(TEAL, 'Réunion parents', '18:00 – 19:30 · École')]),
             ('Jeu', '29', [(TEAL, 'Kiné — Paul', '08:30 – 09:15 · ajouté depuis le téléphone'), ('#2563eb', 'Dentiste (moi)', '12:30 – 13:00 · agenda personnel')]),
             ('Sam', '31', [(TEAL, 'Anniversaire de Léa', 'Toute la journée')])]
    for j, n, evs in jours:
        c += f'<div class="ag-jour"><div class="ag-date"><div class="j">{j}</div><div class="n">{n}</div></div><div style="flex:1">'
        for coul, t, s in evs:
            c += f'<div class="ag-ev" style="background:{coul}"><div style="font-weight:600">{t}</div><div class="s">{s}</div></div>'
        c += '</div></div>'
    c += '<div style="flex:1"></div>'
    c += (f'<div class="legende"><span><i style="background:{TEAL}"></i>Maison des Dupont — lié au foyer</span>'
          '<span><i style="background:#2563eb"></i>Vos autres agendas — pas touchés</span></div>')
    c += '</div>'
    page('5-apercu', theme, c)


# ── 6. Beaucoup de suppressions d'un coup ──────────────────────────────
def suppressions(theme):
    c = sous_page('Agenda du téléphone') + '<div class="corps"></div><div class="voile"></div>'
    c += '<div class="dialogue">'
    c += '<div class="ft" style="font-size:20px">12 rendez-vous supprimés sur le téléphone</div>'
    c += ('<div style="margin-top:10px;color:var(--encre-douce)">Ils ont disparu d’un coup de l’agenda « Maison des Dupont ». '
          'Les supprimer aussi pour tout le foyer ?</div>')
    c += '<div class="muet" style="margin-top:8px">Garder : ils reviennent sur le téléphone à la prochaine synchro.</div>'
    c += '<div class="actions"><span class="lien">Les garder</span><span class="lien" style="color:var(--rouge)">Supprimer du foyer</span></div>'
    c += '</div>'
    page('6-suppressions', theme, c)


# ── 8. Accès refusé ────────────────────────────────────────────────────
def refus(theme):
    c = sous_page('Agenda du téléphone') + '<div class="corps">'
    c += ('<div class="bandeau" style="margin-top:6px">' + ic('attention', 18) +
          '<div><b>Android refuse l’accès à l’agenda.</b><br>Il ne repose plus la question : '
          'l’accès se donne dans les réglages du téléphone, rubrique Autorisations › Agenda.</div></div>')
    c += '<div style="flex:1"></div>'
    c += '<span class="bouton plein" style="width:100%">Ouvrir les réglages du téléphone</span>'
    c += '</div>'
    page('8-refus', theme, c)


if __name__ == '__main__':
    reglages('clair')
    presentation('clair')
    presentation('sombre')
    permission('clair')
    lie('clair')
    lie('sombre')
    apercu('clair')
    suppressions('clair')
    lie('clair', lecture_seule=True, nom='7-lecture-seule')
    refus('clair')
    print('ok')
