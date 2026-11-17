# Notices

kotlin-timed-text is an independent Kotlin Multiplatform implementation of timed
text parsers.

The LRC parser is implemented from public descriptions of the format, including
the tag and timestamp behavior described by the MobileRead wiki and the original
LRC convention.

Behavior was informed by existing lyric libraries, including the AMLL lyric
package, Accompanist Lyrics, lrc-kit and lrc_rs. No source code from those
projects is included in this repository or in the published artifacts.

XML parsing uses XmlUtil (https://github.com/pdvrieze/xmlutil), distributed
under the Apache License, Version 2.0.

The library is distributed under the Apache License, Version 2.0. See LICENSE.
