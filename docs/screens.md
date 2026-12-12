# Écrans

Ce document décrit ce que chaque écran doit permettre, pas son apparence exacte. Il
sert de référence commune avant de coder, et à vérifier qu'aucun besoin du projet
n'est sans interface.

Il suit le modèle décidé côté serveur
([`data-model.md`](https://github.com/overline090/MyHousehold/blob/main/docs/data-model.md)) :
un serveur sert **un seul foyer**, **tout est une tâche**, les droits viennent du
**statut** du compte, et il n'y a **pas de points**.

## Principes directeurs

> L'action la plus fréquente doit être la plus rapide.

L'action la plus fréquente dans un foyer, c'est **déclarer qu'une chose est faite**.
Elle doit être atteignable depuis l'écran d'accueil, sans ouvrir de détail, sans
confirmation.

> Pas de sous-titre.

Aucun écran ne porte de ligne d'explication sous son titre — pas de « 4 membres ·
Europe/Paris » sous « Maison des Dupont », pas de « Depuis combien de temps ? » sous
« Tâches de fond ». Un sous-titre répète ce que le contenu montre déjà, et occupe la
place de la première ligne utile. Ce qui compte vraiment se dit dans le contenu, à
l'endroit où il s'applique.

> La configuration se fait au navigateur.

Les **statuts et leurs droits**, comme la configuration générale du foyer, ne se
modifient que depuis l'interface web du serveur. L'app les **affiche** et n'offre
aucun écran pour les changer : pas de bouton grisé, pas d'option cachée, une phrase
qui dit où cela se fait.

> Le même style que le site.

L'app suit le style C6 du site (maquettes `docs/mockups/c6/`, en clair et en sombre) :
une **barre du haut vert foncé** (☰, le foyer, sa propre pastille) qui passe sous la
barre d'état ; un **volet** du même vert (le foyer, les rubriques, puis Réglages,
À propos et son compte) ; des **onglets du bas** clairs, l'actif souligné. Chaque écran
principal a un **en-tête** : le titre en grand, ses boutons carrés, et un seul « + »
plein, toujours le dernier — pas de bouton flottant. Les listes sont **à plat**, un trait
entre les lignes ; une ligne qui demande d'agir prend un fond teinté et une barre à
gauche : **rouge** (en retard, à racheter, périmé), **ambre** (bientôt). Les angles
font 4 à 8 dp : pas de pilules.

---

## 1. Première ouverture

Trois chemins, et le premier doit être le plus court :

```
┌──────────────────────────────────────────┐
│  Commencer seul                          │  ← sans serveur, immédiat
│  Rejoindre un foyer (code d'invitation)  │
│  Connecter mon serveur                   │
└──────────────────────────────────────────┘
```

**Commencer seul** crée un foyer local et ouvre l'app : aucune adresse à saisir,
aucun compte à créer. C'est le chemin par défaut, parce qu'exiger un serveur avant de
pouvoir essayer l'app condamne l'app. Voir [`standalone.md`](standalone.md).

Un bandeau discret, non bloquant, rappelle ensuite que le foyer est local et qu'un
serveur permettra de le partager.

### Connexion à un serveur

Il n'y a pas de serveur par défaut : l'utilisateur saisit l'URL de **son** instance,
ou scanne le QR code affiché par l'assistant d'installation du serveur.

**Les QR codes du serveur** portent son **nom de domaine** (sous-domaine compris) quand
il en a un, et l'adresse de la maison en secours (`locale=`) : l'app essaie le nom,
puis l'adresse de la maison s'il ne répond pas. Derrière un reverse proxy au certificat
reconnu, l'empreinte du QR code (celle du certificat du serveur) ne correspond pas à
celle du proxy : l'app se fie alors à l'autorité de certification pour ce nom.

**Le QR code de « Mon compte »** (site du serveur › Mon compte › Mes appareils ›
« Connecter mon téléphone ») porte en plus un jeton de 5 minutes, à usage unique :
scanné — à la première ouverture comme depuis menu ☰ › Serveur › « Scanner le QR code
de mon compte » —, il règle l'adresse du serveur et ouvre le compte **sans mot de
passe**. Sur un téléphone déjà lié au même foyer, rien n'est mis de côté : l'adresse
est corrigée, la session rouverte, et les gestes en attente partent.

**La session tient.** Le jeton de renouvellement tourne à chaque échange : l'app n'en
fait qu'un à la fois (la synchronisation et un écran qui lit en direct se croisaient,
et le serveur y voyait un vol). Le téléphone envoie aussi un identifiant d'appareil,
tiré une fois, pour que « Mes appareils » le reconnaisse.

