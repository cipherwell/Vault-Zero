# Alphabet index rail

## Purpose

The vault list can grow to hundreds of records. The A–Z rail provides fast, one-handed
navigation to a title initial without changing the list’s compact One UI card treatment.

## Patterns reviewed

- Android’s [`SectionIndexer`](https://developer.android.com/reference/android/widget/SectionIndexer)
  separates section metadata from list positions, so a letter maps to the first item in that
  section rather than to a fixed row.
- Material 3 [list guidance](https://m3.material.io/components/lists/specs) keeps the list itself
  as the primary surface; an index is a secondary navigation affordance and must not obscure rows.
- ColorOS’s [AlphabetIndexBar](https://github.com/suqi8/coui/blob/0f870e322242f25de6302e4cee6760146d014da0/docs/components/alphabetindexbar.md)
  demonstrates the interaction vocabulary used here: a narrow rail, a key that follows the list,
  dimmed unavailable keys, a floating letter bubble, and a haptic tick when the key changes.
- Samsung Contacts exposes a translucent alphabet index when the right edge is touched; it fades
  after a short idle period. VaultZero keeps a subdued rail visible so the affordance is
  discoverable, and brightens it during use.

## Interaction

- The rail contains `A`–`Z` plus `#`. Letters with no matching title are dimmed and still visible;
  touching one selects the nearest available letter.
- Tap or drag anywhere on the 48 dp-wide rail. The active capsule expands from 34 dp to 44 dp, the
  selected letter receives a pill and a 48 dp bubble appears beside the rail.
- The bubble enters over 120 ms, remains for 700 ms after release, then fades over 160 ms. A haptic tick fires on a letter
  change, throttled to one tick every 25 ms.
- The rail is hidden while grouping by type, while selecting records, and when the list is empty.
- The index is shown for every ungrouped category and filter. Using it while another sort is active
  switches to **Title A–Z** before jumping; an alphabet index over favorite/recent order would be
  misleading.
- While the rail is idle, the highlight follows the first visible section. A just-selected letter
  stays highlighted for three seconds so a short list that cannot align the target at the top still
  acknowledges the choice.

## Accessibility

- The rail exposes a localized content description and one TalkBack custom action per available
  letter (`Jump to A`, `Ir a A`).
- The whole 48 dp rail is the touch target; individual letters are visual labels, not separate
  controls.
- Motion uses Material spring/tween specs and follows the system animator duration scale.

## Implementation

- `app/src/main/java/com/example/core/VaultAlphabetIndex.kt` — normalization, section construction,
  available letters.
- `app/src/main/java/com/example/ui/components/AlphabetIndexBar.kt` — rail measurement, pointer
  handling, motion and semantics.
- `app/src/main/java/com/example/ui/screens/VaultListScreen.kt` — sectioned list, list-state sync and
  Title A–Z handoff.

## Verification

- Unit tests cover accents (`Á`, `Ñ`), leading punctuation, digits, blanks, `#`, ordering and
  available-letter sets.
- Device verification: Pixel 9 Pro XL, Android 17; rail drag from A to M/Z, bubble rendering, section
  scrolling, empty category behavior, and TalkBack content description.
