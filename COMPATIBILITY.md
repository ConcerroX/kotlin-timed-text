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
| Lines with word spans | 10,365 |
| Blank lines | 0 |
| Lines containing a newline | 0 |
| Lines with leading/trailing whitespace | 51 |
| Lines without derived end | 0 |
| Files using `xml:space` | 0 |
| Files using `x-bg` / `x-roman` / `x-translation` | 166 |

The sampled database is compact XML with no pretty-printing inside `<p>`, so
whitespace pollution did not appear in this corpus. That does not remove the
TTML1 whitespace requirement for general files.

### Open issue: unmodeled role spans

`ttm:role` is a W3C TTML1 metadata attribute. The values `x-translation`,
`x-roman` and `x-bg` are not W3C-defined values; they are private Apple Music
lyric extensions (the `x-` prefix marks experimental/private values), observed
in Apple Music TTML files and codified by the AMLL TTML specification. They are
outside the W3C TTML1 subset implemented by this module.

Untimed spans carrying those roles are not modeled. Because they have no
timing, they are treated as ordinary inline text and merged into the line text.
Their attributes are not added to any span's attribute bag. Synthetic example:

```xml
<p begin="0s" end="2s">
  <span begin="0s" end="2s">Main</span>
  <span ttm:role="x-translation">translated</span>
</p>
```

Currently produces line text `Maintranslated`, although the source remains
available through `TtmlDocument.source`.

This is the highest-priority gap: translation and background-vocal text should
either be modeled or excluded from the main line text and preserved as raw data.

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
- A2 `<mm:ss.xx>` word timing when `enhanced = true`

Rejected or different from common implementations:

- whitespace inside a timestamp (`[ 1 : 10 . 10 ]`) is not accepted; the line is
  dropped, while lrc-kit accepts it
- spaces between timestamps (`[1:00 ][2:00]`) are not accepted
- seconds with more than two digits (`[01:010.010]`) are not accepted
- inline square-bracket word tags (`hello [00:06.000] world`) stay as text;
  only A2 angle-bracket syntax is supported
- line content is preserved as written, including leading/trailing spaces;
  lrc-kit trims content

## Suggested order

1. **TTML role spans**: model `ttm:role` or at least keep untimed role spans out
   of the main line text and expose them as raw data.
2. **TTML1 whitespace**: `xml:space` handling and pretty-printed documents.
3. **LRC tolerance**: decide whether whitespace inside tags and 3-digit seconds
   are worth supporting. They are de facto variants, not part of the written
   standard.
4. **Deferred TTML1 items**: nested timed spans, frames/ticks and `ttp:*`
   parameters, interval semantics, metadata, syncbase.
