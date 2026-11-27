package com.example.animalapp

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.os.Bundle
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import coil.compose.AsyncImage

// Data Model
data class Animal(
    val id: Int,
    val name: String,
    val category: String,
    val imageUrl: String,
    val soundUrl: String,
    val model3dUrl: String? = null
)

// Animal Database
object Repository {
    val animals = listOf(
        Animal(1, "Dog", "Mammals", "https://images.unsplash.com/photo-1543466835-00a7907e9de1", "https://www.soundjay.com/nature/dog-bark-1.mp3", "https://raw.githubusercontent.com/KhronosGroup/glTF-Sample-Assets/main/2.0/Fox/glTF-Binary/Fox.glb"),
        Animal(2, "Cat", "Mammals", "https://images.unsplash.com/photo-1514888286974-6c03e2ca1dba", "https://www.soundjay.com/human/sounds/cat-meow-1.mp3", null),
        Animal(3, "Lion", "Mammals", "https://images.unsplash.com/photo-1534188753412-3e26d0d618d6", "https://www.soundjay.com/nature/sounds/lion-roar-1.mp3", null),
        Animal(4, "Eagle", "Birds", "https://images.unsplash.com/photo-1611689342806-0863700ce1e4", "https://www.soundjay.com/nature/sounds/eagle-1.mp3", null),
        Animal(5, "Elephant", "Mammals", "https://images.unsplash.com/photo-1557050543-4d5f4e07ef46", "https://www.soundjay.com/nature/sounds/elephant-1.mp3", null)
        // You can add all 100 animals here following this format!
    )
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                AppNavigation()
            }
        }
    }
}

@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = "list") {
        composable("list") {
            AnimalListScreen { animal -> navController.navigate("detail/${animal.id}") }
        }
        composable("detail/{id}") { backStack ->
            val id = backStack.arguments?.getString("id")?.toIntOrNull()
            val animal = Repository.animals.find { it.id == id }
            animal?.let { AnimalDetailScreen(it) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnimalListScreen(onSelect: (Animal) -> Unit) {
    var search by remember { mutableStateOf("") }
    val filtered = Repository.animals.filter { it.name.contains(search, ignoreCase = true) }

    Scaffold(topBar = { TopAppBar(title = { Text("100 Animals Encyclopedia") }) }) { padding ->
        Column(modifier = Modifier.padding(padding)) {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                label = { Text("Search Animal") },
                modifier = Modifier.fillMaxWidth().padding(8.dp)
            )
            LazyVerticalGrid(columns = GridCells.Fixed(2), contentPadding = PaddingValues(8.dp)) {
                items(filtered) { animal ->
                    Card(
                        modifier = Modifier.padding(6.dp).height(160.dp).clickable { onSelect(animal) },
                        elevation = CardDefaults.cardElevation(4.dp)
                    ) {
                        Box {
                            AsyncImage(model = animal.imageUrl, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                            Surface(color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f), modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
                                Text(text = animal.name, modifier = Modifier.padding(8.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AnimalDetailScreen(animal: Animal) {
    val context = LocalContext.current
    var is3d by remember { mutableStateOf(false) }
    var mediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }

    DisposableEffect(Unit) {
        onDispose { mediaPlayer?.release() }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = animal.name, style = MaterialTheme.typography.headlineLarge)
        Text(text = animal.category, style = MaterialTheme.typography.bodyLarge)

        Spacer(modifier = Modifier.height(16.dp))

        if (is3d && animal.model3dUrl != null) {
            AndroidView(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        webViewClient = WebViewClient()
                        val html = "<html><head><script type='module' src='https://ajax.googleapis.com/ajax/libs/model-viewer/3.4.0/model-viewer.min.js'></script></head><body style='margin:0; background:#000;'><model-viewer src='${animal.model3dUrl}' auto-rotate camera-controls style='width:100vw; height:100vh;'></model-viewer></body></html>"
                        loadDataWithBaseURL("https://modelviewer.dev", html, "text/html", "UTF-8", null)
                    }
                }
            )
        } else {
            AsyncImage(model = animal.imageUrl, contentDescription = null, modifier = Modifier.weight(1f).fillMaxWidth())
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth()) {
            Button(onClick = {
                mediaPlayer?.release()
                mediaPlayer = MediaPlayer().apply {
                    setAudioAttributes(AudioAttributes.Builder().setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
                    setDataSource(context, Uri.parse(animal.soundUrl))
                    prepareAsync()
                    setOnPreparedListener { start() }
                }
            }) {
                Text("Play Sound")
            }

            if (animal.model3dUrl != null) {
                Button(onClick = { is3d = !is3d }) {
                    Text(if (is3d) "Show Photo" else "Show 3D")
                }
            }
        }
    }
}