package com.lagradost.cloudstream3.ui.home

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel // For viewModel() composable
// import android.widget.Toast // Toast is now handled by ComposeUtils
import androidx.compose.ui.res.stringResource
import com.lagradost.cloudstream3.R
import com.lagradost.cloudstream3.ui.utils.ShowBooleanToast
import com.lagradost.cloudstream3.ui.utils.ShowToastOnStateChange
import android.widget.Toast // Keep for Toast.LENGTH_LONG etc.

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = viewModel() // Obtain ViewModel instance
) {
    val context = LocalContext.current
    val playState by viewModel.playInExternalAppState.collectAsState()
    val copyStatus by viewModel.copyLinkStatus.collectAsState()
    val shareState by viewModel.shareContentState.collectAsState()

    // Observe the play state for feedback
    ShowToastOnStateChange(
        stateFlow = viewModel.playInExternalAppState,
        condition = { it is PlayInExternalAppState.Error || it is PlayInExternalAppState.Success },
        messageExtractor = { state ->
            when (state) {
                is PlayInExternalAppState.Error -> state.message
                is PlayInExternalAppState.Success -> "Starting video in external player..."
                else -> null
            }
        },
        onToastShown = { viewModel.resetPlayInExternalAppState() },
        toastLength = Toast.LENGTH_SHORT // Default, but explicit for success, errors might prefer LENGTH_LONG
    )

    // Observe copy link status for feedback
    ShowBooleanToast(
        stateFlow = viewModel.copyLinkStatus,
        message = "Link copied to clipboard",
        onToastShown = { viewModel.resetCopyLinkStatus() }
    )

    // Observe share content state for error feedback
    ShowToastOnStateChange(
        stateFlow = viewModel.shareContentState,
        condition = { it is ShareContentState.Error },
        messageExtractor = { state ->
            if (state is ShareContentState.Error) state.message else null
        },
        onToastShown = { viewModel.resetShareContentState() },
        toastLength = Toast.LENGTH_LONG
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.app_name)) }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .padding(paddingValues)
                .padding(16.dp) // Add some padding around the content
        ) {
            Text(text = "Home Screen Content")
            Spacer(modifier = Modifier.height(16.dp))
            Button(onClick = {
                // Example URI, replace with actual content URI from your data
                viewModel.playInExternalApp("content://example.mp4")
            }) {
                Text(text = "Play in External App")
            }
            Spacer(modifier = Modifier.height(8.dp)) // Add some space between buttons
            Button(onClick = {
                // Example link, replace with actual link from your data
                viewModel.copyLinkToClipboard("https://example.com/some_content_link")
            }) {
                Text(text = "Copy Link")
            }
            Spacer(modifier = Modifier.height(8.dp)) // Add some space between buttons
            Button(onClick = {
                // Example link, replace with actual link from your data
                viewModel.shareContentLink("https://example.com/share_this_content")
            }) {
                Text(text = "Share Content")
            }
        }
    }
}
