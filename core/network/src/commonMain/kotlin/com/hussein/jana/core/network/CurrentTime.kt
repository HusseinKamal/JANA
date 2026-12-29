package com.hussein.jana.core.network

/** Wall-clock time in milliseconds since 1970-01-01 UTC. Used to compare against token expiry. */
internal expect fun currentEpochMillis(): Long