# SDK backlog and status

Working list for known issues. Update the Status column as items move.
Statuses: `open` / `in progress` / `fixed <version>` / `wontfix`.

## Functional bugs

| ID | Item | Priority | Status | Notes |
|----|------|----------|--------|-------|
| B-1 | Pager auto-advances several pages on cold start with no input; phantom `onAdPageChanged` events | high | fixed 0.0.23 | Evidence + repro: [pager-auto-advance-investigation.md](pager-auto-advance-investigation.md) |
| B-2 | One shared `aspectRatio` for all horizontal pages; last-measured ratio applied everywhere, churned on every image load | high | fixed 0.0.23 | Suspected root cause of B-1 (`DigitalAd.kt`, `HorizontalDigitalAdView`) |
| B-3 | `% actualPageCount` crashes on an ad with zero pages | high | fixed 0.0.23 | `DigitalAd.kt` horizontal view |
| B-4 | `onAdPageChanged` never fires in vertical (`classic`) mode | lowest (deferred) | open | Not even a parameter of `VerticalDigitalAdView`; needs a "current page from scroll position" definition |
| B-5 | `weeklyAdService` global `var` reassigned inside composition; two `DigitalAd` instances clobber each other (also unkeyed `viewModel()` shares state) | medium | fixed 0.0.23 | Per-instance service via `remember(apiEnv, apiKey)`, keyed ViewModel. Residual: `HotMapViewModel` zoom flag still activity-scoped (cosmetic cross-talk between instances) |
| B-6 | `getPageDetails` refetched per *virtual* page (x1000 looping pager); no cache | medium | fixed 0.0.23 | `AdPageDetailsCache` scoped via `remember(ad)` - dropped on every fresh ad load, failures never cached |
| B-7 | Unchecked `as SuccessResult` cast; image failure silently kills hotmaps for the page | medium | fixed 0.0.23 | `AdPageView.kt` |
| B-8 | Gesture conflicts: backward-swipe block at page 1 too broad; zoomed pan fights pager drag | low | partially fixed 0.0.23 | Zoom gesture no longer consumes single-finger drags at 1x, so host screens embedding the ad in a scrollable column can scroll (client landscape layouts). Remaining: zoomed pan vs pager drag; page-1 backward-swipe block |
| B-9 | No error surface for host apps: ad/page/offer failures invisible or SDK-internal only | high | fixed 0.0.23 | `onAdError` callback + `AdErrorType`/`AdErrorPayload`; folds in B-7 |
| B-10 | Pages cut off when the host bounds the ad's height (e.g. a weighted slot): sizing was width-driven only | high | fixed 0.0.24 | Bounded height -> each page fits BOTH constraints at its own aspect ratio, centered; hotspot scaling unaffected (driven by measured display size). Reported by the client integration |
| B-11 | Pages taller than the ratio the page box assumes were clipped top and bottom and never recovered: the ratio was learned from the laid-out image size, which the `aspectRatio` box clamps, so it only ever reported the box's own ratio back | high | fixed 0.0.28 | Ratio now comes from the loaded image's intrinsic size (`AdPageView` `onSuccess`); reproduced by forcing the default ratio wider than the page. Hotspots unaffected (still scaled from the measured display size). Reported on-device after the CLNTIMP-1595 build |
| B-12 | A dot jump of three pages or more reports a false `pageDetailsFailed` ("The coroutine scope left the composition"): the pager composes the page before the target on its way past, its page-details load is cancelled when it leaves, and `AdPageView` catches the cancellation as a failure and passes it to `onAdError` | medium | open | Seen on the QA ad jumping page 1 to 8 (reported for PG07) and 8 to 11 (PG10). Not new with A-17, but the dot sets make such jumps routine. The `catch (e: Exception)` around `getPageDetails` should let `CancellationException` through |

## Accessibility (ADA)

Client-reported ADA review, 2026-10-05. Fixed items land in 0.0.26. Verified by reading
the accessibility tree off the device (`uiautomator dump`) against the hotmapped QA ad,
plus tap tests that confirm what a screen reader reads matches what activating it does.

