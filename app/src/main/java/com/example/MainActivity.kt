package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import com.example.data.FamilyDatabase
import com.example.data.FamilyRepository
import com.example.ui.MainAppScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.FamilyViewModel
import com.example.viewmodel.FamilyViewModelFactory

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()

    // تهيئة قاعدة البيانات المحلية والمستودع والـ ViewModel
    val database = FamilyDatabase.getDatabase(this)
    val dao = database.familyDao()
    val repository = FamilyRepository(this, dao)
    val viewModelFactory = FamilyViewModelFactory(repository)
    val viewModel = ViewModelProvider(this, viewModelFactory)[FamilyViewModel::class.java]

    setContent {
      MyApplicationTheme {
        MainAppScreen(viewModel = viewModel)
      }
    }
  }
}
