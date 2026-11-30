// Copyright 2025, Christopher Banes and the Haze project contributors
// SPDX-License-Identifier: Apache-2.0

package dev.chrisbanes.haze

/** Runs [block] inside a synchronous Android trace section named [sectionName]. */
@InternalHazeApi
public actual inline fun <R> trace(sectionName: String, block: () -> R): R {
  androidx.tracing.Trace.beginSection(sectionName)
  try { return block() } finally { androidx.tracing.Trace.endSection() }
}

/** Runs [block] inside an asynchronous Android trace section identified by [cookie]. */
@InternalHazeApi
public actual suspend inline fun <R> traceAsync(
  sectionName: String,
  cookie: Int,
  crossinline block: suspend () -> R,
): R {
  androidx.tracing.Trace.beginAsyncSection(sectionName, cookie)
  try { return block() } finally { androidx.tracing.Trace.endAsyncSection(sectionName, cookie) }
}
