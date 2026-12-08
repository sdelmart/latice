<div align="center">

<img src="packaging/icons/latice.png" alt="Logo Latice" width="120" height="120" />

# Latice

**Jeu de plateau stratégique en JavaFX** — associez couleurs et symboles sur une mosaïque océanique, en duo local ou face à une IA tactique.

[![Dernière version](https://img.shields.io/github/v/release/sdelmart/latice?label=version&color=f0be5b)](https://github.com/sdelmart/latice/releases/latest)
[![CI](https://github.com/sdelmart/latice/actions/workflows/ci.yml/badge.svg)](https://github.com/sdelmart/latice/actions/workflows/ci.yml)
![Plateformes](https://img.shields.io/badge/plateformes-macOS%20%C2%B7%20Windows%20%C2%B7%20Linux-1e88e5)
![Java 17](https://img.shields.io/badge/Java-17%20%2F%20JavaFX%2022-orange)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

![Écran d'accueil de Latice](docs/screenshots/accueil.png)

**[⬇ Télécharger le jeu (v2.0.1)](https://github.com/sdelmart/latice/releases/latest)**

</div>

---

Développé initialement en SAE 1ère année de BUT Informatique, puis entièrement repris, modernisé et enrichi individuellement : nouvelle direction artistique **Océan Nocturne & Mosaïque Dorée**, profils avec statistiques et trophées, replays en direct, IA à 3 niveaux, mode Chrono (Blitz) et séries Best-of-3.

---

## Captures d'écran

| | |
|---|---|
| ![Plateau de jeu Latice](docs/screenshots/plateau.png) | ![Écran de fin de partie et succès](docs/screenshots/fin.png) |
| **Plateau 9×9** : HUD actif, mode Série Best-of-3, Chrono Blitz et bouton Indice | **Fin de partie** : podium animé, suivi de série et bannière de succès débloqués |

---

## Télécharger et installer

**Aucune installation de Java n'est nécessaire** : chaque paquet embarque son propre environnement d'exécution. Choisissez le fichier correspondant à votre système (ou consultez la **[page des releases](https://github.com/sdelmart/latice/releases/latest)**) :

| Système | Installeur natif | Archive portable |
|---|---|---|
| **macOS Apple Silicon** (M1, M2, M3, M4) | [`Latice-2.0.1-macos-arm64.dmg`](https://github.com/sdelmart/latice/releases/download/v2.0.1/Latice-2.0.1-macos-arm64.dmg) | [`Latice-2.0.1-macos-arm64.tar.gz`](https://github.com/sdelmart/latice/releases/download/v2.0.1/Latice-2.0.1-macos-arm64.tar.gz) |
| **macOS Intel** | [`Latice-2.0.1-macos-x64.dmg`](https://github.com/sdelmart/latice/releases/download/v2.0.1/Latice-2.0.1-macos-x64.dmg) | [`Latice-2.0.1-macos-x64.tar.gz`](https://github.com/sdelmart/latice/releases/download/v2.0.1/Latice-2.0.1-macos-x64.tar.gz) |
| **Windows (x64)** | [`Latice-2.0.1-windows-x64.msi`](https://github.com/sdelmart/latice/releases/download/v2.0.1/Latice-2.0.1-windows-x64.msi) | [`Latice-2.0.1-windows-x64.zip`](https://github.com/sdelmart/latice/releases/download/v2.0.1/Latice-2.0.1-windows-x64.zip) |
| **Linux x86-64** (Ubuntu, Debian, Mint…) | [`Latice-2.0.1-linux-x64.deb`](https://github.com/sdelmart/latice/releases/download/v2.0.1/Latice-2.0.1-linux-x64.deb) | [`Latice-2.0.1-linux-x64.tar.gz`](https://github.com/sdelmart/latice/releases/download/v2.0.1/Latice-2.0.1-linux-x64.tar.gz) |
| **Linux ARM64** | [`Latice-2.0.1-linux-arm64.deb`](https://github.com/sdelmart/latice/releases/download/v2.0.1/Latice-2.0.1-linux-arm64.deb) | [`Latice-2.0.1-linux-arm64.tar.gz`](https://github.com/sdelmart/latice/releases/download/v2.0.1/Latice-2.0.1-linux-arm64.tar.gz) |

Sommes de contrôle : [`SHA256SUMS.txt`](https://github.com/sdelmart/latice/releases/download/v2.0.1/SHA256SUMS.txt).

- **macOS** : ouvrez le `.dmg` et glissez **Latice** dans *Applications*. L'application n'étant pas notarisée par Apple, si macOS indique qu'elle provient d'un développeur non identifié ou est « endommagée », lancez dans le Terminal :
  ```bash
  xattr -cr /Applications/Latice.app
  ```
- **Windows** : lancez le `.msi` (ou extrayez le `.zip` puis ouvrez `Latice\Latice.exe`). Si Windows SmartScreen affiche un avertissement : *Informations complémentaires → Exécuter quand même*.
- **Linux** : installez le `.deb` avec `sudo apt install ./Latice-2.0.1-linux-*.deb`, ou extrayez le `.tar.gz` puis lancez `./Latice/bin/Latice`.

---

## Fonctionnalités

### Gameplay & modes de jeu
- **2 joueurs local** ou **Solo contre une IA** avec **3 niveaux de difficulté** (*Facile*, *Normale*, *Difficile* avec achat d'actions supplémentaires) et vitesse réglable.
- **Mode Série (Best-of-3)** : enchaînez jusqu'à 2 manches gagnantes avec suivi du score de série dans le HUD.
- **Mode Chrono / Blitz** (optionnel) : limite de **20 s** ou **30 s** par tour avec alerte visuelle sous 5 secondes et passage automatique à 0.
- **Ergonomie fluide** :
  - **Glisser-déposer** avec aperçu visuel de la tuile **ou clic-pour-poser** (cliquez une tuile du rack puis une case valide).
  - **Aide au placement** : les cases légales s'illuminent automatiquement.
  - **Surbrillance du dernier coup joué** (halo turquoise sur la ou les tuiles posées au tour précédent).
  - **Bouton Indice (`H`)** : met en surbrillance le meilleur coup conseillé.
  - **Popups de score flottants** (`+2 pts !`, `☀ +4 pts !`) et **validation automatique de fin de tour** dès qu'aucune action ou coup légal ne reste.
- **Sauvegarde automatique & reprise** : la partie est enregistrée à chaque tour (*Continuer* dans le menu principal).
- **Règles illustrées** intégrées dans le jeu en 7 cartes claires.

### Profils, statistiques, trophées & replays
- **Profils joueurs** : créez, modifiez ou supprimez vos profils (pseudo + couleur préférée) avec sélection rapide en 1 clic dans *Nouvelle Partie*.
- **Statistiques par joueur** : parties jouées, victoires, taux de victoire (%), record de points et série de victoires en cours.
- **7 Trophées / Succès à débloquer** : *Première victoire*, *Coup royal (+4 pts)*, *Maître du Blitz*, *Tombeur de l'IA*, *Série de 3*, *Champion Bo3*, *Vétéran (10 parties)*.
- **Replays en direct** : chaque partie enregistre l'ensemble des coups ; l'écran **Replays** permet de revoir une partie coup par coup (lecture/pause, pas-à-pas, vitesse 1×/2×), de la renommer ou de la supprimer.

### Audio & personnalisation
- **Paramètres complets** (2 onglets : *Audio & Visuel* et *Jeu & IA*) : choix des pistes musicales, volume + muet, effets sonores adoucis, galerie de fonds d'écran, activation des animations et de l'aide au placement.

---

## Raccourcis clavier (en partie)

| Touche | Action |
|---|---|
| `A` | Acheter une action supplémentaire (2 pts) |
| `E` | Échanger le rack |
| `P` | Passer son tour |
| `H` | Afficher un indice (meilleur coup) |
| `Échap` | Désélectionner la tuile active |

---

## Développement

### Prérequis
- **JDK 17 ou plus récent** (le Maven Wrapper fourni télécharge Maven et JavaFX automatiquement).

### Lancer depuis les sources

```bash
# macOS / Linux
./mvnw javafx:run

# Windows
mvnw.cmd javafx:run
```

### Tests, couverture & analyse statique

```bash
# 67 tests unitaires + rapport JaCoCo (target/site/jacoco/index.html)
./mvnw test

# Inclure les tests d'interface TestFX (nécessite un écran)
./mvnw test -Dtests.exclus=aucun

# Analyse statique SpotBugs (0 erreur / 0 avertissement)
./mvnw com.github.spotbugs:spotbugs-maven-plugin:4.8.6.4:check
```

### Jar autonome

```bash
./mvnw package -DskipTests
java -jar target/latice-*.jar
```

Contrôle d'intégrité d'un build : `java -jar target/latice-*.jar --verifier-ressources` vérifie les images, sons, écrans FXML, SQLite et bibliothèques natives JavaFX.

---

## Architecture & CI

Voir [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md) pour les diagrammes et choix de conception.

- **`latice.metier`** — logique de jeu pure, sans JavaFX : `Regles`, `Partie`, `JoueurArtificiel`, `Sauvegarde`, `HistoriqueParties`, `GestionProfils`, `SuccesJeu`, `Plateau`, `Joueur`, `Pioche`, `Rack`, `Tuile`, `Arbitre`.
- **`latice.controleur`** — contrôleurs JavaFX (`ControleurAccueil`, `ControleurDeJeu`, `ControleurFinDePartie`, `ControleurParametres`, `FenetreReplay`) et services (`Navigation`, `PreferencesJeu`, `ThemeVisuel`, `Musique`, `EffetsSonores`).
- **Stockage local (`~/.latice/`)** : base SQLite (`historique.db` avec journal des coups), profils (`profils.properties`), succès (`succes.properties`), sauvegarde (`partie_en_cours.properties`). Redirigeable via `-Dlatice.donnees=...`.
- **CI/CD GitHub Actions** : [ci.yml](.github/workflows/ci.yml) exécute les 67 tests + SpotBugs sur Ubuntu, Windows et macOS à chaque push ; [release.yml](.github/workflows/release.yml) génère et publie les applications natives pour les 5 plateformes à chaque tag `vX.Y.Z`.

---

## Historique, licence & crédits

- **Changelog** : [`CHANGELOG.md`](CHANGELOG.md)
- **Licence** : [MIT](LICENSE) — projet de groupe repris et enrichi individuellement.
- **Assets** : fonds [Pexels](https://www.pexels.com) (licence Pexels) et sons [Mixkit](https://mixkit.co) (détail dans *Menu principal → Crédits*).
