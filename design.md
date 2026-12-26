---
name: "Weight Tracker"
description: "A calm, warm-minimalist Android design system for effortless daily weight tracking with a CM3-HM body-composition scale."
---

## Overview

Weight Tracker is a quiet, single-purpose Android utility designed for an ordinary person who wants to step on their scale, see their weight, and move on. Built on warm off-white paper surfaces (`#F6F3EC`), crisp deep-charcoal ink (`#16201F`), and a restrained deep teal accent (`#0F6B5E`), the interface pairs expressive **Bricolage Grotesque** tabular numerals with legible **Instrument Sans** body copy. The aesthetic is **Warm Minimalism**: generous whitespace, hairline sand dividers (`#E2DCCD`), zero decorative cards or red/green health judgments, and a matching soft-charcoal dark theme (`#141615`).

## Colors

The palette preserves the warm paper-and-ink identity of the Weight Tracker app while providing a calm, soft-charcoal dark theme (never pure `#000000`) and WCAG AA contrast across all foreground/background pairs.

- **Primary (`#0F6B5E` light / `#6BC4B4` dark):** Deep teal reserved for primary actions (`Start weighing`, `Save and continue`), active tab indicators, and subtle trend lines.
- **Surfaces:** Warm off-white (`#F6F3EC`) in light mode and soft charcoal (`#141615`) in dark mode, with subtle tonal steps for bottom sheets and grouped controls.
- **Neutrals & Hairlines:** Deep charcoal-slate (`#16201F`) for primary text, muted sage-slate (`#5B6663`) for timestamps and secondary labels, and warm sand (`#E2DCCD`) for 1px hairline dividers.
- **Semantic States:** Used sparingly for form validation or unavailable-service prompts—never for judging weight or body composition as "good" or "bad."

```yaml
colors:
  brand-teal: "#0F6B5E"
  warm-paper: "#F6F3EC"
  warm-sand: "#E2DCCD"
  light:
    primary: "#0F6B5E"
    on-primary: "#FFFFFF"
    primary-container: "#D8EDE9"
    on-primary-container: "#09433B"
    secondary: "#4D5C58"
    on-secondary: "#FFFFFF"
    secondary-container: "#E2DCCD"
    on-secondary-container: "#16201F"
    surface: "#F6F3EC"
    surface-dim: "#EAE5DA"
    surface-bright: "#FAF8F4"
    surface-container-lowest: "#FFFFFF"
    surface-container-low: "#FAF8F3"
    surface-container: "#EFECE3"
    surface-container-high: "#E6E1D5"
    on-surface: "#16201F"
    on-surface-variant: "#5B6663"
    outline: "#5B6663"
    outline-variant: "#E2DCCD"
    error: "#B3261E"
    on-error: "#FFFFFF"
    error-container: "#F9DEDC"
    on-error-container: "#410E0B"
  dark:
    primary: "#6BC4B4"
    on-primary: "#052B25"
    primary-container: "#0F6B5E"
    on-primary-container: "#D8F4EE"
    secondary: "#A5B5B0"
    on-secondary: "#192623"
    secondary-container: "#2C3331"
    on-secondary-container: "#E6E3DC"
    surface: "#141615"
    surface-dim: "#101211"
    surface-bright: "#262A28"
    surface-container-lowest: "#0F1110"
    surface-container-low: "#1B1E1D"
    surface-container: "#222624"
    surface-container-high: "#2C312F"
    on-surface: "#F2EFE8"
    on-surface-variant: "#A3ABA8"
    outline: "#8C9491"
    outline-variant: "#323836"
    error: "#F2B8B5"
    on-error: "#601410"
    error-container: "#8C1D18"
    on-error-container: "#F9DEDC"
```

## Typography

**Bricolage Grotesque** anchors the giant weight numerals (`96px` with `tabular-nums` so live readings never jitter horizontally) and section/metric headings (`24px`). **Instrument Sans** handles all UI labels, timestamps, form inputs, and helper copy at comfortable mobile sizes (`13px`–`16px`).

