package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.EdgeDockApp
import com.example.ui.EdgeDockViewModel

class MainActivity : ComponentActivity() {
  private var requestedStartRoute by mutableStateOf<String?>(null)

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    requestedStartRoute = intent?.getStringExtra(EXTRA_START_ROUTE)
    setContent {
      val edgeDockViewModel: EdgeDockViewModel = viewModel()
      EdgeDockApp(
        viewModel = edgeDockViewModel,
        requestedRoute = requestedStartRoute,
        onConsumeRequestedRoute = { requestedStartRoute = null },
      )
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    val route = intent.getStringExtra(EXTRA_START_ROUTE)
    if (!route.isNullOrEmpty()) {
      requestedStartRoute = route
    }
  }

  companion object {
    const val EXTRA_START_ROUTE = "com.example.EXTRA_START_ROUTE"
  }
}
