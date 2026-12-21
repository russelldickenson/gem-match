---
name: Gem Match
description: A chunky, glossy cartoon match-3 in warm gold and orange over a deep indigo night.
colors:
  backdrop-top: "#5A46C9"
  backdrop-mid: "#332F9A"
  backdrop-bottom: "#141A55"
  backdrop-glow: "#B79BFF"
  panel-navy: "#1B2F5E"
  plate-outline: "#4A78C2"
  frame-gold: "#FFCA4A"
  frame-orange: "#FF8A1F"
  frame-outline: "#0D1B3E"
  frame-shadow: "#123764"
  mint-top: "#5BE6C8"
  mint-bottom: "#2DB596"
  soft-teal: "#3DD6B5"
  soft-teal-border: "#28A58B"
  blue-top: "#6B9BE3"
  blue-bottom: "#3A66B2"
  text: "#EAF0FB"
  text-dim: "#9FB0CE"
  danger: "#F2667A"
  star: "#FFD34D"
  cell: "#3A3A68"
  cell-alt: "#2A2B56"
typography:
  display:
    fontFamily: "Grandstander"
    fontSize: "60sp"
    lineHeight: "62sp"
    fontWeight: 800
  dialog-title:
    fontFamily: "Grandstander"
    fontSize: "36sp"
    lineHeight: "40sp"
    fontWeight: 800
  screen-title:
    fontFamily: "Grandstander"
    fontSize: "32sp"
    lineHeight: "36sp"
    fontWeight: 800
  numeral:
    fontFamily: "Grandstander"
    fontSize: "52sp"
    lineHeight: "54sp"
    fontWeight: 800
  cta:
    fontFamily: "Grandstander"
    fontSize: "24sp"
    lineHeight: "28sp"
    fontWeight: 800
  zone-name:
    fontFamily: "Grandstander"
    fontSize: "18sp"
    lineHeight: "22sp"
    fontWeight: 800
  headline:
    fontFamily: "Baloo 2"
    fontSize: "22sp"
    lineHeight: "28sp"
    fontWeight: 700
  title:
    fontFamily: "Baloo 2"
    fontSize: "20sp"
    lineHeight: "26sp"
    fontWeight: 700
  body:
    fontFamily: "Baloo 2"
    fontSize: "17sp"
    lineHeight: "24sp"
    fontWeight: 500
  meta:
    fontFamily: "Baloo 2"
    fontSize: "15sp"
    lineHeight: "20sp"
    fontWeight: 600
  label:
    fontFamily: "Baloo 2"
    fontSize: "14sp"
    lineHeight: "18sp"
    fontWeight: 600
rounded:
  plate: "20dp"
  card: "32dp"
  well: "24dp"
  cta: "28dp"
spacing:
  xs: "4dp"
  sm: "12dp"
  md: "16dp"
  lg: "24dp"
  xl: "32dp"
components:
  button-cta:
    backgroundColor: "{colors.frame-gold}"
    textColor: "#FFFFFF"
    rounded: "{rounded.cta}"
    height: "76dp"
  button-secondary:
    backgroundColor: "{colors.blue-top}"
    textColor: "#FFFFFF"
    rounded: "{rounded.plate}"
    height: "56dp"
  dialog-card:
    backgroundColor: "{colors.frame-gold}"
    rounded: "{rounded.card}"
    padding: "10dp"
  dialog-well:
    backgroundColor: "{colors.panel-navy}"
    rounded: "{rounded.well}"
    padding: "22dp"
---

# Design System: Gem Match

## Overview

**Creative North Star: "The Candy Arcade"**

Warm, chunky and friendly, built for kids and families. Everything that matters is a fat, outlined, glossy shape: gold-to-orange frames, mint and blue buttons, gems that breathe. The surroundings stay calm, a deep indigo night with soft drifting gems, so the bright objects read instantly and the screen never shouts.

