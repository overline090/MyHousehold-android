"""Maquettes : tâches longues et date de début des tâches de fond (style C6).

    python3 docs/mockups/longues/generer.py && SOURCE=docs/mockups/longues node docs/mockups/c6/rendre.js
"""
import sys
from pathlib import Path

ICI = Path(__file__).parent
sys.path.insert(0, str(ICI.parent / 'c6'))
import generer as c6  # noqa: E402
from generer import I, ic  # noqa: E402

I['chantier'] = '<path d="M3 21h18M5 21V11l7-5 7 5v10"/><path d="M9 21v-6h6v6"/>'
I['drapeau'] = '<path d="M5 21V4M5 4h11l-2 4 2 4H5"/>'
I['calendrier'] = '<rect x="3" y="5" width="18" height="16" rx="2"/><path d="M8 3v4M16 3v4M3 10h18"/>'
I['sablier'] = '<path d="M7 3h10M7 21h10M8 3c0 5 8 5 8 9s-8 4-8 9M16 3c0 5-8 5-8 9s8 4 8 9"/>'
I['annuler'] = '<path d="M4 9h11a5 5 0 0 1 0 10h-4"/><path d="M8 5 4 9l4 4"/>'

CSS = """
.barre-fiche { flex:none; height:56px; display:flex; align-items:center; padding:0 6px; color:var(--encre); }
.barre-fiche .ib { width:48px; height:48px; display:flex; align-items:center; justify-content:center; }
.carte { border:1px solid var(--trait); border-radius:8px; padding:12px 14px; background:var(--surface); }
.ligne { display:flex; align-items:center; gap:12px; }
.filtres { display:flex; gap:6px; margin:2px -16px 6px; padding:0 16px; overflow:hidden; flex:none; }
.filtres span { flex:none; height:36px; padding:0 11px; border:1px solid var(--trait-net); border-radius:6px; display:flex; align-items:center; gap:6px; font-size:14px; background:var(--surface); }
.filtres span b { font-weight:600; color:var(--gris); }
.filtres span.actif { background:var(--accent-doux); border-color:var(--accent); color:var(--accent-sombre); font-weight:600; }
.filtres span.actif b { color:var(--accent-sombre); }
.groupe { display:flex; align-items:center; gap:9px; margin:14px 0 4px; font-size:15px; }
.groupe i { width:4px; height:17px; border-radius:2px; }
.petit { height:36px; padding:0 11px; font-size:14px; }
.bande { display:flex; gap:4px; margin-top:10px; }
.bande div { flex:1; display:flex; flex-direction:column; align-items:center; gap:3px; font-size:10px; color:var(--gris); }
.bande i { width:100%; height:22px; border-radius:4px; background:var(--douce); border:1px solid var(--trait); }
.bande i.ok { background:var(--accent); border-color:var(--accent); }
.bande div.auj i { border:2px solid var(--accent); }
.bande div.auj { color:var(--accent-sombre); font-weight:700; }
.chiffres { display:flex; gap:8px; margin-top:12px; }
.chiffres div { flex:1; border:1px solid var(--trait); border-radius:8px; padding:8px 11px; font-size:13px; color:var(--encre-douce); background:var(--surface); }
.chiffres div b { display:block; font-size:20px; line-height:1.25; color:var(--encre); }
.chiffres div.ambre b { color:var(--alerte); }
.journal { display:flex; gap:12px; padding:9px 0; border-bottom:1px solid var(--trait); font-size:14px; }
.journal:last-child { border-bottom:0; }
.journal b { width:78px; flex:none; font-weight:600; }
.journal .note { color:var(--encre-douce); }
.seg { flex:none; display:flex; border:1px solid var(--trait-net); border-radius:6px; overflow:hidden; font-size:13px; font-weight:500; }
.seg span { flex:1; display:flex; align-items:center; justify-content:center; height:40px; border-right:1px solid var(--trait-net); color:var(--encre-douce); }
.seg span:last-child { border-right:0; }
.seg span.on { background:var(--accent-doux); color:var(--accent-sombre); font-weight:600; }
.lbl { margin:16px 0 6px; font-size:12px; font-weight:700; letter-spacing:.08em; text-transform:uppercase; color:var(--gris); }
.champ { border:1px solid var(--trait-net); border-radius:6px; min-height:52px; display:flex; align-items:center; padding:0 12px; gap:10px; background:var(--surface); position:relative; }
.champ small { position:absolute; top:-8px; left:9px; background:var(--fond); padding:0 4px; font-size:12px; color:var(--encre-douce); }
.champ.actif { border:2px solid var(--accent); }
.champ.actif small { color:var(--accent-sombre); }
.puces { display:flex; gap:6px; flex-wrap:wrap; }
.puces span { height:34px; padding:0 12px; border:1px solid var(--trait-net); border-radius:8px; display:flex; align-items:center; font-size:14px; background:var(--surface); }
.puces span.on { background:var(--accent-doux); border-color:var(--accent); color:var(--accent-sombre); font-weight:600; }
.aide { font-size:13px; color:var(--encre-douce); margin-top:6px; line-height:1.45; }
.encart { background:var(--accent-doux); border-radius:8px; padding:10px 12px; font-size:14px; color:var(--encre-douce); margin-top:14px; }
.encart b { color:var(--encre); }
.boite { position:absolute; left:24px; right:24px; top:250px; background:var(--surface); border-radius:10px; padding:20px 20px 12px; box-shadow:0 12px 40px rgba(0,0,0,.3); }
.boite h2 { margin:0 0 10px; font-size:19px; }
.boite .act { display:flex; justify-content:flex-end; gap:6px; margin-top:16px; }
.lien { color:var(--accent); font-weight:600; font-size:14px; height:40px; padding:0 12px; display:flex; align-items:center; }
.feuille { position:absolute; left:0; right:0; bottom:0; background:var(--surface); border-radius:10px 10px 0 0; padding:10px 20px 22px; box-shadow:0 -10px 30px rgba(0,0,0,.2); }
.poignee { width:36px; height:4px; border-radius:2px; background:var(--trait-net); margin:0 auto 14px; }
.fait { display:flex; align-items:center; gap:10px; border:1px solid var(--accent); background:var(--accent-doux); color:var(--accent-sombre); border-radius:6px; padding:0 6px 0 14px; height:48px; font-weight:600; }
.fait span.l { flex:1; display:flex; align-items:center; gap:8px; }
.attente { opacity:.6; }
.inter { width:46px; height:28px; border-radius:14px; background:var(--trait-net); position:relative; flex:none; }
.inter::after { content:''; position:absolute; top:4px; left:4px; width:20px; height:20px; border-radius:50%; background:#fff; }
.inter.oui { background:var(--accent); } .inter.oui::after { left:22px; background:var(--accent-encre); }
"""


