# NexusAI Mark

One mark across the launcher, onboarding, the drawer-free tab shell and empty
states. It is a monogram on a molded key, not a decorative flourish.

## Concept

An N cut into a teal key. The key is the signal: it is the one
coloured object in the interface, the thing you press. The N is the connection
between the two uprights. The mark is physical, so it works as the app icon, a
button accent and a print stamp without redrawing.

## Geometry

32-unit square. All values are exact and must not be redrawn by eye.

- Key: full 32-unit square, corner radius 7 units.
- Left stem: x 8 to 12.5, y 5 to 27 (4.5 wide, 22 tall).
- Right stem: x 19.5 to 24, y 5 to 27 (4.5 wide, 22 tall).
- Connective stroke: polygon (8,5) (12.5,5) (24,27) (19.5,27).
- Square terminals, no corner rounding on the N itself, no stroke outline.
- Optical bounds of the N: 16 wide by 22 tall, centred in the key.
- Clear space around the key equals one quarter of the key size on every side.

The Android launcher foreground draws the N at 2.2x inside the 108-unit adaptive
icon grid, translated to (18.8,18.8), on a teal background layer.

## Colour

- Key `#2DD4BF`, N `#04231F`. This is fixed brand colour, not a theme token, so
  the icon and the in-app mark always match.
- Monochrome: N in the current text colour, no key. Used for Android themed
  icons, one-ink print and embossing.
- No gradient, no second accent, no shadow inside the key.

## Lockup

Key followed by the wordmark `NexusAI` set in Bitter SemiBold, no space, no
letter-spacing adjustment. Gap between key and wordmark equals one stem width
(4.5 units at mark scale). The key is 30dp at the top of a screen, 26dp in dense
headers. Nothing sits to the left of the key.

## Minimum sizes

- In-app key: 20dp.
- Launcher icon: as supplied.
- Favicon or badge: 16px, monochrome only.

## Do not

- Rotate, skew, outline, or add a glow to the key or the N.
- Recolour the key to match a theme, a project or a status.
- Replace the N with a sparkle, wand, node graph, brain, or chat bubble.
- Put the key inside a second rounded card or a circle.
- Use the retired six-block composition.

## Files

- `brand/nexus-mark.svg` - colour mark, 32-unit source.
- `brand/nexus-mark-mono.svg` - one-ink mark.
- `app/src/main/res/drawable/ic_launcher_foreground.xml` - adaptive foreground.
- `app/src/main/res/drawable/ic_launcher_monochrome.xml` - themed icon layer.
- `app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml` - adaptive icon.
- `app/src/main/java/org/nexusai/mobile/ui/Components.kt` - `BrandMark`.
