# Sommeo

Calculatrice professionnelle JavaFX (modes Normal, Monétaire, Scientifique, Graphique et modes métiers).

## Développement

Prérequis : JDK 25 et Maven.

```powershell
mvn javafx:run
mvn test
```

## Versions

Format `YYYY.MM.XX` (ex. `2026.12.01`), où `XX` redémarre à `01` à chaque nouveau mois.

- Sur PR, push sur `main` ou lancement manuel sans version, la prochaine version du mois courant est calculée depuis les tags de release existants (`XX` max + 1, ou `01`).
- Le workflow crée automatiquement le tag `vYYYY.MM.XX` au moment de la publication : aucun tag manuel n'est nécessaire.
- Windows Installer limitant le premier composant de version à 255, la version interne des `.msi`/`.exe` utilise `YY.MM.XX` (ex. `26.12.01`). Les noms de fichiers et les paquets Linux/MSIX utilisent `YYYY.MM.XX`.

## Releases

Le workflow GitHub Actions `.github/workflows/release.yml` construit et teste l'application, crée un runtime Java minimal avec `jlink` (uniquement les modules requis, sans JDK/JRE à installer côté utilisateur), puis génère les paquets avec `jpackage` :

- Linux : `.deb`, `.rpm`
- Windows : `.msi`, `.exe`, `.msix`

Les paquets ne sont pas signés pour le moment.

Déclenchement :

- Pull request vers `main` : build, tests et paquets disponibles comme artefacts du workflow, sans publication.
- Push/merge sur `main` : build, tests, paquets et **publication automatique d'une GitHub Release** `vYYYY.MM.XX` (version calculée automatiquement).
- Lancement manuel du workflow `Release` sur `main` avec une version optionnelle (ex. `2026.12.01`) : build, tests, paquets et publication.

Chaque push sur `main` publie donc une release avec tous les paquets ; aucun tag manuel n'est requis. Le workflow crée lui-même le tag de release.
