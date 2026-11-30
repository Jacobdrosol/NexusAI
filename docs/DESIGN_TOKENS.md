# NexusAI Design Tokens

The palette is sampled from the current web dashboard,
`dashboard/static/style.css`, so the mobile app and the site read as one product.
The site is dark-only today; the light set below is the mobile counterpart using
the same hues and token names. When the web is next redesigned, use these names
and values so the two stay in sync.

## Colour

| token | light | dark | use |
| --- | --- | --- | --- |
| `canvas` | `#EEF3F9` | `#0A121C` | page and app background |
| `surface` | `#F8FBFE` | `#162233` | raised fields, rows, keys |
| `surface-muted` | `#E2EAF2` | `#1D2A3D` | quiet grouping, off states |
| `surface-sunk` | `#D3DFEA` | `#0F1A28` | disabled fills, wells |
| `ink` | `#0E1B29` | `#E2EBF7` | primary text |
| `ink-muted` | `#4F6378` | `#9FB0C8` | secondary text, metadata |
| `ink-faint` | `#7C8FA4` | `#6F819B` | placeholders only |
| `rule` | `#C7D4E1` | `#2A3B52` | hairlines and default borders |
| `rule-strong` | `#A7B8CA` | `#3B4F6A` | strong outlines, key edges |
| `signal` | `#0F766E` | `#2DD4BF` | teal brand: send, selection, the key |
| `on-signal` | `#F0FDFA` | `#04231F` | content on teal |
| `signal-soft` | `#CCFBF1` | `#0F2F2C` | user turn, selected quiet surface |
| `accent` | `#B45309` | `#F59E0B` | amber: attention, update, markers |
| `on-accent` | `#FFFBEB` | `#2A1A05` | content on amber |
| `accent-soft` | `#FEF3C7` | `#3A2A0E` | update and notice panels |
| `danger` | `#B91C1C` | `#F87171` | destructive text and borders only |
| `on-danger` | `#FEF2F2` | `#2A0B0B` | content on a red fill |
| `danger-soft` | `#FEE2E2` | `#3B1518` | error panels |

Rules:

- Teal is the brand and the primary action. Black/navy content on teal keys.
- Amber is attention and metadata, not a second primary action.
- Red is destructive only. Never use it for information.
- `ink-faint` is never used for information a person needs to act on.
- Minimum contrast: 4.5:1 for body, 3:1 for large text and borders.

## CSS mapping

The dark block matches the website's current variables after mapping. The light
block is the mobile counterpart.

```css
:root {
  --nx-canvas: #EEF3F9;
  --nx-surface: #F8FBFE;
  --nx-surface-muted: #E2EAF2;
  --nx-surface-sunk: #D3DFEA;
  --nx-ink: #0E1B29;
  --nx-ink-muted: #4F6378;
  --nx-ink-faint: #7C8FA4;
  --nx-rule: #C7D4E1;
  --nx-rule-strong: #A7B8CA;
  --nx-signal: #0F766E;
  --nx-on-signal: #F0FDFA;
  --nx-signal-soft: #CCFBF1;
  --nx-accent: #B45309;
  --nx-on-accent: #FFFBEB;
  --nx-accent-soft: #FEF3C7;
  --nx-danger: #B91C1C;
  --nx-on-danger: #FEF2F2;
  --nx-danger-soft: #FEE2E2;
}

[data-theme="dark"] {
  --nx-canvas: #0A121C;
  --nx-surface: #162233;
  --nx-surface-muted: #1D2A3D;
  --nx-surface-sunk: #0F1A28;
  --nx-ink: #E2EBF7;
  --nx-ink-muted: #9FB0C8;
  --nx-ink-faint: #6F819B;
  --nx-rule: #2A3B52;
  --nx-rule-strong: #3B4F6A;
  --nx-signal: #2DD4BF;
  --nx-on-signal: #04231F;
  --nx-signal-soft: #0F2F2C;
  --nx-accent: #F59E0B;
  --nx-on-accent: #2A1A05;
  --nx-accent-soft: #3A2A0E;
  --nx-danger: #F87171;
  --nx-on-danger: #2A0B0B;
  --nx-danger-soft: #3B1518;
}
```

Website source variables, for reference: `--bg-top #0a121c`, `--bg-bottom
#111c2c`, `--surface #162233`, `--surface-2 #1d2a3d`, `--surface-3 #0f1a28`,
`--ink #e2ebf7`, `--muted #9fb0c8`, `--line #2a3b52`, `--brand #2dd4bf`,
`--brand-strong #14b8a6`, `--accent #f59e0b`, `--danger #f87171`. The mobile dark
canvas is the flat `--bg-top` value; if the web keeps its gradient, that is a
surface choice, not a different palette.

## Type

| role | family | weight | size / line-height |
| --- | --- | --- | --- |
| display | Bitter | 700 | 40 / 44 |
| headline | Bitter | 600 | 30 / 35 |
| screen title | Bitter | 500 | 19 / 25 |
| body | Karla | 400 | 15 / 22 |
| body small | Karla | 400 | 12.5 / 18 |
| action label | Karla | 700 | 14 / 18 |
| metadata / code | Space Mono | 400 | 11 / 16, 12.5 / 19 |

All three are SIL OFL and self-hosted. On the web, load WOFF2 with
`font-display: swap`; never fall back to Inter or a system stack by reflex.
Bitter is the slab display voice; Karla carries reading; Space Mono is reserved
for timestamps, labels, counts and code.

## Spacing and shape

- Base unit 2px. Steps: 2, 4, 6, 10, 14, 20, 28, 40.
- Screen gutter 14, section gap 20, row padding vertical 10.
- Radii: 8 (tags), 12 (keys, chips), 14 (fields, panels), 18 (sheets and
  composer), 22 (dialogs). No `rounded-2xl` by default.
- Keys carry a 1px outline and a 1px shadow. Pressed keys darken; no glass,
  blur or gradient.

## Motion

- Functional only: 120-160ms for key press, 220ms for sheet slide.
- Respect `prefers-reduced-motion`. No load flourishes.

## Components implied

- Bottom navigation with three destinations: Chats, Archived, Settings.
- Teal key for the primary action (new chat, send) with dark content.
- Assistant replies sit on a 3px teal key edge; user turns are pale teal molded
  bubbles.
- Amber for update notices, bridged/tools markers and streaming status.
- Red for destructive actions only.
- The mark is an N cut in ink on a teal key (`android/BRAND.md`).
