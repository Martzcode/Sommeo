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

- Sur un tag `vYYYY.MM.XX`, la version du tag est utilisée.
- Sur PR, push sur `main` ou lancement manuel sans version, la prochaine version du mois courant est calculée depuis les tags existants (`XX` max + 1, ou `01`).
- Windows Installer limitant le premier composant de version à 255, la version interne des `.msi`/`.exe` utilise `YY.MM.XX` (ex. `26.12.01`). Les noms de fichiers et les paquets Linux/MSIX utilisent `YYYY.MM.XX`.

## Releases

Le workflow GitHub Actions `.github/workflows/release.yml` construit et teste l'application, crée un runtime Java minimal avec `jlink` (uniquement les modules requis, sans JDK/JRE à installer côté utilisateur), puis génère les paquets avec `jpackage` :

- Linux : `.deb`, `.rpm`
- Windows : `.msi`, `.exe`, `.msix`

Les paquets ne sont pas signés pour le moment.

Déclenchement :

- Pull request vers `main` et push/merge sur `main` : build, tests et paquets disponibles comme artefacts du workflow (version calculée automatiquement au format `YYYY.MM.XX`)
- Tag de version : `git tag v2026.12.01 && git push origin v2026.12.01` : build, tests, paquets et publication d'une GitHub Release
- Ou lancement manuel du workflow `Release` avec une version optionnelle (ex. `2026.12.01`)

Seul un tag `v*` publie une GitHub Release avec tous les paquets ; les autres déclenchements produisent uniquement des artefacts du workflow.
