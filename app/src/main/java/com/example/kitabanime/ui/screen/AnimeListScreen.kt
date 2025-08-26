package com.example.kitabanime.ui.screen

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.rememberAsyncImagePainter
import coil.compose.rememberImagePainter
import com.example.kitabanime.R
import com.example.kitabanime.data.local.AnimeEntity
import com.example.kitabanime.ui.component.MainTopBar
import com.example.kitabanime.ui.viewModel.AnimeViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnimeListScreen(
    modifier: Modifier = Modifier,
    viewModel: AnimeViewModel,
    onAnimeClick: (AnimeEntity) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val animeList by viewModel.animeList.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val errorMessage by viewModel.errorMessage.collectAsStateWithLifecycle()
    val hasMoreData by viewModel.hasMoreData.collectAsStateWithLifecycle()

    val lazyListState = rememberLazyListState()

    var previousSearchQuery by remember { mutableStateOf("") }

    // Auto-load more when reaching the end
    LaunchedEffect(lazyListState) {
        snapshotFlow { lazyListState.layoutInfo.visibleItemsInfo }
            .collect { visibleItems ->
                if (visibleItems.isNotEmpty() &&
                    visibleItems.last().index >= animeList.size - 5 &&
                    hasMoreData &&
                    !isLoading) {
                    viewModel.loadMoreData()
                }
            }
    }

    // Handle search query changes dengan debounce
    LaunchedEffect(searchQuery) {
        if (searchQuery != previousSearchQuery) {
            if (searchQuery.isEmpty()) {
                // Jika search dikosongkan, langsung refresh ke data awal
                viewModel.refreshAnime()
                previousSearchQuery = searchQuery
            } else if (searchQuery.length >= 2) {
                // Debounce hanya untuk search yang valid
                delay(800)
                viewModel.searchAnime(searchQuery)
                previousSearchQuery = searchQuery
            }
        }
    }

    // Reset ke data awal ketika kembali ke screen ini
    LaunchedEffect(Unit) {
        if (animeList.isEmpty()) {
            viewModel.refreshAnime()
        }
    }

    if (errorMessage != null) {
        LaunchedEffect(errorMessage) {
            delay(4000)
            viewModel.clearErrorMessage()
        }
    }

    Scaffold(
        topBar = {
            MainTopBar(
                searchText = searchQuery,
                onSearchChange = { newQuery ->
                    searchQuery = newQuery
                    // Jika dikosongkan, langsung reset tanpa debounce
                    if (newQuery.isEmpty()) {
                        viewModel.refreshAnime()
                    }
                }
            )
        },
        floatingActionButton = {
            if (!isOnline) {
                Badge {
                    Text("Offline", color = MaterialTheme.colorScheme.onError)
                }
            }
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize()) {
            if (isLoading && animeList.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator()
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Loading anime...")
                    }
                }
            } else if (animeList.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center
                ) {
                    if (searchQuery.isNotEmpty()) {
                        Text("No results found for \"$searchQuery\"")
                    } else if (!isOnline) {
                        Text("Offline mode. No cached data found.")
                    } else {
                        Text("Search for anime to get started")
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    state = lazyListState
                ) {
                    items(animeList) { anime ->
                        AnimeItem(anime = anime, onClick = { onAnimeClick(anime) })
                    }

                    // Loading indicator at the bottom
                    if (hasMoreData || isLoading) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isLoading) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        CircularProgressIndicator(modifier = Modifier.size(32.dp))
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text("Loading more...")
                                    }
                                } else {
                                    Text("Swipe to load more")
                                }
                            }
                        }
                    }
                }
            }

            // Error snackbar
            errorMessage?.let { message ->
                Snackbar(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(16.dp),
                    action = {
                        TextButton(onClick = { viewModel.clearErrorMessage() }) {
                            Text("Dismiss")
                        }
                    }
                ) {
                    Text(message)
                }
            }
        }
    }
}

@Composable
fun AnimeItem(anime: AnimeEntity, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(12.dp)
        ) {
            // untuk animasi smooth
            val imagePainter = rememberImagePainter(
                data = anime.imageUrl,
                builder = {
                    crossfade(true)
                    size(80, 80)
                }
            )

            Image(
                painter = imagePainter,
                contentDescription = anime.title,
                modifier = Modifier
                    .size(80.dp)
                    .clip(MaterialTheme.shapes.small)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = anime.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = anime.description,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}