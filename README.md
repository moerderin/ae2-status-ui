# AE2 Crafting Status UI

This client-only Forge mod replaces Applied Energistics 2's **Crafting Status** screen. It is the screen you get from a terminal's Crafting Status button, from wireless terminals, and from right-clicking a crafting CPU. The new screen is bigger, rows keep their order, and it helps you find the crafts that are stuck.

The server does not need this mod. It reuses AE2's own menu and network packets, so it works on any server running the same AE2 version.

Built for the Project Infinity pack: Minecraft 1.20.1, Forge 47.4.x, AE2 15.4.11.

## Features

- **Large, resizable layout.** CPUs are on the left and the selected CPU's job is on the right.
  - Filter CPUs to All, Busy or Idle.
  - Each CPU shows its size, co-processors, current job, progress and elapsed time.
- **Stable order.** CPUs and rows stay in AE2's order (order of first appearance) and never move while a job runs.
  - New rows are added at the bottom.
  - Click a column header to sort once by that column.
- **Job header.** Shows the job's output, a progress bar, elapsed time and an ETA based on the rate so far.
  - Cancel asks for confirmation first.
  - **AE2 screen** opens the original AE2 screen, so other addons' buttons stay reachable.
  - **Terminal** goes back to the terminal.
- **Job table.** Columns are Crafting (out in a machine), Scheduled (still to push) and Stored (already in the CPU).
  - The search box filters as you type, and you can hide finished rows.
  - Click a row to look up its recipe in JEI.
  - Hold Shift while hovering a row to see its details: exact amounts, status explanation and when it last changed.
  - Scroll with the mouse wheel, or drag the scrollbar on the right edge. Clicking the scrollbar track jumps to that spot.
- **Stall timers.** The Changed column shows how long ago each row's numbers last changed. It turns red once a row has stopped moving.
  - The status word tells you what kind of stop it is:
    - **Moving**: the numbers are changing.
    - **Trickling**: changes come in short bursts with long gaps.
    - **Out in machine, no return**: items were sent to a machine and nothing has come back.
    - **Waiting to push**: items are scheduled, but none are being sent.
    - **In stock**: the item is already in the CPU and nothing is left to craft.
    - **Watching**: the row is new, or hasn't been watched for 60 seconds yet.
  - A banner appears when nothing in the whole job has changed for a while.
- **Locate (L or right-click).** Highlights the machine that the item's pattern provider pushes into, in the world.
  - If the machine is within reach, its screen opens too. This needs an empty hotbar slot, and your held item is put back afterwards.
  - Locate needs [ExtendedAE Plus](https://www.curseforge.com/minecraft/mc-mods/extendedae-plus) on the server. It uses the first matching provider, which isn't necessarily the one AE2 used.
- **Update banner.** The first time you open the screen in a game session, the mod asks GitHub for the latest release. If it is newer than yours, a blue banner appears across the top of the screen.
  - Click the banner to open the download page. Click its **x** to hide it until you restart the game.
  - If GitHub can't be reached, nothing is shown.

### Limits (client-only)

- AE2 tells the client how old a job is, but not when each row last changed. So "Changed" times start when you first open the screen in a game session and show as "≥ N".
- Timers carry across closing and reopening the screen, and across switching CPUs. They do not survive restarting the game.
- Real machine progress and provider state are only known to the server, so the screen does not show them.

## Install

Download the jar from the [latest release](https://github.com/moerderin/ae2-status-ui/releases/latest) and put it in your client's `mods` folder. When updating, delete the old `ae2statusui-*.jar` first, because the file name includes the version.

It needs AE2. JEI and ExtendedAE Plus are optional.

## Build

The build needs JDK 17. If only a newer JDK is installed, the foojay resolver downloads JDK 17 automatically.

```
./gradlew build
```

The jar ends up in `build/libs/`.

The ExtendedAE and ExtendedAE Plus jars aren't published to a Maven repository. The build reads them from a local mods folder instead. Point it at your own pack's `mods` folder by adding a line to `~/.gradle/gradle.properties` (on Windows, `C:\Users\<you>\.gradle\gradle.properties`):

```
modsDir=C:/path/to/your/instance/mods
```

That folder must contain:

- `extendedae_plus-1.6.3.jar`
- `ExtendedAE-1.20-1.4.21-forge.jar`

Run the unit tests (the screen logic, not the game) with:

```
./gradlew test
```

## Releasing a new version

Players only see the update banner for a published release, not for every push. To publish one, run this from a clean, up-to-date `main`:

```
./release.ps1 0.2.1 "What's new in this version"
```

The script:

1. sets `mod_version`;
2. builds and runs the tests;
3. commits and tags `v0.2.1`;
4. pushes;
5. creates the GitHub release with the jar attached.

It needs PowerShell, git and the GitHub CLI (`gh`), logged in with write access to this repo. The new version must be higher than the current one.

A player only gets the banner once they have a version that includes it (0.2.0 or later). After that, every new release shows it.

## License

MIT
