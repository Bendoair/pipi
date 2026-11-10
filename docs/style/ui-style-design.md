# UI style — design

## Intention

The Android client looks **pitch black**, **bright**, **modern**, and **minimal**. Surfaces stay near-true black; accents use bright Material colors (amber primary, cyan tertiary). Chrome and copy stay sparse — no decorative clutter, no heavy cards-for-cards-sake.

Form controls look the same everywhere: outlined Material fields with a stable label position and clear empty vs filled states.

## Connections

- Palette tokens live in `apps/android` (`ui/theme` — `PipiPrimary`, `PipiTertiary`, `PipiNeutral`, …).
- Shared list rows and status chrome live in `ui/common` (`ListRow`, `PipiStatusBar`, …).
- Form fields: `PipiOutlinedTextField` in `ui/common`.
- Used from Settings (username, connection fields), Friends / Discover, Chats list, and any future screens.
- Complements feature docs under `docs/features/`; this file is visual convention, not product capability.

## Tripwires

- Do not lighten the app into gray “dark mode” surfaces; prefer pitch / near-black backgrounds.
- Do not mute accents into desaturated grays; primary and tertiary stay bright.
- Avoid extra boxes, dense icon rows, and multi-layer shadows; keep layouts minimal.
- Do not use stock `OutlinedTextField` alone for forms if the empty/unfocused label recenters in the middle of the box.
- Empty auto/default values belong in the gray placeholder, not as the field `value`.
- Prefer `PipiOutlinedTextField` over new one-off outlined field wrappers.

## Decisions

### Look

- Background / scaffold: pitch black (`PipiNeutral`).
- Accents: bright Material amber (`PipiPrimary`) and cyan (`PipiTertiary`); status greens/reds only for availability.
- Sleek, modern geometry: soft rounded rows, thin borders, sparse section titles — not skeuomorphic or clam-shell novelty unless it earns its keep.
- Minimal: one clear action affordance per control; icon actions on rows over long text labels when space is tight.
- Typography and chrome stay quiet so bright accents and content read first.

### Scaffold chrome

- Primary Chats / Friends / Settings nav stays in the bottom bar.
- `PipiStatusBar` is a single fixed-height row: current section label on the left, then Status / Server / Active chats. Do not add a second title row under the metrics that changes height by route or label length.
- Metric slots stay equal-weight / single-line so value copy (`Connecting` vs `Online`, ping text) does not reflow the bar.
- Friend rows may offer a remove action (forget stored public key + username); Discover rows stay add / message.

### Forms

- Label always floats top-left on the outline, including empty and unfocused.
- Empty field shows gray placeholder helper text (for connection fields, the resolved auto default).
- Typed override is the real `value`; placeholder is hidden while non-empty.
- Shared component lives in `ui/common` so screens do not re-implement DecorationBox tricks.

## Future

- Shared segmented controls and danger actions aligned with the same style surface.
- Keep any new surfaces on the same black + bright-accent language.
