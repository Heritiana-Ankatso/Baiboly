package mg.baiboly.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import mg.baiboly.app.AppViewModel
import mg.baiboly.app.R
import mg.baiboly.core.finder.Clarification
import mg.baiboly.core.finder.ClarifyChoice
import mg.baiboly.core.finder.MatchTier

/**
 * Find a passage: describe what you remember (a story, a saying, an idea, in your own words) and the finder proposes
 * where to look. Every result says how sure it is in words (direct match, possible match, related passage) and why;
 * its text is read from the Bible, never written by the model.
 */
@Composable
fun FinderContent(vm: AppViewModel) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    val lang = vm.translations.firstOrNull { it.id == vm.searchTranslation }?.lang ?: "mg"
    Column {
        OutlinedTextField(
            value = vm.finderQuery,
            onValueChange = { vm.finderQuery = it },
            placeholder = { Text(stringResource(R.string.finder_hint)) },
            minLines = 2,
            maxLines = 5,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { vm.findPassage(vm.finderQuery) }),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp).focusRequester(focus).testTag("finder-input"),
        )
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.End) {
            Button(
                onClick = { vm.findPassage(vm.finderQuery) },
                enabled = vm.finderQuery.isNotBlank(),
                modifier = Modifier.heightIn(min = 48.dp).testTag("finder-go"),
            ) { Text(stringResource(R.string.finder_go)) }
        }
        LazyRow(contentPadding = PaddingValues(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(vm.visibleTranslations, key = { it.id }) { t ->
                FilterChip(
                    selected = t.id == vm.searchTranslation,
                    onClick = {
                        if (vm.isAvailable(t)) { vm.searchTranslation = t.id; if (vm.finderQuery.isNotBlank()) vm.findPassage(vm.finderQuery) }
                        else vm.search(vm.searchQuery, t.id)
                    },
                    label = { Text(if (vm.isAvailable(t)) t.shortName else t.shortName + " ⤓") },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("finder-bible:${t.id}"),
                )
            }
        }
        Text(
            stringResource(R.string.finder_intro),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        )
        if (vm.finderState == AppViewModel.FinderState.Done && vm.finderWordsOnly) Text(
            stringResource(R.string.finder_words_only),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp).testTag("finder-words-only"),
        )
        when (vm.finderState) {
            AppViewModel.FinderState.Working -> Text(stringResource(R.string.finder_working), modifier = Modifier.padding(16.dp))
            AppViewModel.FinderState.Failed -> Text(stringResource(R.string.finder_failed), modifier = Modifier.padding(16.dp).testTag("finder-failed"))
            AppViewModel.FinderState.Done -> if (vm.finderResults.isEmpty()) Text(stringResource(R.string.finder_none), modifier = Modifier.padding(16.dp).testTag("finder-none"))
            AppViewModel.FinderState.Idle -> {}
        }
        if (vm.finderState == AppViewModel.FinderState.Done) vm.finderQuestion?.let { FinderQuestion(vm, it) }
        LazyColumn {
            items(vm.finderResults, key = { h -> with(h.result.passage) { "$book-$chapter-$verseStart-$verseEnd" } }) { hit -> FinderCard(vm, hit, lang) }
        }
    }
}

/** The one question: what kind of passage was it? The choices only reorder the results; "Not sure" keeps the finder's order. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FinderQuestion(vm: AppViewModel, q: Clarification) {
    Surface(
        shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp).testTag("finder-question"),
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(stringResource(if (vm.finderAnswered) R.string.finder_asked else R.string.finder_ask), style = MaterialTheme.typography.bodyMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 6.dp)) {
                for (c in q.options) FilterChip(
                    selected = vm.finderAnswered && vm.finderChoice == c,
                    onClick = { vm.answerFinder(c) },
                    label = { Text(stringResource(when (c) { ClarifyChoice.Story -> R.string.finder_ask_story; ClarifyChoice.Teaching -> R.string.finder_ask_teaching; ClarifyChoice.Poem -> R.string.finder_ask_poem })) },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("finder-ask:${c.name}"),
                )
                FilterChip(
                    selected = vm.finderAnswered && vm.finderChoice == null,
                    onClick = { vm.answerFinder(null) },
                    label = { Text(stringResource(R.string.finder_ask_all)) },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("finder-ask:All"),
                )
            }
        }
    }
}

@Composable
private fun FinderCard(vm: AppViewModel, hit: AppViewModel.FinderHit, lang: String) {
    val r = hit.result
    val scheme = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxWidth().clickable { vm.openFound(r.passage) }.padding(horizontal = 16.dp, vertical = 10.dp)
            .testTag("finder-result:${r.passage.book}.${r.passage.chapter}.${r.passage.verseStart}"),
    ) {
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(r.passage.longLabel(lang), fontWeight = FontWeight.Bold, color = scheme.primary, modifier = Modifier.weight(1f, fill = false))
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = when (r.tier) { MatchTier.Direct -> scheme.primaryContainer; MatchTier.Possible -> scheme.secondaryContainer; MatchTier.Related -> scheme.surfaceVariant },
            ) {
                Text(
                    stringResource(when (r.tier) { MatchTier.Direct -> R.string.tier_direct; MatchTier.Possible -> R.string.tier_possible; MatchTier.Related -> R.string.tier_related }),
                    style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp).testTag("tier:${r.tier.name}"),
                )
            }
        }
        if (hit.text.isNotBlank()) Text(hit.text + if (hit.more) " …" else "", fontFamily = TextSerif, modifier = Modifier.padding(top = 4.dp))
        val why = listOfNotNull(
            if (r.similarMeaning) stringResource(R.string.finder_meaning) else null,
            if (r.sharedWords.isEmpty()) null
            else if (hit.wordsFrom != null) stringResource(R.string.finder_words_in, hit.wordsFrom, r.sharedWords.joinToString(", "))
            else stringResource(R.string.finder_words, r.sharedWords.joinToString(", ")),
        ).joinToString(" · ")
        if (why.isNotEmpty()) Text(why, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
        Row {
            TextButton(onClick = { vm.openFound(r.passage) }) { Text(stringResource(R.string.finder_read)) }
            TextButton(onClick = { vm.openFound(r.passage, wholeChapter = true) }) { Text(stringResource(R.string.finder_chapter)) }
        }
    }
    HorizontalDivider(color = scheme.surfaceVariant)
}
