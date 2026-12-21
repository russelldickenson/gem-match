# Gem Match

A vibrant match‑3 adventure built for kids and families. Tap gems to swap them, clear the board, and complete each level’s goals – all wrapped in a warm gold‑and‑indigo cartoon world with friendly arcade‑key buttons.

![Gem Match – Main Menu](assets/readme/device-menu.png)

## What you’ll do

- **Match gems**: tap a gem, then tap an adjacent one to swap. Match three or more in a row or column and they clear, letting new gems fall.
- **Complete goals**: every level has a goal – collect a certain number of ruby, sapphire or emerald gems; break rocks; or melt ice.
- **Use boosters**: when you’re stuck, a hammer smashes a single tile or a shuffle reshuffles the whole board. Boosters become available as you progress.
- **Watch special gems appear**: a colour‑bomb wipes every gem of one type, a TNT clears a large radius, and line gems clear an entire row or column.
- **Earn stars**: finish the level with moves to spare and you’ll receive 1‑3 stars (3 stars if you leave at least 40 % of the moves unused, 2 if at least 20 % are left).

## Screenshots

- **Main Menu** – the colourful launch pad with the gold “PLAY” arcade key.
- **Gameplay** – gems swapping, chain reactions, and the moves counter.
- **Pause dialog** – level and moves text matches the button‑label colour.

![Gem Match – Gameplay](assets/readme/device-game.png)

![Gem Match – Pause](assets/readme/device-pause.png)

## Key features

- **Family‑friendly**: bright cartoon art, easy‑to‑recognise icons, large 56 dp/76 dp touch targets.
- **Progressive challenge**: new gem types, rocks, ice, and special abilities appear every 10 levels.
- **Boosters & combos**: hammer, shuffle, colour bomb, TNT, line clears – each adds a strategic layer.
- **Star rating system**: replay levels to improve your score and earn more stars.
- **Less‑motion mode**: all animations can be disabled for a calm experience.

## How to play

1. **Start** – tap **PLAY** from the main menu.
2. **Swap** – tap a gem, then tap a neighbour to swap them.
3. **Match** – if three or more line up, they disappear and new gems fall.
4. **Complete the goal** – keep swapping until the level’s objective (collect gems, break rocks, melt ice) is satisfied **before** the move counter runs out.
5. **Earn stars** – the fewer moves you use, the more stars you receive.
6. **Use boosters** – tap the hammer or shuffle icons when they’re available to give yourself a hand.

## Get the game

```bash
# Build and install the debug APK
./gradlew assembleDebug

# Install on a connected device/emulator
adb install -r app/build/outputs/apk/debug/app-debug.apk

# Launch
adb shell am start -n com.gemmatch/.MainActivity
```

## License

MIT © 2026 Gem Match developers

## Contributing

Feel free to open issues or submit pull requests. Commit messages follow Conventional Commits format (lowercase imperative, one logical change per commit).
