@file:OptIn(androidx.media3.common.util.UnstableApi::class)
package com.drgnmusc.dragonmusic

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.media3.common.Player
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.drgnmusc.dragonmusic.ui.theme.DragonMusicTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DragonMusicTheme {
                DragonMusicApp()
            }
        }
    }
}

@Composable
fun DragonMusicApp(viewModel: MainViewModel = viewModel()) {
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        viewModel.initMediaController(context)
    }

    var currentDestination by rememberSaveable { mutableStateOf(AppDestinations.HOME) }
    var showFullPlayer by remember { mutableStateOf(false) }
    var showFlightQueue by remember { mutableStateOf(false) }

    val currentTrack by viewModel.currentTrack.collectAsState()
    val currentAudioFormat by viewModel.currentAudioFormat.collectAsState()
    val isVideoModeEnabled by viewModel.isVideoModeEnabled.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
    val isLoadingTrack by viewModel.isLoadingTrack.collectAsState()
    val flightQueue by viewModel.flightQueue.collectAsState()
    val favorites by viewModel.favorites.collectAsState()
    val isAmoled by viewModel.isAmoledModeEnabled.collectAsState()

    val baseBg = if (isAmoled) Color.Black else Color(0xFF0F0E17)

    Box(modifier = Modifier.fillMaxSize()) {
        NavigationSuiteScaffold(
            navigationSuiteItems = {
                AppDestinations.entries.forEach { destination ->
                    item(
                        icon = {
                            Icon(
                                painter = painterResource(destination.icon),
                                contentDescription = destination.label
                            )
                        },
                        label = { Text(destination.label) },
                        selected = destination == currentDestination,
                        onClick = { currentDestination = destination }
                    )
                }
            }
        ) {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = baseBg,
                bottomBar = {
                    if (currentTrack != null) {
                        MiniPlayer(
                            track = currentTrack!!,
                            audioFormat = currentAudioFormat,
                            isPlaying = isPlaying,
                            isLoadingTrack = isLoadingTrack,
                            isAmoled = isAmoled,
                            onPlayPauseClick = { viewModel.togglePlayPause() },
                            onNextClick = { viewModel.playNextInQueue() },
                            onExpandClick = { showFullPlayer = true },
                            onQueueClick = { showFlightQueue = true }
                        )
                    }
                }
            ) { innerPadding ->
                MainContent(
                    destination = currentDestination,
                    viewModel = viewModel,
                    modifier = Modifier.padding(innerPadding)
                )
            }
        }

        // Fullscreen Expanded Player Drawer
        AnimatedVisibility(
            visible = showFullPlayer && currentTrack != null,
            enter = slideInVertically(initialOffsetY = { fullHeight -> fullHeight }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { fullHeight -> fullHeight }) + fadeOut()
        ) {
            currentTrack?.let { track ->
                ExpandedPlayerView(
                    track = track,
                    audioFormat = currentAudioFormat,
                    isVideoModeEnabled = isVideoModeEnabled,
                    mediaController = viewModel.getMediaController(),
                    isPlaying = isPlaying,
                    isLoadingTrack = isLoadingTrack,
                    isFavorite = favorites.contains(track),
                    isAmoled = isAmoled,
                    onPlayPauseClick = { viewModel.togglePlayPause() },
                    onPreviousClick = { viewModel.playPreviousInQueue() },
                    onNextClick = { viewModel.playNextInQueue() },
                    onFavoriteClick = { viewModel.toggleFavorite(track) },
                    onVideoModeToggle = { viewModel.toggleVideoMode(it) },
                    onQueueClick = { showFlightQueue = true },
                    onClose = { showFullPlayer = false }
                )
            }
        }

        // Flight Queue Dialog
        if (showFlightQueue) {
            FlightQueueDialog(
                queue = flightQueue,
                currentTrack = currentTrack,
                isAmoled = isAmoled,
                onTrackClick = { track ->
                    viewModel.playTrack(track)
                    showFlightQueue = false
                },
                onDismiss = { showFlightQueue = false }
            )
        }
    }
}

@Composable
fun MainContent(
    destination: AppDestinations,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    when (destination) {
        AppDestinations.HOME -> HomeScreen(viewModel = viewModel, modifier = modifier)
        AppDestinations.FAVORITES -> FavoritesScreen(viewModel = viewModel, modifier = modifier)
        AppDestinations.LOCAL -> LocalFilesScreen(viewModel = viewModel, modifier = modifier)
        AppDestinations.PROFILE -> SettingsScreen(viewModel = viewModel, modifier = modifier)
    }
}

