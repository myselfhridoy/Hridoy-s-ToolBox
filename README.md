# Hridoy's ToolBox (Kotlin)

Native Android rewrite of Hridoy's ToolBox in Kotlin + Jetpack Compose (Material 3).
Modern UI, easy usability: big tool cards, prominent search, bottom navigation,
clear primary actions, loading/error/empty states.

## Tools
- **HTML Parser** — fetch a URL or paste HTML, parse it, run CSS selectors,
  extract links, copy clean markup.
- **GitToMD** — turn a GitHub repo (README / full repo / picked files) into one
  Markdown file; optional GitHub token (stored encrypted on-device) for private repos.
- More tools coming soon.

## Build
Requires JDK 17 and Gradle 8.9 (or use the GitHub Actions workflow, which builds
debug + release APKs and uploads them as artifacts).

```bash
gradle assembleDebug
```

Release signing uses the `KEYSTORE_PATH`, `KEYSTORE_PASSWORD`, `KEY_ALIAS` and
`KEY_PASSWORD` environment variables when present.