**Session fermée.** L'écran Serveur dit « La session a été fermée » avec le **détail** :
l'appel refusé, le code et le message du serveur (par exemple « renouvellement refusé
(REFRESH_TOKEN_REUSED) »). Le message disparaît dès qu'une nouvelle session est ouverte,
ou dès qu'un appel est accepté, même si la synchronisation échoue ensuite pour une autre
raison — laquelle est alors affichée telle quelle (« Le serveur a répondu 403 sur … »)
plutôt que « serveur injoignable ».

- Champ URL, avec `https://` prérempli.
- Bouton « Vérifier » → appelle `GET /health` et affiche la version du serveur. On
  valide l'adresse avant de demander un mot de passe, sinon une faute de frappe
  ressemble à un mauvais mot de passe.
- Erreurs distinguées explicitement : *nom introuvable*, *certificat invalide*,
  *serveur injoignable*, *ce n'est pas un serveur MyHousehold*. Un message unique
  « échec de connexion » est inexploitable par l'utilisateur.
- Avertissement en cas de `http://` : les jetons circuleraient en clair.

Puis : connexion, ou création de compte si le serveur l'autorise, ou saisie d'un code
d'invitation. Un serveur ne servant qu'un foyer, il n'y a rien à choisir après la
connexion.

## 2. Accueil

L'écran par défaut, celui qu'on ouvre dix fois par jour. Il répond à deux questions,
dans cet ordre : *qu'est-ce que je dois faire ?* puis *qu'est-ce qui arrive cette
semaine ?*

| Section | Contenu | Visible si |
|---|---|---|
| En cours | Tâches longues commencées et pas terminées, la plus pressée d'abord, avec « Fait aujourd'hui » | il y en a |
| En retard | Tâches `MISSED`, tâches de fond `OVERDUE`, tâches ponctuelles dont la date limite est passée | il y en a |
| Mes tâches du jour | Occurrences assignées à moi, échéance aujourd'hui | toujours |
| À venir | Mes tâches (et celles ouvertes à tous) des prochains jours, jusqu'à l'horizon réglé dans Réglages : 3, 7 (défaut), 14 ou 30 jours, ou « Non ». Elles se cochent d'avance | il y en a, et l'horizon n'est pas « Non » |
| Rendez-vous de la semaine | Les sept jours qui viennent, groupés par jour, aujourd'hui en premier | il y en a |
| À faire par les autres | Repliable, replié par défaut | il y en a |
| À surveiller | Tâches de fond `DUE_SOON` | il y en a |

Les **rendez-vous de la semaine** remplacent la liste du seul jour courant : un foyer
s'organise à la semaine, et un rendez-vous de mercredi découvert mercredi matin est
découvert trop tard. Chaque jour n'affiche son nom qu'une fois, et l'on va à l'agenda
complet par la dernière ligne de la section.

Interactions :

- **Tape sur la case** → coché. Immédiat, sans dialogue, avec un `Snackbar`
  « Annuler » pendant 5 secondes.
- **Tape sur la ligne** → détail.
- **Appui long** → réassigner, reporter, annoter (droit `MANAGE_TASKS`).
- **Tirer pour rafraîchir** → force une synchro.

Avec le réglage **Ranger les tâches par groupe**, chaque section range ses tâches
sous l'en-tête de leur groupe (pastille, nom, nombre), dans l'ordre des groupes du
foyer, les tâches sans groupe à la fin.

Les sections vides disparaissent. Un écran d'accueil qui affiche cinq titres vides
donne l'impression d'une app cassée.

Si tout est fait : un état vide explicite et chaleureux, pas une page blanche.

## 3. Tâches

**Tout est une tâche**, mais pas toutes de la même manière. Un sélecteur en haut de
l'écran filtre la même liste :

| Filtre | Contenu |
|---|---|
| Tout | Les tâches actives, triées par priorité puis par échéance |
| À faire | Ce qui est dû aujourd'hui ou en retard, et les ponctuelles pas encore faites |
| Faites | Ce qui a été fait aujourd'hui (et les ponctuelles faites) |
| Récurrentes | `SCHEDULED` — « chaque lundi à 19 h » |
| De fond | `BACKGROUND` — voir la section suivante |
| Ponctuelles | `ONE_OFF` — une seule fois, avec ou sans date limite |
| Groupes | La liste pliée par groupe de tâches |

Chaque ligne affiche son titre, son échéance en langage naturel (« chaque lundi à
19 h » — jamais `FREQ=WEEKLY;BYDAY=MO`), son groupe s'il en a un, et son assigné.
Une **priorité différente de normale** est marquée ; une priorité normale ne porte
aucune étiquette, sinon tout est étiqueté et rien ne ressort.

Chaque ligne dit aussi **où en est la tâche** : faite (à quelle heure, par qui), à
faire aujourd'hui (et pour qui), en retard de N jours, prochaine fois, ou « commence
le… » pour une série qui démarre plus tard. Un **rond** la valide d'un appui ; un
second appui annule une validation faite par erreur.