@Composable
fun HomeScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val searchQuery by viewModel.searchQuery.collectAsState()
    val selectedSource by viewModel.selectedSource.collectAsState()
    val searchResults by viewModel.searchResults.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val favorites by viewModel.favorites.collectAsState()
    val isAmoled by viewModel.isAmoledModeEnabled.collectAsState()
    val keyboardController = LocalSoftwareKeyboardController.current

    val bgGradient = if (isAmoled) {
        Brush.verticalGradient(listOf(Color.Black, Color.Black))
    } else {
        Brush.verticalGradient(listOf(Color(0xFF1F1B2E), Color(0xFF0F0E17)))
    }
    val cardColor = if (isAmoled) Color(0xFF121212) else Color(0xFF1E1C2B)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(bgGradient)
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = Color(0xFFE040FB).copy(alpha = 0.2f),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.MusicNote,
                            contentDescription = null,
                            tint = Color(0xFFE040FB),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "DragonMusic",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "Liquid Glass & AMOLED Engine",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFFA0A0B2)
                    )
                }
            }
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { viewModel.onSearchQueryChanged(it) },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Search YouTube, SoundCloud, Apple Music...", color = Color(0xFF8E8E9F)) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Search",
                    tint = Color(0xFF00E5FF)
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { viewModel.onSearchQueryChanged("") }) {
                        Icon(imageVector = Icons.Default.Clear, contentDescription = "Clear", tint = Color.White)
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(28.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color(0xFF00E5FF),
                unfocusedBorderColor = if (isAmoled) Color(0xFF333333) else Color(0xFF2A283D),
                focusedContainerColor = cardColor,
                unfocusedContainerColor = cardColor,
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White
            ),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(
                onSearch = {
                    keyboardController?.hide()
                    viewModel.performSearch(context)
                }
            )
        )

        Spacer(modifier = Modifier.height(12.dp))

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(MusicSource.entries) { source ->
                val isSelected = source == selectedSource
                val badgeColor = when (source) {
                    MusicSource.YOUTUBE -> Color(0xFFFF334B)
                    MusicSource.SOUNDCLOUD -> Color(0xFFFF5500)
                    MusicSource.APPLE_MUSIC -> Color(0xFFFC3C44)
                    MusicSource.LOCAL_FILES -> Color(0xFF00E676)
                    MusicSource.ALL -> Color(0xFF00E5FF)
                }

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (isSelected) badgeColor else cardColor,
                    modifier = Modifier.clickable { viewModel.setSelectedSource(context, source) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (isSelected) Color.White else badgeColor)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = source.displayName,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) Color.White else Color(0xFFD0D0E0)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = Color(0xFF00E5FF))
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Searching ${selectedSource.displayName}...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFA0A0B2)
                    )
                }
            }
        } else if (errorMessage != null && searchResults.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = errorMessage!!,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center
                )
            }
        } else if (searchResults.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Surface(
                        shape = CircleShape,
                        color = cardColor,
                        modifier = Modifier.size(80.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                modifier = Modifier.size(40.dp),
                                tint = Color(0xFF00E5FF).copy(alpha = 0.7f)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Search tracks on ${selectedSource.displayName}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Tap a source pill above to switch engines",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFA0A0B2)
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(searchResults) { track ->
                    TrackRow(
                        track = track,
                        isFavorite = favorites.contains(track),
                        isAmoled = isAmoled,
                        onTrackClick = { viewModel.playTrack(track) },
                        onFavoriteClick = { viewModel.toggleFavorite(track) }
                    )
                }
            }
        }
    }
}

@Composable
fun FavoritesScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val favorites by viewModel.favorites.collectAsState()
    val isAmoled by viewModel.isAmoledModeEnabled.collectAsState()
    val bg = if (isAmoled) Color.Black else Color(0xFF0F0E17)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(bg)
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Default.Favorite,
                contentDescription = null,
                tint = Color(0xFFFF4081),
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "Liked Songs (${favorites.size})",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }
        Spacer(modifier = Modifier.height(16.dp))

        if (favorites.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No liked tracks saved yet.\nTap the heart icon on any song to save it permanently!",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color(0xFFA0A0B2),
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(favorites.toList()) { track ->
                    TrackRow(
                        track = track,
                        isFavorite = true,
                        isAmoled = isAmoled,
                        onTrackClick = { viewModel.playTrack(track) },
                        onFavoriteClick = { viewModel.toggleFavorite(track) }
                    )
                }
            }
        }
    }
}