def page(nom, theme, contenu):
    c6.page(nom, theme, contenu, CSS)
    src = c6.ICI / f'{nom}-{theme}.html'
    (ICI / src.name).write_text(src.read_text())
    src.unlink()


def statut():
    return '<div class="statut"><span>9:41</span><span>▲ ● ■</span></div>'


def rang(titre, sous, etat=None, cls='', etq='', bouton=''):
    e = f'<div class="sous" style="color:{etat[1]};font-weight:600">{etat[0]}</div>' if etat else ''
    return (f'<div class="rang {cls}"><div style="flex:1;min-width:0"><div class="titre">{titre}</div>'
            f'<div class="sous">{sous}</div>{e}</div>{etq}{bouton}</div>')


ROUGE, AMBRE, GRIS, VERT = 'var(--rouge)', 'var(--alerte)', 'var(--gris)', 'var(--accent-sombre)'


# ── 1. La liste des tâches, avec les longues et une tâche de fond pas encore commencée ──
def taches(theme):
    c = c6.haut()
    c += f'<div class="tete"><h1>Tâches</h1><span class="carre">{ic("chercher", 20)}</span><span class="carre plein">{ic("plus", 22)}</span></div>'
    c += '<div class="corps">'
    c += ('<div class="filtres"><span class="actif">Tout <b>8</b></span><span>Récurrentes <b>3</b></span>'
          '<span>De fond <b>2</b></span><span>Ponctuelles <b>2</b></span><span>Longues <b>1</b></span></div>')
    c += '<div class="groupe"><i style="background:#D97706"></i><b>Jardin</b><span class="muet">3</span></div>'
    c += ('<div class="rang" style="display:block"><div class="titre">Rénover la terrasse</div>'
          '<div class="sous">Longue · avant le 31 janvier · reste 52 jours</div>'
          '<div class="ligne" style="margin-top:6px"><span class="sous" style="flex:1;color:var(--accent-sombre);font-weight:600">9 jours de travail · hier, Paul</span>'
          f'<span class="bouton contour petit">{ic("coche", 17)}Fait aujourd’hui</span></div></div>')
    c += rang('Tailler la haie', 'À refaire tous les 3 mois', ('Commence le 1er mars', GRIS), cls='attente',
              etq='<span class="etq neutre">De fond</span>')
    c += rang('Tondre la pelouse', 'Chaque samedi — en pause', None, cls='attente')
    c += '<div class="groupe"><i style="background:var(--trait-net)"></i><b>Sans groupe</b><span class="muet">2</span></div>'
    c += rang('Changer les draps', 'À refaire tous les 14 jours', ('Il y a 13 jours', AMBRE), cls='ambre',
              etq='<span class="etq neutre">De fond</span>')
    c += rang('Changer le fusible du garage', 'Une seule fois — avant le 15 novembre', ('En retard de 25 jours', ROUGE), cls='rouge',
              etq='<span class="etq rouge">Urgente</span>')
    c += '</div>' + c6.onglets('taches')
    page('1-taches', theme, c)