```yaml
typography:
  display-lg:
    fontFamily: "Bricolage Grotesque"
    fontSize: 96px
    fontWeight: 600
    lineHeight: 96px
    letterSpacing: -2px
  display-lg-mobile:
    fontFamily: "Bricolage Grotesque"
    fontSize: 80px
    fontWeight: 600
    lineHeight: 84px
    letterSpacing: -1.5px
  headline-lg:
    fontFamily: "Bricolage Grotesque"
    fontSize: 24px
    fontWeight: 500
    lineHeight: 32px
    letterSpacing: -0.3px
  headline-md:
    fontFamily: "Bricolage Grotesque"
    fontSize: 24px
    fontWeight: 600
    lineHeight: 29px
    letterSpacing: -0.3px
  title-lg:
    fontFamily: "Instrument Sans"
    fontSize: 16px
    fontWeight: 500
    lineHeight: 24px
    letterSpacing: 0px
  title-md:
    fontFamily: "Instrument Sans"
    fontSize: 15px
    fontWeight: 500
    lineHeight: 22.5px
    letterSpacing: 0px
  body-lg:
    fontFamily: "Instrument Sans"
    fontSize: 15px
    fontWeight: 400
    lineHeight: 22px
    letterSpacing: 0px
  body-md:
    fontFamily: "Instrument Sans"
    fontSize: 13px
    fontWeight: 400
    lineHeight: 19.5px
    letterSpacing: 0px
  label-lg:
    fontFamily: "Instrument Sans"
    fontSize: 16px
    fontWeight: 500
    lineHeight: 24px
    letterSpacing: 0px
  label-md:
    fontFamily: "Instrument Sans"
    fontSize: 13px
    fontWeight: 400
    lineHeight: 18px
    letterSpacing: 0.1px
  label-sm:
    fontFamily: "Instrument Sans"
    fontSize: 12px
    fontWeight: 500
    lineHeight: 16px
    letterSpacing: 0.2px
```

## Layout & Spacing

Mobile-first single-column layout (`390px`–`412px` Android viewport) with generous `24px` horizontal page margins and a `4px`/`8px` spatial grid. Touch targets are strictly `>= 48px` (`48dp`). Content is grouped by whitespace and `1px` `outline-variant` hairlines rather than nested card boxes. Bottom navigation uses three fixed destinations (`Weigh`, `History`, `Settings`).

```yaml
spacing:
  xs: 4px
  sm: 8px
  md: 12px
  lg: 16px
  xl: 24px
  2xl: 32px
  3xl: 48px
  page-margin: 24px
```

## Elevation & Depth

Flat, paper-like hierarchy. Light mode relies on `surface` (`#F6F3EC`) with `1px` `outline-variant` (`#E2DCCD`) hairlines and subtle tonal shifts (`surface-container-low`) for inputs and secondary surfaces. Dark mode uses soft charcoal tonal steps (`#141615` → `#1B1E1D` → `#222624`) without heavy drop shadows or glassmorphism.

## Shapes

Generous pill shapes (`9999px`) for primary and secondary action buttons (`Start weighing`, `Stop scanning`, `Save and continue`), paired with soft `12px`–`16px` corners for form inputs, compact Health Connect cards, and bottom sheets.

```yaml
rounded:
  sm: 8px
  DEFAULT: 12px
  md: 12px
  lg: 16px
  xl: 24px
  full: 9999px
```

## Motion & Micro-interaction

Animations clarify state transitions (searching → live weight → settling → saved) without distracting loops or artificial progress bars. All animations are interruptible, never replay on rotation or screen re-entry, and respect `prefers-reduced-motion` (falling back to instant opacity/state swaps and a static searching treatment).

```yaml
motion:
  button-feedback:
    duration: 120ms
    delay: 0ms
    timingFunction: cubic-bezier(0.2, 0, 0, 1)
  sheet-transition:
    duration: 220ms
    delay: 0ms
    timingFunction: cubic-bezier(0.2, 0, 0, 1)
  screen-transition:
    duration: 200ms
    delay: 0ms
    timingFunction: cubic-bezier(0.2, 0, 0, 1)
  measurement-saved:
    duration: 240ms
    delay: 0ms
    timingFunction: cubic-bezier(0.16, 1, 0.3, 1)
  history-entry:
    duration: 180ms
    delay: 0ms
    timingFunction: ease-out
```

## Voice & Content Strategy

- **Tone:** Calm, plain-spoken, nonjudgmental, and nontechnical. Never use BLE/protocol jargon (`advertisements`, `impedance`, `outbox`, `worker`) and never judge weight or body composition with red/green indicators, streaks, or scores.
- **Capitalisation:** Sentence case everywhere (`Start weighing`, `Stop scanning`, `Step onto your scale`, `Hold still for a moment`, `More estimates`).
- **Numbers & Units:** Metric only (`kg`, `cm`, `%`, `kcal`), formatted with `tabular-nums` (e.g., `72.4 kg`). Unavailable estimates read `"Not available"`—never `0`.
- **Reassurance & Disclaimers:** Keep explanations quiet and discoverable (`"Your information stays on this phone."` on profile setup; `"Body-composition values are estimates, not medical measurements."` on measurement details).

## Components

The app-side design-system components are implemented in
[`core/ui/src/com/girish/healthtracker/ui/TrackerTheme.kt`](core/ui/src/com/girish/healthtracker/ui/TrackerTheme.kt):

- **Typography** — `TrackerText` and `TrackerTextRole`
- **Buttons** — `TrackerButton` and `TrackerButtonStyle`
- **Layout** — `TrackerPage`, `TrackerDivider`, and `TrackerBottomNavigation`
- **Metrics and status** — `MetricCard` and the plain, non-card `StatusCard`

Figma sticker sheets are design references; the Kotlin Compose components are
the canonical implementations used by the Android app.
