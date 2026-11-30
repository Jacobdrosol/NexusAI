# NexusAI Mobile - Design DNA

Platform: Android (native, Jetpack Compose).
Slug: `nexusai-mobile` (redesign; the previous card is retired, not appended).

## Selection record

The previous card was `editorial-print` / `paper-editorial` / `serif-text` /
`swiss-grid`. The ledger records it as convergence debt and closes that family.
An explicit redesign must move to a different feel-class, so the procedure was
run again for the same project.

Hashes use the catalog procedure `H(i + 1, slug + ":" + i)`.

| axis | hash | index | candidate |
| --- | --- | --- | --- |
| 0 Arch | 2954059979 | 1 | poster-billboard |
| 1 Lineage | 2241179286 | 6 | Arts and Crafts / William Morris |
| 2 Type | 2394522250 | 50 | Chakra Petch (condensed) |
| 3 Palette | 2090896296 | 16 | safety (overridden to the website palette) |
| 4 Density | 1956280462 | 2 | dense |
| 5 Shape | 594308611 | 1 | soft |
| 6 Motion | 1466233937 | 1 | functional |
| 7 Surface | 746195555 | 5 | material-tactile |

### Arch: platform override

`poster-billboard` is a marketing launch skeleton with one dominant headline and
panel scrolling. It cannot express a persistent conversation thread, so it is
vetoed. Advancing is not a viable path: `swiss-grid` is the retired card and the
`editorial-print` family is closed, `brutalist-raw` is already used by
zepnotes-rebrand, and `catalogue-index` is in the closed editorial family.
`PLATFORMS.md` says the mobile skeleton outranks the web-leaning archetype table,
so the layout is the mobile `feed-thread`: one scrolling thread with inline
actions and a composer. The catalog archetype is still recorded as `feed-thread`.

### Lineage: mechanical advance

Arts and Crafts is `editorial-print`, a closed family. Advance one step to
Mid-century modern (Eames, Herman Miller), which is `playful-soft`, open, and
has no mobile row. No veto was needed.

### Type: veto cap reached, then a documented substitution

Chakra Petch is a squared sci-fi HUD face; its pairing has no mono and it cannot
set long body copy or code blocks. One suitability veto, advance to Orbitron
(spacecraft numerals), which is worse for body text. The veto cap says stop
here. The approved direction substitutes the same intent with a body-safe slab
pairing, `Bitter / Karla / Space Mono` (display class `slab`), which keeps the
industrial mid-century voice and gives code a mono face. This is the only type
substitution in the card.

### Palette: explicit product alignment

The dice gave `safety` (yellow/black/white). The user instructed the mobile app
to match the existing NexusAI web dashboard, so the palette is sampled from
`dashboard/static/style.css`: deep navy surfaces, cool white ink, a teal brand,
an amber accent and red danger. This is a product-family series with the NexusAI
web, not a dice choice, and the series is recorded as `nexusai`. The light theme
is a cool-paper counterpart that the web does not have yet; it uses the same hues
and the same token names.

### Result

**Molded Console** - a chat client as a mid-century control console, coloured
from the NexusAI website. Teal keys, navy panels (ivory panels in light), cool
white ink, slab headings, dense mono readouts, soft molded shapes and tactile
bevels.

- **Arch:** feed-thread. Reverse-chronological rows, inline actions, one composer.
- **Lineage:** Mid-century modern. Molded forms, warm industrial confidence, no
  ornamental chrome.
- **Type:** Bitter (display, slab), Karla (body), Space Mono (metadata and code).
- **Palette:** deep-jewel-metallic, sampled from the product. Deep navy `#0A121C` and
  `#162233`, cool white `#E2EBF7`, teal brand `#2DD4BF`, amber accent `#F59E0B`,
  red danger `#F87171`. Light uses `#EEF3F9`, `#0E1B29`, teal `#0F766E`, amber
  `#B45309`, red `#B91C1C`. Teal is the brand and primary action; amber is
  attention and metadata markers; red is destructive only.
