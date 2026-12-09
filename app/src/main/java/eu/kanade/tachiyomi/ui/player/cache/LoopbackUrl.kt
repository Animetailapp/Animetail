package eu.kanade.tachiyomi.ui.player.cache

import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

private val LOOPBACK_HOSTS = setOf("localhost", "127.0.0.1", "::1")

/**
 * Whether the URL points to a server on the device itself, such as the one an extension starts
 * to serve Mega videos. Those URLs carry a port and a token that only exist while it runs.
 */
fun String.isLoopbackUrl(): Boolean = toHttpUrlOrNull()?.host in LOOPBACK_HOSTS

/**
 * The URL to cache a resource under. An extension's local server gets a new port every time it
 * starts, so its port is left out; otherwise segments cached once would never be found again.
 */
fun HttpUrl.storageKey(): String =
    if (host in LOOPBACK_HOSTS) newBuilder().port(HttpUrl.defaultPort(scheme)).build().toString() else toString()
