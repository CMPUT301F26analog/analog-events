package com.example.birchbark.ui.entrant

/**
 * The tabs along the bottom of the entrant screens (Home, Browse, Scan,
 * Messages, and Profile).
 *
 * @property label text under the icon.
 * @property icon the symbol used as the icon.
 */
enum class EntrantTab(val label: String, val icon: String) {
    HOME("Home", "⌂"),
    BROWSE("Browse", "⌕"),
    SCAN("Scan", "▦"),
    MESSAGES("Messages", "✉"),
    PROFILE("Profile", "⚙")
}