@Composable
fun LocalFilesScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val localTracks by viewModel.localTracks.collectAsState()
    val favorites by viewModel.favorites.collectAsState()
    val isAmoled by viewModel.isAmoledModeEnabled.collectAsState()
    val bg = if (isAmoled) Color.Black else Color(0xFF0F0E17)

    val permissionToRequest = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, permissionToRequest) == PackageManager.PERMISSION_GRANTED
        )
    }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasPermission = isGranted
        if (isGranted) {
            viewModel.loadLocalAudioFiles(context)
        }
    }

    LaunchedEffect(Unit) {
        if (hasPermission) {
            viewModel.loadLocalAudioFiles(context)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(bg)
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Folder,
                    contentDescription = null,
                    tint = Color(0xFF00E676),
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Local Device Files",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
            IconButton(onClick = { viewModel.loadLocalAudioFiles(context) }) {
                Icon(imageVector = Icons.Default.Refresh, contentDescription = "Refresh", tint = Color.White)
            }
        }
        Spacer(modifier = Modifier.height(16.dp))

        if (!hasPermission) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.Folder,
                        contentDescription = null,
                        tint = Color(0xFF00E676),
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Storage Permission Required",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Grant storage access to play MP3, FLAC & audio files on device",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFA0A0B2),
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = { launcher.launch(permissionToRequest) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E676))
                    ) {
                        Text("Grant Storage Access", color = Color(0xFF0F0E17), fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else if (localTracks.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No local audio files found on your device.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color(0xFFA0A0B2)
                )
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(localTracks) { track ->
                    TrackRow(
                        track = track,
                        isFavorite = favorites.contains(track),
                        isAmoled = isAmoled,
                        onTrackClick = { viewModel.playTrack(track) },
                        onFavoriteClick = { viewModel.toggleFavorite(track) }
                    )
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val selectedSource by viewModel.selectedSource.collectAsState()
    val isAppleSignedIn by viewModel.isAppleSignedIn.collectAsState()
    val appleUserEmail by viewModel.appleUserEmail.collectAsState()
    val isSoundCloudSignedIn by viewModel.isSoundCloudSignedIn.collectAsState()
    val soundCloudUser by viewModel.soundCloudUser.collectAsState()
    val isGoogleSignedIn by viewModel.isGoogleSignedIn.collectAsState()
    val googleUserEmail by viewModel.googleUserEmail.collectAsState()
    val isFacebookSignedIn by viewModel.isFacebookSignedIn.collectAsState()
    val facebookUser by viewModel.facebookUser.collectAsState()
    val isEmailSignedIn by viewModel.isEmailSignedIn.collectAsState()
    val emailUser by viewModel.emailUser.collectAsState()
    val isFeatherModeEnabled by viewModel.isFeatherModeEnabled.collectAsState()
    val isAmoledModeEnabled by viewModel.isAmoledModeEnabled.collectAsState()

    var showAppleDialog by remember { mutableStateOf(false) }
    var inputEmail by remember { mutableStateOf("") }

    var showSoundCloudDialog by remember { mutableStateOf(false) }
    var inputScUser by remember { mutableStateOf("") }

    var showGoogleDialog by remember { mutableStateOf(false) }
    var inputGoogle by remember { mutableStateOf("") }

    var showFacebookDialog by remember { mutableStateOf(false) }
    var inputFacebook by remember { mutableStateOf("") }

    var showEmailDialog by remember { mutableStateOf(false) }
    var inputEmailUser by remember { mutableStateOf("") }

    val audioPrefs = remember { context.getSharedPreferences("meth_prefs", Context.MODE_PRIVATE) }
    var bassBoost by remember { mutableFloatStateOf(audioPrefs.getFloat("bass_boost", 0f)) }
    var volumeBoost by remember { mutableFloatStateOf(audioPrefs.getFloat("volume_boost", 100f)) }

    val bg = if (isAmoledModeEnabled) Color.Black else Color(0xFF0F0E17)
    val cardColor = if (isAmoledModeEnabled) Color(0xFF121212) else Color(0xFF1E1C2B)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(bg)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Default.Settings,
                contentDescription = null,
                tint = Color(0xFF00E5FF),
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "Settings & Accounts",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }
        Spacer(modifier = Modifier.height(20.dp))

        // AMOLED Mode (True Blacks for LCD/OLED)
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = cardColor),
            shape = RoundedCornerShape(20.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = Icons.Default.DarkMode,
                        contentDescription = null,
                        tint = Color(0xFF00E5FF),
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "AMOLED True Black Mode",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "Pitch black background for OLED screens",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFA0A0B2)
                        )
                    }
                }
                Switch(
                    checked = isAmoledModeEnabled,
                    onCheckedChange = { enabled -> viewModel.toggleAmoledMode(context, enabled) },
                    colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF00E5FF))
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // SoundCloud Account Section
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = cardColor),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Cloud,
                        contentDescription = null,
                        tint = Color(0xFFFF5500),
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "SoundCloud Account",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))

                if (isSoundCloudSignedIn) {
                    Text(
                        text = "Connected as: @${soundCloudUser ?: "user"}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFF00E676),
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = { viewModel.signOutSoundCloud() },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF3A2520))
                    ) {
                        Text("Sign Out of SoundCloud", color = Color(0xFFFF5500))
                    }
                } else {
                    Button(
                        onClick = { showSoundCloudDialog = true },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF5500)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Sign in with SoundCloud Profile / URL", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Google Login Section
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = cardColor),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.AccountCircle,
                        contentDescription = null,
                        tint = Color(0xFF4285F4),
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Google Account",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                if (isGoogleSignedIn) {
                    Text(
                        text = "Connected as: ${googleUserEmail ?: "Google User"}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFF00E676),
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = { viewModel.signOutGoogle() },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF203040))
                    ) {
                        Text("Sign Out of Google", color = Color(0xFF4285F4))
                    }
                } else {
                    Button(
                        onClick = { showGoogleDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Sign in with Google", color = Color.Black, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Apple Login Section
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = cardColor),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.AccountCircle,
                        contentDescription = null,
                        tint = Color(0xFFFC3C44),
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Apple Music Account",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                if (isAppleSignedIn) {
                    Text(
                        text = "Connected as: ${appleUserEmail ?: "Apple ID User"}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFF00E676),
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = { viewModel.signOutApple() },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF3A2035))
                    ) {
                        Text("Sign Out of Apple ID", color = Color(0xFFFC3C44))
                    }
                } else {
                    Button(
                        onClick = { showAppleDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("  Sign in with Apple", color = Color.Black, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Facebook Login Section
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = cardColor),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.AccountCircle,
                        contentDescription = null,
                        tint = Color(0xFF1877F2),
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Facebook Account",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                if (isFacebookSignedIn) {
                    Text(
                        text = "Connected as: ${facebookUser ?: "Facebook User"}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFF00E676),
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = { viewModel.signOutFacebook() },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1A2A40))
                    ) {
                        Text("Sign Out of Facebook", color = Color(0xFF1877F2))
                    }
                } else {
                    Button(
                        onClick = { showFacebookDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1877F2)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Sign in with Facebook", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Email / Profile URL Login Section
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = cardColor),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Email,
                        contentDescription = null,
                        tint = Color(0xFF00E5FF),
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Email / Profile URL Account",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                if (isEmailSignedIn) {
                    Text(
                        text = "Connected as: ${emailUser ?: "User"}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFF00E676),
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = { viewModel.signOutEmail() },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1A3035))
                    ) {
                        Text("Sign Out", color = Color(0xFF00E5FF))
                    }
                } else {
                    Button(
                        onClick = { showEmailDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Sign in with Email / Profile URL", color = Color.Black, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Feather Mode (Data Saver) Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = cardColor),
            shape = RoundedCornerShape(20.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = Icons.Default.Speed,
                        contentDescription = null,
                        tint = Color(0xFF00E5FF),
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Feather Mode (Data Saver)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "Reduces data usage and stream bitrate",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFA0A0B2)
                        )
                    }
                }
                Switch(
                    checked = isFeatherModeEnabled,
                    onCheckedChange = { enabled -> viewModel.toggleFeatherMode(context, enabled) },
                    colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF00E5FF))
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Playback Engine / Method Selector
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = cardColor),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Playback Engine Selector",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF00E5FF)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "DragonMusic extraction engines",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFA0A0B2)
                )
                Spacer(modifier = Modifier.height(16.dp))

                MusicSource.entries.forEach { source ->
                    val isSelected = source == selectedSource
                    val badgeColor = when (source) {
                        MusicSource.YOUTUBE -> Color(0xFFFF334B)
                        MusicSource.SOUNDCLOUD -> Color(0xFFFF5500)
                        MusicSource.APPLE_MUSIC -> Color(0xFFFC3C44)
                        MusicSource.LOCAL_FILES -> Color(0xFF00E676)
                        MusicSource.ALL -> Color(0xFF00E5FF)
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isSelected) Color(0xFF2B283E) else Color.Transparent)
                            .clickable { viewModel.setSelectedSource(context, source) }
                            .padding(vertical = 12.dp, horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(badgeColor)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Text(
                            text = source.displayName,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) Color.White else Color(0xFFB0B0C4)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Audio Equalizer & Volume Booster
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = cardColor),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.VolumeUp,
                        contentDescription = null,
                        tint = Color(0xFF00E5FF)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Volume Booster & Audio FX",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Loudness Volume Boost: ${volumeBoost.toInt()}%",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White
                )
                Slider(
                    value = volumeBoost,
                    onValueChange = { newValue ->
                        volumeBoost = newValue
                        audioPrefs.edit().putFloat("volume_boost", newValue).apply()
                        val gainMb = ((newValue - 100f) * 10f).toInt().coerceIn(0, 3000)
                        AudioEffects.setVolumeBoost(gainMb)
                    },
                    valueRange = 100f..300f
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Bass Boost Level: ${bassBoost.toInt()}%",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White
                )
                Slider(
                    value = bassBoost,
                    onValueChange = { newValue ->
                        bassBoost = newValue
                        audioPrefs.edit().putFloat("bass_boost", newValue).apply()
                        AudioEffects.setBass(newValue)
                    },
                    valueRange = 0f..100f
                )
            }
        }
    }

    if (showAppleDialog) {
        AlertDialog(
            onDismissRequest = { showAppleDialog = false },
            title = { Text("Sign in with Apple ID", color = Color.White) },
            text = {
                Column {
                    Text("Enter your Apple ID email to connect your account:", color = Color(0xFFA0A0B2))
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = inputEmail,
                        onValueChange = { inputEmail = it },
                        placeholder = { Text("user@apple.com") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (inputEmail.isNotBlank()) {
                            viewModel.signInWithApple(inputEmail)
                            showAppleDialog = false
                        }
                    }
                ) {
                    Text("Connect", color = Color(0xFF00E5FF), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAppleDialog = false }) {
                    Text("Cancel", color = Color.Gray)
                }
            },
            containerColor = cardColor
        )
    }

    if (showSoundCloudDialog) {
        var isVerifying by remember { mutableStateOf(false) }
        var verifyError by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { if (!isVerifying) showSoundCloudDialog = false },
            title = { Text("Sign in with SoundCloud", color = Color.White) },
            text = {
                Column {
                    Text("Enter your SoundCloud username or profile URL to verify & connect:", color = Color(0xFFA0A0B2))
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = inputScUser,
                        onValueChange = { inputScUser = it; verifyError = null },
                        placeholder = { Text("username or soundcloud.com/user") },
                        singleLine = true,
                        enabled = !isVerifying,
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                    )
                    if (verifyError != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(text = verifyError!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                    if (isVerifying) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color(0xFFFF5500))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Verifying profile with SoundCloud...", color = Color(0xFFA0A0B2), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (inputScUser.isNotBlank() && !isVerifying) {
                            isVerifying = true
                            viewModel.signInSoundCloud(inputScUser) { success, err ->
                                isVerifying = false
                                if (success) {
                                    showSoundCloudDialog = false
                                } else {
                                    verifyError = err
                                }
                            }
                        }
                    },
                    enabled = !isVerifying
                ) {
                    Text("Verify & Connect", color = Color(0xFFFF5500), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showSoundCloudDialog = false },
                    enabled = !isVerifying
                ) {
                    Text("Cancel", color = Color.Gray)
                }
            },
            containerColor = cardColor
        )
    }

    if (showGoogleDialog) {
        AlertDialog(
            onDismissRequest = { showGoogleDialog = false },
            title = { Text("Sign in with Google", color = Color.White) },
            text = {
                Column {
                    Text("Enter your Google email address:", color = Color(0xFFA0A0B2))
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = inputGoogle,
                        onValueChange = { inputGoogle = it },
                        placeholder = { Text("user@gmail.com") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (inputGoogle.isNotBlank()) {
                            viewModel.signInGoogle(inputGoogle)
                            showGoogleDialog = false
                        }
                    }
                ) {
                    Text("Connect", color = Color(0xFF4285F4), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showGoogleDialog = false }) {
                    Text("Cancel", color = Color.Gray)
                }
            },
            containerColor = cardColor
        )
    }

    if (showFacebookDialog) {
        AlertDialog(
            onDismissRequest = { showFacebookDialog = false },
            title = { Text("Sign in with Facebook", color = Color.White) },
            text = {
                Column {
                    Text("Enter your Facebook username or profile URL:", color = Color(0xFFA0A0B2))
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = inputFacebook,
                        onValueChange = { inputFacebook = it },
                        placeholder = { Text("facebook.com/username") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (inputFacebook.isNotBlank()) {
                            viewModel.signInFacebook(inputFacebook)
                            showFacebookDialog = false
                        }
                    }
                ) {
                    Text("Connect", color = Color(0xFF1877F2), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showFacebookDialog = false }) {
                    Text("Cancel", color = Color.Gray)
                }
            },
            containerColor = cardColor
        )
    }

    if (showEmailDialog) {
        AlertDialog(
            onDismissRequest = { showEmailDialog = false },
            title = { Text("Sign in with Email / Profile URL", color = Color.White) },
            text = {
                Column {
                    Text("Enter your email or profile URL:", color = Color(0xFFA0A0B2))
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = inputEmailUser,
                        onValueChange = { inputEmailUser = it },
                        placeholder = { Text("email or profile link") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (inputEmailUser.isNotBlank()) {
                            viewModel.signInEmail(inputEmailUser)
                            showEmailDialog = false
                        }
                    }
                ) {
                    Text("Connect", color = Color(0xFF00E5FF), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEmailDialog = false }) {
                    Text("Cancel", color = Color.Gray)
                }
            },
            containerColor = cardColor
        )
    }
}

