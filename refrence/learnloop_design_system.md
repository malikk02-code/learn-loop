---
name: "LearnLoop — Warm Notebook"
description: "Warm sand paper surfaces, amber ochre primary, deep teal accent, and editorial serif-plus-sans typography for a calm, reflective Markdown-first learning app."
---

# LearnLoop — Warm Notebook

## Overview

LearnLoop is a calm, reflective Android application designed around daily awareness checkpoints, 5–10 minute micro-missions, and an Obsidian-compatible Markdown knowledge vault. Rather than feeling like a loud, gamified habit tracker, the interface evokes a tactile field notebook: warm sand paper surfaces, soft tonal cards, and clear typographic hierarchy that invites quiet reflection without pressure.

- **Brand Personality:** Calm, sincere, grounded, and encouraging ("Kesadaran, bukan kewajiban").
- **Target Audience:** Self-directed learners, aspiring engineers, and reflective thinkers using Android phones to track small daily wins.
- **Design Style:** Soft Tactile Notebook — flat-elevated tonal surface tiers, subtle 1px warm borders, 16px card corners, and editorial serif headings paired with crisp humanist sans-serif body copy and monospace Markdown identifiers.

## Colors

The palette pairs a **Warm Sand** paper ground with an **Amber Ochre** primary for primary reflection actions and streaks, and a **Deep Teal** secondary for micro-missions, skill-tree progress, and knowledge links. Status hues (`success`, `warning`, `error`) are reserved strictly for state feedback.

- **Primary (Amber Ochre):** Warmth, daily continuity, and reflection CTAs.
- **Secondary (Deep Teal):** Curiosity, micro-missions, and linked Markdown knowledge.
- **Surfaces:** Warm alabaster and sand tones (`#FCF9F4` to `#F0EDE9`) in light mode, and deep warm charcoal (`#131411` to `#20201D`) in dark mode—never pure `#000000`.

```yaml
colors:
  accent: "#0F766E"
  success: "#15803D"
  on-success: "#FFFFFF"
  warning: "#B45309"
  on-warning: "#FFFFFF"
  light:
    primary: "#903F00"
    on-primary: "#FFFFFF"
    primary-container: "#B45309"
    on-primary-container: "#FFF1EB"
    secondary: "#006A63"
    on-secondary: "#FFFFFF"
    secondary-container: "#99EFE5"
    on-secondary-container: "#006F67"
    tertiary: "#005998"
    on-tertiary: "#FFFFFF"
    tertiary-container: "#0072C0"
    on-tertiary-container: "#EEF3FF"
    error: "#BA1A1A"
    on-error: "#FFFFFF"
    error-container: "#FFDAD6"
    on-error-container: "#93000A"
    background: "#FCF9F4"
    on-background: "#1C1C19"
    surface: "#FCF9F4"
    surface-dim: "#DCDAD5"
    surface-bright: "#FCF9F4"
    surface-container-lowest: "#FFFFFF"
    surface-container-low: "#F6F3EE"
    surface-container: "#F0EDE9"
    surface-container-high: "#EBE8E3"
    surface-container-highest: "#E5E2DD"
    on-surface: "#1C1C19"
    surface-variant: "#FADDCE"
    on-surface-variant: "#564338"
    outline: "#897267"
    outline-variant: "#DDC1B3"
    inverse-surface: "#31302D"
    inverse-on-surface: "#F3F0EB"
    inverse-primary: "#FFB68E"
  dark:
    primary: "#FFB68E"
    on-primary: "#532200"
    primary-container: "#B45309"
    on-primary-container: "#FFF1EB"
    secondary: "#80D5CB"
    on-secondary: "#003733"
    secondary-container: "#007068"
    on-secondary-container: "#9AF0E5"
    tertiary: "#9FCAFF"
    on-tertiary: "#003259"
    tertiary-container: "#0072C0"
    on-tertiary-container: "#EEF3FF"
    error: "#FFB4AB"
    on-error: "#690005"
    error-container: "#93000A"
    on-error-container: "#FFDAD6"
    background: "#131411"
    on-background: "#E5E2DD"
    surface: "#131411"
    surface-dim: "#131411"
    surface-bright: "#393936"
    surface-container-lowest: "#0E0E0C"
    surface-container-low: "#1C1C19"
    surface-container: "#20201D"
    surface-container-high: "#2A2A27"
    surface-container-highest: "#353532"
    on-surface: "#E5E2DD"
    surface-variant: "#564338"
    on-surface-variant: "#DDC1B3"
    outline: "#A48C7F"
    outline-variant: "#564338"
    inverse-surface: "#E5E2DD"
    inverse-on-surface: "#31302D"
    inverse-primary: "#9B4500"
```

## Typography

LearnLoop uses a three-role typographic system: **Fraunces** for warm, editorial display and section headlines; **Plus Jakarta Sans** for clean, highly legible Indonesian UI copy and reflection prompts; and **JetBrains Mono** for Markdown wikilinks (`[[checkpoint-pagi]]`), mission IDs (`M-0001`), and timecodes (`tabular-nums`).