# ── 2. La fiche d'une tâche longue ─────────────────────────────────────
JOURS = [('V', 27, 0), ('S', 28, 1), ('D', 29, 1), ('L', 30, 0), ('M', 1, 0), ('M', 2, 1), ('J', 3, 0),
         ('V', 4, 0), ('S', 5, 1), ('D', 6, 1), ('L', 7, 0), ('M', 8, 0), ('M', 9, 1), ('J', 10, 0)]


def fiche_tete():
    c = statut()
    c += (f'<div class="barre-fiche"><span class="ib">{ic("retour", 24)}</span><span style="flex:1"></span>'
          f'<span class="ib">{ic("crayon", 21)}</span><span class="ib" style="color:var(--rouge)">{ic("poubelle", 21)}</span></div>')
    c += '<div class="corps" style="padding-top:2px">'
    c += (f'<div style="display:flex;align-items:center;gap:14px">{c6.vig("chantier", "#D97706", 52, 10)}'
          '<div><div style="font-size:22px;font-weight:700;line-height:1.2">Rénover la terrasse</div>'
          '<div class="muet">Jardin · Longue · Marie et Paul</div></div></div>')
    return c


def bande(fait_aujourdhui=False):
    c = '<div class="bande">'
    for l, d, ok in JOURS:
        auj = d == 10
        c += f'<div class="{"auj" if auj else ""}"><i class="{"ok" if ok or (auj and fait_aujourdhui) else ""}"></i>{l}</div>'
    return c + '</div>'


