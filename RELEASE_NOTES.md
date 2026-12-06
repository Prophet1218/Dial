# Dial 2.0.0

![Dial 2.0](https://raw.githubusercontent.com/shteeeb/Dial/main/docs/release-banners/dial-2.0.0.webp)

This is a large update. It adds many new features and fixes many problems.

## Main features

**Material You and Google theme**
- New Material You player layout with a Squiggle progress bar and a "Color" blur style.
- New Quick Themes: Default, Apple, Google and Custom. Save stores your current look as Custom.
- Google theme uses a primary and a secondary accent colour in bars, menus and buttons.
- Menus, toasts and the nav bar follow the Material 3 style in the Google theme.
- The nav bar menu opens with a staggered unfold and a soft haptic bump on each item.

**Player layouts and looks**
- New player layouts: YT Music (now the default) and Material You.
- YT Music layout has chips for likes, comments, lyrics, radio and download, comments with replies, and a full queue with AutoPlay styles.
- Separate style for the player (App, Glass, Frost or Solid), a Vibrant app theme, a flat Color player background and the Allo font.

**Downloads and pins**
- Choose which source to download from. Songs save as Dial/Artist/Album/Song with cover and Canvas. You can hide them from Google Photos.
- Hold a song, album, playlist or artist to pin it to your Dial. Drag to reorder.

**Update notice**
- New update card with a picture and what is new. It has a Skip This Update button.

**Seasonal decorations**
- Snow behind the main tabs in December.

**Cloud Sync and Backup**
- Sync settings and listening data with Google Drive or WebDAV.
- Each device keeps its own listening data. Totals add all devices.
- Transfer your setup to another device on the same network.
- A one-time Google sign-in is needed for Google Drive.

**Dial Wrapped and new Stats**
- Dial Wrapped replaces Replay.
- The Stats page has a pinned title and a Week, Month, Year and All filter.
- Stats colours follow the playing song.

**Audio Effects**
- Hold the Play button to open the Audio Effects window.
- Change speed (Normal or Pitch Shifted), reverb, Muffle and 8D sound.
- The lock icon keeps the effects for that song. The chain icon keeps them for the next songs.

**Libraries and sources**
- Plex library as a source, with a scan that matches songs to YouTube Music.
- Jellyfin library as a source (Beta). It works the same way as Plex.
- RSS podcasts: add a feed, read the show page and play episodes.
- New Subscriptions page for podcasts and channels.

**SponsorBlock**
- Skips non-music parts of YouTube videos. It has its own Settings page. It is off by default.
- A toast shows what was skipped and has an Undo button.

**Tablet and foldable**
- Two-pane layout: the app on the left and the player on the right.
- Home dial tiles fill the available space.
- A full-screen button opens the full landscape player.

**Nav bar shortcuts and Explore**
- Hold a tab to see shortcuts for that tab. Examples: Mixes on Home, New playlist on Playlists, Subscriptions on Podcasts.
- Pin Explore categories to the top and sort them.

**Play counts and listeners**
- Songs show play counts from YouTube Music or Spotify.
- Artist pages show subscribers and monthly listeners.

**Song fixes**
- A fix now updates every list, the player and the queue at once.
- A fix can link a file to a YouTube Music song and keep your own details.
- Likes and comments come from the song's music video when the song has none.

**Other new items**
- New onboarding tour.
- Widget options: logo over the cover and an accent gradient.
- Credits and licence notices in Settings.
- The Musixmatch and PaxSenix lyrics sources are removed.

## Smaller changes and fixes

Player and animations
- The cover flies out of the mini player, in step with the song name and artist.
- The small cover beside the name now flies in a straight line.
- Fixed two copies of the cover when you minimize the player.
- Fixed the cover shape. It follows the mini player shape.
- Fixed the album art flash when you skip to or from a Canvas or music video.
- Canvas and music videos fade in and out. They do not cut.
- Animated album covers open and close like Canvas songs.
- Fixed a small cover move after a Canvas ended.
- The mini player shadow fades with the player.
- Only a slight top shade shows on the full-screen cover, and only with the status bar on.
- Song title and artist change together with the cover.
- The next song's art does not appear before the colours are ready.
- Fixed colour jumps between songs.
- Fixed a Canvas that stopped or froze.

Pages and lists
- Album page banners are sharp on tablets.
- Library Artists opens the real artist page.
- Library Albums opens the YouTube Music album page.
- Long press opens the song menu. Multi-select moved to the page menu.
- Playlists grid button switches between 2 and 3 columns.
- The Explore title stays pinned when you scroll.
- Tap highlights have the same shape across the app.

Themes and colours
- Solid app style takes the accent colour in the nav bar, mini player, pill and category chips.
- You can change App style while the Default theme is on.
- Fixed the Google mini player. It uses the secondary accent.
- Die Style no longer changes to Accent by itself.
- Fixed dark text in the Search for music video window and other player sheets.
- Audio output, lyrics and Listen Together windows use the accent look in Material You.

Settings and system
- "Update X is available" text on the update button.
- Settings footer shows legal notices.
- Settings, Cloud Sync and Backup, and Listen Together moved in the Settings list.
- Hide status bar also removes the top shade.

Lyrics, queue and menus
- New Pop style for word-by-word lyrics. Lyrics and video follow the Bluetooth delay.
- Tapping a song in the queue no longer deletes songs you added. Reordering and swipe to remove are smoother.
- Liked songs say "Unlike".
- Menus fold back to their button with a back swipe.
- The next song's Canvas loads 20 seconds early.
- Plex covers are no longer blank.
- Many crash, memory, speed and security fixes from a full code review.
