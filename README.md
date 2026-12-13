# Baiboly

A free, silent Malagasy Bible for Android that works fully offline, built for two uses of the same text:

* **Church services.** Capture the verses the preacher announces as a short list, then move between them.
* **Reading and study.** Read chapter by chapter, keep notes and highlights, and look at the Greek and Hebrew words behind a verse.

**Three modes** (tap the badge at the top left of every main page):

| Mode | For | Bottom tabs | What changes |
|---|---|---|---|
| **Casual** (*Tsotra*) | Everyday reading | Read · Search · Library | Plain reading; Listen button if reading aloud is on |
| **Church** (*Fiangonana*) | The service | Service · Books · Lists | Silent (no Listen), screen kept on; service list strip (a small ＋ adds a passage), one slim *previous / next passage* row (none until there is a list); selected verses go *To list* |
| **Study** (*Fianarana*) | Study | Read · Search · Dictionary · Map · Library | Tapping a verse number opens the original words (א / α) and the cross-references; *References* in the selection bar |

**Navigation.** Standard Android patterns: a bottom navigation bar for the main pages, the chapter title opens the books (Old / New Testament tabs, then a chapter grid), the translation chip switches text, the gear opens Settings. *Library* gathers Notes, Highlights, History and Lists in tabs. Selecting verses replaces the tabs with an icon action bar (Copy, Note, Highlight, …).

**Passages in the service list.** A passage may run across chapters: type *Isa 8: 23-9: 6* (or *Mat 5-7* for whole chapters) and it is one item in the list, opened as one text with both chapters, the shading continuing into the second. The ⋮ menu of the list strip has *Show only the passage*, the same switch as Settings › Page layout: the verses of the passage alone, without the chapter around them (a small chapter title marks where a later chapter begins); off, the passage is shaded within its chapters. *Books* always opens whole chapters.

**Reading texts:**

| Language | Translation | Style | Licence |
|---|---|---|---|
| Malagasy | Baiboly Malagasy 1865 | Classic church translation (primary text, default) | Public domain |
| Malagasy | Saontsin’ Añahare (Tandroy) | Regional dialect of southern Madagascar, draft | CC BY-SA 4.0 |
| French | Louis Segond 1910 | Classic church translation | Public domain |
| French | Bible J.N. Darby | Word-for-word, close to the original | Public domain |
| French | Sainte Bible néo-Crampon Libre ✝ | Modern French, close to the original | CC BY-SA 4.0 |
| French | Bible Crampon 1923 ✝ | Classic Catholic translation | Public domain |
| English | King James Version | Word-for-word, classic | Public domain |
| English | Berean Standard Bible | Modern, close to the original | Public domain |
| English | Literal Standard Version | Modern, very literal | CC BY-SA 4.0 |
| English | World English Bible | Modern, easy to read | Public domain |
| English | Bible in Basic English | Very simple vocabulary | Public domain |
| English | World English Bible, Catholic Edition ✝ | Modern, easy to read | Public domain |
| English | Douay-Rheims 1899 ✝ | Classic Catholic translation (Psalms numbered as in the Vulgate) | Public domain |

Only Malagasy 1865 is inside the app. The other texts are **optional downloads** (about 4–5.5 MB each): the translation menu lists them under each language with their size, and *Settings › Bible › Downloads* downloads, updates or removes them. The same page offers the Hebrew and Greek text (14.4 MB) and the four commentaries (1.5–13.6 MB). The **Tradition** setting decides which Bibles are offered.

✝ Catholic Bibles (73 books): they include Tobit, Judith, 1–2 Maccabees, Wisdom, Sirach, Baruch and the Greek parts of Esther and Daniel, in Catholic order. A free Malagasy Catholic Bible could not be found: the 1938 text has no stated free licence, so it is not included.

