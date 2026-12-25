OpenEmby YaYa 2.0.30-yaya.20

- Liquid Glass: every screen, window and button reviewed. "Open downloads", Play, Download, Retry, Copy and Close are now glass buttons instead of solid blocks.
- Liquid Glass: new look for the update page (glass card, rounded progress bar), with a proper phone layout and a back button.
- Liquid Glass: movie and series pages show the violet gradient instead of a black background.
- Liquid Glass: login, proxy, accounts, playback settings, library filters, player menu and player buttons use the same translucent fill, and the focused item is a brighter glass with a white outline.
- The other themes keep their colours.

OpenEmby YaYa 2.0.30-yaya.19

- Phones: every settings screen now uses the full width, with normal text sizes, a back button and scrolling. The theme picker shows 2 wide cards per row and marks the current theme.
- Phones: menus and popups open as a card at the bottom of the screen (main menu, long-press menu, sort, downloads, accounts, offline player options).
- Phones: player controls on two centred rows with bigger buttons; the player menu uses the full width, the active tab is highlighted and scrolled into view, and the buffer values can be changed by tapping.
- Phones: login, proxy, search and online subtitles without the QR code column (useless on the phone itself). The library filters can be swiped.
- Touch screens: pages and popups no longer open with their first row painted as selected.
- Liquid Glass: text input popup readable (its buttons were white on white), glass style for the switches.

OpenEmby YaYa 2.0.30-yaya.18

- Downloads: the focused card is no longer cut at the left edge (rounded corners and zoom now fully visible), and "Continue watching" cards have the same size as the grid.

OpenEmby YaYa 2.0.30-yaya.17

- Liquid Glass theme now applies everywhere: main menu, item pages and menus (online and offline), player menus, sort, account, login and error dialogs, top bar, settings lists and the theme picker.

OpenEmby YaYa 2.0.30-yaya.16

- Downloads are checked against the size announced by the server before being marked complete, and Wi-Fi stays awake while the screen is locked: no more damaged files after an interrupted download. New "Download again" action for a damaged copy.
- Downloads screen: same cards and grid as the online library; long press on a series opens group actions (play next episode, open, pause / resume all, delete all episodes).
- Online browsing: a "downloaded" badge on items (and series) available offline.
- Movies, Series…: the filter next to the sort is remembered for each library.
- Offline player: same controls as the online player (play/stop, -10 s / +30 s, previous / next downloaded episode) with panels for audio, subtitles, episodes, speed, picture fit/zoom and file info.
- New "Liquid Glass" theme (Settings > Theme): soft violet-pink-coral gradient with translucent glass cards and panels.

OpenEmby YaYa 2.0.30-yaya.15

- Updates on old Android (6.x, e.g. projectors): the app now carries up-to-date root certificates, so downloading a new version from GitHub no longer fails with "Trust anchor for certification path not found".

OpenEmby YaYa 2.0.30-yaya.14

- Skip Intro: when the countdown ends, the intro is skipped automatically (no click needed). With "Auto skip intro" on, it is skipped right away.
- Player: the Stop button now closes the player.
- Server conversion (player menu or automatic fallback) now really forces the server to convert, instead of sending the same file again (fixes "Response code: 416" loops).

OpenEmby YaYa 2.0.30-yaya.13

- Fixed: opening some films (e.g. Ramayana) closed the app when the same person appears twice in the cast.
- Error report: new "Copy text" button to copy the whole error.
- Player: Stop button next to Play; the Favorite button is removed from the player bar.
- Downloads: new layout like the online library (posters, series → seasons → episodes), a "Continue watching" row, watched progress on posters, and an item page with Resume / Play from start / pause or retry the download / Delete.

OpenEmby YaYa 2.0.30-yaya.12

- Files the device can't read directly (e.g. "No valid varint length mask found" on some MKV files) now switch automatically to server conversion at the same position, instead of retrying the same file.
- Downloads: episodes are grouped by series and season (tap a series to open it), films stay on their own.
- Popups (item menu, main menu, player menu, sort, account) close when you tap outside them.
- If the app ever closes unexpectedly, the error is shown on the next start so it can be reported.

