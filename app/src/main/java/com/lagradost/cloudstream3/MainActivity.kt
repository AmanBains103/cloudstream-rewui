package com.lagradost.cloudstream3

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.lagradost.cloudstream3.ui.theme.CloudstreamTheme
import androidx.compose.foundation.layout.fillMaxSize
// import androidx.compose.material3.MaterialTheme // No longer directly used here
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            CloudstreamTheme {
                Greeting("Cloudstream")
            }
        }
    }
}

// Removed CloudstreamApp @Composable function

@Composable
fun Greeting(name: String, modifier: Modifier = Modifier) {
    Text(
        text = "Hello $name!",
        modifier = modifier
    )
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    CloudstreamTheme {
        Greeting("Android")
    }
}
