# Native Sakuga port verification ledger

Upstream: https://github.com/finktheartist/sakuga-vfx (tree `7528b254`).
Registry: 30 standalone JavaScript component files, not 31. The missing count is a documentation inconsistency; the 31st row below is an **additional Yuno video seek timeline specialization**, not an upstream component.

## Non-negotiable acceptance conditions
- One installable `com.yuno` Android package, with Original and Liquid Glass Sakuga skins switchable inside Appearance.
- Dark / light / system choices, English-only impact lettering and semantics, and Minimal / Original / Cinematic FX levels.
- Native Compose/Android Canvas implementation; no JavaScript WebView substituted for true native animation behavior.
- Each upstream component port is accepted only after comparing captured animation frames against that exact upstream component on identical touch events, screen scale, and times.
- Compare drawing geometry, painted frames, ripple/smoke, easing and spring response, English impact-letter substitution, reduced-motion behavior, accessibility, FPS and touch latency.
- Reuse original source timing/geometry/vectors when possible; enhancements are opt-in Cinematic mode and cannot replace Original mode.
- The original source's 43-frame toggle and traced lettering paths need explicit asset parity review. English lettering must be genuinely redrawn, not mislabeled katakana.
- Every item below stays **Pending** until implemented and visually verified; a green Gradle run alone does not constitute parity.

## Feature-to-component port matrix

| # | Upstream component | Yuno target | Status |
|---|---|---|---|
| 1 | [button](https://github.com/finktheartist/sakuga-vfx/tree/main/button) | Global pressable, play/pause, confirmations | Native global burst + settings impact demo; original source vector parity pending |
| 2 | [toggle](https://github.com/finktheartist/sakuga-vfx/tree/main/toggle) | Settings switches | Original 43 painted frames copied; native 30fps player wired; visual QA pending |
| 3 | [slider](https://github.com/finktheartist/sakuga-vfx/tree/main/slider) | Video timeline, volume, brightness | Native teardrop/cloud/crescent on real video timeline; exact path QA pending |
| 4 | [checkbox](https://github.com/finktheartist/sakuga-vfx/tree/main/checkbox) | Download and playlist multi-select | Pending |
| 5 | [radio](https://github.com/finktheartist/sakuga-vfx/tree/main/radio) | Quality, caption and speed choices | Pending |
| 6 | [input](https://github.com/finktheartist/sakuga-vfx/tree/main/input) | Search and settings text fields | Pending |
| 7 | [tabs](https://github.com/finktheartist/sakuga-vfx/tree/main/tabs) | Bottom navigation, channel tabs | Existing Yuno navigation plus global impact; original tab rail parity pending |
| 8 | [progress](https://github.com/finktheartist/sakuga-vfx/tree/main/progress) | Downloads and buffering indicators | Pending |
| 9 | [rating](https://github.com/finktheartist/sakuga-vfx/tree/main/rating) | Optional creator rating gallery | Pending |
| 10 | [toast](https://github.com/finktheartist/sakuga-vfx/tree/main/toast) | Action feedback / errors | Pending |
| 11 | [tooltip](https://github.com/finktheartist/sakuga-vfx/tree/main/tooltip) | Gesture hints / onboarding | Pending |
| 12 | [dropzone](https://github.com/finktheartist/sakuga-vfx/tree/main/dropzone) | Local playlist/media import | Pending |
| 13 | [command](https://github.com/finktheartist/sakuga-vfx/tree/main/command) | In-app command palette | Pending |
| 14 | [agent-status](https://github.com/finktheartist/sakuga-vfx/tree/main/agent-status) | Source diagnostics / background task state | Pending |
| 15 | [select](https://github.com/finktheartist/sakuga-vfx/tree/main/select) | Quality / captions / speed menus | Pending |
| 16 | [pull-refresh](https://github.com/finktheartist/sakuga-vfx/tree/main/pull-refresh) | Home, subscriptions, library feeds | Existing native elastic header + native seven-plume finish; unified silhouette parity pending |
| 17 | [swipe-deck](https://github.com/finktheartist/sakuga-vfx/tree/main/swipe-deck) | Discover cards / recommendation curation | Pending |
| 18 | [stepper](https://github.com/finktheartist/sakuga-vfx/tree/main/stepper) | Seek step / playback increments | Pending |
| 19 | [copy](https://github.com/finktheartist/sakuga-vfx/tree/main/copy) | Share-link and playlist link copy | Pending |
| 20 | [accordion](https://github.com/finktheartist/sakuga-vfx/tree/main/accordion) | Settings details and transcript sections | Pending |
| 21 | [segmented](https://github.com/finktheartist/sakuga-vfx/tree/main/segmented) | Filters and playback modes | 320/23 spring, stretch + three Shunpo afterimages; original path QA pending |
| 22 | [composer](https://github.com/finktheartist/sakuga-vfx/tree/main/composer) | Comments / search compose | Pending |
| 23 | [otp](https://github.com/finktheartist/sakuga-vfx/tree/main/otp) | NewTube TV-code sign-in flow after backend migration | Pending |
| 24 | [dialog](https://github.com/finktheartist/sakuga-vfx/tree/main/dialog) | Confirmations / download choices | Pending |
| 25 | [hold-button](https://github.com/finktheartist/sakuga-vfx/tree/main/hold-button) | Delete downloads or clear history confirmations | Pending |
| 26 | [star-rating](https://github.com/finktheartist/sakuga-vfx/tree/main/star-rating) | Optional five-star reaction gallery | Pending |
| 27 | [notify-stack](https://github.com/finktheartist/sakuga-vfx/tree/main/notify-stack) | In-app event stack, background downloads | Pending |
| 28 | [popover](https://github.com/finktheartist/sakuga-vfx/tree/main/popover) | Overflow and playlist actions | Pending |
| 29 | [sortable](https://github.com/finktheartist/sakuga-vfx/tree/main/sortable) | Rearrange navigation buttons, action rail, playlists | Pending |
| 30 | [dial](https://github.com/finktheartist/sakuga-vfx/tree/main/dial) | Advanced playback / volume dial optional | Pending |
| 31 | Additional Yuno timeline | Fullscreen and portrait video scrubbing | Native seek halo exists; upstream teardrop/cloud parity pending |

## Backend migration checkpoint

NewTube source: https://github.com/aleixrodriala/newtube.
Yuno currently initializes `org.schabi.newpipe.extractor.NewPipe` and retains its media3 service. NewTube's SmartTube-based network/account modules plus source planning, stream recovery, downloads and token lifecycle are a different implementation. The next integration should isolate a `VideoBackend` interface, map canonical video models, implement a NewTube adapter and gate cutover with account/login, offline, suggestions, metadata, captions, live, shorts and startup/seek benchmarks. **No backend adapter or functional NewTube replacement has been merged.** Never label the APK as "NewTube backend" until an end-to-end video plays through it.

## Current deliverable level

The unified worktree includes functional Appearance style and intensity preferences, one original-asset native 43-frame toggle, native screen-wide button FX, a video seek teardrop/splash/crescent, segmented afterimages, and feed refresh plumes. Compilation and on-device QA determine whether this work is installable. It is an implementation foundation only. It is not the requested full 30-component faithful port and should never be distributed as finished.
