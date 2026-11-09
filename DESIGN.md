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
    fontFamily: "sans-serif"
    fontSize: "48sp"
    fontWeight: 800
  headline:
    fontFamily: "sans-serif"
    fontSize: "32sp"
    fontWeight: 700
  title:
    fontFamily: "sans-serif"
    fontSize: "22sp"
    fontWeight: 700
  body:
    fontFamily: "sans-serif"
    fontSize: "18sp"
    fontWeight: 500
  label:
    fontFamily: "sans-serif"
    fontSize: "12sp"
    fontWeight: 400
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
- **Frame Gold to Orange** (`#FFCA4A` to `#FF8A1F`): board frame, dialog frame, the PLAY plate and title text fill.
### Secondary
- **Mint** (`#5BE6C8` to `#2DB596`): primary GemButton. Soft Teal (`#3DD6B5`) marks on-state toggles and accents.
- **Periwinkle Blue** (`#6B9BE3` to `#3A66B2`): secondary GemButton.
### Neutral
- **Indigo Night** (`#5A46C9` to `#332F9A` to `#141A55`): backdrop gradient, with a lilac glow (`#B79BFF`).
- **Panel Navy** (`#1B2F5E`) and **Plate Outline** (`#4A78C2`): wells and flat plates.
- **Ink Navy** (`#0D1B3E`) and **Shadow Blue** (`#123764`): outlines and hard shadows.
- **Text** (`#EAF0FB`), **Text Dim** (`#9FB0CE`), **Danger** (`#F2667A`).

## Typography

**Font:** the platform sans-serif at all times; character comes from weight and the cartoon text treatment, not a custom face.

- **Title art (CartoonText):** ExtraBold, gold-to-orange vertical gradient fill, thick dark round-join outline, a second offset outline as shadow. Dialog titles 36 to 40sp; the welcome title is two lines at 60sp.
- **Body:** Medium 18sp. **Labels and captions:** 12 to 15sp in Text Dim.
- Title art is capped at 1.15x font scaling so it cannot outgrow its card; other text scales fully.

## Layout

Single column, portrait only. Content centres in a column no wider than 320dp (440dp from 600dp window width) and scrolls rather than clips. Spacing is generous between groups (32dp) and tight inside them (16dp). Dialog content stacks with 16dp gaps.

## Elevation & Depth

Hard offset only. Every plate carries a flat darker shape offset 3 to 6dp straight down, a dark outline, and a thin white highlight bar near the top edge. No blurred shadows. Quiet supporting UI uses flat navy plates with a light outline and no shadow. Dialogs sit over a darkened, vignetted scrim.

## Shapes

Big, soft corners: 20dp plates, 28dp for the main call to action, 32dp dialog frames with 24dp inner wells. Gems fan out above dialogs, overlapping the frame edge, the middle one largest, the sides tilted. Sparkles sit faintly in dialog corners.

## Components

- **Play button:** gold plate, 76dp tall, white ExtraBold label with a dark offset text shadow and a leading glyph.
- **GemButton:** mint (primary) or blue (secondary) cartoon plate, minimum 56dp, glyph plus label. "Compact" variant for pairs.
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
- Don't introduce a new font family or a bright light-mode surface; the game has one calm dark look.
- Don't stack more than one gold frame on a screen.
- Don't rely on colour or icon alone to carry a meaning.
