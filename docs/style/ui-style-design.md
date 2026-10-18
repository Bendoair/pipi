# UI style — design

## Intention

Form controls look the same everywhere in the Android client: outlined Material fields with a stable label position and clear empty vs filled states.

## Connections

- Implemented by `PipiOutlinedTextField` in `apps/android` (`ui/common`).
- Used from Settings (username, connection fields) and any future form screens.
- Complements feature docs under `docs/features/`; this file is visual convention, not product capability.

## Tripwires

- Do not use stock `OutlinedTextField` alone for forms if the empty/unfocused label recenters in the middle of the box.
- Empty auto/default values belong in the gray placeholder, not as the field `value`.
- Prefer `PipiOutlinedTextField` over new one-off outlined field wrappers.

## Decisions

- Label always floats top-left on the outline, including empty and unfocused.
- Empty field shows gray placeholder helper text (for connection fields, the resolved auto default).
- Typed override is the real `value`; placeholder is hidden while non-empty.
- Shared component lives in `ui/common` so screens do not re-implement DecorationBox tricks.

## Future

- Shared segmented controls and danger actions aligned with the same style surface.
