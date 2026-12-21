# Gem Match

A vibrant, family‑friendly puzzle game where you match colorful gems by tapping arcade‑style keys.

![Gem Match – Main Menu](build/button-previews/device-menu.png)

## About

**Gem Match** is a chunky, glossy cartoon match‑3 built for kids and families. The look uses warm gold and orange frames over a deep indigo night, with mint as the primary action colour and navy for secondary choices. Every button is an arcade key: a gradient face over a darker extruded side wall, a 2 dp outline, a hard diagonal sheen, and a press‑sink animation that feels responsive yet gentle. Less‑motion support is baked in, and all touch targets meet the 56 dp/76 dp minimum.

**Key characteristics**

- Gold‑to‑orange cartoon frames with dark navy outlines
- Hard offset shadows, no blur
- Deep indigo backdrop; saturated colour reserved for gems, frames and the main action
- Big rounded corners and large touch targets
- Gentle, reducible motion

## What it is

Gem Match turns the classic match‑3 formula into a tactile arcade experience. Buttons are “arcade keys” that sink the face onto the wall when pressed, glyphs are flat tinted icons, and colour signals hierarchy: gold for the single CTA (Play), mint for primary actions, navy for everything else. Navigational actions carry a trailing chevron.

## How it works

- **Arcade‑key button body** – gradient face, extruded wall, 2 dp `FrameOutline`, diagonal sheen, top‑edge highlight. Pressing animates a 70 ms sink (5 dp→2 dp on standard keys, 8 dp→2 dp on the CTA). Less‑motion keeps the sink without extra bounce.
- **Colour hierarchy** – Gold CTA (`PlayButton`), mint for primary GemButtons, navy for secondary. Labels are flat Baloo 2 text tinted to the key’s colour.
- **Glyphs** – `CartoonIcon` renders each glyph (Play, Next, Back, Grid, Replay, Cancel, Help) as a single‑tint filled rounded shape, no extrusion or drop shadow.
- **Boosters** – Hammer and Shuffle use navy arcade keys with an inline `×N` count and label underneath; the armed hammer swaps to the `Accent` outline and shows “Cancel”.

## How to use

```bash
# Build and install the debug APK
./gradlew assembleDebug

# Install on a connected device/emulator
adb install -r app/build/outputs/apk/debug/app-debug.apk

# Run
adb shell am start -n com.gemmatch/.MainActivity
```

The main menu shows a centred **PLAY** arcade key. Navigational buttons (Levels, How to play, etc.) display a trailing chevron. In‑game, the HUD shows “MOVES” in white (danger colour when moves are low), and the pause screen displays level and moves text in the same white as the button labels.

## Screenshots

- **Main Menu** – see the hero image above.
- **Pause Dialog** – white “Level 2 · 20 moves left” text matching the button labels.
- **Game HUD** – “MOVES” label in white, switching to danger colour when moves are low.

## Design

For detailed component specifications, colour palette, typography and do/​don’t rules, see [DESIGN.md](DESIGN.md).

## License

MIT © 2026 Gem Match developers

## Contributing

Feel free to open issues or submit pull requests. Commit messages follow Conventional Commits format (lowercase imperative, one logical change per commit).