@Composable
fun FlightQueueDialog(
    queue: List<TrackItem>,
    currentTrack: TrackItem?,
    isAmoled: Boolean,
    onTrackClick: (TrackItem) -> Unit,
    onDismiss: () -> Unit
) {
    val cardColor = if (isAmoled) Color(0xFF121212) else Color(0xFF1E1C2B)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(imageVector = Icons.Default.Layers, contentDescription = null, tint = Color(0xFF00E5FF))
                Spacer(modifier = Modifier.width(10.dp))
                Text("Flight Queue", color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            if (queue.isEmpty()) {
                Text("Your Flight Queue is empty.", color = Color(0xFFA0A0B2))
            } else {
                LazyColumn(
                    modifier = Modifier.height(300.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(queue) { track ->
                        val isPlaying = track == currentTrack
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isPlaying) Color(0xFF2B283E) else cardColor,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onTrackClick(track) }
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                ) {
                                    AsyncImage(
                                        model = track.thumbnailUrl,
                                        contentDescription = null,
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop
                                    )
                                    Surface(
                                        shape = CircleShape,
                                        color = when (track.source) {
                                            MusicSource.SOUNDCLOUD -> Color(0xFFFF5500)
                                            MusicSource.LOCAL_FILES -> Color(0xFF00E676)
                                            MusicSource.APPLE_MUSIC -> Color(0xFFFC3C44)
                                            else -> Color(0xFFFF334B)
                                        },
                                        modifier = Modifier
                                            .size(16.dp)
                                            .align(Alignment.BottomEnd)
                                    ) {
                                        Icon(
                                            imageVector = when (track.source) {
                                                MusicSource.SOUNDCLOUD -> Icons.Default.Cloud
                                                MusicSource.LOCAL_FILES -> Icons.Default.PhoneAndroid
                                                else -> Icons.Default.MusicNote
                                            },
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.padding(2.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = track.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isPlaying) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isPlaying) Color(0xFF00E5FF) else Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = track.uploaderName,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFFA0A0B2),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = Color(0xFF00E5FF), fontWeight = FontWeight.Bold)
            }
        },
        containerColor = if (isAmoled) Color(0xFF0A0A0A) else Color(0xFF181624)
    )
}

