# Compatibility notes

Local validation of the parsers against public lyric corpora. Sample files are
not redistributed with this repository; only aggregate findings are recorded here.

## Corpus

- **TTML**: 219 files sampled from [AMLL TTML DB](https://github.com/amll-dev/amll-ttml-db)
  (CC0-1.0), across `Issue-files`, `am-lyrics`, `ncm-lyrics`, `qq-lyrics`,
  `spotify-lyrics` and `raw-lyrics`.
- **LRC**: fixtures from [lrc-kit](https://github.com/weirongxu/lrc-kit) (MIT)
  plus derived edge cases covering timestamp spacing, precision and enhanced
  syntax.

## Reproduce

Put the samples under `testdata/` (ignored by git), then run the JVM report
tests with the sample directories set:

```powershell
$env:TTML_SAMPLE_DIR = 'D:\Projects\kotlin-timed-text\testdata\amll-ttml-db'
.\gradlew.bat :kotlin-timed-text-ttml:jvmTest --tests 'com.berryos.timedtext.ttml.TtmlSampleReportTest'

$env:LRC_SAMPLE_DIR = 'D:\Projects\kotlin-timed-text\testdata\lrc-samples'
.\gradlew.bat :kotlin-timed-text-lrc:jvmTest --tests 'com.berryos.timedtext.lrc.LrcSampleReportTest'
```

Reports are written to each module's `build/sample-report-*.txt`.

## TTML results

| Metric | Value |
|---|---|
| Files | 219 |
| Parsed without exception | 219 |
| Failed | 0 |
| Lines | 11,986 |
| Lines with word spans | 11,360 |
| Blank lines | 0 |
| Lines containing a newline | 0 |
| Lines with leading/trailing whitespace | 0 |
| Lines without derived end | 0 |
| Files using `xml:space` | 0 |
| Files using `x-bg` / `x-roman` / `x-translation` | 166 |
| Lines with a source id (`itunes:key` / `xml:id`) | 11,934 |
| Files with sidecar translations | 12 (1,105 tracks) |
| Files with sidecar transliterations | 14 (562 tracks) |
| Files with `itunes:timing` | 93 |
| Lines with `itunes:song-part` | 1,149 |

The parser now applies TTML1 `xml:space` handling: the default mode collapses
whitespace runs and trims line edges, while `preserve` keeps the source text.
The sampled database is compact XML with no pretty-printing inside `<p>` and no
`xml:space`, so its metrics did not depend on this behavior.

### Role spans

`ttm:role` and `ttm:agent` are W3C TTML1 metadata attributes and are now modeled
as `role` and `agentId` on lines and spans. This includes untimed role spans:
they become spans that inherit the line start time, so the role is no longer
lost. The values `x-translation`, `x-roman` and `x-bg` are not W3C-defined; they
are private Apple Music lyric extensions (the `x-` prefix marks
experimental/private values), observed in Apple Music TTML files and codified by
the AMLL TTML specification.

Apple-specific semantics are still not implemented. An untimed translation or
background span is stored as a role-carrying span but its text also remains part
of the main line text. Synthetic example:

```xml
<p begin="0s" end="2s">
  <span begin="0s" end="2s">Main</span>
  <span ttm:role="x-translation">translated</span>
</p>
```

Currently produces line text `Maintranslated` with a span whose role is
`x-translation` by default. With `TtmlParseOptions(appleExtensions = true)`, the
auxiliary text is excluded from `line.text` while the role-carrying span remains
available. In the same mode, `iTunesMetadata` translations and transliterations
are linked to lines by `itunes:key` (`line.id`). `itunes:timing` and
`itunes:song-part` are still not interpreted.

## LRC results

| Sample | Lines | Spans | Notes |
|---|---|---|---|
| standard LRC | 8 | 0 | All 9 metadata tags preserved; non-numeric `offset` falls back to 0 |
| A2 enhanced | 2 | 4 | Word spans and end times parsed; content keeps the space after the line timestamp |
| foobar2000 enhanced | 3 | 0 | Inline `[mm:ss.xxx]` word tags remain literal text (by scope) |
| edge cases | 5 of 9 | 6 | See below |

### LRC compatibility differences

Accepted:

- standard tags, multiple line timestamps, `[mm:ss]`, `[mm:ss.x]`,
  `[mm:ss.xx]`, `[mm:ss.xxx]`, `[mm:ss:xx]`
- A2 `<mm:ss.xx>` word timing when `LrcParseOptions(enhanced = true)` is used

Rejected or different from common implementations:

- whitespace inside a timestamp (`[ 1 : 10 . 10 ]`) is not accepted; the line is
  dropped, while lrc-kit accepts it
- spaces between timestamps (`[1:00 ][2:00]`) are not accepted
- seconds with more than two digits (`[01:010.010]`) are not accepted
- inline square-bracket word tags (`hello [00:06.000] world`) stay as text;
  only A2 angle-bracket syntax is supported
- line content is preserved as written, including leading/trailing spaces;
  lrc-kit trims content

Interval semantics are implemented for the media time base: child intervals are
clipped to the parent interval, missing ends derive from the next sibling or the
parent end, and `end` takes precedence when both `end` and `dur` are present.

## Suggested order

1. **Release engineering**: GitHub repository, Linux CI, Maven Central and
   published Dokka docs.
2. **LRC tolerance**: decide whether whitespace inside tags and 3-digit seconds
   are worth supporting. They are de facto variants, not part of the written
   standard.

The optional Apple layer is complete under
`TtmlParseOptions(appleExtensions = true)`: auxiliary text filtering, sidecar
translations/transliterations, `itunes:key`, `itunes:timing` and
`itunes:song-part`. The format modules report these as `TimedTextExtension`
values through `LrcExtensions` and `TtmlExtensions`.