OpenEmby YaYa 2.0.30-yaya.11

- Downloads screen: buttons under the title so long names stay readable on a phone in portrait.
- Fixed the in-app update on older Android versions (projector): "url.txt: open failed: ENOENT" because the external cache folder can't be written there; the updater now picks a writable folder.

OpenEmby YaYa 2.0.30-yaya.10

- Phones and tablets: the screen can rotate (portrait or landscape) and the TV layout is scaled to fit; TVs and projectors stay in landscape exactly as before. Content no longer goes under the status bar, the player is full screen, and grids use fewer columns in portrait.
- Top bar: long texts are shortened instead of overlapping.
- Series page: "Download series" and a "Download season" button for each season.
- Downloaded items you started watching appear in Continue watching (also without network).
- New "Offline" folder in My libraries when something is downloaded.
- Player menu: new Quality tab (Settings button of the controls) to change the quality while watching: original, server conversion, 20 / 10 / 6 / 3 Mbps. Applies to the current item only and restarts at the same position.

OpenEmby YaYa 2.0.30-yaya.9

- Offline downloads, like the official Emby app: long-press a film or an episode and choose Download (or "Download all episodes" on a series or season). The original file is saved on the device with its poster and external subtitles; downloads continue in the background, resume after a network cut and can be paused.
- New Downloads screen (Menu > Downloads), usable without any network: play, pause / resume, retry, remove, free space shown. When the server can't be reached at start-up, the app opens it automatically.
- Offline player with touch and remote controls, audio / subtitle choice, resume where you stopped. What you watched offline is sent back to Emby when the server is reachable again.
- Touch screen support (tablets): tap to open, long press for the item menu, tap during playback to show the controls, tap on the progress bar to jump.
- Starting the app without network no longer erases the saved login.

OpenEmby YaYa 2.0.30-yaya.8

- New in-app updater: downloads through the app's own network settings (proxy, certificates), resumes interrupted downloads, retries automatically, shows the reason when it fails, has a Retry button, and checks the file before installing. Fixes updates stuck at 0%.

OpenEmby YaYa 2.0.30-yaya.7

- Smoother browsing on low-power devices (projector): media cards load posters with a lighter image component, without a spinning loader on every card.

OpenEmby YaYa 2.0.30-yaya.6

- Fixed films whose audio the TV can't decode (e.g. AAC "Main" profile, as in Hexed): the player now retries automatically with the app's built-in FFmpeg audio decoder instead of stopping.
- The internal build number (-yaya.N) is no longer shown in the app, the update screen or the release title; it is only used to detect updates.

OpenEmby YaYa 2.0.30-yaya.5

- Long-press menu: held-key auto-repeats no longer trigger Play when the OK key is released; the menu stays open.
- Playback errors are now shown: a short message on screen, and the error details plus the stream address in red in Playback info.

2.0.30-yaya.4

- Long press fixed for real: the card now handles the OK key itself, so releasing it after a long press only opens the menu and never starts playback.
- The Menu key on a media card also opens the item menu, like the official app.

2.0.30-yaya.3

- Long-press menu: releasing the OK key no longer starts the media; the menu stays open.
- Long-press menu: Delete is always offered (the server refuses it if the user lacks the "Allow media deletion" permission).
- Sharp app icon on TVs: adaptive vector icon and high-resolution icon and banner.
- README rewritten in English with the list of changes compared to the original app.

2.0.30-yaya.2

- New playback controls like the official Emby app: OK / up / down shows a seek bar and round buttons (previous, -10 s, play/pause, +30 s, next, episodes, audio, subtitles, favorite, playback info, settings). The Menu key still opens the full menu.
- Long press on a media card (home, libraries, search, episodes): play / resume / play from beginning, open, go to series, mark played/unplayed, favorite, remove from Continue Watching, delete (if allowed, with confirmation).
- Automatic updates from this fork's GitHub releases.

2.0.30-yaya.1
- Settings > Playback: audio output mode, tunneled playback (off by default), max streaming quality.
- New icon and TV banner; installs next to the original app.