| ID | Item | Priority | Status | Notes |
|----|------|----------|--------|-------|
| A-0 | Page indicator dots read the wrong page number: label nodes and tap targets came out as separate accessibility nodes offset by one dot, so a screen reader read "page 1" on the dot that jumps to page 2 | high | fixed 0.0.26 | **Client-reported.** Verified on 0.0.25: labels 1/2/6 landed on pages 2/3/5. Label, state and action now live on one merged node per dot; every label now lands on its own page |
| A-1 | Page image had `contentDescription = null` - the page itself was invisible to screen readers, which could reach hotspots but not the page | high | fixed 0.0.26 | Reads "Weekly ad page". Deliberately carries no page number: the client's script does not expect the image to recite an index, and the indicator row's live region already announces position |
| A-2 | Hotspots unreachable by keyboard / Switch Access: bare `semantics` is not a focus target | high | fixed 0.0.26 | `focusable()` + a focus ring, since the hotspots themselves are invisible (WCAG 2.1.1, 2.4.7) |
| A-3 | Zoom buttons announced as "plus" and "underscore" - no accessible name | high | fixed 0.0.26 | "Zoom in"/"Zoom out"; the underscore-nudged-13dp minus is now a real minus glyph (WCAG 4.1.2) |
| A-4 | Page changes never announced - swiping was silent | high | fixed 0.0.26 | Polite live region on the indicator row: "Page N of M" |
| A-5 | Hotspot targets below the minimum size: 9% of QA-ad hotspots under 48dp, 2 under 24dp (smallest 14x32dp) | high | fixed 0.0.26 | Grown around their centre to 24dp (WCAG 2.5.8). 48dp is deliberately not used: neighbouring offers would start covering each other |
| A-6 | Indicator dots were 16dp tap targets | medium | fixed 0.0.26 | 24dp pitch x 44dp tall (WCAG 2.5.8 minimum). The pager's reserved indicator height follows `IndicatorRowHeight` so height-bounded hosts still fit a full page (B-10) |
| A-7 | Dots exposed no selected state - every dot read identically, nothing marked the current page | medium | fixed 0.0.26 | `Role.Tab` + `selected` |
| A-8 | Loading shimmers were unlabelled empty boxes - silence while the ad loads | medium | fixed 0.0.26 | Labelled + polite live region, ad-level and page-level |
| A-9 | Offer-loading scrim blocked the view but not input: hotspots behind stayed tappable and screen-reader focusable | medium | fixed 0.0.26 | Consumes pointer events on the initial pass; also labelled. Functional bug as well as ADA |
| A-10 | Error and retry UI not announced; "Try Again" had no context | medium | fixed 0.0.26 | Assertive live region on the ad-load failure, polite on the page placeholder, descriptive button label |
| A-11 | Looping pager exposed ~1000x the real page count to accessibility services | medium | fixed 0.0.26 | `CollectionInfo` with the real page count. Exact TalkBack phrasing still wants a manual listen - not observable through `uiautomator dump` |
| A-16 | Screen-reader focus rectangle sat between two dots instead of on the focused dot | medium | fixed 0.0.26 | **Client-reported** (follow-up to A-0). Accessibility services grow any target under the view configuration's 48dp minimum and clip it against its neighbour, so closely spaced dots reported bounds half a slot off. Fixed by overriding `LocalViewConfiguration.minimumTouchTargetSize` for the indicator row to the dot slot, which stops the expansion without widening the band - node centres now match drawn centres exactly. Widening the dots to real 48dp slots also fixes it but spreads the band far past the client's design, so it was rejected |
| A-17 | Pages beyond the dots on show could not be reached from the dots: stepping past the last dot left the strip, and the next set only came in when the pager was swiped onto it | high | fixed 0.0.29 | The small end dot now slides the strip one set along and is carried over as the first (or last) dot of the new set - on a tap, on a screen-reader double-tap, and when a swipe lands on it. The dots never wrap (only the pager loops), so stepping through them always runs out. The end dot also carries a "Show next pages" / "Show previous pages" action that slides without loading its page. Verified with TalkBack 17 on the emulator, both directions: focus stays on the activated dot through the slide, and swiping still leaves the strip after the last dot. Rules are unit-tested in `PagerIndicatorWindowTest` |
| A-12 | Inactive indicator dots are LightGray on white, ~1.6:1 contrast (WCAG 1.4.11 wants 3:1) | low | open | |
| A-13 | Zoom buttons are fixed 48dp with 30sp glyphs - clip at large font scales (WCAG 1.4.4) | low | open | |
| A-14 | All announcements are hardcoded English; the SDK ships no `res/` folder | low | open | Needs string resources before any localisation |
| A-15 | Hotspot descriptions omit price/body copy; no `heading()` semantics for page-to-page jumping | low | open | Also a literal `"null"` string check in `buildHotspotContentDescription` |