**Design.** Vellum and ink by day, warm black and gilt by night; Gentium Book Plus for the text and Cormorant SC small capitals for titles (both SIL Open Font License); chapter openings with a rubricated initial and a gilt fleuron. Screenshots: [docs/screenshots](docs/screenshots) (01 Casual, 03 Church, 07 Study, 04 Settings, 06 Books, 10 Library; regenerate with `./gradlew :app:testDebugUnitTest --tests '*ScreenshotTest*'`).

**Themes.** Five complete designs, chosen in Settings › Appearance › Theme; each has its own colours, type, navigation, controls and layout of actions and settings:

| | Manuscript (default) | Modern | Page | Stained glass | Navy |
|---|---|---|---|---|---|
| Colours | Vellum · Purple · Olive | Slate · Paper | Sepia · Paper (true black at night) | Lapis · Purple · Olive | Navy · Paper · Sepia |
| Type | Gentium, engraved small capitals | Phone's sans-serif, plain titles | Phone's serif, plain | Gentium, engraved | Phone's serif, headings in capitals at the left |
| Navigation | Bottom tab bar | Floating capsule | No bars: ☰ opens one grouped menu (Bible · Study tools · My library · App) | Coloured header with tabs | ☰ side menu in navy: search, the books (testament › book › chapter), notes, highlights, history first; the mode's tools; Settings, Backup, About last |
| Chapters | Gilt discs over the text | Floating ‹ › pill | Links after the last verse | Two small tonal squares over the text | Two round white buttons at the foot |
| Verse actions | Bottom bar, icon + label | Floating dark toolbar | Top action bar | Panel of large tiles | Floating dark toolbar |
| Settings (groups, each on its own page) | Rows with gilt icons | Rounded cards | Flat list with hairlines | Coloured tiles | Flat list with hairlines |

**Continuous reading** (default): the text runs on from chapter to chapter as you scroll; the chapter at the top of the screen is the one being read. *Settings › Appearance › Text formatting* holds it with the verse layout, alignment (left / justified, with the usual icons), word breaks, paragraphs, margins and line spacing.

Within a theme, the reader can also change the colour variant, the Bible typeface (classic Gentium / modern serif / sans-serif), engraved or plain titles, line spacing and text size; *Restore the original look* undoes it all.

**Settings** (gear icon): theme and language at the top, then three sections of groups, each row saying what it is set to now and opening a page that slides in from the side. *Look*: **Appearance** (style, colours, interface size, keep the screen on), **Text** (size, typeface, titles, line spacing), **Page layout** (verses and continuous reading; alignment, word breaks, paragraphs; margins). *Bible and reading*: **Bible** (the **Tradition** choice, *Protestant* by default: 66 books, Catholic translations hidden, or *Catholic*: adds the Catholic translations and the deuterocanonical books; and the default text), **Downloads** (the other Bibles, Hebrew and Greek, commentaries: download, update, remove), **Reading aids** (reading aloud, *Quick look*). *The app*: **Updates** (*Check now*, *Download and install* in the app, *Check automatically*, off by default), Backup, About. A setting with a few choices unfolds them under its row in the theme's own form, not in a pop-up of another style.

**Notes** (selected verses › Note, or the pencil in Church mode): a panel comes up from the foot of the screen, as Navy's menu comes in from the side, and goes back down the same way. It rests at half height, with the passage still in view and scrollable above it, or at full height; drag its grip, tap it, or use the arrows to go between half, full and away. A verse note is kept when the panel is put away (swipe down, the arrow, Back); the sermon note is saved as you type. A sermon note is written in the parts of the service (*Parts of the service* under its tools bar: Praise, Children's time, Bible reading, Communion, Sermon… or your own), each with as many passages as it needs.