- **Density:** dense. 14dp gutters, 10dp rhythm, 14-15sp body, 48dp targets.
- **Shape:** soft. Keys and panels 12-22dp, no sharp cards, no circles except
  the sheet handle.
- **Motion:** functional only. Key press states and sheet slides; no flourish.
- **Surface:** material-tactile. 1dp outlines, 1dp key shadow, pressed keys
  darken; no glass, no blur, no gradient.
- **Image strategy:** none. This is a tool surface; imagery would be noise.

## Reference

`mobile-habit-garden` in the design-refs corpus: a playful-soft mobile reference
drawn from Eames molded plastic and mid-century toy graphics, with molded shapes
that make a daily routine feel like an object you like. Cited for form, not for
its palette or its habit-tracker content. The palette is the product palette
from the NexusAI dashboard, recorded as a `nexusai` series.

## Divergence check

1. **Family gate:** `playful-soft` has one row (this project). The retired
   nexusai row leaves `editorial-print` at two, still closed.
2. **Rotation gate:** this redesign took the open `playful-soft` class.
3. **Perceptible axes vs the most recent project (zepnotes-rebrand):** arch
   `feed-thread` vs `brutalist-raw`; lineage Mid-century vs museum wayfinding;
   display class `slab` vs `ultra-bold`; palette `deep-jewel-metallic` vs
   `technical-cool`; image strategy `none` vs `photography-full-bleed`. All five
   differ. The palette is sampled from the existing NexusAI website as a
   product-family `nexusai` series, not a dice result.
4. **Same platform:** no other Android rows; arch and lineage are unused there.
5. **Display class:** `slab` has one row; the grotesque debt is untouched.
6. **Sibling test:** the navy/teal console does not read as the retired warm
   editorial screen or as zepnotes; checked in the emulator.
7. **Reference discipline:** mid-century industrial and toy graphics, not museum
   wayfinding or De Stijl journals. Different discipline from the last two
   references.

The web dashboard is the palette source and is not yet a row in the ledger. Add
it as `nexusai-dashboard` when the web is next redesigned, with `series:
nexusai`.

## Mark

The app mark is an N cut in ink into a teal molded key. Geometry, colour rules
and lockup are specified in `android/BRAND.md`. The teal key is the only filled
colour object in the shell; it replaces the retired six-block composition and the
coloured-stroke variant.

## Machine-readable card

```json
{
  "designDna": {
    "id": "nexusai-mobile",
    "platform": "mobile",
    "feelClass": "playful-soft",
    "arch": "feed-thread",
    "lineage": "Mid-century modern (Eames, Herman Miller)",
    "displayClass": "slab",
    "paletteFamily": "deep-jewel-metallic",
    "imageStrategy": "none",
    "density": "dense",
    "shape": "soft",
    "motion": "functional",
    "surface": "material-tactile",
    "reference": { "id": "mobile-habit-garden" },
    "series": "nexusai"
  }
}
```

## Controls carried over from the web chat

Conversation scope: All, Unscoped, Project and Bridged. Project reveals a single
project dropdown rather than listing every project as a chip; Bridged lists
conversations that bridge more than one project. New chats use the same scope
model, with a primary project and a multi-select bridge list for bridged chats.
Search and filter, archived chats and restore, default bot, memory and workspace
tool access; chat settings with bot routing, memory, tool access, rename, copy
reference, archive, delete; per-message copy, regenerate, response variant
switching, delete pair, attachment viewing; streamed replies with status;
attachments in the composer; app settings with appearance, text scale, instance,
version and update, including a manual update check in Settings and install of
the instance-published APK. The app is distributed outside an app store, so the
instance is the update channel.

Deliberately deferred to the next mobile milestone (not shown as dead UI):
voice input, PM assignment, DAG viewer, recap/review/apply files, message to
vault, context-vault picker, bridged multi-project conversations.
