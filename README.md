# nodir

Android prototype of nodir, a custom jewelry app, built with Kotlin and Jetpack Compose.

The AI design studio is the working part: Create → photo/sketch or chat → 4 designs → edit → design card → masters. The other screens (home, orders, friends, master side) are design only, with sample data.

## API key

Paste your Anthropic API key in **one** of these places:

- `app/src/main/java/uz/nodir/app/ApiConfig.kt`: `const val ANTHROPIC_API_KEY = "sk-ant-..."`. Don't commit or push the file with the key in it.
- `local.properties` in the project root, which git ignores: `ANTHROPIC_API_KEY=sk-ant-...`

Rebuild after adding the key. The app calls Claude (`claude-opus-5-5`) directly.

With no key, the studio runs in **demo mode**. Designs and simple edits come from a built-in offline designer, so every screen can still be tried.

## What works for real

- 4 AI designs from photos, sketches and the basics form, drawn as SVG by Claude.
- Edits by text, or by painting an area and describing the change.
- Instant metal, stone colour, stones on/off and band width changes, with no AI call.
- Ring size, engraving with a live preview, version history, and undo and redo.
- A chat assistant that asks a few questions, then shows designs inline.
- A design card with an editable spec and a price estimate from each master's price table.
- Master matching with sorting and quote requests.
- Saved designs, share and gift as a PNG.

## Build

Open the project in Android Studio, or run `./gradlew assembleDebug`. minSdk is 26.

Fonts: Manrope and Playfair Display, both under the SIL Open Font License.
