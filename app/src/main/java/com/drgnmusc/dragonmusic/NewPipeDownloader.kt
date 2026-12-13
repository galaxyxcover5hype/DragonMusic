package com.drgnmusc.dragonmusic

import android.webkit.CookieManager
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Request
import org.schabi.newpipe.extractor.downloader.Response
import java.util.concurrent.TimeUnit

class NewPipeDownloader private constructor() : Downloader() {

    @Volatile
    private var soundCloudCookies: String? = null

    @Volatile
    private var soundCloudUserAgent: String? = null

    @Volatile
    private var discoveredSoundCloudClientId: String? = null

    @Volatile
    var soundCloudClientIdDiagnostic: String = "Not checked yet"
        private set

    fun setSoundCloudCookies(cookies: String?) {
        soundCloudCookies = cookies?.takeIf { it.isNotBlank() }
    }

    fun setSoundCloudUserAgent(userAgent: String?) {
        soundCloudUserAgent = userAgent?.replace("; wv", "")?.takeIf { it.isNotBlank() }
    }

    fun setSoundCloudClientId(clientId: String?) {
        discoveredSoundCloudClientId = clientId
            ?.trim()
            ?.takeIf { it.matches(Regex("[A-Za-z0-9_-]{8,256}")) }
    }

    private val client = OkHttpClient.Builder()
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    companion object {
        @Volatile
        private var instance: NewPipeDownloader? = null

        fun getInstance(): NewPipeDownloader {
            return instance ?: synchronized(this) {
                instance ?: NewPipeDownloader().also { instance = it }
            }
        }
    }

    override fun execute(request: Request): Response {
        val httpMethod = request.httpMethod()
        val url = request.url()
        val headers = request.headers()
        val dataToSend = request.dataToSend()

        val requestBuilder = okhttp3.Request.Builder()
            .method(httpMethod, dataToSend?.toRequestBody())
            .url(url)
            .addHeader(
                "User-Agent",
                "Mozilla/5.0 (Windows NT 10.0; Win64; x64; rv:128.0) Gecko/20100101 Firefox/128.0"
            )
            .addHeader("Accept-Language", "en-US,en;q=0.9")




        headers.forEach { (headerName, headerValueList) ->
            if (headerValueList.size > 1) {
                requestBuilder.removeHeader(headerName)
                headerValueList.forEach { requestBuilder.addHeader(headerName, it) }
            } else if (headerValueList.size == 1) {
                requestBuilder.header(headerName, headerValueList[0])
            }
        }

        val requestUrl = requestBuilder.build().url
        val host = requestUrl.host
        val isSoundCloudHost = host == "soundcloud.com" || host.endsWith(".soundcloud.com")
        val isSoundCloudAsset = host.endsWith(".sndcdn.com")
        if (isSoundCloudHost || isSoundCloudAsset) {
            soundCloudUserAgent?.let { requestBuilder.header("User-Agent", it) }
        }
        if (isSoundCloudHost) {
            soundCloudCookies?.let { requestBuilder.header("Cookie", it) }
        }

        // NewPipeExtractor asks for only bytes 0-50000 of SoundCloud bundles. The
        // current client ID can occur later in the script, so request the whole file.
        if (isSoundCloudAsset && requestUrl.encodedPath.endsWith(".js")) {
            requestBuilder.removeHeader("Range")
        }

        val response = client.newCall(requestBuilder.build()).execute()
        val responseBody = response.body?.string() ?: ""
        if (isSoundCloudHost || isSoundCloudAsset) {
            extractSoundCloudClientId(responseBody)?.let {
                discoveredSoundCloudClientId = it
                soundCloudClientIdDiagnostic = "A client ID was found in a SoundCloud response."
            }
        }
        if (isSoundCloudHost && requestUrl.encodedPath.trimEnd('/').isEmpty()) {
            val scriptCount = Regex("""<script[^>]+src=["']([^"']*sndcdn\.com/assets/[^"']+\.js)["']""", RegexOption.IGNORE_CASE)
                .findAll(responseBody).count()
            soundCloudClientIdDiagnostic = "SoundCloud homepage loaded; $scriptCount client-ID script candidates found."
        }
        // NewPipeExtractor v0.27.1 looks for the exact legacy token `,client_id:"..."`.
        // SoundCloud's bundles sometimes format that field differently, so normalize a
        // valid client ID into the form its parser already understands.
        val responseBodyToReturn = if (isSoundCloudAsset && requestUrl.encodedPath.endsWith(".js")) {
            val legacyClientId = Regex(",client_id:\"([^\"]+)\"")
            if (legacyClientId.containsMatchIn(responseBody)) {
                soundCloudClientIdDiagnostic = "Client ID found in a SoundCloud script."
                responseBody
            } else {
                val clientId = extractSoundCloudClientId(responseBody) ?: discoveredSoundCloudClientId
                soundCloudClientIdDiagnostic = if (clientId == null) {
                    "SoundCloud script loaded (${responseBody.length} characters), but no client ID pattern matched."
                } else {
                    "Client ID found and normalized from a SoundCloud script."
                }
                if (clientId != null) "$responseBody\n,client_id:\"$clientId\"" else responseBody
            }
        } else responseBody
        val latestUrl = response.request.url.toString()

        return Response(
            response.code,
            response.message,
            response.headers.toMultimap(),
            responseBodyToReturn,
            latestUrl
        )
    }

    private fun extractSoundCloudClientId(body: String): String? {
        val patterns = listOf(
            Regex("""[\"']?client_id[\"']?\s*[:=]\s*[\"']([A-Za-z0-9_-]{8,256})[\"']""", RegexOption.IGNORE_CASE),
            Regex("""[\"']?clientId[\"']?\s*[:=]\s*[\"']([A-Za-z0-9_-]{8,256})[\"']"""),
            Regex("""(?:client_id|clientId)=([A-Za-z0-9_-]{8,256})""", RegexOption.IGNORE_CASE)
        )
        return patterns.firstNotNullOfOrNull { pattern ->
            pattern.find(body)?.groupValues?.getOrNull(1)
        }
    }
}