**Find a passage** (Settings › Reading aids, off by default; a download of about 78 MB): on the Search page, describe a passage you half-remember, in your own words, and get suggestions marked *Direct match*, *Possible match* or *Related passage*, with the Bible's own text. English and French descriptions are read by meaning with multilingual-e5-small (MIT), run on the phone in plain Kotlin with no network, so a retelling meets the text (*hair stuck on a tree*: Absalom, whose head was caught in an oak); English ones also with the static model potion-base-8M. Their words are matched in a Bible of their own language on the phone (English: the BSB first, else KJV, WEB, LSV, BBE, else the KJV's tagged words; French: Louis Segond, Darby, néo-Crampon, Crampon), never in another language's text, and the passages are shown in the chosen Bible, its numbering matched. Two more kinds of evidence: the BSB's section headings, the names people give passages (*the prodigal son*), and some 32,000 descriptions of passages from Easton's and Nave's dictionaries (*GOLIATH: a famous giant of Gath… slain by David with a stone from a sling*). English descriptions also look for the Bible's words for everyday ones (*tree*: oak, terebinth) and leave out small words; *in the Old Testament* / *in the New Testament* (also in French and Malagasy) keeps the search there. Malagasy descriptions are searched by the words of a Malagasy Bible (the meaning model was measured not to help them). Measurements: docs/finder-benchmark.md.

**Quick look** (any mode): selecting verses shows a small card above the actions: by default the passage in another Bible (on *Automatic*: in the app's language if it differs from the Bible being read, else in the phone's language, else Malagasy, or French when reading Malagasy; or the one you choose) and the units it names, converted. Settings › Reading aids › *Quick look* chooses what it shows (another Bible, units, people and events, places, confessions citing it) and which Bible; a tap opens the full Study panel at that tab.

