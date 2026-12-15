<p align="center">
  <img src="docs/images/banner.jpg" alt="uxmJobs: paid for the work players do" width="100%">
</p>

<p align="center">
  <a href="https://github.com/UXPLIMA/uxm-jobs/releases/latest"><img alt="Release" src="https://img.shields.io/badge/dynamic/json?url=https%3A%2F%2Fraw.githubusercontent.com%2FUXPLIMA%2Fuxm-jobs%2Fmain%2F.release-please-manifest.json&query=%24%5B%27.%27%5D&label=release&prefix=v&color=4c9a2a"></a>
  <a href="https://github.com/UXPLIMA/uxm-jobs/actions/workflows/ci.yml"><img alt="CI" src="https://github.com/UXPLIMA/uxm-jobs/actions/workflows/ci.yml/badge.svg"></a>
  <img alt="Paper | Folia 26.2+" src="https://img.shields.io/badge/Paper%20%7C%20Folia-26.2%2B-62b47a">
  <img alt="GPL-3.0" src="https://img.shields.io/badge/license-GPL--3.0-blue">
</p>

**uxmJobs** pays players for work: breaking, placing, killing, fishing, smelting and more, priced per job in money,
experience and points. Every job levels on its own curve. The defaults ship with protections against farms and
loops, a soft cap on income, and a report of how much money the plugin created. Every job, window and line a player
reads is a plain file, in seven languages.

One jar, nothing else required. Vault or another economy, PlaceholderAPI and the claim plugins are used when present.

**[Download](https://github.com/UXPLIMA/uxm-jobs/releases/latest)** ·
**[Manual](https://docs.uxplima.com/minecraft/plugins/uxmjobs)** ·
**[Report a bug](https://github.com/UXPLIMA/uxm-jobs/issues)**

## What it does

### Eight jobs to start from

<img src="docs/images/menu.jpg" alt="The jobs window with the miner hovered, showing the player's level and that there is room for everybody" width="100%">

Builder, enchanter, farmer, fisherman, hunter, miner, smith and woodcutter ship as examples, one file each under
`jobs/`. `/uxmjobs preview <job>` shows what a job pays at levels 1, 10, 50 and 100 before anybody plays, and the
in-game editor writes the same files.

### Every price in the open

<img src="docs/images/miner.jpg" alt="The miner's window listing ores and stone, with diamond hovered and its money, experience and points" width="100%">

A job's window lists what it pays for. `/jobs why` explains the last payment step by step.

### Hard to farm

A block a player placed pays nothing when broken, and a spot that already paid pays nothing again. Spawner mobs,
player-made mobs and hopper-fed stations pay a fraction. Repeating one material in one place pays less and less, and
income above a cap shrinks smoothly. A tax and a server account that payments come out of are there when you want
them.

### Reasons to keep at it

Permission and scheduled boosters, contracts with better wages in set hours, a title for each level, and a shop where
points from work are spent. Leaderboards, signs and placeholders show who leads.

## Install

Download `uxmJobs-<version>.jar` from the [latest release](https://github.com/UXPLIMA/uxm-jobs/releases/latest),
check it against `SHA256SUMS`, put it in `plugins/` and start the server. Paper or Folia 26.2 or later, Java 25.
More in [the manual](https://docs.uxplima.com/minecraft/plugins/uxmjobs).

## Build

```sh
./gradlew build       # format check, static analysis, the shaded jar and its check
./gradlew runServer   # a local Paper server with the plugin
```

More in [docs/README.md](docs/README.md). Every picture on this page was taken in game on a test server.

By [UXPLIMA](https://github.com/UXPLIMA) · GPL-3.0
