# MCA Origins Compat

[![Modrinth](https://img.shields.io/badge/Modrinth-Download-1bd96a?style=for-the-badge&logo=modrinth&logoColor=white)](https://modrinth.com/mod/mca-origins-compat)
[![CurseForge](https://img.shields.io/badge/CurseForge-Download-f16436?style=for-the-badge&logo=curseforge&logoColor=white)](https://www.curseforge.com/minecraft/mc-mods/mca-origins-compat)
[![Minecraft](https://img.shields.io/badge/Minecraft-1.21.1%20Fabric-4caf50?style=for-the-badge)](https://fabricmc.net/)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue?style=for-the-badge)](LICENSE)

**MCA Origins Compat** bridges **Minecraft Comes Alive (MCA Reborn)** and **Origins** for **Fabric 1.21.1**!  
When you have children in MCA Reborn (with a villager or another player), your **Origin race** and each of its **individual advantages and disadvantages** can be genetically passed down to your children!

---

## Key Features
- **Dual-Layer Probabilistic Inheritance (Default 50% / 50%):** Configurable chance for a child to inherit a parent's Origin race (otherwise Human), plus an independent per-power roll for every advantage and disadvantage!
- **Dual MCA Reborn Compatibility:** Single JAR works cleanly on both **MCA Reborn 7.7.x (`7.7.36-beta.3+1.21.1`)** and **MCA Reborn 7.8.x (`7.8.1+1.21.1`)**.
- **MCA Destiny + Origins Spawn Harmony:** Waits for Origins selection before opening MCA character customization and skips MCA spawn teleportation so Origins controls starting dimension & spawn (e.g., Blazeborn in the Nether).
- **Autonomous NPC Origin AI:** Enderman-style teleporting (pearls outdoors / blink indoors), Elytrian air launches & gliding, Phantomize toggling, Avian egg laying, Arachnid climbing, and Merling water-seeking.
- **Power-Gated Visual Effects:** Authentic body particles (Enderman portal shimmer, Blazeborn flames, Merling bubbles, Phantom wisps, water-vulnerability steam) that appear strictly when the matching power is inherited.
- **In-Game Inspection & Full Configurability:** Bottom-left Origin & Powers card on MCA's villager interact screen, baby item Shift-tooltip, Mod Menu + Cloth Config GUI, `config/mca_origins.json`, `/mcaorigins` commands, and **English / Turkish** localization.

---

## Tested Environment
- **Minecraft:** `1.21.1`
- **Fabric Loader:** `0.20.1`
- **Fabric API:** `0.116.19+1.21.1`
- **Origins:** `Origins-1.13.0-pre.4+mc.1.21.1`
- **MCA Reborn:** `mca-fabric-7.7.36-beta.3+1.21.1` & `mca-fabric-7.8.1-1.21.1`

---

## Building from Source
1. Place the required compile-only dependency JARs (MCA Reborn, Origins, Apoli, Calio, Cardinal Components, Cloth Config, Mod Menu, PAL) into `libs/` and `libs/nested/` as configured in `build.gradle`.
2. Ensure **JDK 21** is active (`JAVA_HOME`).
3. Run:
   ```bash
   ./gradlew build
   ```

---

## Bug Reports & Feedback
Found a bug or have a feature suggestion? Please open an issue on the [Issues page](https://github.com/Elimin-Ayari-Yok/mca-origins-compat/issues)!

*Created by **[Elimin Ayarı Yok](https://github.com/Elimin-Ayari-Yok)***
