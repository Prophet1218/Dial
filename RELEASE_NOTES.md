# Dial 2.0.2

![Dial 2.0](https://raw.githubusercontent.com/shteeeb/Dial/main/docs/release-banners/dial-2.0.0.webp)

Performance and thermal optimizations, faster Library loading, and UI polish across the player and detail pages.

## Highlights
- **Thermal & battery optimizations:** Stops hidden animations, blur layers, and Canvas videos while paused or off-screen; paces lyric/playback clocks; coalesces and caches background network requests; scopes the Wi-Fi lock and idles unused audio DSP/Automix loops.
- **Performance Mode overhaul:** Performance Mode now persists cleanly, stays local to the device, and covers additional heavy visual effects.
- **Liked song indicator:** Song rows now show a thumbs-up mark next to liked tracks across the app (omitted on the Liked Music page itself).
- **Faster Library cold boot:** The 6 header cards on the Library page now load immediately without waiting for the entire YouTube Music song library to finish paging, and show an animated shimmer skeleton while loading.
- **Full YouTube Music library loading:** Removed the 10-page cap when loading your full YouTube Music song library.

## Fixes
- Fixed Audio Effects transparency (Glass & Frost) blurring the page behind the player instead of the player screen itself.
- Fixed toast notifications over the player not adopting the active Glass/Frost player style and backdrop.
- Fixed the YouTube Music / Material You player top bar (`…` and Cast buttons) popping in at the end of the miniplayer expand animation.
- Fixed the `Default` quick theme not setting the player blur style to `Default` by default.
- Fixed the Library folder `Songs / Artists / Albums` tabs erroneously appearing on album, playlist, and artist detail pages.
- Fixed Liked Music briefly flashing stale top tracks before updating when opened.
