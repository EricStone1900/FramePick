package com.song.framepick.feature.profile

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import com.song.framepick.core.designsystem.*
import framepick.shared.generated.resources.*
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

internal enum class SidePage(val title: StringResource) {
    PROFILE(Res.string.profile), MINE(Res.string.mine), CAREERS(Res.string.careers),
    AGREEMENTS(Res.string.agreements), HELP(Res.string.help_center), SHOWCASE(Res.string.showcase)
}

internal enum class Agreement(val title: StringResource, private val file: String?) {
    LICENSE(Res.string.license_title, "license"), MANIFESTO(Res.string.manifesto, null),
    PRIVACY(Res.string.privacy, "privacy_policy"), RULES(Res.string.rules, "terms_and_conditions"),
    API(Res.string.api_terms, "api_terms");

    fun path(language: String) = file?.let { "files/agreements/${it}_$language.html" }
}

internal enum class Category(val title: StringResource) {
    ALL(Res.string.show_all), ARTICLES(Res.string.articles), REMIXES(Res.string.remixes),
    APPS(Res.string.apps), PRODUCTS(Res.string.products), WEBSITES(Res.string.websites), VIDEOS(Res.string.videos);

    val authors: List<String> get() = when (this) {
        ALL -> entries.drop(1).flatMap { it.authors }
        ARTICLES -> listOf("Tommy D", "Dan Christe")
        else -> emptyList()
    }
}

@Composable
internal fun SideContent(page: SidePage, close: () -> Unit) {
    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        val help = page == SidePage.HELP
        Surface(color = if (help) Color.Black else MaterialTheme.colorScheme.surface) {
            Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Action(Symbol.BACK, Res.string.back, run = close)
                if (page != SidePage.CAREERS) {
                    Text(stringResource(page.title), style = MaterialTheme.typography.headlineSmall)
                }
            }
        }
        when (page) {
            SidePage.CAREERS -> Careers()
            SidePage.HELP -> Help()
            SidePage.AGREEMENTS -> Choices(Agreement.entries.map { it.title }) { AgreementBody(Agreement.entries[it]) }
            SidePage.SHOWCASE -> Choices(Category.entries.map { it.title }) { Showcase(Category.entries[it]) }
            else -> error("Expected a static sidebar page")
        }
    }
}

@Composable
private fun Choices(titles: List<StringResource>, content: @Composable (Int) -> Unit) {
    var index by rememberSaveable { mutableIntStateOf(0) }
    val options: @Composable () -> Unit = {
        titles.forEachIndexed { i, title ->
            val active = i == index
            TextButton(onClick = { index = i }, modifier = Modifier.semantics { selected = active }) {
                Text(stringResource(title), color = if (active) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.outline)
            }
        }
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        if (maxWidth < 380.dp) {
            Column {
                Row(Modifier.horizontalScroll(rememberScrollState())) { options() }
                Box(Modifier.weight(1f)) { key(index) { content(index) } }
            }
        } else {
            Row {
                Box(Modifier.weight(1f)) { key(index) { content(index) } }
                Column(Modifier.width(122.dp).verticalScroll(rememberScrollState())) { options() }
            }
        }
    }
}

@Composable
private fun AgreementBody(agreement: Agreement) {
    val path = agreement.path(stringResource(Res.string.agreement_language))
    if (path == null) {
        Text(stringResource(Res.string.no_content), Modifier.padding(margin))
        return
    }
    key(path) {
        val paragraphs by produceState<List<String>?>(null) {
            value = Res.readBytes(path).decodeToString().lines().filter { it.isNotBlank() }
        }
        LazyColumn(contentPadding = PaddingValues(margin), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            item { Text(stringResource(Res.string.archive_notice), style = MaterialTheme.typography.labelMedium) }
            // Packaged HTML contains one sanitized block per line. No active links or WebView.
            items(paragraphs.orEmpty()) { line ->
                val body = line.substringAfter('>').substringBeforeLast('<')
                    .replace("&lt;", "<").replace("&gt;", ">").replace("&amp;", "&")
                Text((if (line.startsWith("<li>")) "• " else "") + body,
                    style = if (line.startsWith("<h")) MaterialTheme.typography.titleLarge else MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun Showcase(category: Category) {
    val authors = category.authors
    if (authors.isEmpty()) Text(stringResource(Res.string.empty_showcase), Modifier.padding(margin))
    else LazyColumn(contentPadding = PaddingValues(margin), verticalArrangement = Arrangement.spacedBy(margin)) {
        itemsIndexed(authors) { i, author ->
            Box {
                Photo(i + 1, Modifier.fillMaxWidth().height(288.dp))
                Text("▶   $author", Modifier.align(Alignment.BottomStart).padding(12.dp)
                    .background(Color.Black.copy(alpha = .78f)).padding(8.dp), color = Color.White)
            }
        }
    }
}

@Composable
private fun Careers() {
    Column(Modifier.verticalScroll(rememberScrollState()).padding(margin),
        verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Text(stringResource(Res.string.careers), style = MaterialTheme.typography.displayLarge)
        Text(stringResource(Res.string.apply_intro))
        Box(Modifier.fillMaxWidth().height(340.dp)) {
            Photo(3, Modifier.fillMaxWidth(.78f).height(240.dp))
            Box(Modifier.align(Alignment.BottomEnd).fillMaxWidth(.7f).height(210.dp)) {
                Photo(0, Modifier.fillMaxSize())
                Spacer(Modifier.fillMaxSize().background(Brush.verticalGradient(
                    listOf(Color.Transparent, MaterialTheme.colorScheme.primary.copy(alpha = .48f)))))
            }
        }
        Text(stringResource(Res.string.apply_title), style = MaterialTheme.typography.headlineMedium)
        Text(stringResource(Res.string.apply_body))
    }
}

@Composable
private fun Help() {
    Column(Modifier.verticalScroll(rememberScrollState())) {
        Surface(color = Color.Black, contentColor = Color.White) {
            OutlinedTextField("", {}, Modifier.fillMaxWidth().padding(margin), readOnly = true,
                placeholder = { Text(stringResource(Res.string.article_search), color = Color.White) })
        }
        Row(Modifier.padding(margin), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            listOf(Res.string.account_help to Res.string.account_summary,
                Res.string.license_title to Res.string.license_summary).forEachIndexed { i, (title, summary) ->
                Card(Modifier.weight(1f)) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(if (i == 0) "◎" else "§", style = MaterialTheme.typography.displaySmall)
                        Text(stringResource(title), style = MaterialTheme.typography.titleLarge)
                        Text(stringResource(summary))
                        Text(stringResource(Res.string.ten_articles), style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}
