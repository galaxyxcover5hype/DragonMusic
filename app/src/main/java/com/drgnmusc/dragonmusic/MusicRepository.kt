package com.drgnmusc.dragonmusic

import android.content.ContentUris
import android.content.Context
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import org.json.JSONObject
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.StreamingService
import org.schabi.newpipe.extractor.stream.StreamInfoItem
import org.schabi.newpipe.extractor.stream.StreamType
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

enum class MusicSource(val displayName: String) {
    YOUTUBE("YouTube"),
    SOUNDCLOUD("SoundCloud"),
    APPLE_MUSIC("Apple Music"),
    LOCAL_FILES("Local Files"),
    ALL("All Sources")
}

data class TrackItem(
    val title: String,
    val uploaderName: String,
    val thumbnailUrl: String,
    val url: String,
    val durationSeconds: Long,
    val source: MusicSource = MusicSource.YOUTUBE,
    val directAudioUrl: String? = null
)

data class AudioStreamInfo(
    val url: String,
    val format: String,
    val bitrateKbps: Int
)

class MusicRepository {

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    init {
        try {
            NewPipe.init(NewPipeDownloader.getInstance())
        } catch (_: Exception) {
            // Already initialized
        }
    }

    suspend fun searchTracks(
        context: Context,
        query: String,
        source: MusicSource = MusicSource.YOUTUBE
    ): List<TrackItem> = withContext(Dispatchers.IO) {
        if (query.isBlank() && source != MusicSource.LOCAL_FILES) return@withContext emptyList()
        val results = mutableListOf<TrackItem>()

        if (source == MusicSource.LOCAL_FILES || source == MusicSource.ALL) {
            val localFiles = getLocalAudioFiles(context)
            if (query.isNotBlank()) {
                results.addAll(localFiles.filter {
                    it.title.contains(query, ignoreCase = true) || it.uploaderName.contains(query, ignoreCase = true)
                })
            } else {
                results.addAll(localFiles)
            }
        }
        if (source == MusicSource.APPLE_MUSIC || (source == MusicSource.ALL && query.isNotBlank())) {
            results.addAll(searchAppleMusic(query))
        }
        if (source == MusicSource.YOUTUBE || (source == MusicSource.ALL && query.isNotBlank())) {
            results.addAll(extractFromService(ServiceList.YouTube, query, MusicSource.YOUTUBE))
        }
        if (source == MusicSource.SOUNDCLOUD || (source == MusicSource.ALL && query.isNotBlank())) {
            results.addAll(extractFromService(ServiceList.SoundCloud, query, MusicSource.SOUNDCLOUD))
        }

        results
    }

