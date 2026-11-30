# Haze for FrenchDiag test 3.1.39

Source: user-provided haze-main.zip, commit 27a0533273533013a52e0a736060f4da6d9f5eda, 2.2.0-SNAPSHOT.
Apache-2.0; upstream copyright headers retained, license in LICENSE-Haze.

Included Android/common sources: haze, haze-utils, haze-glass, haze-glass-material3, haze-blur.
The app uses real hazeGlass(HazeInput.Sources(...)) and GlassStyle.material3().
Source-backed capture excludes the dock; no native window backdrop is requested.

Android compatibility adaptations for existing Kotlin 2.1.21 / Compose 1.9 / SDK 35:
- Android-only KMP build files; explicit cached dependency alignment.
- Constructor value equals/hashCode implementations in @Poko types, avoiding a compiler plugin dependency.
- Trace wrappers use the equivalent AndroidX Trace methods with finally cleanup.
- Paint reset uses asFrameworkPaint().
- SDK_INT_FULL read reflectively only for optional native-backdrop capability checks.
- Zero sharing outsets compatibility value. Nonzero outsets explicitly rejected; FrenchDiag uses HazeInputSharing.Never.
- New UnplacedAwareModifierNode hooks are plain methods on Compose 1.9; dock nodes are removed on hide and release through onDetach.
- Custom continuous-shape lerp is a plain method; dock uses standard RoundedCornerShape without shape interpolation.

Full refraction depends on Android runtime-shader / hardware-canvas support.
Haze's built-in fallback handles older devices; no equivalent optics are claimed there.
No physical-device performance measurement has been performed.
