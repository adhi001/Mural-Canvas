package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import com.example.data.FavoriteMuralRepository
import com.example.data.MuralDatabase
import com.example.ui.MuralCanvasApp
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.MuralViewModel
import com.example.viewmodel.MuralViewModelFactory

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()

    val database = MuralDatabase.getDatabase(applicationContext)
    val repository = FavoriteMuralRepository(database.favoriteDao())
    val factory = MuralViewModelFactory(application, repository)
    val viewModel = ViewModelProvider(this, factory)[MuralViewModel::class.java]

    setContent {
      MyApplicationTheme {
        MuralCanvasApp(viewModel = viewModel)
      }
    }
  }
}