### Une tâche ouverte

Toucher une tâche ouvre sa fiche : son état en grand avec **C'est fait**, **Passer
cette fois** (récurrentes) ou **Annuler : pas encore faite**, ses **détails**, **les
dernières fois** (faite, passée ou manquée — une échéance restée à faire quand la
suivante est arrivée —, quand, par qui, en retard ou non) et les prochaines fois.
« Modifier » ouvre le formulaire. La corbeille **supprime** la tâche, après
confirmation : ses prochaines fois disparaissent pour tout le foyer, ce qui a déjà
été fait reste dans l'historique.

### Les détails

Du texte mis en forme : gras, italique, souligné, barré, couleur et surligneur de la
palette, listes à puces ou numérotées, cases à cocher (« ☐ » en tête d'un élément).
À la lecture, les **téléphones** (appeler, copier), les **adresses** (ouvrir dans la
carte, copier) et les **liens** se reconnaissent d'eux-mêmes ; les règles de copie
automatique définies sur le serveur s'y ajouteront avec la synchronisation. Les
détails s'échangent avec le serveur en HTML restreint, que le serveur nettoie.

### Priorités

Sept niveaux, centrés sur « normale ». Les niveaux **négatifs** ne sont pas des
tâches sans importance : ce sont des tâches qui cèdent le passage, et qui restent
dans la liste sans noyer ce qui compte aujourd'hui.

| Valeur | Libellé | À l'écran |
|---|---|---|
| +3 | Urgente | Étiquette pleine, rouge |
| +2 | Très haute | Étiquette, rouge clair |
| +1 | Haute | Étiquette, accent |
| 0 | Normale | Rien |
| −1 | Basse | Étiquette grise |
| −2 | Très basse | Étiquette grise |
| −3 | En dernier | Étiquette grise, titre en gris |

### Groupes de tâches

Un groupe rassemble des tâches qui vont ensemble — « Cuisine », « Voiture », « Avant
les vacances ». Une tâche appartient **à un groupe au plus** : les appartenances
multiples transforment une liste de corvées en système de classement, et personne ne
range ses corvées.

Le groupe porte une couleur, reprise en liste comme repère, et son écran montre ses
tâches avec le compte de ce qui reste à faire.

**Gérer les groupes.** Dans Tâches, le filtre « Groupes » montre « Gérer les
groupes » : créer un groupe (nom, icône de la liste ou emoji, couleur), le modifier,
le monter ou le descendre, le supprimer — ses tâches restent, sans groupe. Le
formulaire d'une tâche propose aussi « Nouveau groupe », aussitôt choisi.

### Créer ou modifier une tâche

Le formulaire difficile du projet. Il doit rester compréhensible sans connaître
iCalendar. Le premier choix est **le type**, parce qu'il décide de la suite du
formulaire :

```
┌────────────┬────────────┬────────────┐
│ Récurrente │  De fond   │ Ponctuelle │
└────────────┴────────────┴────────────┘
```

| Champ | Interface | Type |
|---|---|---|
| Titre | Texte, obligatoire | tous |
| Groupe | Liste verticale (pastille ou icône, nom, couleur, coche sur le choisi), « Sans groupe » en tête ; elle défile au-delà de quatre lignes et s'ouvre sur le groupe choisi. « Nouveau groupe » dessous | tous |
| Priorité | Sélecteur à sept crans, « Normale » au centre | tous |
| Qui | *Une personne*, *à tour de rôle* (liste ordonnée, réordonnable), *n'importe qui* | tous |
| Répétition | Cinq formes, ci-dessous | récurrente |
| Heure | Sélecteur, ou « toute la journée » | récurrente |
| Délai de grâce | Curseur, 0 à 72 h, 24 par défaut, replié | récurrente |
| À refaire dans | Durée : 3 j, 7 j, 14 j, 1 mois, 3 mois, ou libre | de fond |
| Date limite | Date, facultative — « sans date limite » est un choix normal | ponctuelle, longue |
| Heure limite | « Dans la journée » ou « Avant une heure… », seulement avec une date limite ; affichée « avant le 13 décembre à 18 h » | ponctuelle, longue |

Les **cinq formes de répétition**, et pas davantage : ce sont celles qu'un foyer
formule spontanément.

| Forme | Saisie |
|---|---|
| Tous les jours | tous les *N* jours |
| Jours de la semaine | les sept jours à cocher |
| Dates du mois | les jours du mois à cocher, et « dernier jour » |
| Dates de l'année | une ou plusieurs dates |
| Toutes les N semaines / N mois | nombre + unité, à partir d'une date |

Un **aperçu permanent** sous le formulaire : « Prochaines : lun. 27 oct. (Paul),
lun. 3 nov. (Marie), lun. 10 nov. (Paul) ». C'est lui qui rend la récurrence
compréhensible — personne ne vérifie une règle dans l'abstrait, tout le monde
vérifie trois dates.

Le tour de rôle n'est pas proposé pour une tâche **de fond** : il suppose une suite
d'échéances, et une tâche de fond n'en a pas.

## 4. Tâches de fond

Ce sont des tâches dont l'**impact dure** et qu'il faut refaire dans un délai long
plutôt qu'à une date : changer les draps dans les 14 jours, le filtre à eau dans les
trois mois. C'est ce que la version précédente du projet appelait des « compteurs » ;
ce n'était pas une autre nature d'objet, et deux listes là où le foyer n'en vit qu'une
était une erreur.

Elles ont leur propre présentation, atteinte par le filtre « De fond » de l'écran
Tâches, parce que ce qu'on y lit n'est pas une date mais une durée.

Chaque carte :

- le titre ;
- **le temps écoulé en gros** : « 23 jours » ;
- la dernière fois : « par Marie, le 1er oct. », et le délai imparti ;
- une barre de progression vers l'échéance, colorée selon l'état
  (`OK` / `DUE_SOON` / `OVERDUE`), doublée d'un mot ;
- un bouton **« C'est fait »**, qui repart de zéro.

Le temps écoulé est l'information centrale : c'est exactement la question que
l'utilisateur se pose (« ça fait combien de temps ? »).

Après la complétion : animation vers zéro et `Snackbar` « Annuler ». L'annulation
supprime l'occurrence créée, elle n'en ajoute pas une seconde.

Détail : historique complet, chaque fois avec sa date et son auteur, chacune
corrigeable. On rattrape ainsi une saisie erronée.

**Déclarer une action passée** : appui long sur « C'est fait » → sélecteur de date.
Nécessaire ici, où l'on constate souvent après coup.

Une tâche de fond sans délai imparti n'affiche ni barre ni couleur : elle ne fait que
compter le temps écoulé.

**Révoquer une saisie.** Dans la fiche d'une tâche de fond, chaque ligne des dernières
fois porte « Révoquer », puis « Retirer pour de bon » : une saisie faite par erreur, ou
pas vraiment faite, quitte le journal, et l'état repart de la précédente. Chacun
révoque les siennes ; qui gère les tâches, celles de tous.

**Commence le.** Une tâche de fond peut commencer plus tard : avant ce jour, elle
attend, grisée, et ne compte rien. Jamais faite, son délai court depuis ce jour.

## 4 bis. Tâches longues

Rénover la terrasse, trier le grenier : des tâches qui durent des semaines, avec ou
sans date limite, et un début facultatif (maquettes `docs/mockups/longues/`).

- **« Fait aujourd'hui »**, depuis la liste, la fiche ou l'accueil : une fois par
  personne et par jour, avec une note facultative, et « Annuler ».
- **« Terminée… »**, après confirmation : la tâche passe sous le filtre « Terminées »,
  son journal est gardé, et « Reprendre » la ramène.
- La fiche montre trois chiffres (travaillé N jours, depuis le, reste N jours), les
  quatorze derniers jours et le journal (jour, qui, note).
- Orange une semaine avant la date limite, rouge après.

## 5. Agenda

Vue mensuelle avec points de densité, plus la liste du jour sélectionné. Une vue
hebdomadaire est utile mais peut attendre — l'accueil en donne déjà la semaine.

Chaque entrée porte un code visuel distinguant son type : rendez-vous, tâche,
échéance d'une tâche de fond. Les événements importés d'un agenda personnel portent
la couleur de leur propriétaire et une icône d'origine.

Un événement importé n'est pas modifiable. Un appui l'**ouvre dans son agenda
d'origine**, en grand : dans l'app d'agenda du téléphone si un compte synchronisé
(Google, DAVx⁵…) y a le même événement, retrouvé par son UID iCalendar ; sinon par
sa page chez le fournisseur (Google Agenda la prend en main s'il est installé),
donnée au seul propriétaire du compte. Faute de l'un et de l'autre, ou sur un appui
long, il s'ouvre sur une **fiche en lecture seule**, qui porte aussi « Ouvrir dans
… ». Il en va de même depuis les rendez-vous de la semaine, sur l'accueil. La fiche
montre : quand, durée, répétition en clair (« Chaque semaine (lundi, jeudi) »),
lieu, participants et leur réponse, description en texte — jamais de HTML injecté,
les liens http(s) sont cliquables — et l'agenda d'origine (fournisseur, nom, à qui
il est ; l'adresse du compte seulement pour son propriétaire ; dernière
synchronisation), avec « Lecture seule : pour le changer, modifiez-le dans cet
agenda. » Hors ligne, la fiche montre ce que le téléphone sait déjà.

Avec le réglage **Ranger les tâches par groupe**, les tâches du jour choisi viennent
après les rendez-vous, sous l'en-tête de leur groupe.

Création d'un rendez-vous (droit `MANAGE_APPOINTMENTS`) : titre, date/heure, lieu,
participants, visibilité (foyer / privé), rappel.

## 6. Mon agenda personnel

**Chaque compte lie son propre agenda externe** : il appartient à la personne, pas au
foyer, et elle peut le retirer à tout moment.

Liste de mes comptes connectés, avec pour chacun son état de synchronisation et sa
dernière erreur éventuelle.

Ajouter un compte propose les trois voies, dans cet ordre, du plus simple au plus
puissant :

1. **URL iCal** — « collez l'adresse privée fournie par votre agenda ». Avertir du
   délai de rafraîchissement du fournisseur (8 à 24 h) : sans cela, l'utilisateur
   conclura à un bug.
2. **CalDAV** — URL, identifiant, mot de passe. Pour Nextcloud et assimilés.
3. **Google** — ouvre le consentement OAuth dans le navigateur. Nécessite que
   l'hébergeur ait configuré ses identifiants : si ce n'est pas le cas, l'option est
   masquée avec un lien vers la documentation plutôt que présentée puis en échec.

Par compte : un interrupteur **« Masquer les titres »** (`busyOnly`), **activé par
défaut**, expliqué en une phrase : « Votre foyer verra que vous êtes occupé, pas
pourquoi. »

Supprimer un compte retire aussi ses événements importés, et le dit avant de le faire.

## 6 bis. Agenda du téléphone

Réglages › Agenda › **Agenda du téléphone** (maquettes : `docs/mockups/agenda-telephone/`).
Un réglage propre à ce téléphone, natif (pas un plugin), qui marche aussi sans
serveur.

- **Lier** crée sur le téléphone un agenda local au nom du foyer (« Maison des
  Dupont »), à sa couleur. Aucun compte : il n'existe que sur ce téléphone, et les
  apps d'agenda (Google Agenda, Samsung, Outlook…) l'affichent à côté des autres.
- Avant la demande d'Android, une feuille explique qu'Android ne sait donner
  l'accès qu'à tous les agendas à la fois, et que l'app ne touche qu'au sien.
- **Du foyer vers le téléphone** : tous les rendez-vous de l'app y sont copiés.
- **Du téléphone vers le foyer** : ce qu'on ajoute, change ou supprime dans cet
  agenda-là est un geste fait dans l'app (envoyé au serveur s'il y en a un).
  « Privé » sur le téléphone ↔ privé au foyer ; « Ce que j'ajoute sur le
  téléphone » choisit la visibilité par défaut.
- **Remis comme avant**, et dit dans « Derniers échanges » : une fois d'une série
  (elle se change sur le site), un rendez-vous venu d'un autre agenda, ou tout
  changement sans le droit `MANAGE_APPOINTMENTS` — l'agenda est alors en lecture
  seule, et l'écran le dit.
- **Répétitions** : un rendez-vous répété créé sur le téléphone y reste ; le foyer
  ne garde pas encore de répétition faite ailleurs.
- **Plus de 3 suppressions d'un coup** : rien ne bouge avant la réponse à « Les
  supprimer aussi du foyer ? » (notification, et question dans l'app).
- Synchronisé dès qu'un agenda change sur le téléphone, et au moins tous les quarts
  d'heure, même app fermée.
- **Retirer** supprime seulement cet agenda du téléphone. S'il est supprimé depuis
  les réglages du téléphone, la liaison se coupe et le foyer ne perd rien.

La logique de rapprochement (`core/…/AgendaDuTelephone.kt`) est testée sans
téléphone ; l'app n'y fait que lire et écrire l'agenda.

## 7. Foyer

Liste des membres : photo, prénom et nom, statut. Avec le droit `MANAGE_MEMBERS`, un
« + » en haut ajoute quelqu'un au foyer (maquettes : `docs/mockups/inviter/`) :

- **Son statut** : on choisit parmi les statuts du serveur, chacun résumé par ses
  droits (« Tous les droits », « Gère les tâches et les rendez-vous », « Fait les
  tâches », « Consulte seulement »). Par défaut, le premier qui gère les tâches sans
  administrer — « Adulte » dans un foyer neuf.
- **Créer le code** ouvre l'écran **Invitation** : un QR code, le code en gros
  (`K7QM-2XPA`), le statut et la date d'expiration (7 jours, une personne). Le QR code
  est celui du serveur avec le code en plus
  (`myhousehold://serveur?adresse=…&empreinte=…&invitation=…`) : la personne fait
  « Scanner le QR code du serveur » dans l'app, qui vérifie le serveur et ouvre la
  création du compte, **code déjà rempli**. « Partager » envoie l'adresse du serveur
  et le code à qui n'est pas à côté ; « Copier le code » le met dans le presse-papiers.
- **Invitations en cours** : sous les membres, chaque code encore utilisable, avec son
  QR code et « Annuler l'invitation ».
- **Foyer sans serveur** : le « + » explique qu'il faut un serveur pour ajouter
  quelqu'un, et propose « Lier un serveur ».

Une invitation n'existe que sur le serveur : hors ligne, l'écran le dit au lieu de la
mettre en file d'attente. Changer le statut d'un membre se fait sur le site.

Le statut dit ce que la personne peut faire. **Les statuts eux-mêmes, et leurs
droits, se configurent depuis l'interface web du serveur** — l'écran le dit en une
ligne et donne l'adresse, plutôt que de proposer un écran qui n'existera pas.

**Pas de bouton « exclure ».** On ne peut pas sortir quelqu'un du foyer : l'écran ne
doit pas laisser croire le contraire, ni par un bouton grisé, ni par une option
cachée derrière un appui long. La seule sortie est la suppression de son propre
compte, dans les réglages.

Onglet « Contributions » : par membre, sur une période, le **nombre de tâches
faites**. Il n'y a pas de points, et **pas de classement, pas de podium, pas de
comparaison mise en avant**. Des faits, consultables, sans jugement — un outil de
foyer qui désigne un mauvais élève crée des conflits au lieu d'en résoudre.

## 8. Réglages

- **Mon profil** : photo, prénom, nom, date de naissance, **sexe** (Femme, Homme,
  Non précisé) et **taille** en cm, langue. Sexe et taille sont facultatifs, mais
  nécessaires à l'IMC, au poids de forme et au suivi de taille. Le **statut** y est
  affiché, non modifiable : personne ne change son propre statut, et les statuts se
  configurent au navigateur.
- **Rappels de tâches** (maquettes `35-rappels.html`, `36-rappel-ajout.html`) : propres
  à ce téléphone, rien ne part au serveur. Coupés par défaut. Autant de rappels qu'on
  veut, chacun « tant avant » l'échéance (1 minute à 30 jours : 4 jours avant, puis
  2 h avant…). Ils visent mes tâches et celles ouvertes à tous, tant qu'elles ne sont
  pas faites. Chaque type de tâche (récurrentes, ponctuelles, longues) choisit sa
  façon de prévenir : « En avance » (tous les rappels réglés), « À l'heure » (un
  seul, au moment de la tâche) ou « Aucun ». Par défaut, les récurrentes ne sonnent
  pas : la vaisselle de tous les jours n'a pas à dire « demain », « après-demain »…
  Une tâche sans heure se compte depuis une heure réglable (9 h par
  défaut). La notification ouvre la tâche ; son bouton « C'est fait » la coche sans
  ouvrir l'app. Une tâche faite ailleurs retire sa notification.
