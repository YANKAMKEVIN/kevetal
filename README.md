# Paniers du marché (kevetal)

Grille de sommes croisées sur un marché d'Afrique de l'Ouest. Chaque rangée de paniers est un étal ;
le panneau de bois affiche son total. On remplit chaque panier d'un chiffre de 1 à 9 pour que l'étal
fasse juste son total, sans jamais deux fois le même chiffre dans un étal. Le chiffre reste toujours
écrit, et il se compte aussi en fruits (1 mangue, 2 bananes, 3 oranges… 9 arachides). Tantie Afi, la
marchande pangoline, tient le marché.

« Paniers du marché » est un nom de travail : le nom public et l'icône restent à choisir.

**Android** : [télécharger la dernière version](https://github.com/YANKAMKEVIN/kevetal/releases/latest/download/kevetal.apk)

## Le parti pris

Le genre est dominé par des jeux bien faits mais plombés par la publicité. Celui-ci est aussi soigné
et plus juste :

- aucune publicité imposée, pas de vies, pas d'attente, pas de compte, pas de connexion ;
- annuler, l'indice et recommencer sont gratuits et sans limite ;
- chaque grille a une solution unique, trouvable par déduction seule (vérifié par le solveur) ;
- l'indice explique le raisonnement (« il ne manque qu'un panier à cet étal de 9 », « la ligne permet
  1 ou 2, la colonne 2 ou 4 ») et désigne le panier sans poser le chiffre ;
- un brouillon note les candidats ; une erreur pleine s'explique et s'annule d'un toucher ;
- la couleur n'est jamais seule : étal vendu coché, étal faux marqué d'un « ! », répétition hachurée,
  et la palette est vérifiée pour les trois daltonismes.

Contenu : 60 grilles en 6 marchés, de 4 x 4 à 8 x 9 (les 4 premières apprennent les règles par
l'action, une à la fois), des grilles générées sans fin ensuite (graine affichée), un coffre et un
tampon toutes les 10 victoires, des nouveautés annoncées à l'avance (étals de cinq paniers, marchés de
sept puis huit de large), et un marché du jour qui fait grandir une série.

Les grilles 4 à 60 sont sorties du générateur puis figées dans `CampaignGrids.kt` par l'outil
`core/src/jvmTest/.../outils/ChoisirGrilles.kt` (`KEV_GRILLES=1 ./gradlew :core:jvmTest --tests '*ChoisirGrilles*'`),
qui choisit pour chaque niveau la grille la plus proche de la courbe de difficulté visée.

## L'habillage : vannerie et étiquettes de prix

L'interface est faite de ce qu'on trouve sur l'étal de Tantie Afi :

- **matière** : l'osier tressé, une natte pâle pour le fond des écrans, un osier franc pour les
  paniers (carreau de tressage dessiné une fois en code, puis répété) ;
- **lettrage** : Londrina Solid, des lettres peintes comme sur une ardoise de marché, pour le nom du
  jeu, les titres, les boutons et les chiffres ; Nunito pour le texte ;
- **boutons** : le panier (l'action), l'étiquette de prix percée de son œillet (le reste) ; les chiffres
  du pavé et le compteur des étals vendus sont des étiquettes pendues à une ficelle ;
- **verbe** : « Garnir » au lieu de « Jouer », traduit dans les dix langues ;
- **mouvement** : la grande étiquette du nom se balance au bout de sa ficelle (rotation d'un calque,
  coupée quand les animations le sont).

Les modules de l'habillage vivent dans `composeApp/.../ui/osier/` (`Osier`, `Panier`, `Etiquette`,
`Ficelle`, `Perles`, `Balancement`). `CapturesTest` écrit les écrans de référence dans
`composeApp/build/reports/captures/`.

## Architecture

Kotlin Multiplatform et Compose Multiplatform : une seule base de code pour Android et iOS.

| Module | Rôle |
| --- | --- |
| `kit:core` | Socle réutilisable, Kotlin pur : hasard reproductible, sauvegarde versionnée, pile d'écrans |
| `kit:ui` | Socle réutilisable, Compose : vibrations, sons, stockage, retour, veille |
| `core` | Le jeu en Kotlin pur : règles, solveur, générateur, indices, campagne, sauvegarde, palette vérifiée, scène animée, déroulé d'une partie |
| `composeApp` | Le jeu à l'écran : ViewModels, navigation, interface Compose partagée |
| `androidApp` | Coquille Android |
| `iosApp` | Coquille iOS (projet Xcode généré par XcodeGen) |

Les règles ne connaissent ni l'écran ni l'horloge. La scène (`core/scene`) est une frise chronologique
en Kotlin pur que l'écran lit à chaque image : le plateau ne redessine que pendant une animation.
Toutes les grilles de la route sont vérifiées à solution unique, et résolubles par déduction, dans les tests.

## Commandes

```bash
./gradlew ktlintCheck detekt                       # style et analyse
./gradlew :kit:core:jvmTest :core:jvmTest          # moteur (règles, solveur, campagne, sauvegarde, scène)
./gradlew :core:koverVerify                        # couverture du moteur (90 % au moins)
./gradlew :composeApp:desktopTest                  # présentation, palette, parcours d'interface complet
./gradlew :composeApp:run                          # le jeu dans une fenêtre de bureau
./gradlew :androidApp:assembleDebug                # APK de développement
python3 outils/sons.py                             # régénère la banque de sons (synthèse, déterministe)
python3 outils/icone.py                            # régénère icônes et écrans de démarrage
```

Sans SDK Android, seuls `kit:core` et `core` sont inclus : ils se compilent et se testent partout.

## Qualité

La CI bloque sur : ktlint, detekt, tests du moteur avec couverture, tests de présentation, parcours
d'interface complet sur bureau, APK signé et contrôlé (paquet, version, aucune permission réseau),
parcours instrumenté sur émulateur Android avec captures, puis compilation et démarrage sur simulateur
iPhone. Les contrôles d'ergonomie sont automatisés : un seul écran avant de jouer, premier geste en
moins de dix secondes, bouton principal sous le pouce, cibles d'au moins 44 dp, contraste des textes,
simulation des daltonismes.

La version est dans le fichier `VERSION`. Pour signer l'APK avec la clé de Kevin, ajouter les secrets
`ANDROID_KEYSTORE_BASE64` et `ANDROID_KEYSTORE_PASSWORD` au dépôt ; sans eux, l'APK est signé avec une
clé de debug.

## Crédits

Polices Londrina Solid et Nunito (SIL Open Font License, licence de Londrina Solid dans
`composeApp/src/commonMain/composeResources/files/licences/`). Sons, musique, icône et illustrations créés pour
le jeu, par synthèse et dessin en code.
