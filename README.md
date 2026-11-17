# kotlin-timed-text

Kotlin Multiplatform timed text parsing for lyrics and subtitles.

Current scope: standard LRC, opt-in Enhanced LRC (LRC A2), read-only core W3C
TTML, and an explicit format reader that reports the format and detected
extensions.

## Modules

| Artifact | Purpose |
|---|---|
| `kotlin-timed-text-core` | Format-neutral model, open `TimedText` interface and `TimedTextReader` |
| `kotlin-timed-text-lrc` | LRC parser/writer and format handler |
| `kotlin-timed-text-ttml` | Read-only TTML core parser and format handler |

LRC parsing has no third-party runtime dependencies. The TTML module depends on
XmlUtil core (Apache-2.0) for XML parsing.

## Usage

Compose the formats you support:

```kotlin
val reader = TimedTextReader(LrcFormat, TtmlFormat)
val text = reader.parse(source) ?: return
println(text.format)       // LrcFormat.format or TtmlFormat.format
println(text.extensions)   // LrcExtensions.ENHANCED, TtmlExtensions.APPLE_..., ...

val line = text.lineAt(playerPositionMs)
when (text) {
    is LrcDocument -> println(text.metadata.title)
    is TtmlDocument -> println(text.metadata.title)
}
```

`TimedText` is an open interface implemented directly by `LrcDocument` and
`TtmlDocument`. Format and extension identifiers are value classes; built-in
constants live in the format modules (`LrcFormat`, `TtmlFormat`, `LrcExtensions`,
`TtmlExtensions`), and third-party formats define their own.

The reader uses default options. For format-specific options, detect first and
parse through the format object:

```kotlin
val parsed = when (reader.detect(source)) {
    LrcFormat.format -> LrcFormat.parse(source, LrcParseOptions(enhanced = true))
    TtmlFormat.format -> TtmlFormat.parse(source, TtmlParseOptions(appleExtensions = true))
    else -> null
}
```

Use a format module directly when the format is already known:

```kotlin
val lrc = LrcDocument.parse(text)
val line = lrc.lineAt(playerPositionMs)
println(line?.text)

val serialized = lrc.toLrc()
```

### LRC behavior

- Accepted time tags: `[mm:ss]`, `[mm:ss.x]`, `[mm:ss.xx]` (centiseconds),
  `[mm:ss.xxx]` (milliseconds), and the colon variant `[mm:ss:xx]`.
- Multiple time tags on one line produce one timed line per tag.
- ID tag keys are lower-cased. Every value is preserved, including unknown and
  repeated tags, so `toLrc()` round-trips them.
- Lines are sorted by time. `endMs` is the next line's start; the last line uses
  `[length:...]` when the tag is present and valid.
- `[offset:...]` is exposed as `LrcMetadata.offsetMs`. A positive value makes
  lyrics appear sooner; `lineAt` applies it to the playback position.
- Lines without a timestamp are ignored.
- Line content is plain text by default. Enhanced LRC (LRC A2) word timing is
  opt-in: `LrcDocument.parse(text, LrcParseOptions(enhanced = true))` reads
  inline `<mm:ss.xx>` markers as spans, and `toLrc(LrcFormatOptions(enhanced =
  true))` writes them back. With the default options those markers remain part
  of the text.

### TTML behavior

```kotlin
val ttml = TtmlDocument.parse(text)
val line = ttml.lineAt(playerPositionMs)
val word = ttml.spanAt(playerPositionMs)
```

- Supported structure: `tt`, `head`, `body`, `div`, `p`, `span` and `br`.
- `begin`, `end` and `dur` accept clock-time (`hh:mm:ss.mmm`, `mm:ss.mmm`),
  clock-time with frames (`hh:mm:ss:ff.sub`), offset-time (`1.5s`, `2500ms`,
  `2m`, `1h`, `30f`, `150t`) and syncbase references (`id.begin`, `id.end`,
  optionally with a signed offset).
- `ttp:frameRate`, `ttp:frameRateMultiplier`, `ttp:subFrameRate` and
  `ttp:tickRate` are read from the root. Only the media time base is supported.
