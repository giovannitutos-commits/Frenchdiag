# FrenchDiag 3.2.15

- Fixed archive SVG conversion: recursively imports groups, preserves inherited fill and fill rule, converts circles and validates nonempty output. This restores Eco, Route, FactCheck, ReceiptLong, FiberManualRecord and other nested geometry.
- ColorOS keeps solid rounded navigation glyphs and now has a genuinely circular 40 dp selection behind the icon only. Dock height accommodates the circle and labels.
- Painel uses ViewQuilt; Cluster uses Speed. Diagnostic entry uses FactCheck.
- Recording header button uses a visible ring/record symbol when idle and a red stop symbol while active, with explicit accessible descriptions. Foreground notification also reports active CSV recording, preserving DTC notification precedence.
- Recording scope explanation has its own padded, wrapping column with a visible icon and sufficient vertical space.
- Function guide expanded to 12 topics, each with location, usage and practical tips; topic chooser allows direct access without traversing every page.

Validation: release build; focused native Compose tests for icon geometry/gallery, recording explanation bounds, dock navigation and selection placement across light/dark and all dock styles. Vehicle interaction unchanged.
