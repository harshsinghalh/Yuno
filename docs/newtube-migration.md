# NewTube Core migration preview

Baseline: NewTube v1.17.2, MediaServiceCore 52fecea0b697987739813cc747148671bed3f49e, SharedModules 252138054d130b19de9826e45592cfb893f44f86. MIT notices packaged.

This isolated build uses the actual upstream Android library modules for signed-out suggestions, unfiltered search, and the popular-video guest Home. NewTube continuations stay in an in-memory, bounded group cache. It does not copy Yuno credentials to the engine. Package com.yuno.sakuga.newtube installs beside the tested Yuno package.

Not migrated: authenticated operations, filtered search, metadata/stream resolution, live DASH, captions, playback errors and retries, player transport, downloads, SponsorBlock/DeArrow/RYD integrations. Do not label this a complete backend replacement. Build, smoke, and real content retrieval/continuation tests must pass before expanding this route. Separate app signing key is a debug key only. No account write testing against personal accounts.

Build: bash scripts/fetch-newtube-engine.sh, then Gradle 9.6.1 / JDK17 / SDK37, :app:assembleDebug :app:testDebugUnitTest. Existing Yuno motion v3 workflow remains untouched on its separate branch.

Preview 2 resolves the nanojson duplicate-class conflict by using the same exact TeamNewPipe fork throughout the app and all NewTube modules. CI compiles against that implementation instead of hiding duplicate files. A separate Android instrumentation test exercises actual signed-out guest feed, search, pagination, and suggestions. Startup is necessary but not sufficient to declare the backend functional.
