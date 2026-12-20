# Move away from the Material defaults

`AppTheme` in `ui/theme/AppTheme.kt` wraps the UI in `MaterialTheme` and feeds it a colour scheme made from the app's colours (`toMaterial`), shapes (`AppShapes`) and typography (`AppTypography`), so that Material components that are not given them still look right.

The Theme convention ([`docs/app-conventions.md`](https://github.com/LukeNeedham/ci-workflows/blob/main/docs/app-conventions.md) in ci-workflows) says the app does not rely on Material for its look: every Material component is given its colours explicitly from `AppTheme.current`. **The goal is to delete the function that converts the app's colours into Material colours, `toMaterial`**, and the `MaterialTheme` wrapper it feeds, so that no app needs a `toMaterial` function any more. For now they are tolerated.

A scan of the code (approximate) finds 267 Material component calls, of which about 131 do not set their own colours: `Text` 62 of 151, `Icon` 14 of 23, all 13 `TextButton`s, all 12 `OutlinedButton`s, all 9 `IconButton`s and 9 `Button`s, all 5 `OutlinedTextField`s, 2 of 3 `ModalBottomSheet`s, both `Switch`es and `AlertDialog`s, and the `RadioButton`. `AppTypography` also gives Material `Text` its default style, which the convention says each composable sets inline (no fixed text styles).

What to do:

1. **Give every Material component its colours explicitly** from `AppTheme.current`, as the Theme convention asks ("If a Material 3 component is used, give it its colours explicitly from the app theme. The component must not fall back to `MaterialTheme` defaults"). Shared helpers such as `appButtonColors()` and `appTextFieldColors()` keep that short; the numbers above show where the defaults are still used.
2. **Provide what the wrapper supplies besides colours**, as composition locals set from the app theme: the ripple (`LocalIndication`), the text selection colours (`LocalTextSelectionColors`), the content colour (`LocalContentColor`) and the default text style (`LocalTextStyle`).
3. **Delete the `toMaterial` function** (in `ui/theme/AppTheme.kt`), which converts the app's colours into a Material `ColorScheme`, together with the Material `AppShapes` and `AppTypography` and the `MaterialTheme` wrapper in `AppTheme` (with its `@Suppress("NoMaterialTheme")`).
4. Check the previews comparison of the PR: the app should look the same.

The same goal is tracked in the wishlist of `ci-workflows` (`no-materialtheme-bridge.md`) for every app.
