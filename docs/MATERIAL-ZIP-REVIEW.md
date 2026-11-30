# Material Components ZIP review — FrenchDiag test

Reviewed material-components-android-master.zip against FrenchDiag 3.1.38.
This archive is the Views/XML library (com.google.android.material), not Compose Material 3.
Importing its entire project does not upgrade the Compose components used by FrenchDiag.

| Area | ZIP evidence | Existing FrenchDiag | Useful improvement |
|---|---|---|---|
| Lists | docs/components/List.md: standard/segmented variants and first/middle/last/single states | SettingsHub.SettingsGroup already varies top/bottom corners and groups rows | Extend the same organization to deeper settings; avoid nested outlined containers |
| Icon buttons | docs/components/IconButton.md: pressed/selected shape morphs, sizes and widths | Dock uses custom scale/crossfade; shared header buttons have mostly static shapes | Add coordinated shape changes, preserving 48dp touch targets and label room |
| Sliders | docs/components/Slider.md: track sizes, inset icons, horizontal/vertical | PersonalizationUi uses regular Compose Slider | Clearer numerical labels and domain-specific icons in gauge/shiftlight editors |
| Floating toolbar | docs/components/FloatingToolbar.md: horizontal/vertical layouts and standard/vibrant tones | Custom ExpressiveDock, hide/reveal and animated selection already present | Align spacing and touch feedback; keep Haze responsible for the Glass optics |
| Motion | docs/theming/Motion.md: six semantic spring roles | MaterialExpressiveTheme plus local custom spring/tween choices | Use consistent semantic motion roles for dock, sheets and buttons |
| Button groups / split buttons | docs/components/ButtonGroup.md and SplitButton.md | ExpressiveComponents already uses ButtonGroup, ToggleButton and SplitButtonLayout | Retain; evaluate layout per screen instead of replacing wholesale |
| Loading and wavy progress | docs/components/LoadingIndicator.md and ProgressIndicator.md | AppLoadingIndicator and several WavyProgressIndicator calls already implemented | Retain; avoid adding loading animation to continuously updating live readings |

Priority for a subsequent UI pass: interactive icon-button shapes, consistent motion, deeper settings grouping, then editor sliders.
No OBD polling or decoding improvement follows from this UI ZIP.
No Material UI redesign beyond the requested Haze dock was applied by this review.
