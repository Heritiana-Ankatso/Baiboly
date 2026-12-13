# Malagasy 1865: comparison with online copies

Status: **partial**. No text in the app was changed. Corrections need a third witness that this session could not reach (see *Limits*).

## Sources compared

| Role | Source | Result |
|---|---|---|
| Base (app text) | CrossWire SWORD module Mg1865 (2021 rebuild), via `tools/build_data.py` `load_mg1865` | 31,163 verses |
| Comparison 1 | nybaiboly.net, *Bible franco-malgache* (the module's stated TextSource; bilingual French/Malagasy transcription) | 66 book pages fetched |
| Checked, unusable | bible.com (YouVersion) MG1865 | Pages load, but the fetch tool would not return verse text |
| Checked, unusable | Internet Archive `MLGOLD_DBS_HS` (HathiTrust scan, 1,220 pp.) | Text layer too sparse for automated comparison; usable only for visual checks of single pages |
| Checked, unusable | dailyverses.net, bibleministriesresourcecenter.com, stjohnschurchgolcar.org, truechristian.church, Bible Gateway | Single-verse pages, error pages, Cloudflare, or no static verse text |
| Excluded | CrossWire Mal1910 | Malayalam Bible, not relevant |
| Excluded | eBible.org `mg*` codes | Modern or minority-language texts, not the 1865 edition |

## Method

1. Verses loaded with the app's own loader, so numbering follows the app's German versification (Psalm titles count as verse 1).
2. nybaiboly pages parsed into (chapter, verse, Malagasy line). The French line of each pair is ignored by choosing, for each app verse, the most similar candidate with the same number.
3. Psalms: each psalm was aligned with offset 0 or 1 (title numbering), whichever gave the higher total similarity.
4. Comparison ignores case, punctuation and apostrophes. Diacritics are then stripped and spacing is ignored, to classify each difference.

## Results

| Class | Verses | Meaning |
|---|---|---|
| Identical after normalisation | 29,333 | Agree |
| Diacritics or spacing only | 1,143 | Orthography: the source writes `masìna`, `seïra`, `refaïta`, `terỳ`; nybaiboly drops the accents. Since data version 14 the accent on *masina* (holy) is removed by `tools/mg1865_fixes.py`, keeping it only in the polite *masìna ianao* (see `mg1865-corrections.md`); the other accents are kept. |
| Substantive, after removing nybaiboly artefacts | 107 | Doubtful; listed in `mg1865-review.tsv` |
| No counterpart found on nybaiboly | 236 | Mostly Psalms with a numbering shift; listed with status `no-counterpart` |

nybaiboly artefacts removed automatically (362 cases): cross-reference tags (`sal 110 1`, `deo 6 16`), psalm headings (`ho an ny mpiventy hira…`) and footnote numbers (`1`, `2`).

## Doubtful items for review

`docs/reports/mg1865-review.tsv` has 344 rows: 107 `doubtful` and 236 `no-counterpart`. The clearest cases:

- **Ezek 45:17**, app *isiraely*, nybaiboly *isiraeb*: nybaiboly is wrong; the app is probably right.
- **Gen 43:2**, app *ary*, nybaiboly *aryy*: nybaiboly typo.
- **1 Kgs 17:10**, app *hianao*, nybaiboly *ianao*: genuine difference, needs the printed text.
- **Josh 11:8**, app *mamia*, nybaiboly *maima*: genuine difference, needs the printed text.
- **Ps 13:6**: the app has a clause (*hihira ho an i Jehovah aho satria nanisy soa ahy izy*) that nybaiboly lacks. Could be an omission on one side or a psalm-alignment error.
- **Ps 51, 52 and others**: the pairing is shifted, so these are not verdicts. Re-run the alignment on these psalms before judging.
- **2 Chr 36:21**, *nampilazaina* vs *nampilaza na*: probably a nybaiboly split; check.

## Limits

- **Only two usable full texts.** That is one independent transcription (nybaiboly) plus the app's own source. A "mistake" needs agreement of at least two independent witnesses, so nothing has been corrected automatically.
- **No third witness reached.** bible.com was reachable, but the fetch tool would not return verse text. The Internet Archive PDF would need page-by-page visual checks.
- **Psalms** are the least reliable part: the title numbering differs between sources, and the automatic pairing is wrong for some psalms.
- Punctuation was not compared, so punctuation differences are not reported.

## Suggested next steps

1. Check each doubtful row against the printed 1865 text (Internet Archive `MLGOLD_DBS_HS`, page images) or a third text.
2. For confirmed errors, add an override file read by `load_mg1865` in `tools/build_data.py`, then rebuild `bible.db` and bump the data version.
3. Re-run the Psalm alignment for the psalms flagged in the review file.

## Confirmed differences (not yet corrected)

Decision: the target is the **revised wording** the app already uses (matches nybaiboly.net and dailyverses.net). The Internet Archive scan is a different wording and is used only to check spelling of words the two share. No app data has been changed; these corrections will be applied together later.

| Verse | Current app | Correct to | Evidence |
|---|---|---|---|
| Ezek 45:17 | …taranak' Isiraely… | keep (nybaiboly has a typo) | scan p.859 "Isi-raely" |
| 1 Kgs 17:10 | Masìna hianao | keep (nybaiboly dropped the h) | scan p.389 "hianao" |
| Isa 30:33 | Efa nataony lalina | keep (nybaiboly "]alina") | scan p.709 "lalina" |
| Rev 14:4 | …Ireo no navotana… | keep (nybaiboly "lreo") | non-word in nybaiboly |
| Gen 43:2 | Ary rehefa… | keep (nybaiboly "AryY") | typo in nybaiboly |
| **Josh 11:8** | Misrefota-**mamia** | **Misrefota-maima** | nybaiboly + French "Misrephoth-Maïm"; scan p.246 "Misirefota-maima" |
| **Josh 13:6** | Misrefota-**mamia** | **Misrefota-maima** | nybaiboly + French "Misrephoth-Maïm" |

Josh 11:8 spellings resolved by the maintainer: **Misrefota** and **Mizpa** are correct as they stand in the app (no change). Only *mamia* → *maima* is corrected. The rest of the review list is wording differences and is not decided.