The look is cartoon, not skeuomorphic. Shapes are outlined in near-black navy, lit with a single white highlight bar and grounded with a hard offset shadow. The whole system keeps one voice across the board frame, dialogs and menu.

**Key Characteristics:**
- Gold-to-orange cartoon frames with dark navy outlines
- Hard offset shadows, no blur
- Deep indigo backdrop; saturated colour is reserved for gems, frames and the main action
- Big rounded corners and large touch targets
- Motion is gentle and always reducible

## Colors

A saturated gold and orange frame on a cool indigo night, with mint as the action colour and blue for quieter choices.

### Primary
- **Frame Gold to Orange** (`#FFCA4A` to `#FF8A1F`): board frame, dialog frame, the PLAY arcade key and title text fill.
### Secondary
- **Mint** (`#5BE6C8` to `#2DB596`): primary arcade-key buttons. Soft Teal (`#3DD6B5`) marks on-state toggles and accents.
- **Periwinkle Blue** (`#6B9BE3` to `#3A66B2`): unlocked level nodes; secondary arcade-key buttons use the navy key with `PlateOutline`.
### Neutral
- **Indigo Night** (`#5A46C9` to `#332F9A` to `#141A55`): backdrop gradient, with a lilac glow (`#B79BFF`).
- **Panel Navy** (`#1B2F5E`) and **Plate Outline** (`#4A78C2`): wells and flat plates.
- **Ink Navy** (`#0D1B3E`) and **Shadow Blue** (`#123764`): outlines and hard shadows.
- **Text** (`#EAF0FB`), **Text Dim** (`#9FB0CE`), **Danger** (`#F2667A`).

## Typography

**Two faces, both SIL OFL, bundled as subset static TTFs in `res/font/`** (licences at the repo root: `Grandstander-OFL.txt`, `Baloo2-OFL.txt`):

- **Grandstander ExtraBold (800)** — display art only. Bouncy hand-cut caps used exclusively with the cartoon treatment (gradient fill, thick dark round-join outline, offset shadow) or as flat navy labels on the gold key (`PlayButton` 24sp): `CartoonText` titles (hero 60sp, dialog titles 36sp, tip and screen titles 32sp), numerals (moves counter 52sp, current level node 32sp, other nodes 24sp, zone banner name 18sp). Never below 18sp, never for body copy.
- **Baloo 2** — all flat UI text. Chunky rounded face with a tall x-height that stays readable at 14–17sp on navy. Real weights only: Medium 500, SemiBold 600, Bold 700 (no synthetic bold).

Role scale:
- **Body** Medium 17sp / line 24sp — tip copy, dialog lines, errors at 14sp.
- **Meta** SemiBold 15sp / line 20sp — "Level 2 · 20 moves left", zone range.
- **Caption** SemiBold 14sp / line 18sp — Sound / Less motion, MOVES, booster names, "1 of 7".
- **Labels** Bold 20sp (prominent full-width menu GemButtons), Bold 15sp (paired and dialog GemButtons), Bold 16sp scores and counters, Bold 22sp screen context and feedback.
- **Title art (CartoonText):** Grandstander ExtraBold, gold-to-orange vertical gradient fill, thick outline and second offset outline as shadow. Welcome title is two lines at 60sp; title art is capped at 1.15x font scaling so it cannot outgrow its card; other text scales fully.

Rules: every `Text` style comes from `GemTypography` (or `.copy()` of a role) so the face is always explicit — a bare `TextStyle(...)` drops `LocalTextStyle` and falls back to Roboto. Never request `FontWeight.ExtraBold` on Baloo 2; only 500–700 are bundled and 800 would synthesize a smear. Grandstander never carries flat body copy; Baloo 2 never carries the outlined art.

## Layout

Single column, portrait only. Content centres in a column no wider than 320dp (440dp from 600dp window width) and scrolls rather than clips. Spacing is generous between groups (32dp) and tight inside them (16dp). Dialog content stacks with 16dp gaps.

## Elevation & Depth