- **Tâches à venir sur l'accueil** : Non, 3, 7, 14 ou 30 jours (maquette
  `37-accueil-a-venir.html`).
- **Tâches récurrentes en retard et à venir** : activé par défaut, propre au
  téléphone. Celles du jour sont toujours sur l'accueil, faites, passées ou encore
  possibles. Masquées, celles des autres jours quittent « En retard » et « À venir »,
  et restent dans Tâches.
- **Ranger les tâches par groupe** : désactivé par défaut, propre au téléphone.
  L'accueil et l'agenda rangent alors leurs tâches par groupe.
- Synchronisation : état, dernière synchro, nombre de mutations en attente,
  « Synchroniser maintenant », et un bouton de diagnostic qui copie l'état technique
  (sans jeton) pour un rapport de bug.
- Appareils connectés, révocables.
- Se déconnecter.
- **Mises à jour** (variante hors magasin) : version installée, version disponible,
  notes de version, taille, puis *Télécharger* et *Installer*. Jamais d'installation
  automatique : installer une application est le geste de l'utilisateur.
- **Serveur** : état de la synchronisation ; « Scanner le QR code de mon compte » pour
  corriger l'adresse ou rouvrir la session sans mot de passe (et, si la session est
  perdue, « Se reconnecter avec le mot de passe »).