```yaml
typography:
  display-lg:
    fontFamily: "Fraunces"
    fontSize: 36px
    fontWeight: 600
    lineHeight: 42px
    letterSpacing: -0.5px
  display-lg-mobile:
    fontFamily: "Fraunces"
    fontSize: 28px
    fontWeight: 600
    lineHeight: 34px
    letterSpacing: -0.25px
  headline-lg:
    fontFamily: "Fraunces"
    fontSize: 24px
    fontWeight: 600
    lineHeight: 30px
    letterSpacing: -0.25px
  headline-md:
    fontFamily: "Fraunces"
    fontSize: 20px
    fontWeight: 600
    lineHeight: 26px
    letterSpacing: 0px
  title-md:
    fontFamily: "Plus Jakarta Sans"
    fontSize: 16px
    fontWeight: 600
    lineHeight: 22px
    letterSpacing: 0px
  title-sm:
    fontFamily: "Plus Jakarta Sans"
    fontSize: 14px
    fontWeight: 600
    lineHeight: 20px
    letterSpacing: 0px
  body-lg:
    fontFamily: "Plus Jakarta Sans"
    fontSize: 16px
    fontWeight: 400
    lineHeight: 24px
    letterSpacing: 0px
  body-md:
    fontFamily: "Plus Jakarta Sans"
    fontSize: 14px
    fontWeight: 400
    lineHeight: 20px
    letterSpacing: 0px
  body-sm:
    fontFamily: "Plus Jakarta Sans"
    fontSize: 12px
    fontWeight: 400
    lineHeight: 18px
    letterSpacing: 0.1px
  label-lg:
    fontFamily: "Plus Jakarta Sans"
    fontSize: 14px
    fontWeight: 600
    lineHeight: 20px
    letterSpacing: 0.1px
  label-md:
    fontFamily: "Plus Jakarta Sans"
    fontSize: 12px
    fontWeight: 600
    lineHeight: 16px
    letterSpacing: 0.25px
  label-sm:
    fontFamily: "Plus Jakarta Sans"
    fontSize: 11px
    fontWeight: 600
    lineHeight: 14px
    letterSpacing: 0.3px
  mono-sm:
    fontFamily: "JetBrains Mono"
    fontSize: 12px
    fontWeight: 500
    lineHeight: 16px
    letterSpacing: 0px
```

## Layout & Spacing

Designed mobile-first for a `390px` Android viewport with a **Fluid Grid** and `16px` horizontal page margins. Spacing follows a strict `4px` base grid (`4px`, `8px`, `12px`, `16px`, `24px`, `32px`), keeping internal card padding (`16px`) distinct from section gaps (`16px`–`24px`) and bottom navigation clearance (`88px`).

```yaml
spacing:
  gutter-xs: 4px
  gutter-sm: 8px
  gutter-md: 12px
  gutter-lg: 16px
  gutter-xl: 24px
  section: 24px
  page-margin: 16px
```

## Elevation & Depth

Hierarchy relies on **tonal surface layering** (`surface` → `surface-container-low` → `surface-container-lowest`) paired with **subtle 1px warm borders** (`outline-variant`) rather than heavy drop shadows. Only the floating bottom navigation or active reflection sheet uses a soft, low-opacity ambient shadow.

## Shapes

Soft Tactile Cards use `16px` (`rounded-lg`) corners for primary cards, `12px` (`rounded-md`) for buttons and interactive rows, `8px` (`rounded`) for nested chips and Markdown wikilink tags, and `9999px` (`rounded-full`) for status pills and avatars.

```yaml
rounded:
  sm: 6px
  DEFAULT: 8px
  md: 12px
  lg: 16px
  xl: 24px
  full: 9999px
```

## Motion & Micro-interaction

Motion is gentle, tactile, and unhurried—like turning a notebook page. Interactive taps respond in `100ms`, while reflection sheets and mission transitions decelerate smoothly over `240ms`. Nothing loops or bounces for decoration, and `prefers-reduced-motion` is respected.

```yaml
motion:
  state-change:
    duration: 100ms
    delay: 0ms
    timingFunction: ease-out
  surface-enter:
    duration: 240ms
    delay: 0ms
    timingFunction: cubic-bezier(0.2, 0, 0, 1)
  surface-exit:
    duration: 160ms
    delay: 0ms
    timingFunction: cubic-bezier(0.3, 0, 1, 1)
```

## Voice & Content Strategy

- **Tone of Voice:** Warm, reflective, non-judgmental, and concise Indonesian. Never guilt-inducing ("Anda melewatkan target!" is forbidden; instead use "Belum ada pencapaian — tidak apa-apa.").
- **Capitalisation:** Sentence case for headings, buttons, and labels.
- **Terminology:** Use *Checkpoint* (Pagi, Siang/Sore, Malam), *Pencapaian* (achievement entry), *Misi mikro* (2–10 min task), *Pertanyaan* (`Q-NNNN`), and *Pernyataan* (`S-NNNN`).
- **Button Labels:** Action-oriented Indonesian verbs ("+ Tambah pencapaian", "Belum ada", "Mulai misi 5 menit").
- **Numbers & Dates:** 24-hour time with dot separator (`06.00–12.00`, `21.00`), `tabular-nums` for streaks, counts, and durations.

## Components

Component implementations live as individual HTML sticker sheet files in
`components/`. Each file contains the canonical, styled HTML components with
`<!-- COMPONENT: name -->` comment markers. Read each file before use.

- **Badge** → `@components/badge.html` — `badge-numeric`, `badge-dot`
- **Button** → `@components/button.html` — `button-primary`, `button-icon`, `button-with-icon`
- **Card** → `@components/card.html` — `card-elevated`, `card-action`, `card-interactive`, `card-interactive-2`
- **Chip** → `@components/chip.html` — `chip-action`, `chip-input`, `chip-with-icon`
- **Typography** → `@components/typography.html` — `typography-display`, `typography-body`, `typography-label`
