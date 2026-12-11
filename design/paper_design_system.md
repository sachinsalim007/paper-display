---
name: "Paper — E-Ink Reading System"
description: "A calm, bookish, strictly grayscale and warm-paper design system inspired by e-ink displays and Muji editorial restraint."
---

## Overview

Paper is a quiet, distraction-free mobile reading system designed to make a phone feel like an e-ink Kindle. Every surface is flat, matte, and tactile—defined by generous margins, crisp 1px ink rules, and high-contrast typography rather than shadows, gradients, or color accents. The mood is calm, bookish, and unhurried: Kindle meets Muji.

## Colors

Strictly grayscale plus one warm paper tone (`#F4F0E6` background, `#1A1A1A` ink). No colour accents anywhere in the interface.

- **Paper Cream (`surface`, `background`):** `#F4F0E6` warm matte paper ground used across reading and library surfaces.
- **Ink (`primary`, `on-surface`):** `#1A1A1A` deep charcoal ink for primary text, active states, primary buttons, and 1px structural borders.
- **Muted Ink (`secondary`, `on-surface-variant`):** `#5A5854` softened ink for secondary metadata, inactive navigation labels, and subtle captions.
- **Paper Tones:** Cream (`#F4F0E6`), Grey (`#E5E2E1`), and Night Ink (`#1A1A1A`) for Paper Mode surface previews.

```yaml
colors:
  paper-cream: "#F4F0E6"
  paper-grey: "#E5E2E1"
  paper-night: "#1A1A1A"
  ink: "#1A1A1A"
  light:
    primary: "#1A1A1A"
    on-primary: "#F4F0E6"
    primary-container: "#E8E4DA"
    on-primary-container: "#1A1A1A"
    secondary: "#5A5854"
    on-secondary: "#F4F0E6"
    secondary-container: "#EFECE4"
    on-secondary-container: "#1A1A1A"
    background: "#F4F0E6"
    on-background: "#1A1A1A"
    surface: "#F4F0E6"
    surface-container-lowest: "#FAF8F2"
    surface-container-low: "#EFECE4"
    surface-container: "#E8E4DA"
    surface-container-high: "#DFDBD0"
    on-surface: "#1A1A1A"
    on-surface-variant: "#5A5854"
    outline: "#1A1A1A"
    outline-variant: "#C8C4BA"
    inverse-surface: "#1A1A1A"
    inverse-on-surface: "#F4F0E6"
  dark:
    primary: "#F4F0E6"
    on-primary: "#1A1A1A"
    primary-container: "#2C2C2A"
    on-primary-container: "#F4F0E6"
    secondary: "#AEABA2"
    on-secondary: "#1A1A1A"
    secondary-container: "#242422"
    on-secondary-container: "#E6E2D8"
    background: "#1A1A1A"
    on-background: "#F4F0E6"
    surface: "#1A1A1A"
    surface-container-lowest: "#141414"
    surface-container-low: "#222220"
    surface-container: "#2C2C2A"
    surface-container-high: "#363634"
    on-surface: "#F4F0E6"
    on-surface-variant: "#B8B4AA"
    outline: "#F4F0E6"
    outline-variant: "#444340"
    inverse-surface: "#F4F0E6"
    inverse-on-surface: "#1A1A1A"
```

## Typography

A refined serif (**Literata**) carries all book prose, chapter titles, and screen headings. A clean, compact sans (**PT Sans**) handles UI labels, navigation items, and settings controls. **PT Mono** is reserved for tabular metrics and battery drain figures.

