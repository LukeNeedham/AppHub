# Style guide

How controls look in AppHub. The colours are in `ui/theme/AppThemeValues.kt`; what each one means is in `docs/status-colors.md`.

## Buttons and status controls: a border and a translucent fill, never a solid block

A control that carries meaning is its colour on a faint tint of itself, with a border of the same colour. It is never a solid
block of colour. This is how the PR status pill of Home is built (`StatusControl` in `ui/HomePage.kt`), and how the Merge
and CI control of the PR page is built (`StatusBar` in `ui/PullRequestPageContent.kt`).

| Part | Value |
|---|---|
| Shape | rounded rectangle, 12dp corners (a full circle only for round icon buttons) |
| Fill | the colour at 14% opacity (`color.copy(alpha = 0.14f)`) |
| Border | 1dp, the colour at 45% opacity (`color.copy(alpha = 0.45f)`) |
| Text and icons | the colour itself in dark mode; in light mode a darker shade (`lerp(color, Color.Black, 0.3f)`), as the pale colours do not read as text on their own tint |
| Height | at least 48dp for a full-width control, 32dp for a pill |

Rules:

- **No solid fills**, not for the primary action either. Emphasis comes from the colour and from the width of the control, not from filling it.
- **One size and shape in every state.** A control that changes state (waiting, running, failed, ready) keeps its width, height and corners
  and changes only its colour, icon and text. Nothing jumps when it changes.
- **The colour says what the state means**, taken from `docs/status-colors.md`, not chosen per control:
  grey nothing to do, blue running, purple an APK or preview you can act on, amber out of date, green done or go ahead, red broken.
- **Icons beat words.** A spinner or progress ring for running, a cross for failed, a refresh for retry; one or two words at most.
- Secondary actions (cancel, open elsewhere) are outlined and transparent, as `OutlinedButton`, or round icon buttons with a border (`CircleIconButton`).

## Where this is used

- The status pill on Home and the PR page (`StatusControl`).
- The **Merge** control of the PR page (`StatusBar`): green, as Done, once CI has passed. Before that, the same control shows
  the state of CI: blue with a progress ring while it runs, red with a cross when it failed, grey with a refresh when it could not be read.

## Existing code that does not follow this yet

The Material `Button` (a solid fill) is still used on some pages (New project, Settings, Remove app, Wishlist and its dialogs). These are to
be moved to the pattern above; new code must not add more.

## Page transitions

Pages slide horizontally, never fade, and the transition is not written in the app: `AppNavigation` passes `navForwardTransition()` and
`navBackTransition()` of the `common` library (0.10.0 and later) to the `NavDisplay` (`transitionSpec`, `popTransitionSpec`, `predictivePopTransitionSpec`).
