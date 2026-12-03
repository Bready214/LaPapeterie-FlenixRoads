<div align="center">

# 🛣️ La Papeterie — FlenixRoads

**Tracez vos routes Minecraft avec différentes hauteurs, des pentes lissées, des trottoirs et des marquages au sol.**

![Minecraft](https://img.shields.io/badge/Minecraft-1.20.1-62B47A)
![Forge](https://img.shields.io/badge/Forge-47.x-E04E14)
![Java](https://img.shields.io/badge/Java-17-007396)
![Version](https://img.shields.io/badge/version-1.1.0-6C5CE7)

Portage 1.20.1 de FlenixRoads 0.10.0.

![Licence](https://img.shields.io/badge/licence-All%20Rights%20Reserved-lightgrey)

</div>

---

## Sommaire

- [Fonctionnalités](#-fonctionnalités)
- [Installation](#-installation)
- [Construire une route](#-construire-une-route)
- [Outils](#-outils)
- [Commandes et configuration](#-commandes-et-configuration)
- [Compiler depuis les sources](#-compiler-depuis-les-sources)
- [Mods de la suite La Papeterie](#-mods-de-la-suite-la-papeterie)
- [Crédits](#-crédits)

## ✨ Fonctionnalités

- Blocs de route à **hauteur réglable**, du niveau 1/16 au bloc plein.
- Pentes lissées entre les blocs de route voisins compatibles.
- Plusieurs revêtements et surfaces : asphalte, pierre, herbe, terre, gravier et sable.
- **182 blocs Minecraft** utilisables comme surfaces (pierres, deepslate, briques, bois, cuivre, quartz, béton, terre cuite, laine…) dans l’onglet « Blocs Minecraft ».
- **Accroupi + molette** avec un bloc en main : hauteur de 1/16 à 16/16.
- Les blocs recouverts par un autre bloc ne forment plus de pente (plus de double texture).
- Trottoirs, bordures et raccords visuels.
- Peintures et marquages au sol qui se posent sur les routes et en suivent la surface.
- Variantes créatives disponibles dans les onglets du mod.

## 📦 Installation

1. Préparez **Minecraft 1.20.1 avec Forge 47.x**.
2. Téléchargez [`lapapeterie_flenixroads-1.1.0.jar`](../../releases/latest) depuis les [Releases](../../releases).
3. Placez le JAR dans `mods/`.
4. Pour une partie multijoueur, installez le mod sur le serveur et les clients avec des versions compatibles.

Aucune dépendance à un autre mod n’est déclarée. **Java 17** est requis pour compiler le projet.

## 🎮 Construire une route

- Choisissez une variante de route dans l’onglet créatif et placez-la pour créer le tracé.
- Accroupi + molette avec le bloc en main pour augmenter ou réduire sa hauteur (affichée dans la barre d’action).
- Les hauteurs disponibles permettent de réaliser des chaussées plus basses ou plus élevées qu’un bloc standard.
- Les blocs voisins compatibles forment des transitions et pentes visuelles.
- Posez les marquages sur la surface d’une route; ils sont supprimés avec leur support.
- Placez des trottoirs et bordures pour terminer les accotements.

## 🧰 Outils

| Outil | Utilisation constatée |
|---|---|
| Coupe-tarmac | Clic gauche sur une route de tarmac pour la réduire d’un niveau et obtenir un fragment. |
| Clé à choc | Clic droit sur une route de tarmac pour ajouter un niveau; un fragment est consommé hors mode créatif. |

Certains outils enregistrés dans le mod peuvent ne pas avoir d’interaction complète dans cette version du port.

## 💬 Commandes et configuration

Aucune commande dédiée ni configuration propre au mod n’est déclarée.

## 🛠️ Compiler depuis les sources

Prérequis : **JDK 17**.

```bash
# Windows
./gradlew.bat build

# Linux / macOS
./gradlew build
```

Le JAR est généré dans `build/libs/`.

## 🧩 Mods de la suite La Papeterie

La Papeterie est une suite de mods développée par **Bready**, en collaboration avec **Yahiito**. Les projets sont indépendants; consultez chaque dépôt pour connaître ses dépendances.

| Mod | Auteur | Description |
|---|---|---|
| [Économie](https://github.com/Yahiito/LaPapeterie-Economie) | Yahiito | Euros, comptes bancaires, cartes bancaires et distributeurs. |
| [Véhicules](https://github.com/Yahiito/LaPapeterie-Vehicules) | Yahiito | Addon Immersive Vehicles : stations-service, radars, amendes et cartes grises. |
| [NoCraft](https://github.com/Yahiito/LaPapeterie-NoCraft) | Yahiito | Désactivation des recettes de craft en jeu, par recette ou par mod. |
| [EssentialsX](https://github.com/Yahiito/LaPapeterie-EssentialsX) | Yahiito | Commandes essentielles (téléportation, admin, chat, modération) avec rôles et permissions. |
| [WorldGuard](https://github.com/Yahiito/LaPapeterie-WorldGuard) | Yahiito | Régions protégées avec flags, membres et règles pour chaque mod installé. |
| [ArchitectureCraft](https://github.com/Bready214/LaPapeterie-ArchitectureCraft) | Bready | Formes et éléments de construction architecturale. |
| [Casino](https://github.com/Bready214/LaPapeterie-Casino) | Bready | Jetons de casino et caisse de change pour MineVegas Casino. |
| [CinemaTV](https://github.com/Bready214/LaPapeterie-CinemaTV) | Bready | Écrans, médias et équipements de cinéma. |
| [ColonyLife](https://github.com/Bready214/LaPapeterie-ColonyLife) | Bready | Des citoyens MineColonies avec mémoire et interactions. |
| [Electricity Age](https://github.com/Bready214/LaPapeterie-Electricity) | Bready | Réseaux et machines électriques pour Create. |
| [FlenixRoads](https://github.com/Bready214/LaPapeterie-FlenixRoads) | Bready | Routes et marquages routiers. |
| [Malisis’ Doors](https://github.com/Bready214/LaPapeterie-MalisisDoors) | Bready | Portage 1.20.1 de portes et mécanismes animés. |
| [MinePhone](https://github.com/Bready214/LaPapeterie-MinePhone) | Bready | Téléphone, applications et services en jeu. |
| [PersoManager](https://github.com/Bready214/LaPapeterie-PersoManager) | Bready | Création et personnalisation du personnage. |
| [EarthHudFix](https://github.com/Bready214/LaPapeterie-EarthHudFix) | Bready | Correctif client des lignes de debug d’Earth Platform. |

## 📄 Crédits

Portage Minecraft 1.20.1 par **Bready**, basé sur **FlenixRoads 0.10.0** de Flenix. Le projet d’origine est indiqué comme « All Rights Reserved »; consultez ses crédits et conditions avant toute redistribution ou réutilisation.