def fiche(theme, fait=False):
    c = fiche_tete()
    c += ('<div class="chiffres"><div>Travaillé<b>' + ('10' if fait else '9') + ' jours</b></div>'
          '<div>Depuis le<b>3 nov.</b></div><div>Reste<b>52 jours</b></div></div>')
    if fait:
        c += (f'<div class="fait" style="margin-top:14px"><span class="l">{ic("coche", 19)}Fait aujourd’hui — Marie</span>'
              f'<span class="lien" style="height:36px">{ic("annuler", 16)}&nbsp;Annuler</span></div>')
        c += ('<div class="champ actif" style="margin-top:12px"><small>Ce qui a été fait (facultatif)</small>'
              '<span>Fixé les lambourdes côté maison|</span></div>')
        c += '<div style="display:flex;gap:8px;margin-top:10px"><span class="bouton" style="flex:1">Terminée…</span></div>'
    else:
        c += (f'<div style="display:flex;gap:8px;margin-top:14px"><span class="bouton plein" style="flex:1.4">{ic("coche", 18)}Fait aujourd’hui</span>'
              f'<span class="bouton" style="flex:1">{ic("drapeau", 17)}Terminée…</span></div>')
    c += '<div class="section" style="margin-top:18px">Les deux dernières semaines</div>' + bande(fait)
    c += '<div class="section" style="margin-top:16px">Journal</div>'
    lignes = [('Hier', 'Paul', 'Poncé les lames du fond'), ('Dim. 6', 'Marie et Paul', 'Démonté la rambarde'),
              ('Sam. 5', 'Paul', ''), ('Mar. 2', 'Marie', 'Commandé le bois')]
    if fait:
        lignes = [('Aujourd’hui', 'Marie', 'Fixé les lambourdes côté maison')] + lignes[:3]
    for j, qui, note in lignes:
        c += f'<div class="journal"><b>{j}</b><div><div>{qui}</div>' + (f'<div class="note">{note}</div>' if note else '') + '</div></div>'
    c += '</div>'
    page('3-fiche-fait' if fait else '2-fiche', theme, c)


# ── 4. Terminer ────────────────────────────────────────────────────────
def terminer(theme):
    c = fiche_tete()
    c += ('<div class="chiffres"><div>Travaillé<b>10 jours</b></div><div>Depuis le<b>3 nov.</b></div>'
          '<div>Reste<b>52 jours</b></div></div>')
    c += '</div><div class="voile"></div>'
    c += ('<div class="boite"><h2>Terminer « Rénover la terrasse » ?</h2>'
          '<div style="color:var(--encre-douce);font-size:15px">10 jours de travail, du 3 novembre au 10 décembre. '
          'Elle quitte la liste et rejoint « Terminées », avec son journal.</div>'
          '<div class="act"><span class="lien">Annuler</span><span class="bouton plein">Terminée</span></div></div>')
    page('4-terminer', theme, c)


# ── 5. Nouvelle tâche longue ───────────────────────────────────────────
def formulaire_tete(titre):
    c = statut()
    c += (f'<div class="barre-fiche"><span class="ib">{ic("retour", 24)}</span><span style="flex:1;font-size:19px;font-weight:600;margin-left:4px">{titre}</span>'
          '<span class="lien">Enregistrer</span></div>')
    return c + '<div class="corps" style="padding-top:4px">'


def seg_type(actif):
    out = ''
    for cle in ['Récurrente', 'De fond', 'Ponctuelle', 'Longue']:
        out += f'<span class="{"on" if cle == actif else ""}">{cle}</span>'
    return f'<div class="lbl" style="margin-top:4px">Type</div><div class="seg">{out}</div>'


def nouvelle_longue(theme):
    c = formulaire_tete('Nouvelle tâche') + seg_type('Longue')
    c += '<div class="champ" style="margin-top:18px"><small>Titre</small><span>Rénover la terrasse</span></div>'
    c += '<div class="lbl">Groupe</div><div class="puces"><span>Aucun</span><span>Cuisine</span><span class="on">Jardin</span><span>Voiture</span></div>'
    c += '<div class="lbl">Commence le</div>'
    c += f'<div class="champ">{ic("calendrier", 18)}<span style="flex:1">Aujourd’hui, jeudi 10 décembre</span></div>'
    c += '<div class="lbl">Date limite</div><div class="puces"><span>Sans date limite</span><span class="on">Avant le…</span></div>'
    c += f'<div class="champ" style="margin-top:8px">{ic("drapeau", 18)}<span style="flex:1">Dimanche 31 janvier 2027</span><span class="muet">dans 52 jours</span></div>'
    c += '<div class="lbl">Qui</div><div class="puces"><span>N’importe qui</span><span class="on">Marie</span><span class="on">Paul</span><span>Léa</span></div>'
    c += ('<div class="encart">Chaque jour où quelqu’un y travaille, <b>« Fait aujourd’hui »</b> le note dans son journal. '
          '<b>« Terminée »</b> la clôt pour de bon.</div>')
    c += '</div>'
    page('5-nouvelle-longue', theme, c)


