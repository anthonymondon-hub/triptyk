# Triptyk

Chaque matin, une musique, une peinture, un concept philosophique. Une application Android libre, sans compte, sans publicité et sans pistage.

- Le premier matin est celui de l'installation ; un triptyque de plus chaque jour, à l'heure choisie.
- La frise se remplit avec les matins reçus.
- Les textes sont dans l'application. Les images viennent de Wikipédia et demandent une connexion.

## Installer

[Télécharger Triptyk.apk](https://github.com/anthonymondon-hub/triptyk/releases/latest/download/Triptyk.apk), l'ouvrir sur un téléphone Android (7 ou plus récent) et accepter l'installation. Il n'existe pas de version pour iPhone.

## Organisation

- `assets/index.html` : toute l'interface. S'ouvre aussi dans un navigateur.
- `assets/trios.json` : les triptyques, un par ligne, dans l'ordre d'envoi. L'application relit ce fichier dans ce dépôt pour recevoir les nouveaux.
- `src/` : l'écran, le réveil quotidien et le calendrier.
- `construire.sh` : construit l'APK, sans Gradle.

## Licences

Textes : rédigés avec une IA (des erreurs sont possibles : [les signaler](https://github.com/anthonymondon-hub/triptyk/issues)), CC BY-SA 4.0. Code : © 2026 Anthony Mondon, GPL-3.0 (voir `LICENSE`). Police Spectral : SIL Open Font License 1.1.
