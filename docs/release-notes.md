## Baiboly 1.17.1

**Install:** update from Settings › Updates › *Download and install*, or download the APK below. Your lists, notes, highlights, settings and downloaded Bibles are kept. The Malagasy 1865 text inside the app is replaced on update; the optional downloads stay those of *data-16*.

* **Malagasy 1865: *masina* without the wrong accent.** Every digital copy of the 1865 Bible writes *masìna* everywhere. *Masina* (holy) now has no accent: *Soratra Masina*, *Fanahy Masina*, *Aoka ho masina ianareo* (931 words in 819 verses). The accent stays only in the polite *Masìna ianao* (please), in 122 verses.
* **Three verses are whole again.** Jaona 1:15, Mpitsara 11:27 and Hosea 10:5 were cut off mid-sentence in the digital 1865 text. Their endings were checked against a printed Bible and the *Baiboly Protestanta Malagasy*. The list of corrections is in *docs/reports/mg1865-corrections.md*.

## Baiboly 1.17.0

**Install:** update from Settings › Updates › *Download and install*, or download the APK below. Your lists, notes, highlights, settings and downloaded Bibles are kept (the lists and history database gains one field in an automatic update). No data change: the optional downloads stay those of *data-16*.

* **Passages across chapters.** One list item can run over a chapter boundary: *Isa 8: 23-9: 6*, or whole chapters, *Mat 5-7*. It opens as one text, the shading continues into the next chapter, and notes, links and the sermon note's passages line understand it.
* **Show only the passage** is now one tap in the list's ⋮ menu (it was in Settings › Page layout): just the verses, with no chapter around them.
* **Church mode, more room.** The bottom previous/next passage row and the floating chapter buttons are gone; the list strip and a sideways swipe move between passages.
* **Add verses.** A slip downwards while scrolling the book row no longer closes the panel. The Old and New Testament are shown apart, in their own theme colours (also in Books).

## Baiboly 1.16.0

**Install:** update from Settings › Updates › *Download and install*, or download the APK below. Your lists, notes, highlights, settings and downloaded Bibles are kept. **Data change:** the optional downloads are now those of *data-16*. The Find a passage download grows to about **78 MB** (it now holds a meaning model); phones keep using what they have and are offered an *Update* in Settings › Bible › Downloads.

