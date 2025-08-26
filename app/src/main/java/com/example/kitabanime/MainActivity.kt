package com.example.kitabanime

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.tooling.preview.Preview
import com.example.kitabanime.data.local.AppDatabase
import com.example.kitabanime.data.remote.RetrofitInstance
import com.example.kitabanime.data.repository.AnimeRepository
import com.example.kitabanime.ui.screen.AnimeDetailScreen
import com.example.kitabanime.ui.screen.AnimeListScreen
import com.example.kitabanime.ui.theme.KitabanimeTheme
import com.example.kitabanime.ui.viewModel.AnimeViewModel
import com.example.kitabanime.ui.viewModel.AnimeViewModelFactory

class MainActivity : ComponentActivity() {
    private val database by lazy { AppDatabase.getDatabase(this) }
    private val repository by lazy {
        AnimeRepository(RetrofitInstance.api, database.animeDao())
    }
    private val viewModel by viewModels<AnimeViewModel> {
        AnimeViewModelFactory(repository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            KitabanimeTheme {
                val currentScreen = remember { mutableStateOf<Screen>(Screen.List) }
                val selectedAnimeId = remember { mutableStateOf<Int?>(null) }

                when (currentScreen.value) {
                    is Screen.List -> {
                        AnimeListScreen(
                            viewModel = viewModel,
                            onAnimeClick = { anime ->
                                selectedAnimeId.value = anime.id
                                currentScreen.value = Screen.Detail
                            }
                        )
                    }
                    is Screen.Detail -> {
                        selectedAnimeId.value?.let { id ->
                            AnimeDetailScreen(
                                viewModel = viewModel,
                                animeId = id,
                                onBack = {
                                    currentScreen.value = Screen.List
                                    selectedAnimeId.value = null
                                }
                            )
                        } ?: run {
                            // Fallback jika id null
                            currentScreen.value = Screen.List
                        }
                    }
                }
            }
        }
    }
}

sealed class Screen {
    object List : Screen()
    object Detail : Screen()
}

@Preview(showBackground = true)
@Composable
fun DefaultPreview() {
    KitabanimeTheme {
        // Preview code here
    }
}