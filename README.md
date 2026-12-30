# Visual Keyboard

[![CurseForge downloads](https://cf.way2muchnoise.eu/1896144.svg)](https://www.curseforge.com/minecraft/mc-mods/visual-keyboard-modern)

An add-on for [Controlling](https://www.curseforge.com/minecraft/mc-mods/controlling) with the on-screen keyboard and
the search extras from the 1.7.10 fork of it, for Minecraft 1.20.1 (Forge, Fabric) and 1.21.1, 26.1.2, 26.2, 26.3
and 26.4 (NeoForge, Fabric). It is a port of GTNewHorizons/Controlling at tag 2.2.7. Not affiliated with the GTNH team.
You need Controlling and its library, Searchables. It is a client mod and a server does not need it.

## Guide
Open Options > Controls > Key Binds and press **Key Map**. The keyboard draws every key in the colour of what is on it:
green for one binding, red for two or more. Hover a key to see which bindings those are. On 26.1.2 and newer the F3
shortcuts in the Debug category do not count towards red.

- Click a bound key to jump to its first binding in the list.
- Each binding has a small keyboard button. Press it, then click a key to bind it. Clicking outside the panel binds that
  mouse button, and Esc unbinds.
- Hold Ctrl, Shift or Alt, or click the modifier buttons, to see and set that modifier's bindings.
- The Numpad and Aux pages hold the keypad, the navigation keys, the arrows and F13 to F19.

## Search
Plain text in Controlling's search box matches a binding's name, its category and its key at once, and the matching
letters turn yellow. Category headings stay above the results. Tick **Category** or **Key** to search only that. A right click on the box empties it. Searches
that start with `name:`, `category:` or `key:` work as they did in Controlling.

A binding name too long for its space ends in `...`. Hover it to see the whole name in a box. As in the original, that box can
run off the left edge of the screen when the name is very long and the GUI scale is large.

The Category, Key and Search labels use the original's translations. The keyboard's own words are in English, as in the original.

## Fabric and combo keys
Forge and NeoForge have Ctrl, Shift and Alt combos built in. Fabric does not, so the Fabric build adds them, as the 1.7.10
fork does. Hold a modifier while binding, and the binding shows as `Ctrl + X`. Combos are saved in
`config/visualkeyboard-combos.txt`.

The Fabric build cannot be installed together with Amecs, because both change how bindings receive keys.

## What is not the same as Controlling 2.2.7
- Controlling's screen is laid out differently now, so **Key Map** and the two boxes have their own row above the bottom
  buttons and the list ends a little higher.
- The row button clicks like the other buttons on the screen. The keyboard itself is silent, as in the original.
- The original lets other mods turn modifiers off for a binding. No modern loader has that, so it is not here.
- In the original, a binding with no modifier on Ctrl, Shift or Alt only counts while that key is down. The Fabric build leaves
  that rule out, so toggle sneak and toggle sprint keep working.

## Building
`tools/build.sh all` builds every version. The jars to test land in `dist/dev/`. `tools/build.sh 26.2` builds one.

## Credits and license
MIT. The keyboard is adapted from Controlling (MIT, Copyright (c) 2017 Jared), and its keyboard code from Keyboard
Wizard (MIT, Copyright (c) 2022 MikhailTapio). See `THIRD_PARTY_NOTICES.md`.