**Book introductions and the storyline** (Study panel, *Introduction* tab; assets `book_intros.tsv` and `storyline.tsv`, English, written for the app): author and date, setting, outline and message of each of the 66 books, and ten stages of the one covenant of grace, citing [WCF VII] and [HC Q&A 19]. Reformed disagreements (Exodus date, Daniel 9, the millennium, Ezekiel's temple) are tagged. They are a draft for the owner to review.

**Study a passage** (any mode): select verses, then *Study* on the selection bar: the passage in every Bible offered (numbering matched), the Hebrew or Greek text of each verse (Old Testament: Leningrad codex; New Testament: Nestlé-Aland, with the Textus Receptus words faded) word by word with transliteration, gloss and parsing in words ("Verb, Qal, perfect, third person singular masculine"), the KJV's Strong's tagging, lexicon entries (Strong's, then the fuller abridged BDB or Abbott-Smith) and *Found N verses* by the Hebrew or Greek word, cross-references, the places it names (open on the map), the units it names (open in the converter), and the Easton / Nave / Martin entries named by its words. In Study mode a tap on a verse number opens the same panel.

**Screen space.** Settings › Appearance › *Interface size*: *Compact* (default, 88 %) or *Normal*; it scales bars, buttons and lists, not the Bible text. Text size 10 to 40. *Keep the screen on* (default on; always in Church mode).

**Sermon notes and studies.** Church mode: the *Notes* tab, or the note button on the service page, opens the day's sermon note with the date and the service list's passages filled in, and a short bar (title, section, point, bold, italic, verse, person). Study mode (and *Library › My notes*): studies with subsections, numbered points, quotations, the words of a verse, events, an outline whose sections move, and templates. Links tie a part of a note to a verse, a person or an event; the Study panel lists the notes citing a passage. Export: text to share, Markdown, plain text, HTML, Word (.docx), PDF. Notes are stored in `user.db` (table `document`) and included in backups.

**Study tools (all offline).**
* **Cross-references** for any verse (Study mode: tap the verse number, or select the verse and tap *References*): the Treasury of Scripture Knowledge, public domain, in Malagasy 1865 numbering.
* **Dictionary and topics** (Study mode, *Dictionary* tab): Easton's Bible Dictionary and Nave's Topical Bible (English, public domain) and the Glossaire de la Bible Martin (French, ~1,000 older Bible words, free with credit to biblemartin.com). Bible references in entries open the verse. No free Malagasy Bible dictionary was found; the French Westphal dictionary is licensed only for CrossWire's own format.
* **Units** (Study mode, *Dictionary* tab, *Units* chip; in the Page theme, its own menu entry): length, weight, dry and liquid measures, money and time. Type an amount and tap a unit to read it in every other unit of the same kind and in metric units (metres, grams, litres, with the prefix that reads best: km, cm, kg, mL); money also in days' wages (Mt 20:2). Each unit carries its name in the Malagasy 1865, Segond 1910 and KJV texts, its Hebrew or Greek word and a verse that opens the text. Relations the text states are marked "=" (Ex 30:13, 38:25-26, 16:36; Ezek 40:5, 45:11, 45:14; Mk 12:42); the modern values are the usual estimates (cubit ≈ 44.4 cm, shekel ≈ 11.4 g, ephah = bath ≈ 22 L) and say so. *Time* gives the hours of the day from sunrise and the four watches of the night.
* **People** (Study mode, *Dictionary* tab, *People* chip): 3,068 people of the Bible with their father, mother, spouses, brothers and sisters and children, the father line upwards (genealogies can skip generations, and the page says so), the events they take part in and every verse that names them. Names in English (KJV). Theographic Bible Metadata, CC BY-SA 4.0.
* **Timeline** (*Timeline* chip): a chart to scale, from Creation (4004 BC) to the early church, after F. N. Jones's chronology. Twelve eras shade the background (Creation to the Flood, the patriarchs, the Exodus, the judges, the kingdom, Israel and Judah, the exile, the return, between the Testaments, the life of Jesus, the early church). Lifetimes, reigns, judgeships and other periods are bars side by side, so overlaps show (Noah's life overlaps Abraham's; the kings of Israel and Judah reign in parallel), and 371 other events are dots on the axis. Labels appear as you zoom (pinch or double-tap), the most-told first; *This chapter* goes to the events of the chapter being read, picked out in red; an era chip frames that era. A tap opens the event. *List* shows the same events as a searchable list, with Ussher's year where it differs; every date is labelled as a reconstruction.
* **Commentaries** (Study panel, *Commentary* tab): John Calvin's commentaries, the Geneva Bible notes (1599) and Matthew Henry's Concise and Complete Commentaries (Romans to Revelation of the complete one were finished by other ministers after his death), public domain, from CrossWire; one database each (`commentary-*.db`), unpacked only when first opened. With the Catholic tradition they are marked as Reformed.
* **Church history outside the Bible** (*Timeline*, switch *Church history (outside the Bible)*, for advanced study, off by default):
  * between the Testaments and in the apostolic age, the events Scripture does not tell: Alexander, the Septuagint, the Maccabean revolt, Pompey, Herod's temple, James's martyrdom, Nero, Peter and Paul, the fall of Jerusalem in AD 70, Clement, the death of John;
  * then about 140 events and lives from the Church Fathers through the councils, the Reformation and missions to today, with the church in Madagascar.

  They come from `app/src/main/assets/church_history.tsv`, compiled for the app. Each is marked with its tradition where it has one, and "tradition" where only the early church reports it. On the chart they stand on the left of the axis, under *Outside the Bible*, as hollow rings, outlined bars and muted italic labels; the Bible's events stay on the right, under *In the Bible*. In the list they are marked *Outside the Bible*. The timeline list is grouped by era, each folding away.
* **Confessions** (*Confessions* chip): the Apostles', Nicene and Athanasian Creeds and the Reformed confessions and catechisms (Belgic, Heidelberg, Dort, Westminster Confession, Larger and Shorter Catechisms, French Confession, Savoy, 1689 Baptist) in historic public-domain English, with their proof texts opening the verse, cited as `WCF 1.2`, `HC Q&A 23`. They are listed with the councils and assemblies that issued them. The **Tradition** setting decides what shows: Protestant shows creeds and Reformed documents; Catholic shows the creeds, with the Reformed documents under *Go deeper: other traditions*, each marked as such. Catholic and Orthodox documents are not included yet (no freely licensed source).
* The **Study panel** of a passage adds *People and events* and *Confessions* (the articles and answers that cite it).
* **Map** (Study mode, *Map* tab; *This chapter* / *All places*): 1,300 Bible places from OpenBible.info (CC BY 4.0), drawn offline by the app; tap a place for its verses and the periods in which it appears.
  * **Full screen** by default: search, layers, zoom (+ / −, pinch, double tap) and *Fit the map* float over the map; *Show the bars* brings back the top bar and the navigation.
  * **Search** a place by name (accent-insensitive); the map flies to it.
  * **Regions:** 192 kingdoms, peoples, provinces and natural regions drawn whole from OpenBible.info's outlines (Edom, Moab, Philistia, Galilee, Samaria, Judea, Decapolis, Assyria, Egypt, Macedonia, Asia…). Uncertain extents are drawn as bands of likelihood. Tap inside a region or pick it under *Regions* (find it by name, list it A–Z or by most named, or show only lands and peoples, mountains and valleys, or seas, rivers and islands); *Layers › Region outlines* draws them all.
  * **Routes:** 15 journeys of the Bible through the stops the text names (Abraham, Jacob, Joseph, the Exodus, the entry into Canaan, Elijah, Jesus, Emmaus, Philip, Saul, Paul's journeys and voyage to Rome), and *From… to…*: the shortest way between two places over the Roman roads and the Old Testament highways, with its length and days on foot (about 30 km a day), or a straight line where no road joins them.
  * **Readable at every zoom:** places are weighted by how many verses name them; at the opening view only the main ones show, smaller towns and villages appear as you zoom in, and a name that would overlap another is left out. Regions (Moab, Galilee, …) are written across the land, without a dot.
  * **Timeline:** *All periods* or one of nine (Patriarchs · Exodus and wilderness · Conquest and judges · United kingdom · Israel and Judah · Exile and return · Between the Testaments · Life of Jesus · Early church), each with approximate dates. A period shows the places its books name, weighted within that period, and the borders of the time where open data exists (Persian empire, Hasmonean kingdom, Herod's kingdom, Roman provinces). No free dataset of the borders of Israel, Judah and their neighbours was found, so the Old Testament periods have no shaded borders.
  * **Base maps (layers button):** *Terrain* (shaded relief, default), *Ancient world* (plain), *Today's borders* (modern countries and main cities, to relate places to today). **Roads:** the Old Testament highways (Way of the Sea, King's Highway, Ridge Route, traced through their known stations) before the Roman age, and the Roman roads (Ancient World Mapping Center, ODbL) in the time of Jesus and the early church.
  * Place names are in English (OpenBible.info); modern names in English or French.
* **Reading aloud** (off by default; switch on in Settings): the headphones button in the top bar (Casual and Study modes) reads with the phone's text-to-speech voice, verse by verse and on into the next chapter, also with the screen off, with controls in the notification and on the lock screen. Each text is read only with a voice in its own language; phones have no Malagasy voice yet, so Malagasy text is not read aloud. This is the only part of the app allowed to use audio (a reviewed exception in `tools/check_silence.sh`).

**Study symbol.** The study tab shows **א** (Aleph) in books written in Hebrew or Aramaic (the Old Testament) and **α** in books that come down to us in Greek (New Testament and the deuterocanonical books).

The **default Bible** (what the app opens with) is Malagasy 1865; it is changed with one tap on ☆ in the translation menu (the chip in the top bar) or in Settings. The **interface** opens in Malagasy and can be switched to French, English or the phone’s language in Settings.

The app works fully offline. It uses the internet only when the user taps, for two things.

**Optional downloads** (Settings › Bible › Downloads, the translation menu, the Study panel) come from this project's GitHub Releases (a `data-N` pre-release) over HTTPS. Before a download starts, a confirmation shows its size. Each file is checked against a SHA-256 built into the app before it is used, and a file that fails the check is refused with a message. Wherever a text that is not on the phone is chosen (the default Bible, the Quick look Bible, search, the Study panel's other Bibles, a backup from another phone), the app reads Malagasy 1865 meanwhile, keeps the setting, and offers the download. Notes, highlights, lists and history store no translation and are never affected.

**Updates** (Settings › Updates): *Check now* asks GitHub for the number of the latest version, on a tap; *Check automatically* (off by default) does the same about once a day and shows a silent notification when a new version is out, which opens these settings. *Download and install* downloads the release's APK inside the app, on a tap, checks its SHA-256, package and version, and hands it to Android's installer (REQUEST_INSTALL_PACKAGES), which asks the user to confirm; Android itself refuses an APK not signed with the app's key. Nothing about the reader is sent; like any web server, GitHub sees the phone's internet address when it answers. No VIBRATE permission, no accounts, no analytics and no ads. It makes no sound and no vibration.

## Installing

Download the APK from the repository's **Releases** page (each version has its own release, built and signed by GitHub Actions). Updates install over the app and keep lists, notes, highlights and settings; after an update the app shows "What's new" once. See [docs/RELEASING.md](docs/RELEASING.md).

## Building

Requirements: JDK 17 or newer, the Android SDK (platform 35, build-tools 35), and Python 3.9 or newer with Pillow (`pip install -r tools/requirements.txt`).

```bash
python3 tools/build_data.py          # downloads the sources once (cached in tools/.cache), builds the databases
./gradlew :app:assembleRelease       # app/build/outputs/apk/release/app-release.apk
```

* The Gradle `bibleData` task runs `tools/build_data.py` automatically when the databases are missing.
* The generated databases are not committed (about 120 MB). They are rebuilt from the sources. The bundled ones go to `app/src/main/assets/databases/`. The optional downloads go unpacked to `app/src/debug/assets/databases/` (debug builds and tests only) and gzipped to `build/packs/`.
* **Release signing.** The permanent key is never in the repository: GitHub Actions uses repository secrets, local builds a git-ignored `keystore.properties` (see [docs/RELEASING.md](docs/RELEASING.md)). Without a key, release builds are signed with the debug key and cannot update an installed release.

**Tests:**

```bash
./gradlew :core:test                 # parser, list logic, suggestions (pure Kotlin)
./gradlew :app:testDebugUnitTest     # acceptance scenarios on the real databases and UI (Robolectric)
bash tools/check_silence.sh          # also runs before every build
```

## Layout

| Module | Depends on Android? | Contents |
|---|---|---|
| `core` | No (pure Kotlin) | Book table and verse counts (generated), reference parser, service-list logic, suggestions, text normalisation |
| `data` | Yes, no UI | Bundled databases (copied out of the APK on first use), user data (`user.db`), study queries, backup |
| `app` | Yes | Jetpack Compose UI |
| `tools` | | `build_data.py` (data pipeline and licence checks), `abbreviations.tsv`, `check_silence.sh` |
| `docs` | | Licences, size report, verse-numbering and lexicon-gap reports, abbreviation review |

## Data

* **`bible.db`**: catalogue (`translation`, `book`) plus the Malagasy text.
  * `verse(id, translation, book, chapter, verse, text, text_norm)`. The id encodes translation, book, chapter and verse, so a chapter is a single id range.
  * `chapter_info` gives the verse counts; `heading` holds section titles.
  * `verse_fts` is a contentless FTS4 index over `text_norm`, the accent-free form, so `masina` finds `masìna`.
* **`text-<id>.db`**: one file per other translation, with the same schema and its own prebuilt search index. It is an optional download (see [docs/RELEASING.md](docs/RELEASING.md), *Optional downloads*); `tools/packs.py` gzips it and lists it in `packs.json`. Adding a translation is one line in `TRANSLATIONS` in `build_data.py`.
* **`study.db`**: `kjv_word`, `lexicon`, `strongs_verse`, `verse_map` and `verse_map_chapter`. See [docs/reports](docs/reports).
* **`original.db`** (built by `tools/build_original.py`, an optional download): the Hebrew and Greek text word by word (`orig_word`, 305,000 Hebrew and 139,000 Greek words, English/KJV verse numbering, psalm titles as verse 0), `morph_label` (every parsing code in words), `orig_strongs_verse` (Found N verses by the original word) and `lexicon_ext` (STEPBible's TBESH and TBESG, 22,700 entries). Sources: STEPBible-Data TAHOT, TAGNT, TBESH, TBESG, TEHMC, all CC BY 4.0 (credit: STEP Bible, Tyndale House, Cambridge); report in [docs/reports/original_text.md](docs/reports/original_text.md). The Greek parsing codes are expanded in `build_original.py` (Robinson's scheme) because the TEGMC file could not be found at a stable address.
* **`user.db`**: `service_list`, `list_item`, `recent_passage`, `note` and `highlight`, as in the brief.

Every source passes an automatic licence check before it is used; see [docs/data-licences.md](docs/data-licences.md). The About screen lists them.

## Acceptance status (brief section 10)

| # | Task | How it is verified |
|---|---|---|
| 1 | Project and silence | The manifest has no VIBRATE or network-state permission; INTERNET is declared only for the opt-in update check and the optional downloads, both on a tap. `check_silence.sh` runs before every build and fails it on any audio, vibration, haptic or sound-effect API, on those permissions (including in merged manifests), on INTERNET from any other source, and on network code outside the reviewed files of `update/` (the check, the in-app installer and the pack download). Compose haptics are replaced by a no-op. |
| 2 | Text pipeline | `DataAcceptanceTest.task2_textPipeline`: Jaona 3:16, Salamo 1, 66 books, every translation |
| 3 | Parser | `ReferenceParserTest` (15 tests) |
| 4–9 | Reader, list strip, Add (4 taps), Browse and Return to the list passage, persistence, five-verse dry run | `UiAcceptanceTest.serviceDryRun` |
| 10 | Chapter in 3 taps (title › book › chapter), History, search (`masina` → `masìna`) | `UiAcceptanceTest.menuNotesHighlights`, `DataAcceptanceTest.task10_searchIgnoresAccents` |
| 11 | Notes and highlights survive restart; tapping an entry opens it | `UiAcceptanceTest.menuNotesHighlights` |
| 12 | Backup and restore reproduce data exactly | `DataAcceptanceTest.task12_backupRoundTrip` |
| 13 | Study pipeline: 2 Tim 2:25 → *acknowledging* = G1922 ἐπίγνωσις; gap report | `DataAcceptanceTest.task13_studyData`, [docs/reports/lexicon_gaps.md](docs/reports/lexicon_gaps.md) |
| — | Modes and Tradition: Church mode is silent; Catholic/Protestant under Settings › Bible | `UiAcceptanceTest.churchModeIsSilent`, `UiAcceptanceTest.traditionInBibleSettings` |
| 14 | α panel, entry, Found N verses → Malagasy text | `UiAcceptanceTest.studyPanel` |
| — | Malagasy interface by default; switch, live change, kept after restart | `FreshInstallTest`, `UiAcceptanceTest.malagasyInterface` |
| — | Default Bible in one tap; each text's own chapter numbering (KJV Malachi 4) | `UiAcceptanceTest.defaultBibleAndOwnChapterNumbering` |
| — | Optional downloads: only Malagasy 1865 in the release APK; nothing downloads without a tap; checksum, network, space and cancel failures; migration from 1.11.0; remove | `PacksTest`, `DownloadsTest` |
| 15 | Offline, dark mode, size report | Works offline; network only on the user's tap; [docs/size-report.md](docs/size-report.md) |

**Not verified here:** no Android emulator could run in the build environment (no hardware virtualisation). The UI scenarios run under Robolectric on the JVM, not on a phone, and touch-target size and low-end-device performance still need a check on a real device.

## Decisions taken (the user can revisit them)

* **Browsing to add stays open after Add to list** (Church mode, *Books* tab), so several passages can be added in a row.
* **Add panel also stays open after Add**, showing "Added: …", so several verses can be captured in a row.
* **Swipe while away from the list.** When the reader is away from the current list item, the first swipe returns to it instead of skipping an item.
* **Selecting text.** Tapping a verse (text or number) selects it; adjacent verses merge. "Select words" picks a character range inside one verse. In Study mode the verse number opens the study panel instead.
* **Interface language.** Malagasy by default; French, English or "same as the phone" in Settings → *Fiteny ampiasaina*, applied immediately and remembered; few phones offer Malagasy as a system language, so the choice lives in the app. The Malagasy wording (`res/values-mg/strings.xml`) is a draft to be reviewed by a native speaker; for example *History* is *Novakiana* to avoid a clash with the book *Tantara*.
* **Corrections to the 1865 transcription.** Every digital copy of Malagasy 1865 comes from one transcription. The build removes its accent on *masina* (holy), keeping *masìna* only in the polite *masìna ianao* (please), and restores verses cut off mid-sentence from `tools/mg1865_corrections.tsv`; it stops when a new cut verse appears. Judges 11:27 and Hosea 10:5 are still cut, waiting for their printed wording. See [docs/reports/mg1865-corrections.md](docs/reports/mg1865-corrections.md).
* **Psalm numbering (kept, as decided by the user).** Malagasy 1865 numbers psalm titles as verse 1, so Salamo 3 has 9 verses and Salamo 3:2 is KJV Psalm 3:1. The study panel maps this automatically.
* **Default Bible vs. the text being read.** The default Bible is what the app opens with. Switching text from the title menu lasts until the app is closed; ☆/★ in that menu (or Settings) changes the default in one tap.
* **Reading in other texts.** The service list and notes use Malagasy 1865 verse numbers. Each text keeps its own chapter and verse numbering when read (for example Malachi has 4 chapters in the KJV, Segond and BSB, 3 in Malagasy 1865 and néo-Crampon). A chapter that exists only in another text's numbering can be opened but not added to the list. Character-level highlights apply to the Malagasy text only.
* **Abbreviations** come from your examples, the Malagasy Bible dictionary's list and the 1865 source file (see [docs/abbreviations-review.md](docs/abbreviations-review.md)). *Mpit* is Mpitoriteny and *Mpits* Mpitsara; *Fil* is ambiguous (Filipiana or Filemona), so the app asks. Any unambiguous beginning of a book name also works (*Ohab*, *Asa*, *Filip*…).
* **néo-Crampon Libre** (CC BY-SA 4.0) is a Catholic translation: its deuterocanonical books and the Greek additions to Esther and Daniel are left out to match the 66-book canon, and it writes the divine name *Yahweh*. Attribution is on the About screen; the build re-checks both CC BY-SA licence texts on the publisher's pages.
* **Lexicon sources.** Base: the public-domain CrossWire Strong's dictionaries. On top: the Open Scriptures dictionaries (CC-BY-SA, approved by the user), which add Hebrew-script lemmas (אֱלֹהִים) and the 31 Greek entries missing from the base. Every tagged Strong's number now has an entry. The attribution is shown on the About screen; the build checks that the source still states CC-BY-SA. `--no-openscriptures` builds with public-domain data only.
* **Part of speech.** Strong's dictionaries have no part-of-speech field. It is filled only where Strong's own wording states it (about 13% of entries), never guessed.
* **Licence note.** Because part of the lexicon is CC-BY-SA, a redistributed adaptation of that lexicon data must keep the same licence and attribution. This concerns the data only, not the app's code or the public-domain Bible texts.

## Open points for the user

1. **Abbreviations still from the 1865 source file only** (status *source-text* in [docs/abbreviations-review.md](docs/abbreviations-review.md)) are consistent with common usage but not confirmed from a published list.
2. **Malagasy interface wording**: please review `app/src/main/res/values-mg/strings.xml` (for example *Baiboly fampiasa matetika* for "default Bible").
3. **Verse numbering.** 85 chapters differed between the Malagasy text and the KJV with no evidence-based mapping. 63 of them are now numbered by the Hebrew verse numbers through STEPBible's TVTMS (Exodus 7:26 is 8:1), accepted only where the KJV chapters they land in come out complete; 22 remain, and the study panel shows a warning there. See [docs/reports/verse_map.md](docs/reports/verse_map.md).