- **Connecter un serveur** : adresse ou QR code, puis un récapitulatif de ce qui
  sera envoyé et de ce qui restera local — on ne pousse pas des années d'historique
  familial sans le dire.
- **Supprimer mon compte.** Irréversible, donc : écran dédié et non une ligne de
  liste, mot de passe exigé, et une explication en clair de ce qui se passe —
  l'historique du foyer est conservé sous « Ancien membre », les agendas connectés
  et les appareils sont effacés, et si l'on est le dernier compte à administrer le
  foyer, l'administration passe à quelqu'un d'autre, nommé à l'écran. Nommer le
  successeur avant de confirmer évite la mauvaise surprise.
- À propos : version, licence, lien vers les dépôts.

Un compte portant `MANAGE_SERVER` voit en plus la liste des comptes du serveur, avec
la possibilité d'en supprimer un. C'est le seul moyen de retirer un compte dont le
titulaire n'est plus joignable. Le reste de l'administration est au navigateur.

## 9. Stock *(plugin Gestion de stock)*

Maquettes : `c6/3-stock-*.html`, `c6/4-fiche-*.html`, `c6/5-entree-clair.html`,
`c6/5-sortie-sombre.html` ; `31-stock-sortie.html`, `40-stock-groupes.html`.

Présent dans le volet seulement si le plugin est activé : par le téléphone lui-même
tant qu'il est seul (Réglages › Plugins), par le serveur une fois lié (Administration ›
Plugins, sur la page web).

