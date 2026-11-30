Vitro source: supplied vitro-main.zip, commit 3384d0432dc2a7fe69804873f607af941c2d1088, Apache-2.0. AGSL shaders, optics, materials, rendering and interactions retained.

Build adapted to the application's AGP 8.9.2, Kotlin 2.1.21, SDK 35 and Compose BOM 2025.08.01. Compose's newer UnplacedAwareModifierNode hooks use Modifier.Node.onReset here; onDetach still releases layers/readers. FrenchDiag pins material appearance to its own theme, so automatic tone readback is not needed for its controls. No replacement of the shaders by a simple translucent color.
