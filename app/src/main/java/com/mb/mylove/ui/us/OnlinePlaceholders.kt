package com.mb.mylove.ui.us

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mb.mylove.R
import com.mb.mylove.ui.common.SectionCard

/** The Us tab before linking: a preview of what linking unlocks. */
@Composable
fun UsLockedScreen(onSignIn: () -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(stringResource(R.string.tab_us), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(stringResource(R.string.us_locked_intro), color = MaterialTheme.colorScheme.onSurfaceVariant)
        SectionCard {
            stringArrayResource(R.array.us_preview).forEach { Text("•  $it") }
        }
        Button(onClick = onSignIn) { Text(stringResource(R.string.link_with_partner)) }
    }
}

/** The Stories tab without an account. */
@Composable
fun StoriesSignedOutScreen(onSignIn: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.tab_stories), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(stringResource(R.string.stories_signed_out), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Button(onClick = onSignIn) { Text(stringResource(R.string.sign_in)) }
    }
}

/** The Us tab once linked. The features that live here are not built yet, and the screen says so. */
@Composable
fun UsLinkedScreen(partnerName: String) {
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.us_linked_title, partnerName), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(stringResource(R.string.us_linked_body), color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** The Stories tab for a signed-in user, until Stories is built. */
@Composable
fun StoriesNotBuiltScreen() {
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.tab_stories), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(stringResource(R.string.stories_not_built), color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