- **L'en-tête** porte le tableau choisi (sa vignette et son nom), le scan (si « Sortie
  en scannant » est activé), « ⋮ » (Déclarer une sortie, Modifier le tableau, Groupes du
  tableau) et le « + » d'un nouvel article.
- **Les tableaux** en onglets qui défilent (garde-manger, salle de bain…) ; « + Tableau »
  en crée un, un appui long en modifie un (nom, icône, couleur) ou le supprime avec ses
  articles.
- **Trois compteurs qui filtrent** : les articles, ceux à racheter (sous le minimum),
  ceux bientôt périmés (à 15 jours). Un appui sur le compteur actif revient à tout.
- **Les groupes d'un tableau** (la pharmacie : groupe A, groupe B…) : la liste se range
  par groupe, chacun sous une barre de sa couleur, puis « Sans groupe ». « Groupes du
  tableau » les crée, renomme, colore, ordonne et supprime ; supprimer un groupe garde
  ses articles.
- **Chaque ligne** : la vignette, le nom, la première ligne du détail, l'état (« À
  racheter », « Périme dans 12 jours ») ou la péremption en clair ; dessous, la quantité
  avec son minimum, et trois boutons : **Entrée**, **Sortie**, la corbeille (après
  confirmation). Chaque entrée et chaque sortie se déclare dans une feuille : une
  quantité (au moins 1, jamais plus que le stock pour une sortie), tapée ou ajustée par
  − et + dans le champ, le stock avant et après, et une raison facultative. Pas de « + /
  − » qui change le stock en douce. La ligne prend la couleur de son état : rouge à
  racheter ou périmée, ambre bientôt périmée.
