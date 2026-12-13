package com.drgnmusc.dragonmusic

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class MainViewModel : ViewModel() {

    private val repository = MusicRepository()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedSource = MutableStateFlow(MusicSource.YOUTUBE)
    val selectedSource: StateFlow<MusicSource> = _selectedSource.asStateFlow()

    private val _searchResults = MutableStateFlow<List<TrackItem>>(emptyList())
    val searchResults: StateFlow<List<TrackItem>> = _searchResults.asStateFlow()

    private val _localTracks = MutableStateFlow<List<TrackItem>>(emptyList())
    val localTracks: StateFlow<List<TrackItem>> = _localTracks.asStateFlow()

    private val _flightQueue = MutableStateFlow<List<TrackItem>>(emptyList())
    val flightQueue: StateFlow<List<TrackItem>> = _flightQueue.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _currentTrack = MutableStateFlow<TrackItem?>(null)
    val currentTrack: StateFlow<TrackItem?> = _currentTrack.asStateFlow()

    private val _currentAudioFormat = MutableStateFlow("Opus")
    val currentAudioFormat: StateFlow<String> = _currentAudioFormat.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _isLoadingTrack = MutableStateFlow(false)
    val isLoadingTrack: StateFlow<Boolean> = _isLoadingTrack.asStateFlow()

    private val _favorites = MutableStateFlow<Set<TrackItem>>(emptySet())
    val favorites: StateFlow<Set<TrackItem>> = _favorites.asStateFlow()

    private val _isVideoModeEnabled = MutableStateFlow(false)
    val isVideoModeEnabled: StateFlow<Boolean> = _isVideoModeEnabled.asStateFlow()

    private val _isAppleSignedIn = MutableStateFlow(false)
    val isAppleSignedIn: StateFlow<Boolean> = _isAppleSignedIn.asStateFlow()
    private val _appleUserEmail = MutableStateFlow<String?>(null)
    val appleUserEmail: StateFlow<String?> = _appleUserEmail.asStateFlow()

    private val _isSoundCloudSignedIn = MutableStateFlow(false)
    val isSoundCloudSignedIn: StateFlow<Boolean> = _isSoundCloudSignedIn.asStateFlow()
    private val _soundCloudUser = MutableStateFlow<String?>(null)
    val soundCloudUser: StateFlow<String?> = _soundCloudUser.asStateFlow()

    private val _isGoogleSignedIn = MutableStateFlow(false)
    val isGoogleSignedIn: StateFlow<Boolean> = _isGoogleSignedIn.asStateFlow()
    private val _googleUserEmail = MutableStateFlow<String?>(null)
    val googleUserEmail: StateFlow<String?> = _googleUserEmail.asStateFlow()

    private val _isFacebookSignedIn = MutableStateFlow(false)
    val isFacebookSignedIn: StateFlow<Boolean> = _isFacebookSignedIn.asStateFlow()
    private val _facebookUser = MutableStateFlow<String?>(null)
    val facebookUser: StateFlow<String?> = _facebookUser.asStateFlow()

    private val _isEmailSignedIn = MutableStateFlow(false)
    val isEmailSignedIn: StateFlow<Boolean> = _isEmailSignedIn.asStateFlow()
    private val _emailUser = MutableStateFlow<String?>(null)
    val emailUser: StateFlow<String?> = _emailUser.asStateFlow()

    private val _isFeatherModeEnabled = MutableStateFlow(false)
    val isFeatherModeEnabled: StateFlow<Boolean> = _isFeatherModeEnabled.asStateFlow()

    private val _isAmoledModeEnabled = MutableStateFlow(false)
    val isAmoledModeEnabled: StateFlow<Boolean> = _isAmoledModeEnabled.asStateFlow()

    private var mediaController: MediaController? = null
    private var searchJob: Job? = null
    private var appContext: Context? = null

    fun getMediaController(): MediaController? = mediaController

    fun initMediaController(context: Context) {
        if (appContext != null) return
        appContext = context.applicationContext
        val prefs = context.getSharedPreferences("meth_prefs", Context.MODE_PRIVATE)

        val savedSource = prefs.getString("music_source", MusicSource.YOUTUBE.name)
        _selectedSource.value = try {
            MusicSource.valueOf(savedSource ?: MusicSource.YOUTUBE.name)
        } catch (_: Exception) {
            MusicSource.YOUTUBE
        }

        _isAppleSignedIn.value = prefs.getBoolean("apple_signed_in", false)
        _appleUserEmail.value = prefs.getString("apple_user_email", null)

        _isSoundCloudSignedIn.value = prefs.getBoolean("sc_signed_in", false)
        _soundCloudUser.value = prefs.getString("sc_user", null)

        _isGoogleSignedIn.value = prefs.getBoolean("google_signed_in", false)
        _googleUserEmail.value = prefs.getString("google_user_email", null)

        _isFacebookSignedIn.value = prefs.getBoolean("fb_signed_in", false)
        _facebookUser.value = prefs.getString("fb_user", null)

        _isEmailSignedIn.value = prefs.getBoolean("email_signed_in", false)
        _emailUser.value = prefs.getString("email_user", null)

        _isFeatherModeEnabled.value = prefs.getBoolean("feather_mode", false)
        _isAmoledModeEnabled.value = prefs.getBoolean("amoled_mode", false)

        loadFavorites(prefs)
        loadLocalAudioFiles(context)

        val sessionToken = SessionToken(context.applicationContext, ComponentName(context.applicationContext, PlaybackService::class.java))
        val controllerFuture = MediaController.Builder(context.applicationContext, sessionToken).buildAsync()
        controllerFuture.addListener({
            try {
                val controller = controllerFuture.get()
                mediaController = controller
                controller.addListener(object : Player.Listener {
                    override fun onIsPlayingChanged(isPlaying: Boolean) {
                        _isPlaying.value = isPlaying
                    }

                    override fun onPlaybackStateChanged(playbackState: Int) {
                        if (playbackState == Player.STATE_ENDED) {
                            playNextInQueue()
                        }
                    }
                })
                _isPlaying.value = controller.isPlaying
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }, ContextCompat.getMainExecutor(context.applicationContext))
    }

    fun loadLocalAudioFiles(context: Context) {
        viewModelScope.launch {
            val tracks = repository.getLocalAudioFiles(context)
            _localTracks.value = tracks
        }
    }

    fun setSelectedSource(context: Context, source: MusicSource) {
        _selectedSource.value = source
        context.getSharedPreferences("meth_prefs", Context.MODE_PRIVATE)
            .edit()
            .putString("music_source", source.name)
            .apply()
        performSearch(context)
    }

    fun toggleFeatherMode(context: Context, enabled: Boolean) {
        _isFeatherModeEnabled.value = enabled
        context.getSharedPreferences("meth_prefs", Context.MODE_PRIVATE)
            .edit()
            .putBoolean("feather_mode", enabled)
            .apply()
    }

    fun toggleAmoledMode(context: Context, enabled: Boolean) {
        _isAmoledModeEnabled.value = enabled
        context.getSharedPreferences("meth_prefs", Context.MODE_PRIVATE)
            .edit()
            .putBoolean("amoled_mode", enabled)
            .apply()
    }

    fun toggleVideoMode(enabled: Boolean) {
        _isVideoModeEnabled.value = enabled
        val track = _currentTrack.value
        if (track != null) {
            playTrack(track)
        }
    }

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
    }

    fun performSearch(context: Context) {
        val query = _searchQuery.value.trim()
        val source = _selectedSource.value

        if (query.isBlank() && source != MusicSource.LOCAL_FILES) return

        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            val results = repository.searchTracks(context, query, source)
            _searchResults.value = results
            _isLoading.value = false
            if (results.isEmpty()) {
                _errorMessage.value = "No results found on ${source.displayName}"
            }
        }
    }

    fun playTrack(track: TrackItem) {
        viewModelScope.launch {
            if (track.source == MusicSource.APPLE_MUSIC && !_isAppleSignedIn.value) {
                _errorMessage.value = "Please sign in with Apple Music in Settings to play Apple Music tracks."
                return@launch
            }

            _isLoadingTrack.value = true
            _errorMessage.value = null

            val streamInfo = try {
                if (_isVideoModeEnabled.value) {
                    repository.getVideoStreamInfo(track)
                } else {
                    repository.getAudioStreamInfo(track)
                }
            } catch (_: Exception) {
                null
            }

            val audioUri = if (streamInfo != null) {
                _currentAudioFormat.value = "${streamInfo.format} ${streamInfo.bitrateKbps}kbps"
                streamInfo.url
            } else if (!track.directAudioUrl.isNullOrBlank() && File(track.directAudioUrl).exists()) {
                Uri.fromFile(File(track.directAudioUrl)).toString()
            } else if (!track.directAudioUrl.isNullOrBlank() && track.directAudioUrl.startsWith("http")) {
                track.directAudioUrl
            } else {
                track.url
            }

            _isLoadingTrack.value = false

            if (!audioUri.isNullOrBlank() && mediaController != null) {
                _currentTrack.value = track
                val currentQueue = _flightQueue.value.toMutableList()
                if (!currentQueue.contains(track)) {
                    currentQueue.add(0, track)
                    _flightQueue.value = currentQueue
                }

                val mediaItem = MediaItem.Builder()
                    .setUri(audioUri)
                    .setMediaMetadata(
                        MediaMetadata.Builder()
                            .setTitle(track.title)
                            .setArtist(track.uploaderName)
                            .setArtworkUri(Uri.parse(track.thumbnailUrl))
                            .build()
                    )
                    .build()
                mediaController?.setMediaItem(mediaItem)
                mediaController?.prepare()
                mediaController?.play()
            } else {
                _errorMessage.value = "Could not load stream for \"${track.title}\"."
            }
        }
    }

    fun playNextInQueue() {
        val current = _currentTrack.value
        val queue = _flightQueue.value
        if (queue.isEmpty()) return
        val currentIndex = if (current != null) queue.indexOf(current) else -1
        val nextIndex = if (currentIndex != -1 && currentIndex + 1 < queue.size) {
            currentIndex + 1
        } else {
            0
        }
        playTrack(queue[nextIndex])
    }

    fun playPreviousInQueue() {
        val current = _currentTrack.value
        val queue = _flightQueue.value
        if (queue.isEmpty()) return
        val currentIndex = if (current != null) queue.indexOf(current) else 0
        val prevIndex = if (currentIndex > 0) {
            currentIndex - 1
        } else {
            queue.size - 1
        }
        playTrack(queue[prevIndex])
    }

    fun togglePlayPause() {
        val controller = mediaController ?: return
        if (controller.isPlaying) {
            controller.pause()
        } else {
            controller.play()
        }
    }

    fun toggleFavorite(track: TrackItem) {
        val current = _favorites.value.toMutableSet()
        if (current.contains(track)) {
            current.remove(track)
        } else {
            current.add(track)
        }
        _favorites.value = current

        appContext?.let { ctx ->
            val prefs = ctx.getSharedPreferences("meth_prefs", Context.MODE_PRIVATE)
            saveFavorites(prefs, current)
        }
    }

    fun signInWithApple(email: String) {
        _isAppleSignedIn.value = true
        _appleUserEmail.value = email
        appContext?.getSharedPreferences("meth_prefs", Context.MODE_PRIVATE)?.edit()
            ?.putBoolean("apple_signed_in", true)
            ?.putString("apple_user_email", email)
            ?.apply()
    }

    fun signOutApple() {
        _isAppleSignedIn.value = false
        _appleUserEmail.value = null
        appContext?.getSharedPreferences("meth_prefs", Context.MODE_PRIVATE)?.edit()
            ?.putBoolean("apple_signed_in", false)
            ?.remove("apple_user_email")
            ?.apply()
    }

    fun signInSoundCloud(urlOrUsername: String, onResult: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            val verifiedName = repository.validateSoundCloudProfile(urlOrUsername)
            if (!verifiedName.isNullOrBlank()) {
                _isSoundCloudSignedIn.value = true
                _soundCloudUser.value = verifiedName
                appContext?.getSharedPreferences("meth_prefs", Context.MODE_PRIVATE)?.edit()
                    ?.putBoolean("sc_signed_in", true)
                    ?.putString("sc_user", verifiedName)
                    ?.apply()
                onResult(true, null)
            } else {
                onResult(false, "Could not resolve SoundCloud profile or channel. Please check the URL/Username.")
            }
        }
    }

    fun signOutSoundCloud() {
        _isSoundCloudSignedIn.value = false
        _soundCloudUser.value = null
        appContext?.getSharedPreferences("meth_prefs", Context.MODE_PRIVATE)?.edit()
            ?.putBoolean("sc_signed_in", false)
            ?.remove("sc_user")
            ?.apply()
    }

    fun signInGoogle(email: String) {
        _isGoogleSignedIn.value = true
        _googleUserEmail.value = email
        appContext?.getSharedPreferences("meth_prefs", Context.MODE_PRIVATE)?.edit()
            ?.putBoolean("google_signed_in", true)
            ?.putString("google_user_email", email)
            ?.apply()
    }

    fun signOutGoogle() {
        _isGoogleSignedIn.value = false
        _googleUserEmail.value = null
        appContext?.getSharedPreferences("meth_prefs", Context.MODE_PRIVATE)?.edit()
            ?.putBoolean("google_signed_in", false)
            ?.remove("google_user_email")
            ?.apply()
    }

    fun signInFacebook(userOrProfile: String) {
        _isFacebookSignedIn.value = true
        _facebookUser.value = userOrProfile
        appContext?.getSharedPreferences("meth_prefs", Context.MODE_PRIVATE)?.edit()
            ?.putBoolean("fb_signed_in", true)
            ?.putString("fb_user", userOrProfile)
            ?.apply()
    }

    fun signOutFacebook() {
        _isFacebookSignedIn.value = false
        _facebookUser.value = null
        appContext?.getSharedPreferences("meth_prefs", Context.MODE_PRIVATE)?.edit()
            ?.putBoolean("fb_signed_in", false)
            ?.remove("fb_user")
            ?.apply()
    }

    fun signInEmail(emailOrUser: String) {
        _isEmailSignedIn.value = true
        _emailUser.value = emailOrUser
        appContext?.getSharedPreferences("meth_prefs", Context.MODE_PRIVATE)?.edit()
            ?.putBoolean("email_signed_in", true)
            ?.putString("email_user", emailOrUser)
            ?.apply()
    }

    fun signOutEmail() {
        _isEmailSignedIn.value = false
        _emailUser.value = null
        appContext?.getSharedPreferences("meth_prefs", Context.MODE_PRIVATE)?.edit()
            ?.putBoolean("email_signed_in", false)
            ?.remove("email_user")
            ?.apply()
    }

    private fun loadFavorites(prefs: android.content.SharedPreferences) {
        val jsonStr = prefs.getString("fav_songs_json", null) ?: return
        try {
            val array = JSONArray(jsonStr)
            val set = mutableSetOf<TrackItem>()
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val track = TrackItem(
                    title = obj.optString("title"),
                    uploaderName = obj.optString("uploaderName"),
                    thumbnailUrl = obj.optString("thumbnailUrl"),
                    url = obj.optString("url"),
                    durationSeconds = obj.optLong("durationSeconds"),
                    source = MusicSource.valueOf(obj.optString("source", MusicSource.YOUTUBE.name)),
                    directAudioUrl = obj.optString("directAudioUrl").takeIf { it.isNotBlank() }
                )
                set.add(track)
            }
            _favorites.value = set
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun saveFavorites(prefs: android.content.SharedPreferences, set: Set<TrackItem>) {
        try {
            val array = JSONArray()
            set.forEach { track ->
                val obj = JSONObject().apply {
                    put("title", track.title)
                    put("uploaderName", track.uploaderName)
                    put("thumbnailUrl", track.thumbnailUrl)
                    put("url", track.url)
                    put("durationSeconds", track.durationSeconds)
                    put("source", track.source.name)
                    put("directAudioUrl", track.directAudioUrl ?: "")
                }
                array.put(obj)
            }
            prefs.edit().putString("fav_songs_json", array.toString()).apply()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override fun onCleared() {
        mediaController?.release()
        mediaController = null
    }
}