* **Find a passage understands your own words.** A small multilingual meaning model (multilingual-e5-small, MIT) now reads English and French descriptions on the phone, with no network: a story told the way you remember it meets the Bible's wording. *That guy whose hair got stuck on a tree*, *a man thrown to the lions overnight who came out without a scratch*, *Un homme jeté aux lions pour la nuit*: the right passage comes up although the text uses other words.
* **French descriptions work.** They are read by meaning and matched to the words of a French Bible on the phone, whichever Bible you are reading; before, their words were compared with the Bible being read (Malagasy, for instance), which could not work.
* **The dictionaries help.** Some 32,000 descriptions of passages from Easton's and Nave's dictionaries (already in the app) point to the passages they describe: *a kid kills a giant with a rock* now brings David and Goliath into the suggestions (3rd in French, 10th in English), though the text says *champion* and never *kid*.
* **Clearer order.** Results that no kind of evidence supports (*Related passage*) come after the others.
* Measured on draft test queries (written by the developer, not yet verified by a Bible reader): English, right passage first 80% of the time (was 69%), in the first three 90% (was 86%); stories retold in everyday English, first 65% of the time (was 55%), in the first three 85% (was 70%), in the first ten 100%; French retellings in the first three 75% (was 35%). A *Direct match* was right 88% of the time in English and in French, and sayings that are not in the Bible (*God helps those who help themselves*) are never offered as one. Malagasy descriptions are unchanged: they are searched by the words of the Malagasy Bible, so use its words (*nananika aviavy*).
* The model runs in plain Kotlin (no native library: the app's size does not change): about 0.1-0.2 s per search on a computer, likely a few times more on a modest phone.

## Baiboly 1.15.1

**Install:** update from Settings › Updates › *Download and install*, or download the APK below. Your lists, notes, highlights, settings and downloaded Bibles are kept. **Data change:** the optional downloads are now those of *data-15* (the Find a passage index gains the section headings); phones keep reading what they have and are offered an *Update* in Settings › Bible › Downloads, which can wait. Find a passage uses the section headings once its index is updated.

* **Find a passage knows the names of passages.** *The prodigal son*, *the good Samaritan*, *the Sermon on the Mount*: the Bible's text never says these, so they could come up behind genealogies full of "son". The index now holds the section headings of the Berean Standard Bible (public domain), and a description that names a section finds it first.
* **Everyday words meet the Bible's.** A story retold in your own words (*that guy whose hair got stuck on a tree*) now finds Absalom, though the text says *his head got caught in the oak*: *tree* also looks for oak and terebinth, *stuck* for caught, *balcony* for window, and so on. Small words (*her*, *got*, *down*) no longer count as words in common.
* **"In the Old Testament" / "in the New Testament"** (also *Ancien* / *Nouveau Testament*, *Testamenta Taloha* / *Vaovao*) keeps the search to those books.
* Measured on 147 draft English queries: the right passage first 69% of the time (was 67%), in the first three 86% (was 83%).

## Baiboly 1.15.0

**Install:** update from Settings › Updates › *Download and install*, or download the APK below. Your lists, notes, highlights, settings and downloaded Bibles are kept. No data change: the optional downloads stay those of *data-14*.

* **Find a passage: English descriptions over a Malagasy or French Bible.** An English description was matched word for word against the Malagasy text itself, so *the man who climbed a tree to see Jesus* put Jeremiah 44 first (English *to* is the Malagasy *tò*) above Zacchaeus. The words of an English description are now matched in an English Bible on the phone (the BSB first), with the meaning search, and the passages found are shown in the Bible chosen, its verse numbering matched (Psalms, Malachi…). *Words in common* names the English Bible when it is not the one shown. Without an English Bible on the phone, the words are matched in the KJV's tagged English words, which are always there. On the 147 draft English queries: right passage in the first three 83% with the BSB, 80% with the KJV tagging, 76% by meaning alone.
* **Find a passage: one question to narrow it down.** When the first results mix kinds of passage, a card asks *what kind of passage was it?* (a story or event, a teaching or instruction, a poem, prayer or prophecy, or not sure). The answer only puts passages of that kind first; nothing is hidden, and the kind is guessed from the book, so a wrong guess costs one tap.

## Baiboly 1.14.0

**Install:** update from Settings › Updates › *Download and install*, or download the APK below. Your lists, notes, highlights, settings and downloaded Bibles are kept. **Data change:** the optional downloads are now those of *data-14* (the new Find a passage index); phones keep reading the Bibles they have and are offered an *Update* in Settings › Bible › Downloads, which can wait.

* **Find a passage** (Settings › Reading aids, off by default; switching it on asks to download about 17 MB). On the Search page, *Find a passage* takes a description of something you half-remember (*the man who climbed a tree to see Jesus*, *where Paul says he does what he does not want*) and suggests where to look. Each result is marked *Direct match* (meaning and words agree), *Possible match* (one agrees) or *Related passage* (shares a theme), shows the Bible's own text from the Bible you choose, says why it matched, and opens the passage or its whole chapter. There are no percentages: the tiers come from how often each kind of evidence was right on a set of test queries.
  * Descriptions in English are searched by meaning (a small static embedding model, potion-base-8M, MIT, about 7 MB inside the download) and by words; other languages are searched by words in the Bible being read, with a note saying so. Nothing leaves the phone and nothing runs in the background.
  * The index holds only passage references and numbers, never Bible text; the model proposes where to look, the Bible says what is there. Not found in the Bible, not offered as a direct match: *God helps those who help themselves* is a test case.
  * Measured on 147 draft English queries (written by the developer, not yet verified by a Bible reader): the right passage is in the first three results 83% of the time. Treat that as indicative.
* **Malagasy:** the benediction part of a sermon note is *Tso-drano*.
* Tools for the work are in `tools/finder` (index builder, benchmark) and `tools/finder_eval` (evaluation queries); see docs/finder-benchmark.md.

## Baiboly 1.13.0

**Install:** update from Settings › Updates › *Download and install*, or download the APK below. Your lists, notes, highlights, settings and downloaded Bibles are kept. No data change: the optional downloads stay those of *data-13*.

* **"Back to my place" button removed.** The floating button repeated the service strip's current passage; the strip, and the first swipe away from a passage, still bring you back.
* **Settings › Page layout › Show only the passage.** Off (default): a passage opened from the list, a search or a link is shaded within its chapter. On: only its verses are on the page, with a *Read the whole chapter* link under them.
* **Sermon notes in parts.** A service has many parts: under the tools bar, *Parts of the service* adds a titled section (Praise, Children's time, Prayer, Bible reading, Offering, Communion, Sermon, Benediction, or a part of your own). The reading and the sermon go straight on to the passage(s) they use, and every part can cite as many passages as it needs (*Jao 3: 16; Rom 8: 28-30*). On an empty note, *Order of service* lays out all the usual parts. Parts are ordinary `##` sections, so preview and export (Markdown, text, HTML, Word, PDF) already handle them; existing notes are unchanged.

## Baiboly 1.12.2

**Install:** update from Settings › Updates › *Download and install*, or download the APK below. Your lists, notes, highlights, settings and downloaded Bibles are kept. No data change: the optional downloads stay those of *data-13*.

* **Fix: the sermon note's text field disappeared while typing.** With the keyboard open, the title, details, tools and writing area were squeezed into the space left above the keyboard, and the writing area shrank to nothing. The editor (sermon note and study) now scrolls as a whole and the writing area keeps a minimum height, so you always see what you type.

## Baiboly 1.12.1

**Install:** update from Settings › Updates › *Download and install*, or download the APK below. Your lists, notes, highlights, settings and downloaded Bibles are kept. No data change: the optional downloads stay those of *data-13*.

* **New app icon** from the project's logo: an open Bible with page edges and a cross between its pages, on navy. The themed (monochrome) icon on Android 13+ and the reading-aloud status-bar icon use the same shape.
* **Bibles in order:** every list of Bibles (translation menu, Settings › Bible and Downloads, Quick look, search, the Study panel) is grouped by language (Malagasy, French, English) and runs from the oldest to the most recent: e.g. KJV 1611, Douay-Rheims 1899, BBE 1949, WEB 2000, BSB 2018, LSV 2020. The Quick look's Bible choice has a heading per language.
* **Smooth timeline:** the chart no longer lags while scrolling or zooming (each label's text is laid out once instead of on every frame, and the labels are ranked once). A quick swipe now carries on and slows down, as lists do; a touch stops it without opening an event.
* **Church history outside the Bible** (Timeline, switch *Church history (outside the Bible)*, off by default, for advanced study). The former *Go deeper: to today* now also covers the time between the Testaments and the apostolic age, with what Scripture does not tell:
  * Alexander takes Judea (332 BC), the Septuagint (about 250 BC), the Maccabean revolt (167 BC) and the rededication of the temple (164 BC);
  * Pompey takes Jerusalem (63 BC), Herod takes it (37 BC) and begins rebuilding the temple (about 20 BC);
  * the martyrdom of James (AD 62, Josephus), the fire of Rome and Nero's persecution (64), the Jewish revolt (66), Peter and Paul martyred (about 67, tradition), the fall of Jerusalem and the temple (70), Masada (about 73), Clement's letter (about 96), the death of John (about 100, tradition);
  * then, as before, the Fathers, the councils, the Reformation, missions and Madagascar to today.

  On the chart the two never mix: the Bible's events stay on the right of the axis, and those outside the Bible move to its left, under the headings *Outside the Bible* and *In the Bible*. Outside-the-Bible events are hollow rings, outlined bars and muted italic labels. In the list and on their page they are marked *Outside the Bible*. Malagasy titles of the new events fall back to French until translated.
* Everything in 1.12.0 below (a much smaller app, optional downloads).

## Baiboly 1.12.0

**Install:** update from Settings › Updates › *Download and install*, or download the APK below. Your lists, notes, highlights and settings are kept, and so is every Bible you had already opened.

* **A much smaller app: 21 MB instead of 118 MB.** Updates now download quickly. The app carries Malagasy 1865, the study data (Strong's tagging, verse matching), the library (cross-references, dictionaries, map, people, timeline, confessions) and the fonts.
* **Optional downloads.** The other Bibles (3.9–5.5 MB each), the Hebrew and Greek text (14.4 MB) and the four commentaries (1.5–13.6 MB) are downloaded only when you choose them:
  * in the translation menu, where they are marked ⤓ with their size;
  * in Settings › Bible › Downloads;
  * from the Study panel.
  Each download asks first, shows its size, comes from this project's GitHub page over HTTPS (release *data-13*), and is checked against a SHA-256 built into the app. A file that fails the check is refused.
* **Kept from before.** Bibles and data you had already opened in an earlier version stay on the phone and work without a download. A Bible you had never opened has to be downloaded once.
* **Not downloaded yet?** Wherever such a Bible is chosen (default Bible, Quick look, search, the Study panel), the app reads Malagasy 1865 meanwhile, keeps your choice and offers the download. The Tradition setting still decides which Bibles are offered.
* **Remove** a Bible or commentary in Settings › Bible › Downloads to free space. Notes, highlights, lists and history do not depend on a translation and are kept.
* **Privacy.** The internet is used only on your tap: for updates and for the downloads you choose. Nothing about you or your reading is sent.
* The Malagasy and French wording of the new labels is a draft to review.

## Baiboly 1.11.0

**Install:** update from Settings › Updates › *Download and install*, or download the APK below. Your lists, notes, highlights and settings are kept. No data change.

* **Settings regrouped:** six short pages in three sections (*Look*: Appearance, Text, Page layout; *Bible and reading*: Bible with Tradition, Reading aids with reading aloud and quick look; *The app*: Updates). Each row shows what it is set to; Advanced is gone. Pages slide in from the side and a setting's choices unfold under its row in the theme's own form.
* **Notes in a panel:** verse notes and the Church sermon note come up from the foot of the screen and rest at half height (passage still in view and scrollable) or full height; drag the grip, tap it or use the arrows; swipe down, the arrow or Back puts it away.
* **Screen use:** the chapter buttons fade away while the text is dragged (swiping sideways still turns the chapter); Glass loses its bottom chapter bar; Church mode's add-passage button moves to the list strip and the previous / next passage row is slimmer, absent until there is a list.
* **Smoother:** pages slide or fade instead of swapping at once; Navy's menu unfolds smoothly; pop-up menus follow the theme.
* **Fix:** the shading of the passage opened from a search or link (not a saved highlight) goes away on a tap or a scroll.
* The Malagasy and French wording of the new labels is a draft to review.

## Baiboly 1.10.1

**Install:** update from Settings › Advanced › Updates › *Download and install*, or download the APK below. Your lists, notes, highlights and settings are kept. No data change.

* **Selecting verses:** four actions stay in view (Study, Copy, Note, Highlight; in Church, *To list* takes the fourth place and Highlight moves under *More*). The others (References, Listen, Words) are under **More**, so nothing scrolls out of the screen. All five themes.
* **Modern theme:** previous and next chapter flank the page switcher in a slimmer bottom bar, instead of floating over the text.
* **Glass theme:** the bottom bar no longer repeats the chapter name shown in the header; two wide Previous / Next buttons.
* **Appearance › Text formatting:** each setting is a label with a segmented control, all the same width; margins show a drawn page (narrow, normal, wide).
* **New app icon:** an open book with a cross between its pages (the cross is the gap), navy and cream; also a themed (monochrome) icon on Android 13+. The reading-aloud status-bar icon uses the same mark.
* The Malagasy and French wording of the new labels is a draft to review.

## Baiboly 1.10.0

**Install:** update from Settings › Advanced › Updates › *Download and install*, or download the APK below. Your lists, notes, highlights and settings are kept.

* **Hebrew and Greek text** (Study panel, any mode): each verse's original words one by one: Old Testament from the Leningrad codex, New Testament from the Nestlé-Aland text with the Textus Receptus words faded. Each word has its transliteration, gloss, Strong's number and parsing in plain words.
* **Word entries:** Strong's, then a fuller definition (abridged Brown-Driver-Briggs for Hebrew, Abbott-Smith and others for Greek, in English), and *Found N verses* by the Hebrew or Greek word itself.
* **Verse numbering:** 63 of the 85 chapters that had a numbering warning are now matched by the Hebrew verse numbers (Exodus 7:26 is 8:1 in English Bibles); 22 keep the warning.
* **Matthew Henry's Complete Commentary** (Study panel, *Commentary* tab) beside the Concise one: 4,249 notes on the whole Bible. Henry wrote to the end of Acts; Romans to Revelation were completed after his death in 1714 by other ministers.
* **Book introductions** (Study panel, *Introduction* tab): for each of the 66 books, the author and date, the setting and readers, an outline, and its message in Christ, from a Reformed standpoint; where Reformed Christians differ (the date of the Exodus, Daniel's seventy weeks, the millennium) the text says so. In English only.
* **The storyline of Scripture:** under each introduction, ten stages of the one covenant of grace, from creation to the new creation, citing the Westminster Confession and the Heidelberg Catechism; the stage of the book you are in opens.
* **Data:** about 14 MB more in the APK for the Hebrew and Greek data, and about 15 MB for the complete Henry; the Hebrew and Greek data is unpacked on the phone only when the Study panel is first opened. Sources: STEPBible-Data, Tyndale House, Cambridge (CC BY 4.0), credited on the About screen. The Malagasy and French wording of the new labels is a draft to review.

## Baiboly 1.9.0

**Install:** update from Settings › Advanced › Updates › *Download and install*, or download the APK below. Your lists, notes, highlights and settings are kept (a new table for sermon notes and studies is added to your data; nothing is removed).

* **Continuous reading** (default): the text runs on from one chapter to the next as you scroll; the chapter at the top of the screen is the one being read (title, selection, notes). *Settings › Appearance › Text formatting › Continuous reading* turns it off.
* **Sermon notes** (Church mode): the *Notes* tab, or the note button on the service page, opens the day's note with the date and the passages of the service list already filled in (both can be changed). A short bar: title, section, point, bold, italic, Bible verse, person of the Bible.
* **Studies** (Study mode; *Library › My notes* in every mode): the same, plus subsections, numbered points, quotations, the words of a verse quoted with its reference, events of the Bible, separators, an outline whose sections move up and down with what they contain, templates (observe · interpret · apply, sermon outline, word study, person of the Bible) and a word count.
  * Links tie a part of a note to a verse, a person or an event; in *Read* view a tap opens it. The Study panel of a passage lists, under *My notes*, the notes that cite it.
  * **Export:** share as text, or save as Markdown, plain text, HTML, Word (.docx) or PDF. Notes are part of the backup.
* **Commentaries** (Study panel, *Commentary* tab): John Calvin's commentaries (Calvin Translation Society), the Geneva Bible notes (1599) and Matthew Henry's Concise Commentary, in English, public domain (CrossWire). With the Catholic tradition chosen they are marked as Reformed.
* **Timeline:**
  * *Go deeper: to today* carries the chart and the list on from the Church Fathers through the councils, the Middle Ages, the Reformation and the Puritans to missions and today: about 150 events and lives, with the church in Madagascar (the LMS missionaries of 1818, the Malagasy Bible of 1835, Rasalama, 1869, FJKM, FFKM). Each is marked with its tradition where it belongs to one. Malagasy titles are given for Madagascar's events; the others show in French.
  * The list is grouped by era, each folded to one line with its dates and count; a tap unfolds it, a search opens them all.
  * The chart no longer draws its bars over the buttons above it.
* **Text formatting** in one group of *Appearance*, with its current values on one line: verse layout, continuous reading, alignment (left / justified, with the usual icons), word breaks, paragraphs, margins and line spacing. It used to be split between Appearance and Advanced.
* **Folding sections** (▾) on a person's page (father line, family, events, verses), in Confessions (each family, the councils) and in *Advanced* (tradition, quick look, updates).
* **New theme, Navy:** a white page, a centred title, two round chapter buttons and a navy side menu (☰): search, the books (a testament unfolds its books, a book its chapters), your notes, highlights and history first; the mode's tools next; Settings, Backup and About last.
* **Book abbreviations follow the Bible you read:** *Jao* (Malagasy), *Jn* (French), *John* (English), in the book grids and references. The keypad accepts French and English abbreviations too (*Jn 3:16*, *1 Co 13:4*).
* **Units both ways:** *Other way* converts from metres, kilograms or litres to the units of the Bible; each row also reads the other way round where that is clearer (*1 reed = 7 cubits*).
* **Highlights:** the same colour on text already highlighted in it takes the highlight off, for one verse as for several; another colour replaces it.

## Baiboly 1.8.0

**Install:** update from Settings › Advanced › Updates › *Download and install*, or download the APK below. Your lists, notes, highlights and settings are kept.

* **Books:** under the Old and New Testament tabs, the books are one list grouped into sections (Books of Moses, History, Poetry and wisdom, Major prophets, Minor prophets; Gospels and Acts, Letters of Paul, Other letters, Revelation), opening at the book you are reading. The two-column grid under two tabs read as "Old Testament on the left, New on the right".
* **Units:** the list is headed "1 cubit =" and each row gives the same amount in its unit, the number beside the unit's name; a unit's own facts start with "1" ("1 = 6 …", "1 ≈ 44.4 cm"). Length, weight, dry and liquid measures, money and time are tabs.
* **Settings › Appearance:** a sample of the text with its size slider at the top, then one row per setting (Bible typeface, titles, line spacing, verses, interface size) showing its current value; a tap opens a short menu. It used to show every choice as a row of buttons.
* **Quick look, Automatic Bible:** the passage in the app's language if it differs from the Bible being read, else in the phone's language, else Malagasy (French when reading Malagasy). A Bible chosen in Settings still comes first.

## Baiboly 1.7.0

**Install:** update from Settings › Advanced › Updates › *Download and install*, or download the APK below. Your lists, notes, highlights and settings are kept.

* **Quick look:** select a verse or a passage and a small card appears above the actions: the passage in another Bible (one in the interface language, or the one you choose; never the one you are reading) and the units it names, converted. Settings › Advanced › *Quick look* chooses what it shows: another Bible, units, people and events, places, the articles of your confessions that cite it. A tap opens the full Study panel there.
* **Timeline as a chart to scale** (Dictionary page, *Timeline*), from Creation (4004 BC) to the early church, after F. N. Jones's chronology:
  * twelve eras shade the background, their names kept at the top while they last;
  * lifetimes, reigns, judgeships and other periods are bars side by side, so overlaps show (Noah's life overlaps Abraham's; the kings of Israel and Judah reign in parallel);
  * other events are dots on the axis; labels appear as you zoom (pinch or double-tap), the most-told first, never overlapping;
  * *This chapter* picks out the events of the chapter you are reading; an era chip frames that era; a tap opens the event. *List* keeps the searchable list.
* **Confessions and councils:**
  * Catholic documents (the Canons and Decrees of Trent, the Profession of the Tridentine Faith, *Ineffabilis Deus*, the Vatican Council's decrees) and the Longer Catechism of the Orthodox Church, all 610 questions, with the Definition of Chalcedon: English of Philip Schaff, *The Creeds of Christendom* (1877), with their Scripture references as proof texts.
  * The seven ecumenical councils, Trent and the Vatican Council join Dort, Westminster and Savoy, each with what it decided and the traditions that receive it (Nicaea II: the Orthodox and Catholic Churches).
  * Your tradition (Settings › Advanced) shows its own documents and councils first; *Go deeper* the others, each marked, and only when there are some.
* **Settings** open in groups (Appearance, Default Bible, Reading aloud, Backup, About, Advanced), each on its own page, in every theme, with the theme and language at the top. *Interface size* no longer runs to the screen edges.
* **Map:** *Regions* can be found by name, listed A–Z with letter headings or by most named, and narrowed to lands and peoples, mountains and valleys, or seas, rivers and islands.
* **References in the interface language:** *John 3:16* in English, *Jn 3:16* in French, *Jao 3: 16* in Malagasy. Acts is *Asa* in Malagasy (*Asan* still works when typing).
* **Units:** metric only (mm, cm, m, km; mg, g, kg; mL, L). Wages are also given as a length of work: a talent, 6,000 days' wages, is about 19 years and 2 months of work at six days a week (Ex 20:9).
* **People:** God is no longer shown as a parent (Luke 3:38 calls Adam "the son of God" by creation, Gen 2:7); Joseph is the legal father of Jesus (Luke 3:23), and a note gives the virgin birth (Matt 1:18–25).
* **Fixes:** even left and right margins on Android 15 (justified text no longer carries letter spacing); an empty list in use is no longer shown under *Lists*, where Delete could not remove it.

## Baiboly 1.6.0

**Install:** download the APK below and open it on the phone, or update from Settings › Advanced › Updates › *Download and install*. Your lists, notes, highlights and settings are kept.

* **People of the Bible** (Study mode, Dictionary page, *People*): 3,068 people with their father, mother, spouses, brothers and sisters and children, the father line upwards, the events they take part in and every verse that names them. Biblical genealogies can skip generations, and the page says so. Names are in English (KJV). Data: Theographic Bible Metadata, CC BY-SA 4.0.
* **Timeline** (*Timeline*): 501 events from Creation to Acts. Dates follow F. N. Jones, *The Chronology of the Old Testament*; where Ussher's year (in the margin of the Treasury of Scripture Knowledge) differs, it is shown too. Each date is labelled as a reconstruction: Scripture gives ages and reigns, not dates.
* **Confessions** (*Confessions*): the Apostles', Nicene and Athanasian Creeds; the Belgic Confession, Heidelberg Catechism and Canons of Dort; the Westminster Confession, Larger and Shorter Catechisms; the French Confession, the Savoy Declaration and the 1689 Baptist Confession.
  * Historic English texts, in the public domain, with their proof texts (a tap opens the verse), cited as `WCF 1.2` or `HC Q&A 23`.
  * The councils and assemblies that issued them: Constantinople (381), Dort, Westminster, Savoy.
  * The **Tradition** setting decides what is shown: *Protestant* shows the creeds and the Reformed documents; *Catholic* shows the creeds, and the Reformed documents only under *Go deeper: other traditions*, each marked as such.
  * Not included yet: Catholic and Orthodox documents, other Reformed texts known only in modern translations under copyright (Second Helvetic Confession, Chalcedonian Definition), and Malagasy or French texts (none with a free licence was found).
* **Study a passage** adds *People and events* and *Confessions*: the articles and answers that cite the passage.
* **Back to my place, in Study mode,** now appears only just after a jump (a cross-reference, a search result, *Found N verses*) and goes once you read on (Books, previous or next chapter). It used to stay on every page whenever the service list had a current passage. Church mode is unchanged: the button shows whenever you are away from the list passage.
* **Saved lists:** *Delete* now really removes the list (deleting the list in use opens your most recent other list instead of putting an empty list of the same name in its place), and *New list* no longer adds a second empty list.

## Baiboly 1.5.0

**Install:** download the APK below and open it on the phone (allow installing from this source when asked).
Updates install over the app and keep your lists, notes, highlights and settings. From this version on, the app installs its own updates.

* **Study a passage, in every mode:** select verses, then *Study* (first on the selection bar). One panel, its tabs shown only when they have something for the passage:
  * *Translations*: the passage in every Bible offered, verse numbers matched between the Malagasy and the other texts; a tap reads it there.
  * *Original words* (א / α): the Hebrew or Greek words with their lexicon entries and *Found N verses*; a chip per verse when several are selected.
  * *Cross-references*; *Places* named, opened on the map; *Units* named (cubits, shekels, talents…), opened in the converter; *Dictionary*: Easton, Nave and Martin entries named by words of the passage, readable in place.
  * In Study mode a tap on a verse number still opens the same panel, on the original words.
* **More on the screen:** a *Compact* interface size (default; Settings › Appearance › Interface size) makes bars, buttons and lists smaller without changing the Bible text; narrower margins around the text and the verse numbers; text down to 10 (was 14); the selection actions on one row.
* **The screen stays on** while Baiboly is open (Settings › Appearance › Keep the screen on; on by default, always in Church mode).
* **Updates inside the app:** Settings › Advanced › Updates › *Download and install*.
  * The new version is downloaded in the app (with a progress bar and *Cancel*), checked against the SHA-256 published with the release, and handed to Android's installer, which asks you to confirm. Nothing opens in the browser.
  * The first time, Android asks you to allow Baiboly to install updates (*Allow from this source*); the app opens that page and continues when you come back.
  * The "new version" notification now opens these settings.
  * Still only on your tap, and nothing about you or your reading is sent. Updating *to* 1.5.0 is done the old way, from this page; the in-app update works from 1.5.0 to later versions.
* **The map fills the screen.** The controls float over it; *Show the bars* brings back the top and bottom bars. Zoom with + and −, a pinch or a double tap; *Fit the map* frames what is shown.
* **Search a place** by name (accents ignored), on the map's search field.
* **Regions drawn whole:** 192 kingdoms, peoples, provinces and natural regions outlined by OpenBible.info (CC BY 4.0): Edom, Moab, Ammon, Philistia, Galilee, Samaria, Judea, the Decapolis, Assyria, Egypt, Macedonia, Galatia, Asia…
  * Where the extent is uncertain, the region is shaded in bands: darker where it surely was, lighter towards an uncertain edge.
  * Tap inside a region, tap its name, or choose it under *Regions* (those of the chosen period). *Layers › Region outlines* draws them all faintly.
* **Routes:**
  * *Journeys*: 15 journeys of the Bible through the stops the text names, in order, with the reference of the account: Abraham, Jacob, Joseph, the Exodus (traditional route), the entry into Canaan, Elijah, the childhood of Jesus, his last journey to Jerusalem, Emmaus, Philip, Saul to Damascus, Paul's three journeys and the voyage to Rome. The line joins the stops; it is not the exact way taken.
  * *From… to…*: the way between any two places on the ancient roads (Roman roads and the Old Testament highways), with its length and the days on foot at about 30 km a day; a straight line when no road joins them (by sea). *Route from here* and *To here* on any place.
* **Units** (Study mode, Dictionary page, *Units*): length, weight, dry and liquid measures, money and time.
  * Type an amount, tap a unit: every other unit of the same kind and today's measure (metres, grams, litres; also feet, pounds and gallons in English). Money is also given in days' wages (a denarius a day, Mt 20:2).
  * Each unit has its name in the Malagasy 1865, Segond 1910 and King James texts, its Hebrew or Greek word, and the verse where it appears.
  * Relations stated by the text are marked "=" (20 gerahs = 1 shekel, Ex 30:13; 10 ephahs = 1 homer, Ezek 45:11…). Modern values are the usual estimates and are approximate.
  * The hours of the day (from sunrise) and the four watches of the night.
* **Also since 1.4.0** (from 1.4.1): the button that closes *What's new* reads *Close*; Settings no longer repeats the *Mode* choice (use the badge at the top left).