- **La fiche d'un article**, à lire, s'ouvre d'un appui : le stock en grand avec son
  minimum, « Entrée… » et « Sortie… », la péremption, le code-barres — en chiffres ou
  dessiné (EAN-13, UPC-A, EAN-8, Code 128), le choix se retient —, le lien pour
  racheter, le détail et les entrées et sorties avec leurs raisons. Le crayon ouvre la
  fiche à modifier (nom, image, tableau, groupe, code, minimum, péremption, lien,
  détail ; la quantité ne se tape qu'à la création), la corbeille supprime.
- **Les icônes** sont tracées comme sur le web, avec les mêmes dessins.
- **Code-barres ou QR code** (maquettes `42-stock-scan.html`, `43-stock-scan-camera.html`,
  `44-article-code.html`) : chaque article peut en porter un, saisi ou scanné dans sa
  fiche. Avec « Sortie en scannant » activé (Réglages › Plugins, propre au téléphone),
  un code connu ouvre « Sortie » (combien, et une raison) ; un code inconnu se lie à un
  article existant ou crée un nouvel article qui le porte. Un code ne désigne qu'un
  article.
- **L'image d'un tableau ou d'un article** (maquette `39-icone-perso.html`) : aucune,
  une icône de la liste, « Perso » (un emoji ou une à deux lettres, posé sur la
  couleur), ou une image importée de la galerie. Lié à un serveur, l'image importée y
  part, et celles importées ailleurs arrivent sur le téléphone.
- **Déclarer une sortie** : on coche ce qui sort — consommé, utilisé, jeté — et on
  tape combien, dans un ou plusieurs tableaux, avec une note ; l'écran prévient de ce qui
  passera sous son minimum, puis tout est retiré d'un coup. Une quantité ne descend jamais sous zéro.

## 10. Santé *(plugin Santé)*

Maquettes validées : [`docs/mockups/sante/`](mockups/sante/). Dans le volet quand le
plugin est activé (par le serveur, ou dans Réglages › Plugins sans serveur).

- **En-tête** : « Santé », l'œil (*Qui voit quoi*), la roue (réglages de l'onglet), et
  le « + » sur l'onglet Sport seulement (*Nouveau rappel*). Au-dessus des onglets, les
  puces « Moi » et les personnes qui partagent quelque chose : leur vue est en lecture
  seule, lue en direct sur le serveur, jamais gardée sur le téléphone.
