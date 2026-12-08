# VaultZero for Linux — UI audit

**Date:** 8 December 2026
**Scope:** native Compose Desktop UI, 1180×820 default window, 920×640 minimum
**Method:** visual inspection of the packaged app, Compose UI acceptance test, code review of
layout/semantics, and state persistence checks.

## Screens reviewed

| Screen | Result |
| --- | --- |
| Setup / create vault | Pass: title, master/confirm fields, show-password controls, import path and CTA render; root content color fixed. |
| Recovery kit | Pass: 12 numbered words, copy action and acknowledgement gate. |
| Locked / recovery unlock | Pass by code review: password mode, recovery mode, new password and backup restore. |
| Main shell | Pass in Compose test: sidebar, route switching, lock action, vault header and search/filter area. |
| Empty vault | Pass in Compose test: empty state and Add item CTA. |
| Add-item chooser | Pass in Compose test: six record types selectable. |
| Record editor | Pass in Compose test: editor opens for a login; fields scroll above a pinned footer. |
| Detail pane | Pass by code review: scrollable fields, copy/reveal controls, pinned edit/delete footer. |
| Generator | Pass by code review: generated value, strength bar, options, copy and save-to-vault. |
| Settings | Pass by code review: theme, auto-lock, clipboard, password change, export/restore and about. |
| Import backup | Pass by code review: password and recovery-phrase modes. |

## Acceptance evidence

The Compose acceptance test performs:

1. Render the setup screen.
2. Enter and confirm a master password.
3. Create the encrypted vault.
4. Assert the recovery kit appears.
5. Acknowledge the recovery kit.
6. Assert the empty vault shell appears.
7. Open Add item and assert the type chooser.
8. Select Login and assert the editor opens.
9. Enter and save a login, then assert it renders in the vault.
10. Open Generator and Settings and assert both screens.
11. Lock, unlock with the master password, and assert the saved login survives.

The packaged portable app was also launched under the live KDE Wayland session and the setup
screen rendered correctly. The app runs as an XWayland client. Automated physical pointer/keyboard
injection through KDE was not reliable against the AWT focus proxy in this session, so the
interactive physical pass stopped at the setup screen. The Compose acceptance test above is the
repeatable interaction evidence; a manual KDE pass should still be performed before calling the UI
audit complete.

## Rendered screenshots

The acceptance test captures the actual rendered UI to `build/ui-audit/`:
`01-setup`, `02-recovery-kit`, `03-empty-vault`, `04-type-chooser`, `05-editor`,
`06-generator`, `07-settings` and `08-locked`.

## Audit findings and changes

- Root `Text` inherited the default black content color outside cards, making the app title
  invisible on the black background. **Fixed** by wrapping the shell in a themed `Surface` with
  `onBackground` content color.
- Preferences were lost on restart. **Fixed** with `~/.config/vaultzero/settings.properties`
  storing only theme, auto-lock and clipboard settings; no secrets are written.
- Recovery-phrase-only backup restore was missing. **Fixed** with a restore-mode toggle.
- Lock could race an in-flight operation. **Fixed** in the controller; see `SECURITY-AUDIT.md`.
- All primary action rows use at least 46–48 dp controls and a pinned footer so the editor/save
  actions remain visible when a record is long.
- The minimum window size is enforced at 920×640; the vault list/detail split remains usable at
  that size.
- The “Saved …” status pill survived locking and appeared over the unlock screen. **Fixed** by
  clearing transient status on lock.
- **Known issue:** the editor and type-chooser modals are rendered inside the content pane, so the
  sidebar remains visible and clickable behind the scrim. This does not expose data, but it weakens
  modal focus. Moving these overlays to a window-level dialog is the next UI follow-up.

## Known accessibility/UI limitations

- No global keyboard shortcuts yet (search, lock, new item).
- No screen-reader audit has been performed; semantics are provided by Material components and
  visible labels, but this is not WCAG-certified.
- English-only strings.
- The dark theme is the documented default; light mode remains supported.
- The app does not follow KDE color schemes automatically; it uses its own intentional palette.