# ── 6. Tâche de fond : la date de début ────────────────────────────────
def nouvelle_de_fond(theme):
    c = formulaire_tete('Nouvelle tâche') + seg_type('De fond')
    c += '<div class="champ" style="margin-top:18px"><small>Titre</small><span>Tailler la haie</span></div>'
    c += '<div class="lbl">Groupe</div><div class="puces"><span>Aucun</span><span>Cuisine</span><span class="on">Jardin</span><span>Voiture</span></div>'
    c += ('<div class="lbl">À refaire dans</div><div class="puces"><span>7 jours</span><span>14 jours</span><span>1 mois</span>'
          '<span class="on">3 mois</span><span>6 mois</span><span>Sans délai</span></div>')
    c += '<div class="lbl">Commence le</div><div class="puces"><span>Tout de suite</span><span class="on">Le…</span></div>'
    c += f'<div class="champ actif" style="margin-top:12px"><small>Commence le</small>{ic("calendrier", 18)}<span style="flex:1">Lundi 1er mars 2027</span></div>'
    c += ('<div class="aide">Avant ce jour, la tâche attend sans rien compter. Ensuite le délai court, '
          'même si elle n’a jamais été faite : à faire avant le <b>1er juin</b>.</div>')
    c += '</div>'
    page('6-de-fond-debut', theme, c)


# ── 7. Accueil : ce qui est en cours ───────────────────────────────────
def accueil(theme):
    c = c6.haut() + f'<div class="tete"><h1>Accueil</h1><span class="carre plein">{ic("plus", 22)}</span></div><div class="corps">'
    c += '<div class="section" style="margin-top:2px">En cours <span>1</span></div>'
    c += (f'<div class="carte"><div class="ligne"><div style="flex:1;min-width:0"><div class="titre">Rénover la terrasse</div>'
          '<div class="sous">9 jours de travail · avant le 31 janvier</div></div></div>'
          f'<div style="display:flex;gap:8px;margin-top:10px"><span class="bouton contour" style="flex:1">{ic("coche", 18)}Fait aujourd’hui</span></div></div>')
    c += '<div class="section">Mes tâches du jour <span>2</span></div>'
    c += ('<div class="rang"><span class="case"></span><div style="flex:1;min-width:0"><div class="titre">Sortir les poubelles</div>'
          '<div class="sous">Cuisine · 19 h 00</div></div><span class="etq ambre">Haute</span></div>')
    c += ('<div class="rang ambre"><span class="case"></span><div style="flex:1;min-width:0"><div class="titre">Changer les draps</div>'
          '<div class="sous">De fond · il y a 13 jours, à faire d’ici demain</div></div></div>')
    c += '<div class="section">Rendez-vous de la semaine</div>'
    c += ('<div class="rang" style="gap:14px"><div style="width:62px;flex:none"><div class="muet" style="font-size:11px;font-weight:700;text-transform:uppercase">Samedi</div>'
          '<div class="titre" style="font-size:17px">10:00</div></div><div style="flex:1;border-left:3px solid #7c3aed;padding-left:12px">'
          '<div class="titre">Livraison du bois</div><div class="sous">Terrasse</div></div></div>')
    c += '</div>' + c6.onglets('accueil')
    page('7-accueil', theme, c)