- **Boire** : bu sur l'objectif du jour (« jour de sport » quand il monte de 0,5 L), la
  jauge et le trait de ce qu'on prévoyait à cette heure-ci, le bandeau « Un peu en retard
  sur le rythme » seulement si c'est le cas ; Verre 25 cl, Tasse 20 cl, Bouteille 50 cl,
  Autre ; la liste du jour (✕ pour retirer) ; les 7 derniers jours.
- **Poids** : moyenne de la semaine et, dessous, la corpulence en pastille de couleur
  (« Surpoids · IMC 25,5 ») ; objectif et écart sur 3 mois ; la courbe des pesées et
  de leur moyenne sur 4, avec l'objectif et la bande du **poids de forme** (IMC
  18,5–24,9) ; la courbe de l'**IMC** sur ses quatre zones de couleur et, dessous, la
  **réglette** de 15 à 40 ; la carte IMC (poids de forme, écart, avertissement pour qui
  fait du sport). « Me peser » ouvre une feuille : le poids seulement, plus de tour de
  taille. IMC et poids de forme seulement pour un adulte qui a déclaré son sexe et sa
  taille ; sinon un lien vers Mon profil. Moins de 18 ans : la courbe seulement, si un
  adulte qui suit l'active.
- **Couleurs de l'IMC** (clair / sombre) : maigreur `#0284c7` / `#38bdf8`, normal
  `#15803d` / `#4ade80`, surpoids `#d97706` / `#fbbf24`, obésité `#dc2626` / `#f87171`.
  Les classes d'obésité se nomment : modérée, sévère, morbide.
- **Poids, taille et objectif** (la roue de l'onglet) : taille (celle de Mon profil),
  « Suivre ma taille » (il faut le sexe et la taille), le **poids conseillé** —
  corpulence normale pour cette taille et poids selon Lorentz, avec « Prendre ce
  poids » —, le poids visé avec la réglette de son IMC, le rythme.
- **Taille** (onglet présent quand on suit sa taille) : dernière mesure, évolution,
  courbe, liste des mesures (supprimer après confirmation), « Me mesurer ». La
  dernière mesure devient la taille du compte. Les courbes de croissance en
  percentiles pourront s'y ajouter.
- **Graphiques** : les valeurs et l'unité à gauche, les dates en bas ; toucher ou
  glisser montre la valeur du point le plus proche.
- **Sport** : des rappels (nom, heures, pastilles des jours, interrupteur, prochaine
  fois). La notification propose **OK**, **Dans 30 min** et **Pas aujourd'hui**.
- **Rappel pour boire** : seulement si on est en retard sur le rythme, dans sa journée,
  au plus toutes les 1 h 30 (réglable) ; « + 1 verre », « + 50 cl », « Plus tard ».
- **Accueil** : la tuile Boire (+ 1 verre, + 50 cl) et « Sport aujourd'hui ».
- **Health Connect** (dans *Qui voit quoi*), désactivé par défaut : hydratation et
  poids lus et écrits, taille lue. Rien d'autre.

## Couleurs

Maquette : `38-couleur-perso.html`. Chaque choix de couleur (profil, stock, couleur du
texte des détails) propose sa palette et une pastille « + » : teinte, intensité,
clarté, et le code `#RRGGBB` pour qui le connaît. Sur une couleur claire, ce qui
s'écrit dessus passe à l'encre foncée. Les groupes de tâches montrent leur icône
(choisie sur la page web) à côté de leur nom.

## Accessibilité

- Toutes les cibles tactiles ≥ 48 dp.
- **Jamais la couleur seule** pour indiquer un état : l'état d'une tâche de fond
  porte aussi un mot, et une priorité porte son libellé.
- Description de contenu sur chaque icône d'action, et sur chaque photo de profil
  (« Photo de Marie Dupont »).
- Mise en page vérifiée jusqu'à 200 % de taille de police. Les cartes de tâches de
  fond sont le point de rupture probable.
- Thème sombre et thème clair, couleurs dynamiques Material You quand disponibles.

## États à ne pas oublier

Ils représentent la moitié du travail d'interface réel :

| État | Attendu |
|---|---|
| Chargement initial | Squelettes, pas un *spinner* plein écran |
| Aucune donnée | Message qui explique quoi faire ensuite |
| Hors-ligne | Bandeau discret, interface pleinement utilisable |
| Erreur de synchro | Message compréhensible + bouton « Réessayer » |
| Conflit | Explication de ce qui s'est passé, pas un code d'erreur |
| Session expirée | Reconnexion sans perdre les mutations en attente |
| Droit retiré en cours de route | Les actions concernées disparaissent, avec une phrase qui dit pourquoi — pas un `403` affiché tel quel |
| Compte supprimé par un administrateur | Message clair, retour à la première ouverture |