```yaml
typography:
  display-lg:
    fontFamily: "Literata"
    fontSize: 44px
    fontWeight: 400
    lineHeight: 50px
    letterSpacing: -0.5px
  display-lg-mobile:
    fontFamily: "Literata"
    fontSize: 32px
    fontWeight: 400
    lineHeight: 38px
    letterSpacing: -0.25px
  headline-lg:
    fontFamily: "Literata"
    fontSize: 28px
    fontWeight: 500
    lineHeight: 34px
    letterSpacing: -0.2px
  headline-lg-mobile:
    fontFamily: "Literata"
    fontSize: 24px
    fontWeight: 500
    lineHeight: 30px
    letterSpacing: -0.2px
  headline-sm:
    fontFamily: "Literata"
    fontSize: 20px
    fontWeight: 500
    lineHeight: 26px
    letterSpacing: 0px
  prose-lg:
    fontFamily: "Literata"
    fontSize: 18px
    fontWeight: 400
    lineHeight: 30px
    letterSpacing: 0px
  prose-md:
    fontFamily: "Literata"
    fontSize: 16px
    fontWeight: 400
    lineHeight: 26px
    letterSpacing: 0px
  title-md:
    fontFamily: "PT Sans"
    fontSize: 15px
    fontWeight: 700
    lineHeight: 20px
    letterSpacing: 0px
  body-md:
    fontFamily: "PT Sans"
    fontSize: 14px
    fontWeight: 400
    lineHeight: 20px
    letterSpacing: 0px
  label-lg:
    fontFamily: "PT Sans"
    fontSize: 13px
    fontWeight: 700
    lineHeight: 18px
    letterSpacing: 0.2px
  label-md:
    fontFamily: "PT Sans"
    fontSize: 12px
    fontWeight: 400
    lineHeight: 16px
    letterSpacing: 0.2px
  label-sm:
    fontFamily: "PT Sans"
    fontSize: 11px
    fontWeight: 400
    lineHeight: 14px
    letterSpacing: 0.4px
  metric-mono:
    fontFamily: "PT Mono"
    fontSize: 13px
    fontWeight: 400
    lineHeight: 18px
    letterSpacing: 0px
```

## Layout & Spacing

Mobile-first single-column and 2-column grid layouts with generous outer page margins (`24px`) so text and covers breathe like printed pages. Spacing adheres to a strict `4px` / `8px` grid. Tap targets are at least `44px` tall.

```yaml
spacing:
  gutter-xs: 4px
  gutter-sm: 8px
  gutter-md: 16px
  gutter-lg: 24px
  gutter-xl: 32px
  section: 32px
  page-margin: 24px
```

## Elevation & Depth

Strictly flat design. There are **no** drop shadows, **no** gradients, **no** glassmorphism, and **no** backdrop blur anywhere in the system. Hierarchy and containment are expressed solely through:
1. Generous negative space and typographic scale.
2. Crisp `1px` solid ink borders (`border-light-outline`) for primary interactive containers and book cover frames.
3. Hairline `1px` dividers (`border-light-outline-variant`) between list rows, settings groups, and bottom navigation bars.

## Shapes

Sharp, paper-cut geometry with minimal corner rounding. Book covers and bordered containers use crisp `0px` to `2px` corners; interactive buttons and segmented controls use `2px` or `4px` max so the interface feels like printed stationery rather than soft plastic.

```yaml
rounded:
  none: 0px
  xs: 2px
  sm: 4px
  DEFAULT: 2px
  md: 4px
  full: 9999px
```

## Motion & Micro-interaction

E-ink stillness. No animations, no transitions, no pulsing indicators, and no implied motion. State changes (page turns, toggles, radio selections) happen instantaneously, just like an e-ink screen refresh.

```yaml
motion:
  instant:
    duration: 0ms
    delay: 0ms
    timingFunction: linear
```

## Voice & Content Strategy

- **Tone:** Quiet, bookish, minimal, matter-of-fact. Never promotional, never chatty.
- **Capitalisation:** Sentence case for headings, buttons, and settings labels; uppercase tracked micro-labels (`label-sm`) only where structural clarity benefits.
- **Terminology:** "Paper Mode" (not dark/eco mode), "Paper Proof", "Night Ink", "Page turn only", "Every 10s".
- **Buttons:** Clear, calm action phrases ("Enable Paper Mode", "Continue to step 2", "Finish setup").

## Components

Component implementations live as individual HTML sticker sheet files in
`components/`. Each file contains the canonical, styled HTML components with
`<!-- COMPONENT: name -->` comment markers. Read each file before use.

- **Button** → `@components/button.html` — `button-primary`, `button-icon`, `button-with-icon`
- **List** → `@components/list.html` — `list-single`, `list-two-line`, `list-leading-icon`, `list-trailing-action`, `list-interactive`, `list-interactive-2`
- **Slider** → `@components/slider.html` — `slider-continuous`, `slider-discrete`, `slider-range`
- **Toggle** → `@components/toggle.html` — `toggle-standard`, `toggle-label`, `toggle-description`
- **Typography** → `@components/typography.html` — `typography-display`, `typography-body`, `typography-label`

## Do's and Don'ts

- **DO** use `#F4F0E6` and `#1A1A1A` as the dominant ground and ink pair.
- **DO** use `Literata` for all book text, book titles, and screen headings, and `PT Sans` for UI labels.
- **DO** use 1px borders and hairline dividers instead of shadows or elevated cards.
- **DON'T** use any color accents (no blue, green, red, or amber).
- **DON'T** use `shadow-*`, `bg-gradient-*`, `backdrop-blur-*`, or `transition-*` / `animate-*` classes.
