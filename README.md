# Replication Legacy (Unofficial 1.12.2 port) — PREVIEW

Unofficial Minecraft 1.12.2 (Forge / Cleanroom) port of **[Replication](https://github.com/Buuz135/Replication)** by **Buuz135** and **Rid**: a matter-replication tech mod (scan items, store their patterns, replicate them from matter sent through a pipe network). Not affiliated with the original authors, so please report port bugs here.

> **PREVIEW / beta.** It was play-tested in single player, but there will be bugs.
> Please **[report them here](../../issues/new?template=bug_report.md)**!

![MatterOpedia in the Replication Terminal](docs/images/gui_matteropedia.png)

## Features
- **Matter network pipes** that carry matter between machines, with animated flow
- **Disintegrator** and **Identification Chamber** to scan items and learn their patterns; **Chip Storage** and **Memory Chips** to keep them
- **Matter Tanks** (plus a creative tank) with lock, void-excess and priority settings
- **Replicator** with **Replicator Motor** and **Enclosure**, parallel and infinite modes
- **Replication Terminal** with item requests, a tasks screen and the **MatterOpedia**
- Replica ore, ingots and blocks; op command `/replication`
- Matter values are built in and can be changed in `config/replication/matter_values/*.json`

## Screenshots
![Replicator with motor and enclosure](docs/images/world_replicator_enclosure_motor.png)
![Identification Chamber scanning an item](docs/images/world_chamber_scanning.png)
![Disintegrator at work](docs/images/world_disintegrator_spinning.png)

## Requirements
- Minecraft **1.12.2** with **Forge 14.23.5.2860+** or **[Cleanroom](https://github.com/CleanroomMC/Cleanroom)**
- Nothing. Optional: JEI, The One Probe.

## Download
Get the jar from **[Releases](../../releases)**.

## Please report bugs!
**[Open an issue](../../issues/new?template=bug_report.md)** with `logs/latest.log`, any crash report and your mod list.

## Credits & licenses
- **Replication** by Buuz135 and Rid, MIT, code **and** art (`LICENSE`). The 1.12.2 code is a re-implementation, also MIT.
- The original uses the Titanium library (LGPL). Titanium is **not** copied or shipped; its GUI layout is re-implemented from scratch.
- This is an unofficial port/add-on, not made or endorsed by the original authors.
- Made with AI (Claude Opus 5.5), directed by Josie. Built with Claude Code and Blockbench.