@Composable
fun TrackRow(
    track: TrackItem,
    isFavorite: Boolean,
    isAmoled: Boolean,
    onTrackClick: () -> Unit,
    onFavoriteClick: () -> Unit
) {
    val badgeColor = when (track.source) {
        MusicSource.YOUTUBE -> Color(0xFFFF334B)
        MusicSource.SOUNDCLOUD -> Color(0xFFFF5500)
        MusicSource.APPLE_MUSIC -> Color(0xFFFC3C44)
        MusicSource.LOCAL_FILES -> Color(0xFF00E676)
        MusicSource.ALL -> Color(0xFF00E5FF)
    }
    val cardColor = if (isAmoled) Color(0xFF121212) else Color(0xFF1E1C2B)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { onTrackClick() },
        colors = CardDefaults.cardColors(containerColor = cardColor)
    ) {
        Row(
            modifier = Modifier
                .padding(12.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.size(58.dp)) {
                AsyncImage(
                    model = track.thumbnailUrl,
                    contentDescription = track.title,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Crop
                )
                Surface(
                    shape = CircleShape,
                    color = badgeColor,
                    modifier = Modifier
                        .size(20.dp)
                        .align(Alignment.BottomEnd)
                ) {
                    Icon(
                        imageVector = when (track.source) {
                            MusicSource.SOUNDCLOUD -> Icons.Default.Cloud
                            MusicSource.LOCAL_FILES -> Icons.Default.PhoneAndroid
                            MusicSource.APPLE_MUSIC -> Icons.Default.MusicNote
                            else -> Icons.Default.PlayArrow
                        },
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.padding(3.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .background(
                                color = badgeColor.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(6.dp)
                            )
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = track.source.displayName,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = badgeColor
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = track.uploaderName,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFA0A0B2),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(onClick = onFavoriteClick) {
                Icon(
                    imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = "Favorite",
                    tint = if (isFavorite) Color(0xFFFF4081) else Color(0xFF7E7E94)
                )
            }
        }
    }
}

@Composable
fun MiniPlayer(
    track: TrackItem,
    audioFormat: String,
    isPlaying: Boolean,
    isLoadingTrack: Boolean,
    isAmoled: Boolean,
    onPlayPauseClick: () -> Unit,
    onNextClick: () -> Unit,
    onExpandClick: () -> Unit,
    onQueueClick: () -> Unit
) {
    val barColor = if (isAmoled) Color(0xFF0D0D0D) else Color(0xFF181624)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onExpandClick() },
        color = barColor,
        tonalElevation = 12.dp
    ) {
        Column {
            if (isLoadingTrack) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = Color(0xFF00E5FF)
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.size(48.dp)) {
                    AsyncImage(
                        model = track.thumbnailUrl,
                        contentDescription = track.title,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(10.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Surface(
                        shape = CircleShape,
                        color = when (track.source) {
                            MusicSource.SOUNDCLOUD -> Color(0xFFFF5500)
                            MusicSource.LOCAL_FILES -> Color(0xFF00E676)
                            MusicSource.APPLE_MUSIC -> Color(0xFFFC3C44)
                            else -> Color(0xFFFF334B)
                        },
                        modifier = Modifier
                            .size(16.dp)
                            .align(Alignment.BottomEnd)
                    ) {
                        Icon(
                            imageVector = when (track.source) {
                                MusicSource.SOUNDCLOUD -> Icons.Default.Cloud
                                MusicSource.LOCAL_FILES -> Icons.Default.PhoneAndroid
                                else -> Icons.Default.MusicNote
                            },
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.padding(2.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = track.uploaderName,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFA0A0B2),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "• $audioFormat",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF00E5FF),
                            maxLines = 1
                        )
                    }
                }
                IconButton(onClick = onQueueClick) {
                    Icon(
                        imageVector = Icons.Default.Layers,
                        contentDescription = "Flight Queue",
                        tint = Color(0xFF00E5FF)
                    )
                }
                IconButton(
                    onClick = onPlayPauseClick,
                    enabled = !isLoadingTrack,
                    modifier = Modifier
                        .background(Color(0xFF00E5FF), CircleShape)
                        .size(40.dp)
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = Color(0xFF0F0E17)
                    )
                }
                IconButton(onClick = onNextClick, enabled = !isLoadingTrack) {
                    Icon(
                        imageVector = Icons.Default.SkipNext,
                        contentDescription = "Skip Next",
                        tint = Color.White
                    )
                }
            }
        }
    }
}