    suspend fun validateSoundCloudProfile(urlOrUsername: String): String? = withContext(Dispatchers.IO) {
        try {
            val clean = urlOrUsername.trim()
            if (clean.isBlank()) return@withContext null
            val url = if (clean.startsWith("http")) clean else "https://soundcloud.com/${clean.removePrefix("@")}"
            val channelExtractor = ServiceList.SoundCloud.getChannelExtractor(url)
            channelExtractor.fetchPage()
            channelExtractor.name
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    suspend fun getLocalAudioFiles(context: Context): List<TrackItem> = withContext(Dispatchers.IO) {
        val list = mutableListOf<TrackItem>()
        try {
            val uri = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
            val projection = arrayOf(
                MediaStore.Audio.Media._ID,
                MediaStore.Audio.Media.TITLE,
                MediaStore.Audio.Media.ARTIST,
                MediaStore.Audio.Media.ALBUM_ID,
                MediaStore.Audio.Media.DURATION
            )
            val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"
            val cursor = context.contentResolver.query(
                uri,
                projection,
                selection,
                null,
                "${MediaStore.Audio.Media.TITLE} ASC"
            )

            cursor?.use { c ->
                val idCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumIdCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                val durationCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)

                while (c.moveToNext()) {
                    val id = c.getLong(idCol)
                    val title = c.getString(titleCol) ?: "Unknown Track"
                    val artist = c.getString(artistCol) ?: "Unknown Artist"
                    val albumId = c.getLong(albumIdCol)
                    val durationMs = c.getLong(durationCol)

                    val albumArtUri = "content://media/external/audio/albumart/$albumId"
                    val contentUri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id).toString()

                    list.add(
                        TrackItem(
                            title = title,
                            uploaderName = artist,
                            thumbnailUrl = albumArtUri,
                            url = contentUri,
                            durationSeconds = durationMs / 1000,
                            source = MusicSource.LOCAL_FILES,
                            directAudioUrl = contentUri
                        )
                    )
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        list
    }

    private fun searchAppleMusic(query: String): List<TrackItem> {
        return try {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val url = "https://itunes.apple.com/search?term=$encoded&media=music&entity=song&limit=25"
            val request = okhttp3.Request.Builder().url(url).build()
            val response = okHttpClient.newCall(request).execute()
            val jsonStr = response.body?.string() ?: return emptyList()
            val json = JSONObject(jsonStr)
            val array = json.optJSONArray("results") ?: return emptyList()
            val list = mutableListOf<TrackItem>()
            for (i in 0 until array.length()) {
                val item = array.getJSONObject(i)
                val title = item.optString("trackName", "Unknown Track")
                val artist = item.optString("artistName", "Unknown Artist")
                val artwork = item.optString("artworkUrl100", "").replace("100x100bb", "600x600bb")
                val streamUrl = item.optString("previewUrl", "")
                val trackUrl = item.optString("trackViewUrl", streamUrl)
                val durationMillis = item.optLong("trackTimeMillis", 0)
                if (streamUrl.isNotBlank()) {
                    list.add(
                        TrackItem(
                            title = title,
                            uploaderName = artist,
                            thumbnailUrl = artwork,
                            url = trackUrl,
                            durationSeconds = durationMillis / 1000,
                            source = MusicSource.APPLE_MUSIC,
                            directAudioUrl = streamUrl
                        )
                    )
                }
            }
            list
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    private fun extractFromService(
        service: StreamingService,
        query: String,
        sourceTag: MusicSource
    ): List<TrackItem> {
        return try {
            val searchExtractor = service.getSearchExtractor(query, emptyList(), "")
            searchExtractor.fetchPage()
            val items = searchExtractor.initialPage.items
            items.filterIsInstance<StreamInfoItem>()
                .filter { it.streamType == StreamType.AUDIO_STREAM || it.streamType == StreamType.VIDEO_STREAM }
                .map { item ->
                    TrackItem(
                        title = item.name ?: "Unknown Track",
                        uploaderName = item.uploaderName ?: "Unknown Artist",
                        thumbnailUrl = item.thumbnails.lastOrNull()?.url ?: "",
                        url = item.url ?: "",
                        durationSeconds = item.duration,
                        source = sourceTag
                    )
                }
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    suspend fun getAudioStreamInfo(track: TrackItem): AudioStreamInfo? = withContext(Dispatchers.IO) {
        if (!track.directAudioUrl.isNullOrBlank()) {
            val format = when (track.source) {
                MusicSource.APPLE_MUSIC -> "AAC 256kbps"
                MusicSource.LOCAL_FILES -> "FLAC"
                else -> "Opus"
            }
            return@withContext AudioStreamInfo(track.directAudioUrl, format, 160)
        }
        try {
            val service = if (track.url.contains("soundcloud.com") || track.source == MusicSource.SOUNDCLOUD) {
                ServiceList.SoundCloud
            } else {
                ServiceList.YouTube
            }
            val extractor = service.getStreamExtractor(track.url)
            extractor.fetchPage()
            val audioStreams = extractor.audioStreams
            val bestStream = audioStreams?.maxByOrNull { it.bitrate }
            if (bestStream != null) {
                val formatRaw = bestStream.format?.name ?: "Opus"
                val formatName = when {
                    formatRaw.contains("OPUS", ignoreCase = true) -> "Opus"
                    formatRaw.contains("M4A", ignoreCase = true) -> "M4A"
                    formatRaw.contains("AAC", ignoreCase = true) -> "AAC"
                    formatRaw.contains("WEBM", ignoreCase = true) -> "Opus"
                    formatRaw.contains("MP3", ignoreCase = true) -> "MP3"
                    else -> "Opus"
                }
                val bitrate = if (bestStream.bitrate > 0) bestStream.bitrate / 1000 else 160
                val streamUrl = bestStream.content
                if (streamUrl.isNotBlank()) {
                    AudioStreamInfo(streamUrl, formatName, bitrate)
                } else null
            } else if (!extractor.hlsUrl.isNullOrBlank()) {
                AudioStreamInfo(extractor.hlsUrl, "Opus", 160)
            } else {
                null
            }
        } catch (e: Exception) {
            e.printStackTrace()
            if (!track.directAudioUrl.isNullOrBlank()) {
                AudioStreamInfo(track.directAudioUrl, "Opus", 160)
            } else {
                null
            }
        }
    }

    suspend fun getVideoStreamInfo(track: TrackItem): AudioStreamInfo? = withContext(Dispatchers.IO) {
        try {
            if (track.source == MusicSource.YOUTUBE || track.url.contains("youtube.com") || track.url.contains("youtu.be")) {
                val extractor = ServiceList.YouTube.getStreamExtractor(track.url)
                extractor.fetchPage()
                val videoStreams = extractor.videoStreams
                val bestVideo = videoStreams?.maxByOrNull { it.height ?: 0 }
                if (bestVideo != null && !bestVideo.content.isNullOrBlank()) {
                    return@withContext AudioStreamInfo(bestVideo.content, "Music Video ${bestVideo.height}p", 1500)
                }
            }
            getAudioStreamInfo(track)
        } catch (e: Exception) {
            e.printStackTrace()
            getAudioStreamInfo(track)
        }
    }
}
