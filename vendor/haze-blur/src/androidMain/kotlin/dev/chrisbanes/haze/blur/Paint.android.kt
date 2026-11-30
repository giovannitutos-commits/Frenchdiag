// Copyright 2025, Christopher Banes and the Haze project contributors
// SPDX-License-Identifier: Apache-2.0

package dev.chrisbanes.haze.blur

import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Paint

internal actual fun Paint.reset() {
  asFrameworkPaint().reset()
  // Compose caches the blend mode, so re-sync it or reuse skips setting it on the reset native paint.
  blendMode = BlendMode.SrcOver
}