## Hygiene / operational

| ID | Item | Priority | Status | Notes |
|----|------|----------|--------|-------|
| H-1 | API keys committed; in git history | high | open | Hardcoded QA default removed from SDK source in 0.0.23; keys remain in git history and the demo app - rotation server-side is still the real fix |
| H-2 | Logger: one `POST savelogs` per line, uncancellable scope, payloads in body, `isLoggingEnabled` hardcoded true | medium | open | Batch + expose toggle |
| H-3 | `local.properties` / `.idea/deploymentTargetSelector.xml` tracked despite .gitignore; recurring conflicts | medium | open | `git rm --cached` both (team-wide heads-up needed) |
| H-4 | Dead code: `MapAreaContentView.kt`, commented `ZoomableBoxContent` copy, `HotMaps`/`BoxData`, `parseHtmlString`, `formatEventDates`, `getEventDetails`, `buildAdPageContentDescription` | low | open | |
| H-5 | Model/naming debt: `isHorizontalAd`/`adPagesCount` ignored, `eventPageId` vs `adPageId`, lowercase enum constants, deprecated `forEachGesture`/`getScreenWidth` | low | open | |
| H-6 | `-Xmetadata-version` is an internal compiler flag; supported path = build with an old Kotlin (AGP downgrade discussion) | low | open | Works + verified; revisit if it breaks on a toolchain bump |
| H-7 | README one line; no client integration guide | low | open | |
| H-8 | `onHotSpotClick` never exercised end-to-end: QA ad has zero hotmaps | medium | closed | Hotmapped QA ad found: `649956ed-3ed4-4d68-b388-aa864a7668e8` / loc `01800364` (6 pages, in OneAdScreen). Tap -> getOfferDetails -> full offer payload verified 2026-09-08 |

## Client compatibility contract (do not raise without client sign-off)

compileSdk 36 · Kotlin metadata 2.1.0 · kotlin-stdlib 2.1.21 · coil3 3.0.4 ·
compose-bom 2025.11.01 · lifecycle 2.10.0 · minSdk 24. Validate every release with
`test-host/` before tagging (`-PlocalSdk=<ver>` for candidates).

The client platform confirmed its Coil 3 pin on 2026-09-23: **3.3.0**, the newest
Coil 3 whose kotlin-stdlib 2.2 their Kotlin 2.1.21 compiler can still read (3.4+
needs stdlib 2.3, 3.5+ brings compose 1.11). Validated both ways in `test-host/`:
default pins 3.3.0, `-PclientCoil2` pins their pre-upgrade Coil 2.2.2.

Coil 3 is built against its oldest stable release on purpose: the client's pinned
Coil 3 version always wins resolution, so the SDK must never compile against a newer
one (the 0.0.21 crash). Coil 2 and 3 use different coordinates and packages and run
side by side, so clients still on Coil 2 are unaffected.

## Fixed this engagement

Missing AAR in publication (0.0.19) · empty consumer ProGuard rules (0.0.19) ·
version drift 0.0.12 (0.0.19) · unused deps / missing okhttp (0.0.19) · indicator
wrapping → block paging · compileSdk 37 floor + lifecycle 2.11 (0.0.20) · Kotlin 2.4
metadata + stdlib (0.0.20) · Coil 2.7 crash (0.0.21) · Compose 1.11 release crash (0.0.22)