Hard offset only. Every plate carries a flat darker shape offset 3 to 6dp straight down, a dark outline, and a thin white highlight bar near the top edge. No blurred shadows. Quiet supporting UI uses flat navy plates with a light outline and no shadow. Dialogs sit over a darkened, vignetted scrim.

## Shapes

Big, soft corners: 20dp plates, 28dp for the main call to action, 32dp dialog frames with 24dp inner wells. Gems fan out above dialogs, overlapping the frame edge, the middle one largest, the sides tilted. Sparkles sit faintly in dialog corners.

## Components

- **Arcade key:** the shared button body — a gradient face over a darker extruded side wall inside a 2dp `FrameOutline`, with a hard-edged diagonal sheen band across the left third and a thin white top-edge highlight. Pressing sinks the face onto the wall (wall 5dp→2dp on standard keys, 8dp→2dp on the CTA) over 70ms; less motion keeps the same sink without extra bounce.
- **Play button:** gold arcade key, 78dp tall (70dp face + 8dp wall), flat navy Grandstander ExtraBold 24sp label with a 26dp flat leading glyph and a trailing chevron on navigational actions (not on Resume / Try again / Got it / Done). Fills its container; on the welcome screen the action stack is capped at 256dp so the buttons sit centred under the wider title card. The only primary call to action.
- **GemButton:** 56dp tall (51dp face + 5dp wall) arcade key. Mint face with navy label for primary actions; navy face with white label for secondary actions; active boosters swap the outline to `Accent`. Prominent menu actions use a 20sp label and 24dp glyph with a trailing chevron; paired and dialog actions use 15sp and a 20dp glyph (chevron only on navigational actions such as Levels).
- **Button glyphs:** every button carries a leading glyph from `CartoonGlyph` — Play, Next, Back, Grid, Replay, Cancel, Help — rendered flat in a single tint through `CartoonIcon` (navy on gold/mint keys, white on navy keys). Shapes stay chunky and rounded via filled rounded polygons and round-capped strokes; no extrusion or drop shadow.
- **Booster keys:** Hammer and Shuffle use the same navy arcade key with the booster icon, an inline "×N" count and the name below; armed hammer gets the `Accent` outline and label "Cancel".
- **Dialog card:** gold cartoon frame, 10dp padding, navy gradient well with a faint top sheen. Springs in with a slight overshoot (instant when motion is reduced).
- **Zone banner (level map):** every 10 levels a named cartoon plate (e.g. Ruby Meadow) with the zone's gem on the left and the level range on the right. Zone plates cycle violet `#8B6CF0`, teal `#2DD4BF`, pink `#F2689A` (gradients down to `#5B3FC4`, `#0F8F82`, `#B92B5E`); the backdrop tint follows the zone.
- **Setting toggle:** 48dp circle; teal ring and bright glyph when on, dim glyph with a slash when off. Always labelled underneath.
- **Hero gems:** three gems above the title or dialog; they breathe slowly (still when motion is reduced, slumped and faded on defeat).

## Do's and Don'ts

### Do
- Put one loud gold or mint element per screen; keep the rest navy.
- Label every control with visible text; keep screen-reader names equal to visible text.
- Honour Less motion everywhere an animation exists.
- Reuse DialogCard, CartoonText and the cartoon modifiers instead of drawing new frames.

### Don't
- Don't use blurred or coloured-glow shadows.
- Don't introduce a third font family or a bright light-mode surface; the game pairs Grandstander ExtraBold with Baloo 2 and has one calm dark look.
- Don't stack more than one gold frame on a screen.
- Don't rely on colour or icon alone to carry a meaning.
- Don't hand-tune a button's width or label size per call site; PlayButton fills its container, welcome actions share a 256dp cap, and paired GemButtons split a row evenly.
- Don't ship a button without a glyph or give a glyph its own outline/shadow variant; every button uses `CartoonIcon` flat, tinted to its key's label colour.