@Composable
fun ExpandedPlayerView(
    track: TrackItem,
    audioFormat: String,
    isVideoModeEnabled: Boolean,
    mediaController: Player?,
    isPlaying: Boolean,
    isLoadingTrack: Boolean,
    isFavorite: Boolean,
    isAmoled: Boolean,
    onPlayPauseClick: () -> Unit,
    onPreviousClick: () -> Unit,
    onNextClick: () -> Unit,
    onFavoriteClick: () -> Unit,
    onVideoModeToggle: (Boolean) -> Unit,
    onQueueClick: () -> Unit,
    onClose: () -> Unit
) {
    val bg = if (isAmoled) {
        Brush.verticalGradient(listOf(Color.Black, Color.Black))
    } else {
        Brush.verticalGradient(listOf(Color(0xFF2C1B4D), Color(0xFF0F0E17)))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bg)
            .padding(24.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Header bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onClose) {
                    Icon(
                        imageVector = Icons.Default.ExpandMore,
                        contentDescription = "Close",
                        tint = Color.White,
                        modifier = Modifier.size(32.dp)
                    )
                }
                Text(
                    text = "PLAYING FROM ${track.source.displayName.uppercase()}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF00E5FF)
                )
                Row {
                    IconButton(onClick = { onVideoModeToggle(!isVideoModeEnabled) }) {
                        Icon(
                            imageVector = Icons.Default.Videocam,
                            contentDescription = "Music Video Mode",
                            tint = if (isVideoModeEnabled) Color(0xFF00E5FF) else Color.White
                        )
                    }
                    IconButton(onClick = onFavoriteClick) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Favorite",
                            tint = if (isFavorite) Color(0xFFFF4081) else Color.White
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Large Album Artwork or Music Video Player View
            if (isVideoModeEnabled) {
                Box(
                    modifier = Modifier
                        .size(width = 340.dp, height = 220.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.Black)
                ) {
                    AndroidView(
                        factory = { ctx ->
                            androidx.media3.ui.PlayerView(ctx).apply {
                                player = mediaController
                                useController = false
                                resizeMode = androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_FIT
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            } else {
                AsyncImage(
                    model = track.thumbnailUrl,
                    contentDescription = track.title,
                    modifier = Modifier
                        .size(280.dp)
                        .clip(RoundedCornerShape(24.dp)),
                    contentScale = ContentScale.Crop
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Track Title & Artist & Audio Format Badge
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = track.uploaderName,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color(0xFFA0A0B2),
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .background(
                            color = Color(0xFF00E5FF).copy(alpha = 0.15f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = audioFormat,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF00E5FF)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Playback Controls (Previous, Play/Pause, Next, Queue)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(onClick = onQueueClick) {
                    Icon(
                        imageVector = Icons.Default.Layers,
                        contentDescription = "Flight Queue",
                        tint = Color(0xFF00E5FF),
                        modifier = Modifier.size(28.dp)
                    )
                }

                IconButton(onClick = onPreviousClick) {
                    Icon(
                        imageVector = Icons.Default.SkipPrevious,
                        contentDescription = "Previous",
                        tint = Color(0xFF00E5FF),
                        modifier = Modifier.size(36.dp)
                    )
                }

                if (isLoadingTrack) {
                    CircularProgressIndicator(color = Color(0xFF00E5FF))
                } else {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFF00E5FF),
                        modifier = Modifier
                            .size(72.dp)
                            .clickable { onPlayPauseClick() }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                tint = Color(0xFF0F0E17),
                                modifier = Modifier.size(40.dp)
                            )
                        }
                    }
                }

                IconButton(onClick = onNextClick) {
                    Icon(
                        imageVector = Icons.Default.SkipNext,
                        contentDescription = "Next",
                        tint = Color(0xFF00E5FF),
                        modifier = Modifier.size(36.dp)
                    )
                }

                Spacer(modifier = Modifier.size(28.dp))
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

enum class AppDestinations(
    val label: String,
    val icon: Int,
) {
    HOME("Home", R.drawable.ic_home),
    FAVORITES("Liked", R.drawable.ic_favorite),
    LOCAL("Local", R.drawable.ic_home),
    PROFILE("Settings", R.drawable.ic_account_box),
}