# ── 8. Réglages : les tâches récurrentes sur l'accueil ─────────────────
def reglages(theme):
    c = c6.haut() + '<div class="tete"><h1>Réglages</h1></div><div class="corps">'
    c += '<div class="section" style="margin-top:2px">Apparence</div>'
    c += '<div class="carte ligne"><span style="flex:1">Thème</span><span class="muet" style="font-size:15px">Comme le téléphone</span></div>'
    c += '<div class="section">Rappels et accueil</div>'
    c += '<div class="carte ligne"><span style="flex:1">Rappels de tâches</span><span class="muet" style="font-size:15px">1 h avant</span></div>'
    c += ('<div class="carte" style="margin-top:8px;border:2px solid var(--accent)"><div class="ligne"><div style="flex:1">'
          '<div>Tâches récurrentes sur l’accueil</div>'
          '<div class="muet" style="font-size:14px">Poubelles, lave-vaisselle… Masquées, elles restent dans Tâches et leurs rappels sonnent toujours.</div></div>'
          '<span class="inter"></span></div></div>')
    c += ('<div class="carte" style="margin-top:8px"><div>Tâches à venir sur l’accueil</div>'
          '<div class="puces" style="margin-top:8px"><span>Aucune</span><span class="on">3 jours</span><span>7 jours</span></div></div>')
    c += '<div class="section">Agenda</div>'
    c += '<div class="carte ligne"><span style="flex:1">Agenda du téléphone</span><span class="muet" style="font-size:15px">Lié</span></div>'
    c += '</div>' + c6.onglets('')
    page('8-reglages-accueil', theme, c)


# ── 9. L'accueil sans les tâches récurrentes ───────────────────────────
def accueil_sans(theme):
    c = c6.haut() + f'<div class="tete"><h1>Accueil</h1><span class="carre plein">{ic("plus", 22)}</span></div><div class="corps">'
    c += '<div class="section" style="margin-top:2px">En cours <span>1</span></div>'
    c += (f'<div class="carte"><div class="titre">Rénover la terrasse</div>'
          '<div class="sous">9 jours de travail · avant le 31 janvier</div>'
          f'<div style="display:flex;margin-top:10px"><span class="bouton contour" style="flex:1">{ic("coche", 18)}Fait aujourd’hui</span></div></div>')
    c += '<div class="section">Mes tâches du jour <span>2</span></div>'
    c += ('<div class="rang rouge"><span class="case"></span><div style="flex:1;min-width:0"><div class="titre">Changer le fusible du garage</div>'
          '<div class="sous">Une seule fois · en retard de 25 jours</div></div><span class="etq rouge">Urgente</span></div>')
    c += ('<div class="rang ambre"><span class="case"></span><div style="flex:1;min-width:0"><div class="titre">Changer les draps</div>'
          '<div class="sous">De fond · il y a 13 jours, à faire d’ici demain</div></div></div>')
    c += '<div class="muet" style="margin-top:8px">3 tâches récurrentes aujourd’hui, masquées. <span style="color:var(--accent);font-weight:600">Voir dans Tâches</span></div>'
    c += '<div class="section">Rendez-vous de la semaine</div>'
    c += ('<div class="rang" style="gap:14px"><div style="width:62px;flex:none"><div class="muet" style="font-size:11px;font-weight:700;text-transform:uppercase">Samedi</div>'
          '<div class="titre" style="font-size:17px">10:00</div></div><div style="flex:1;border-left:3px solid #7c3aed;padding-left:12px">'
          '<div class="titre">Livraison du bois</div><div class="sous">Terrasse</div></div></div>')
    c += '</div>' + c6.onglets('accueil')
    page('9-accueil-sans-recurrentes', theme, c)


for t in ['clair']:
    taches(t)
    fiche(t)
    fiche(t, fait=True)
    terminer(t)
    nouvelle_longue(t)
    nouvelle_de_fond(t)
    accueil(t)
    reglages(t)
    accueil_sans(t)
fiche('sombre')
taches('sombre')