- Inline timed `span` elements become word-level spans. Untimed spans and text
  remain part of the line text.
- Nested spans are flattened into the line's span list. Inner timing is kept,
  and `ttm:role` / `ttm:agent` are inherited by descendants.
- Missing line ends derive from the next sibling, the parent interval or the next
  line; missing span ends derive from the next span or the line end. Child
  intervals are clipped to the parent interval, and `end` wins when both `end`
  and `dur` are present.
- Whitespace follows `xml:space`. With the default mode, whitespace runs are
  collapsed and leading/trailing spaces of a line are removed; with
  `xml:space="preserve"` the source text is kept as written.
- `xml:lang` is inherited from ancestors and exposed on each line.
- `head/metadata` title, description, copyright and `ttm:agent` declarations are
  exposed through `TtmlDocument.metadata`.
- `ttm:role` and `ttm:agent` are mapped to `role` and `agentId` on lines and
  spans. An untimed span carrying either is kept as a span with the line start
  time, so its role is not lost.
- Unmodeled data is preserved as raw data: `TtmlDocument.source` keeps the
  original XML, `TtmlDocument.rootAttributes` holds unmodeled root attributes,
  and lines and spans expose their remaining attributes through `attributes`,
  keyed by `TimedTextAttribute(namespaceUri, localName)`. Use the two-argument
  lookup for brevity: `attributes["", "style"]`,
  `attributes[TtmlNamespaces.TTS, "color"]`.
- Styling (`tts:*`), regions and layout, TTML profiles, animations, frames and
  ticks timing, and application-specific extensions (Apple `itunes:*`, sidecar
  translations) are not interpreted; they remain available through the source
  and attribute bags.
- Apple auxiliary tracks are opt-in: `TtmlDocument.parse(text,
  TtmlParseOptions(appleExtensions = true))` keeps spans whose role is
  `x-translation`, `x-roman` or `x-bg` as spans with their role and attributes,
  but leaves their text out of `line.text`. With the default options their text
  stays in the line.
- In the same opt-in mode, `iTunesMetadata` translations and transliterations
  are exposed through `TtmlDocument.apple?.translations` and
  `transliterations`, keyed by `line.id` (the `itunes:key`). `itunes:timing` is
  exposed as `TtmlDocument.apple?.timingMode`, and `itunes:song-part` is
  inherited into `line.ttml?.songPart`.
- `TtmlDocument.durationMs` exposes the document duration from the `tt`/`body`
  interval, falling back to the last line end.
- Malformed XML or a missing `tt` root throws `TtmlParseException`.

### Errors

- `LrcDocument.parse` ignores unparseable lines by default.
  `LrcParseOptions(strict = true)` throws `LrcParseException` instead.
- `TtmlDocument.parse` throws `TtmlParseException` for malformed XML or a
  missing `tt` root.
- `TimedTextReader.parse` returns null when no configured parser matches.

### Encoding

All APIs take a `String`. Decoding bytes is the caller's responsibility; the
library does not guess between UTF-8, UTF-16, GBK or other encodings.

### Invariants

Parsers return normalized documents. For manually built data, call
`TimedTextDocument.normalized()` before using `lineAt` or `spanAt`, which rely on
sorted lines and spans.

## Prior art

The format behavior was compared with existing lyric libraries, including the
AMLL lyric package, Accompanist Lyrics, lrc-kit and lrc_rs. No source code from
those projects is included; see [NOTICE.md](NOTICE.md).

## Building

```shell
./gradlew jvmTest                       # unit tests on the JVM
./gradlew jsNodeTest                    # common tests on Node.js
./gradlew mingwX64Test                  # common tests on Windows native
./gradlew detekt                        # static analysis, ktlint rules included
./gradlew dokkaGeneratePublicationHtml  # API documentation in build/dokka/html
./gradlew publishToMavenLocal
```

## License

Apache License, Version 2.0. See [LICENSE](LICENSE) and [NOTICE.md](NOTICE.md).
