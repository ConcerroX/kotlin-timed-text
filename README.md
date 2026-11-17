# kotlin-timed-text

Kotlin Multiplatform timed text parsing for lyrics and subtitles.

Current scope: standard LRC plus opt-in Enhanced LRC (LRC A2). TTML is planned as an additional module.

## Modules

| Artifact | Purpose |
|---|---|
| `kotlin-timed-text-core` | Format-neutral document and line model with time lookup |
| `kotlin-timed-text-lrc` | Standard LRC parser and writer |

All parsing code is in common code with no third-party runtime dependencies.

## Usage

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
  opt-in: `LrcDocument.parse(text, enhanced = true)` reads inline `<mm:ss.xx>`
  markers as spans, and `toLrc(enhanced = true)` writes them back. With the
  default `enhanced = false`, those markers remain part of the text.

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
