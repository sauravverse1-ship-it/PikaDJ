package com.pikadj.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.URL
import java.net.URLDecoder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors

/**
 * Embedded HTTP/1.1 localhost server for standalone Android APK playback.
 * Serves Vite dist assets from assets/public and proxies PikaMusic InnerTube APIs
 * with 256 KiB bounded range chunking to avoid googlevideo 403 throttling.
 */
class LocalDjServer(private val context: Context) {

    private data class ClientCfg(
        val name: String,
        val version: String,
        val id: String,
        val userAgent: String,
    )

    private data class ResolvedStream(
        val videoId: String,
        val url: String,
        val mimeType: String,
        val bitrate: Int,
        val contentLength: Long?,
        val durationSec: Int?,
        val title: String,
        val author: String,
        val thumbnail: String,
        val clientName: String,
        val userAgent: String,
        val expiresAt: Long,
    )

    private val webRemix = ClientCfg(
        "WEB_REMIX",
        "1.20260213.01.00",
        "67",
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64; rv:140.0) Gecko/20100101 Firefox/140.0"
    )

    private val streamClients = listOf(
        ClientCfg(
            "ANDROID_VR",
            "1.43.32",
            "28",
            "com.google.android.apps.youtube.vr.oculus/1.43.32 (Linux; U; Android 12; en_US; Quest 3; Build/SQ3A.220605.009.A1; Cronet/107.0.5284.2)"
        ),
        ClientCfg(
            "VISIONOS",
            "0.1",
            "101",
            "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/18.0 Safari/605.1.15"
        ),
        ClientCfg(
            "IOS",
            "21.03.1",
            "5",
            "com.google.ios.youtube/21.03.1 (iPhone16,2; U; CPU iOS 18_2 like Mac OS X;)"
        ),
        ClientCfg(
            "ANDROID_VR",
            "1.61.48",
            "28",
            "com.google.android.apps.youtube.vr.oculus/1.61.48 (Linux; U; Android 12; en_US; Oculus Quest 3; Build/SQ3A.220605.009.A1; Cronet/132.0.6808.3)"
        ),
    )

    private val streamCache = ConcurrentHashMap<String, ResolvedStream>()
    private val pool = Executors.newCachedThreadPool()
    private var serverSocket: ServerSocket? = null
    @Volatile private var running = false
    @Volatile private var visitorData: String? = null

    fun start(): Int {
        val ss = ServerSocket(0, 50, InetAddress.getByName("127.0.0.1"))
        serverSocket = ss
        running = true
        pool.execute {
            while (running) {
                try {
                    val client = ss.accept()
                    pool.execute { handleClient(client) }
                } catch (_: Exception) {
                    if (!running) break
                }
            }
        }
        return ss.localPort
    }

    fun stop() {
        running = false
        runCatching { serverSocket?.close() }
        pool.shutdownNow()
    }

    private fun handleClient(socket: Socket) {
        socket.use { sock ->
            val input = BufferedInputStream(sock.getInputStream())
            val out = BufferedOutputStream(sock.getOutputStream())
            val reqLine = readLine(input) ?: return
            val parts = reqLine.split(" ")
            if (parts.size < 2) return
            val fullPath = parts[1]

            val headers = HashMap<String, String>()
            while (true) {
                val line = readLine(input) ?: break
                if (line.isEmpty()) break
                val colon = line.indexOf(':')
                if (colon > 0) {
                    headers[line.substring(0, colon).trim().lowercase()] =
                        line.substring(colon + 1).trim()
                }
            }

            val qIdx = fullPath.indexOf('?')
            val path = if (qIdx >= 0) fullPath.substring(0, qIdx) else fullPath
            val query = parseQuery(if (qIdx >= 0) fullPath.substring(qIdx + 1) else "")

            try {
                when {
                    path == "/api/health" -> sendJson(out, 200, JSONObject().put("ok", true).put("service", "PikaDJ Android"))
                    path == "/api/home" -> sendJson(out, 200, handleHome(query["params"], query["browseId"] ?: "FEmusic_home"))
                    path == "/api/moods" -> sendJson(out, 200, handleMoods())
                    path == "/api/search" -> sendJson(out, 200, handleSearch(query["q"] ?: "", query["filter"] ?: "songs"))
                    path == "/api/suggestions" -> sendJson(out, 200, handleSuggestions(query["q"] ?: ""))
                    path.startsWith("/api/playlist/") -> {
                        val id = URLDecoder.decode(path.removePrefix("/api/playlist/"), "UTF-8")
                        sendJson(out, 200, handlePlaylist(id))
                    }
                    path == "/api/next" -> sendJson(out, 200, handleNext(query["videoId"] ?: ""))
                    path.startsWith("/api/lyrics/") -> {
                        val id = URLDecoder.decode(path.removePrefix("/api/lyrics/"), "UTF-8")
                        sendJson(out, 200, handleLyrics(id))
                    }
                    path.startsWith("/api/resolve/") -> {
                        val id = URLDecoder.decode(path.removePrefix("/api/resolve/"), "UTF-8")
                        val s = resolveAudioStream(id, false)
                        sendJson(
                            out,
                            200,
                            JSONObject()
                                .put("videoId", s.videoId)
                                .put("mimeType", s.mimeType)
                                .put("bitrate", s.bitrate)
                                .put("durationSec", s.durationSec)
                                .put("title", s.title)
                                .put("author", s.author)
                                .put("thumbnail", s.thumbnail)
                                .put("clientName", s.clientName)
                                .put("streamUrl", "/api/stream/${s.videoId}")
                        )
                    }
                    path.startsWith("/api/stream/") -> {
                        val id = URLDecoder.decode(path.removePrefix("/api/stream/"), "UTF-8")
                        handleStream(id, headers["range"], out)
                    }
                    path == "/api/artwork" -> handleArtwork(query["url"] ?: "", out)
                    else -> serveAsset(path, out)
                }
            } catch (e: Exception) {
                sendJson(out, 502, JSONObject().put("error", e.message ?: "Server error"))
            }
            out.flush()
        }
    }

    private fun readLine(input: InputStream): String? {
        val buf = ByteArrayOutputStream()
        while (true) {
            val b = input.read()
            if (b == -1) return if (buf.size() == 0) null else buf.toString("UTF-8")
            if (b == '\n'.code) break
            if (b != '\r'.code) buf.write(b)
        }
        return buf.toString("UTF-8")
    }

    private fun parseQuery(q: String): Map<String, String> {
        if (q.isBlank()) return emptyMap()
        val map = HashMap<String, String>()
        for (pair in q.split("&")) {
            val eq = pair.indexOf('=')
            if (eq > 0) {
                val k = URLDecoder.decode(pair.substring(0, eq), "UTF-8")
                val v = URLDecoder.decode(pair.substring(eq + 1), "UTF-8")
                map[k] = v
            }
        }
        return map
    }

    private fun serveAsset(reqPath: String, out: OutputStream) {
        val clean = reqPath.trimStart('/').ifEmpty { "index.html" }
        val assetPath = "public/$clean"
        val stream = runCatching { context.assets.open(assetPath) }.getOrElse {
            context.assets.open("public/index.html")
        }
        val bytes = stream.use { it.readBytes() }
        val mime = when {
            clean.endsWith(".html") -> "text/html; charset=utf-8"
            clean.endsWith(".js") -> "application/javascript; charset=utf-8"
            clean.endsWith(".css") -> "text/css; charset=utf-8"
            clean.endsWith(".svg") -> "image/svg+xml"
            clean.endsWith(".png") -> "image/png"
            else -> "application/octet-stream"
        }
        val hdr = "HTTP/1.1 200 OK\r\nContent-Type: $mime\r\nContent-Length: ${bytes.size}\r\nConnection: close\r\n\r\n"
        out.write(hdr.toByteArray())
        out.write(bytes)
    }

    private fun sendJson(out: OutputStream, status: Int, json: JSONObject) {
        val bytes = json.toString().toByteArray(Charsets.UTF_8)
        val statusText = if (status == 200) "OK" else "Bad Gateway"
        val hdr =
            "HTTP/1.1 $status $statusText\r\nContent-Type: application/json; charset=utf-8\r\nAccess-Control-Allow-Origin: *\r\nContent-Length: ${bytes.size}\r\nConnection: close\r\n\r\n"
        out.write(hdr.toByteArray())
        out.write(bytes)
    }

    private fun ytPost(endpoint: String, client: ClientCfg, body: JSONObject): JSONObject {
        val ctxClient = JSONObject()
            .put("clientName", client.name)
            .put("clientVersion", client.version)
            .put("gl", "IN")
            .put("hl", "en")
        visitorData?.let { ctxClient.put("visitorData", it) }

        val payload = JSONObject(body.toString())
        payload.put("context", JSONObject().put("client", ctxClient))

        val conn = (URL("https://music.youtube.com/youtubei/v1/$endpoint?prettyPrint=false").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 12000
            readTimeout = 15000
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("User-Agent", client.userAgent)
            setRequestProperty("X-Goog-Api-Format-Version", "1")
            setRequestProperty("X-YouTube-Client-Name", client.id)
            setRequestProperty("X-YouTube-Client-Version", client.version)
            setRequestProperty("X-Origin", "https://music.youtube.com")
            setRequestProperty("Referer", "https://music.youtube.com/")
            visitorData?.let { setRequestProperty("X-Goog-Visitor-Id", it) }
        }
        conn.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
        val text = conn.inputStream.bufferedReader().readText()
        val obj = JSONObject(text)
        val vd = obj.optJSONObject("responseContext")?.optString("visitorData")
        if (!vd.isNullOrBlank() && visitorData == null) visitorData = vd
        return obj
    }

    private fun joinRuns(runs: JSONArray?): String {
        if (runs == null) return ""
        val sb = StringBuilder()
        for (i in 0 until runs.length()) {
            sb.append(runs.optJSONObject(i)?.optString("text", "") ?: "")
        }
        return sb.toString()
    }

    private fun getThumb(obj: JSONObject?): String {
        if (obj == null) return ""
        val thumbs = obj.optJSONObject("thumbnail")?.optJSONObject("musicThumbnailRenderer")
            ?.optJSONObject("thumbnail")?.optJSONArray("thumbnails")
            ?: obj.optJSONObject("thumbnailRenderer")?.optJSONObject("musicThumbnailRenderer")
                ?.optJSONObject("thumbnail")?.optJSONArray("thumbnails")
            ?: obj.optJSONArray("thumbnails")
            ?: return ""
        if (thumbs.length() == 0) return ""
        val url = thumbs.optJSONObject(thumbs.length() - 1)?.optString("url", "") ?: ""
        return if (url.contains("lh3.googleusercontent.com")) {
            url.replace(Regex("=w\\d+-h\\d+[^&]*"), "=w544-h544-l90-rj")
        } else url
    }

    private fun parseDuration(text: String?): Int? {
        if (text.isNullOrBlank()) return null
        val p = text.trim().split(":").mapNotNull { it.toIntOrNull() }
        return when (p.size) {
            2 -> p[0] * 60 + p[1]
            3 -> p[0] * 3600 + p[1] * 60 + p[2]
            else -> null
        }
    }

    private fun parseResponsive(r: JSONObject?): JSONObject? {
        if (r == null) return null
        val cols = r.optJSONArray("flexColumns") ?: return null
        val col0 = cols.optJSONObject(0)?.optJSONObject("musicResponsiveListItemFlexColumnRenderer")?.optJSONObject("text")?.optJSONArray("runs")
        val col1 = cols.optJSONObject(1)?.optJSONObject("musicResponsiveListItemFlexColumnRenderer")?.optJSONObject("text")?.optJSONArray("runs")
        val title = joinRuns(col0)
        if (title.isBlank()) return null
        val videoId = r.optJSONObject("playlistItemData")?.optString("videoId")?.takeIf { it.isNotBlank() }
            ?: r.optJSONObject("navigationEndpoint")?.optJSONObject("watchEndpoint")?.optString("videoId")?.takeIf { it.isNotBlank() }
            ?: r.optJSONObject("overlay")?.optJSONObject("musicItemThumbnailOverlayRenderer")
                ?.optJSONObject("content")?.optJSONObject("musicPlayButtonRenderer")
                ?.optJSONObject("playNavigationEndpoint")?.optJSONObject("watchEndpoint")?.optString("videoId")?.takeIf { it.isNotBlank() }
        val browseId = r.optJSONObject("navigationEndpoint")?.optJSONObject("browseEndpoint")?.optString("browseId")?.takeIf { it.isNotBlank() }
        val thumb = getThumb(r)
        if (thumb.isBlank()) return null

        val subtitle = joinRuns(col1)
        val artistPart = subtitle.split(" • ").firstOrNull()?.takeIf { it.isNotBlank() } ?: "Artist"
        val artists = JSONArray().put(artistPart)
        val dur = parseDuration(subtitle.split(" • ").lastOrNull())

        if (videoId != null) {
            return JSONObject()
                .put("id", videoId)
                .put("title", title)
                .put("artists", artists)
                .put("durationSec", dur ?: JSONObject.NULL)
                .put("thumbnail", thumb)
                .put("kind", "song")
        }
        if (browseId != null) {
            val isAlbum = browseId.startsWith("MPREb_") || browseId.startsWith("OLAK5uy_")
            val plId = r.optJSONObject("overlay")?.optJSONObject("musicItemThumbnailOverlayRenderer")
                ?.optJSONObject("content")?.optJSONObject("musicPlayButtonRenderer")
                ?.optJSONObject("playNavigationEndpoint")?.optJSONObject("watchPlaylistEndpoint")?.optString("playlistId")
                ?.takeIf { it.isNotBlank() }
                ?: if (browseId.startsWith("VL")) browseId.substring(2) else null
            return JSONObject()
                .put("id", browseId)
                .put("browseId", browseId)
                .put("playlistId", plId)
                .put("title", title)
                .put("artists", artists)
                .put("durationSec", JSONObject.NULL)
                .put("thumbnail", thumb)
                .put("kind", if (isAlbum) "album" else "playlist")
        }
        return null
    }

    private fun parseTwoRow(r: JSONObject?): JSONObject? {
        if (r == null) return null
        val title = joinRuns(r.optJSONObject("title")?.optJSONArray("runs"))
        val thumb = getThumb(r)
        if (title.isBlank() || thumb.isBlank()) return null
        val subtitle = joinRuns(r.optJSONObject("subtitle")?.optJSONArray("runs"))
        val watch = r.optJSONObject("navigationEndpoint")?.optJSONObject("watchEndpoint")
        val browse = r.optJSONObject("navigationEndpoint")?.optJSONObject("browseEndpoint")

        val videoId = watch?.optString("videoId")?.takeIf { it.isNotBlank() }
        if (videoId != null) {
            return JSONObject()
                .put("id", videoId)
                .put("title", title)
                .put("artists", JSONArray().put(subtitle.ifBlank { "Artist" }))
                .put("durationSec", JSONObject.NULL)
                .put("thumbnail", thumb)
                .put("kind", "song")
        }
        val bId = browse?.optString("browseId")?.takeIf { it.isNotBlank() } ?: return null
        if (bId.startsWith("UC")) return null
        val plId = r.optJSONObject("thumbnailOverlay")?.optJSONObject("musicItemThumbnailOverlayRenderer")
            ?.optJSONObject("content")?.optJSONObject("musicPlayButtonRenderer")
            ?.optJSONObject("playNavigationEndpoint")?.optJSONObject("watchPlaylistEndpoint")?.optString("playlistId")
            ?.takeIf { it.isNotBlank() }
            ?: if (bId.startsWith("VL")) bId.substring(2) else null
        return JSONObject()
            .put("id", bId)
            .put("browseId", bId)
            .put("playlistId", plId)
            .put("title", title)
            .put("artists", JSONArray().put(subtitle.ifBlank { "Curated Mix" }))
            .put("durationSec", JSONObject.NULL)
            .put("thumbnail", thumb)
            .put("kind", if (bId.startsWith("MPREb_") || bId.startsWith("OLAK5uy_")) "album" else "playlist")
    }

    private fun handleHome(params: String?, browseId: String): JSONObject {
        val body = JSONObject().put("browseId", browseId)
        if (!params.isNullOrBlank()) body.put("params", params)
        val data = ytPost("browse", webRemix, body)
        val sectionList = data.optJSONObject("contents")?.optJSONObject("singleColumnBrowseResultsRenderer")
            ?.optJSONArray("tabs")?.optJSONObject(0)?.optJSONObject("tabRenderer")
            ?.optJSONObject("content")?.optJSONObject("sectionListRenderer")

        val chips = JSONArray()
        val rawChips = sectionList?.optJSONObject("header")?.optJSONObject("chipCloudRenderer")?.optJSONArray("chips")
        if (rawChips != null) {
            for (i in 0 until rawChips.length()) {
                val c = rawChips.optJSONObject(i)?.optJSONObject("chipCloudChipRenderer") ?: continue
                val title = joinRuns(c.optJSONObject("text")?.optJSONArray("runs"))
                val ep = c.optJSONObject("navigationEndpoint")?.optJSONObject("browseEndpoint")
                if (title.isNotBlank()) {
                    chips.put(
                        JSONObject()
                            .put("title", title)
                            .put("browseId", ep?.optString("browseId"))
                            .put("params", ep?.optString("params"))
                    )
                }
            }
        }

        val sections = JSONArray()
        val contents = sectionList?.optJSONArray("contents") ?: JSONArray()
        for (i in 0 until contents.length()) {
            val c = contents.optJSONObject(i) ?: continue
            val car = c.optJSONObject("musicCarouselShelfRenderer") ?: continue
            val hdr = car.optJSONObject("header")?.optJSONObject("musicCarouselShelfBasicHeaderRenderer")
            val title = joinRuns(hdr?.optJSONObject("title")?.optJSONArray("runs"))
            val subtitle = joinRuns(hdr?.optJSONObject("strapline")?.optJSONArray("runs"))
            val items = JSONArray()
            val arr = car.optJSONArray("contents") ?: JSONArray()
            for (j in 0 until arr.length()) {
                val row = arr.optJSONObject(j) ?: continue
                val item = parseTwoRow(row.optJSONObject("musicTwoRowItemRenderer"))
                    ?: parseResponsive(row.optJSONObject("musicResponsiveListItemRenderer"))
                if (item != null) items.put(item)
            }
            if (title.isNotBlank() && items.length() > 0) {
                sections.put(
                    JSONObject()
                        .put("title", title)
                        .put("subtitle", subtitle.ifBlank { null })
                        .put("items", items)
                )
            }
        }
        return JSONObject().put("chips", chips).put("sections", sections)
    }

    private fun handleMoods(): JSONObject {
        val data = ytPost("browse", webRemix, JSONObject().put("browseId", "FEmusic_moods_and_genres"))
        val contents = data.optJSONObject("contents")?.optJSONObject("singleColumnBrowseResultsRenderer")
            ?.optJSONArray("tabs")?.optJSONObject(0)?.optJSONObject("tabRenderer")
            ?.optJSONObject("content")?.optJSONObject("sectionListRenderer")?.optJSONArray("contents") ?: JSONArray()
        val groups = JSONArray()
        for (i in 0 until contents.length()) {
            val grid = contents.optJSONObject(i)?.optJSONObject("gridRenderer") ?: continue
            val title = joinRuns(grid.optJSONObject("header")?.optJSONObject("gridHeaderRenderer")?.optJSONObject("title")?.optJSONArray("runs"))
                .ifBlank { "Moods & Genres" }
            val items = JSONArray()
            val arr = grid.optJSONArray("items") ?: JSONArray()
            for (j in 0 until arr.length()) {
                val btn = arr.optJSONObject(j)?.optJSONObject("musicNavigationButtonRenderer") ?: continue
                val label = joinRuns(btn.optJSONObject("buttonText")?.optJSONArray("runs"))
                val ep = btn.optJSONObject("clickCommand")?.optJSONObject("browseEndpoint") ?: continue
                val bId = ep.optString("browseId")
                val prm = ep.optString("params")
                if (label.isNotBlank() && bId.isNotBlank() && prm.isNotBlank()) {
                    val stripe = btn.optJSONObject("solid")?.optLong("leftStripeColor", 0L) ?: 0L
                    val color = if (stripe != 0L) String.format("#%06x", stripe and 0xFFFFFF) else "#FA2D48"
                    items.put(JSONObject().put("title", label).put("color", color).put("browseId", bId).put("params", prm))
                }
            }
            if (items.length() > 0) groups.put(JSONObject().put("title", title).put("items", items))
        }
        return JSONObject().put("groups", groups)
    }

    private fun handleSearch(query: String, filter: String): JSONObject {
        if (query.isBlank()) return JSONObject().put("items", JSONArray())
        val params = when (filter) {
            "songs" -> "EgWKAQIIAWoKEAoQAxAEEAkQBQ%3D%3D"
            "playlists" -> "EgWKAQIoAWoKEAoQAxAEEAkQBQ%3D%3D"
            "albums" -> "EgWKAQIYAWoKEAoQAxAEEAkQBQ%3D%3D"
            "videos" -> "EgWKAQIQAWoKEAoQAxAEEAkQBQ%3D%3D"
            else -> null
        }
        val body = JSONObject().put("query", query)
        if (params != null) body.put("params", params)
        val data = ytPost("search", webRemix, body)
        val contents = data.optJSONObject("contents")?.optJSONObject("tabbedSearchResultsRenderer")
            ?.optJSONArray("tabs")?.optJSONObject(0)?.optJSONObject("tabRenderer")
            ?.optJSONObject("content")?.optJSONObject("sectionListRenderer")?.optJSONArray("contents") ?: JSONArray()

        val items = JSONArray()
        val seen = HashSet<String>()
        for (i in 0 until contents.length()) {
            val sec = contents.optJSONObject(i) ?: continue
            val shelf = sec.optJSONObject("musicShelfRenderer")
            if (shelf != null) {
                val arr = shelf.optJSONArray("contents") ?: JSONArray()
                for (j in 0 until arr.length()) {
                    val item = parseResponsive(arr.optJSONObject(j)?.optJSONObject("musicResponsiveListItemRenderer"))
                    if (item != null && seen.add(item.getString("id"))) items.put(item)
                }
            }
        }
        return JSONObject().put("items", items)
    }

    private fun handleSuggestions(input: String): JSONObject {
        if (input.isBlank()) return JSONObject().put("queries", JSONArray())
        val data = ytPost("music/get_search_suggestions", webRemix, JSONObject().put("input", input))
        val out = JSONArray()
        val arr = data.optJSONArray("contents")?.optJSONObject(0)
            ?.optJSONObject("searchSuggestionsSectionRenderer")?.optJSONArray("contents") ?: JSONArray()
        for (i in 0 until arr.length()) {
            val txt = joinRuns(arr.optJSONObject(i)?.optJSONObject("searchSuggestionRenderer")?.optJSONObject("suggestion")?.optJSONArray("runs"))
            if (txt.isNotBlank()) out.put(txt)
        }
        return JSONObject().put("queries", out)
    }

    private fun handlePlaylist(id: String): JSONObject {
        val browseId = if (id.startsWith("PL") || id.startsWith("RD")) "VL$id" else id
        val data = ytPost("browse", webRemix, JSONObject().put("browseId", browseId))
        val twoCol = data.optJSONObject("contents")?.optJSONObject("twoColumnBrowseResultsRenderer")
        val hdr = twoCol?.optJSONArray("tabs")?.optJSONObject(0)?.optJSONObject("tabRenderer")
            ?.optJSONObject("content")?.optJSONObject("sectionListRenderer")?.optJSONArray("contents")
            ?.optJSONObject(0)?.optJSONObject("musicResponsiveHeaderRenderer")
            ?: data.optJSONObject("header")?.optJSONObject("musicDetailHeaderRenderer")
        val title = joinRuns(hdr?.optJSONObject("title")?.optJSONArray("runs")).ifBlank { "Mix" }
        val thumb = getThumb(hdr)
        val secArr = twoCol?.optJSONObject("secondaryContents")?.optJSONObject("sectionListRenderer")?.optJSONArray("contents")
            ?: data.optJSONObject("contents")?.optJSONObject("singleColumnBrowseResultsRenderer")?.optJSONArray("tabs")
                ?.optJSONObject(0)?.optJSONObject("tabRenderer")?.optJSONObject("content")?.optJSONObject("sectionListRenderer")
                ?.optJSONArray("contents") ?: JSONArray()
        val songs = JSONArray()
        for (i in 0 until secArr.length()) {
            val sec = secArr.optJSONObject(i) ?: continue
            val list = sec.optJSONObject("musicPlaylistShelfRenderer")?.optJSONArray("contents")
                ?: sec.optJSONObject("musicShelfRenderer")?.optJSONArray("contents") ?: continue
            for (j in 0 until list.length()) {
                val item = parseResponsive(list.optJSONObject(j)?.optJSONObject("musicResponsiveListItemRenderer"))
                if (item != null && item.optString("kind") == "song") songs.put(item)
            }
        }
        return JSONObject()
            .put("id", id)
            .put("title", title)
            .put("subtitle", "")
            .put("description", "")
            .put("thumbnail", thumb.ifBlank { songs.optJSONObject(0)?.optString("thumbnail") ?: "" })
            .put("songs", songs)
    }

    private fun handleNext(videoId: String): JSONObject {
        if (videoId.isBlank()) return JSONObject().put("songs", JSONArray())
        val data = ytPost("next", webRemix, JSONObject().put("videoId", videoId).put("isAudioOnly", true))
        val tabs = data.optJSONObject("contents")?.optJSONObject("singleColumnMusicWatchNextResultsRenderer")
            ?.optJSONObject("tabbedRenderer")?.optJSONObject("watchNextTabbedResultsRenderer")?.optJSONArray("tabs")
        val panel = tabs?.optJSONObject(0)?.optJSONObject("tabRenderer")?.optJSONObject("content")
            ?.optJSONObject("musicQueueRenderer")?.optJSONObject("content")?.optJSONObject("playlistPanelRenderer")
            ?.optJSONArray("contents") ?: JSONArray()
        val lyricsBrowseId = tabs?.optJSONObject(1)?.optJSONObject("tabRenderer")?.optJSONObject("endpoint")
            ?.optJSONObject("browseEndpoint")?.optString("browseId")

        val songs = JSONArray()
        for (i in 0 until panel.length()) {
            val v = panel.optJSONObject(i)?.optJSONObject("playlistPanelVideoRenderer") ?: continue
            val vid = v.optString("videoId").takeIf { it.isNotBlank() } ?: continue
            val title = joinRuns(v.optJSONObject("title")?.optJSONArray("runs")).ifBlank { "Track" }
            val byline = joinRuns(v.optJSONObject("shortBylineText")?.optJSONArray("runs")).split(" • ").firstOrNull() ?: "Artist"
            val thumb = getThumb(v)
            songs.put(
                JSONObject()
                    .put("id", vid)
                    .put("title", title)
                    .put("artists", JSONArray().put(byline))
                    .put("durationSec", parseDuration(joinRuns(v.optJSONObject("lengthText")?.optJSONArray("runs"))) ?: JSONObject.NULL)
                    .put("thumbnail", thumb)
                    .put("kind", "song")
            )
        }
        return JSONObject().put("songs", songs).put("lyricsBrowseId", lyricsBrowseId)
    }

    private fun handleLyrics(videoId: String): JSONObject {
        val next = handleNext(videoId)
        val bId = next.optString("lyricsBrowseId").takeIf { it.isNotBlank() }
            ?: return JSONObject().put("lyrics", JSONObject.NULL)
        val browse = ytPost("browse", webRemix, JSONObject().put("browseId", bId))
        val contents = browse.optJSONObject("contents")?.optJSONObject("sectionListRenderer")?.optJSONArray("contents") ?: JSONArray()
        for (i in 0 until contents.length()) {
            val runs = contents.optJSONObject(i)?.optJSONObject("musicDescriptionShelfRenderer")
                ?.optJSONObject("description")?.optJSONArray("runs")
            if (runs != null) return JSONObject().put("lyrics", joinRuns(runs))
        }
        return JSONObject().put("lyrics", JSONObject.NULL)
    }

    private fun resolveAudioStream(videoId: String, forceRefresh: Boolean): ResolvedStream {
        if (!forceRefresh) {
            val cached = streamCache[videoId]
            if (cached != null && cached.expiresAt > System.currentTimeMillis() + 60_000) return cached
        }
        for (client in streamClients) {
            try {
                val data = ytPost("player", client, JSONObject().put("videoId", videoId))
                if (data.optJSONObject("playabilityStatus")?.optString("status") != "OK") continue
                val formats = data.optJSONObject("streamingData")?.optJSONArray("adaptiveFormats") ?: continue
                var best: JSONObject? = null
                var bestScore = -1L
                for (i in 0 until formats.length()) {
                    val f = formats.optJSONObject(i) ?: continue
                    val mime = f.optString("mimeType", "")
                    val url = f.optString("url", "")
                    if (!mime.startsWith("audio/") || url.isBlank()) continue
                    val score = (if (mime.contains("audio/mp4")) 10_000_000L else 0L) + f.optLong("bitrate", 0L)
                    if (score > bestScore) {
                        bestScore = score
                        best = f
                    }
                }
                if (best != null) {
                    val vd = data.optJSONObject("videoDetails")
                    val thumbs = vd?.optJSONObject("thumbnail")?.optJSONArray("thumbnails")
                    val thumb = if (thumbs != null && thumbs.length() > 0) {
                        thumbs.optJSONObject(thumbs.length() - 1)?.optString("url", "") ?: ""
                    } else ""
                    val res = ResolvedStream(
                        videoId = videoId,
                        url = best.getString("url"),
                        mimeType = best.getString("mimeType"),
                        bitrate = best.optInt("bitrate", 128000),
                        contentLength = best.optString("contentLength").toLongOrNull(),
                        durationSec = vd?.optString("lengthSeconds")?.toIntOrNull(),
                        title = vd?.optString("title", "Track") ?: "Track",
                        author = vd?.optString("author", "Artist") ?: "Artist",
                        thumbnail = thumb,
                        clientName = client.name,
                        userAgent = client.userAgent,
                        expiresAt = System.currentTimeMillis() + 14_400_000L
                    )
                    streamCache[videoId] = res
                    return res
                }
            } catch (_: Exception) {
            }
        }
        throw IllegalStateException("No playable audio stream found for $videoId")
    }

    private fun handleStream(videoId: String, rangeHeader: String?, out: OutputStream) {
        val chunkBytes = 262_144L
        var stream = resolveAudioStream(videoId, false)

        var reqStart = 0L
        var reqEnd: Long? = null
        if (rangeHeader != null) {
            val m = Regex("bytes=(\\d+)-(\\d*)").find(rangeHeader.trim())
            if (m != null) {
                reqStart = m.groupValues[1].toLong()
                reqEnd = m.groupValues[2].toLongOrNull()
            }
        }

        fun openChunk(start: Long, end: Long): HttpURLConnection {
            var conn = (URL(stream.url).openConnection() as HttpURLConnection).apply {
                setRequestProperty("User-Agent", stream.userAgent)
                setRequestProperty("Range", "bytes=$start-$end")
                connectTimeout = 10000
                readTimeout = 15000
            }
            if (conn.responseCode == 403 || conn.responseCode == 410) {
                conn.disconnect()
                streamCache.remove(videoId)
                stream = resolveAudioStream(videoId, true)
                conn = (URL(stream.url).openConnection() as HttpURLConnection).apply {
                    setRequestProperty("User-Agent", stream.userAgent)
                    setRequestProperty("Range", "bytes=$start-$end")
                    connectTimeout = 10000
                    readTimeout = 15000
                }
            }
            return conn
        }

        val firstEnd = if (reqEnd != null) minOf(reqEnd, reqStart + chunkBytes - 1) else reqStart + chunkBytes - 1
        val firstConn = openChunk(reqStart, firstEnd)
        val firstCode = firstConn.responseCode
        if (firstCode !in 200..299) {
            firstConn.disconnect()
            sendJson(out, firstCode, JSONObject().put("error", "Upstream HTTP $firstCode"))
            return
        }

        var totalSize = stream.contentLength
        val cr = firstConn.getHeaderField("Content-Range")
        if (cr != null) {
            Regex("/(\\d+)$").find(cr)?.groupValues?.getOrNull(1)?.toLongOrNull()?.let { totalSize = it }
        }
        val finalEnd = when {
            reqEnd != null && totalSize != null -> minOf(reqEnd, totalSize - 1)
            reqEnd != null -> reqEnd
            totalSize != null -> totalSize - 1
            else -> null
        }

        val ct = firstConn.contentType ?: stream.mimeType.substringBefore(";")
        val sb = StringBuilder()
        if (rangeHeader != null && totalSize != null && finalEnd != null) {
            sb.append("HTTP/1.1 206 Partial Content\r\n")
            sb.append("Content-Range: bytes $reqStart-$finalEnd/$totalSize\r\n")
            sb.append("Content-Length: ${finalEnd - reqStart + 1}\r\n")
        } else if (totalSize != null) {
            sb.append("HTTP/1.1 200 OK\r\n")
            sb.append("Content-Length: ${totalSize - reqStart}\r\n")
        } else {
            sb.append("HTTP/1.1 $firstCode OK\r\n")
        }
        sb.append("Content-Type: $ct\r\nAccept-Ranges: bytes\r\nAccess-Control-Allow-Origin: *\r\nConnection: close\r\n\r\n")
        out.write(sb.toString().toByteArray())

        val buf = ByteArray(16384)
        var cursor = reqStart
        firstConn.inputStream.use { inp ->
            while (true) {
                val n = inp.read(buf)
                if (n <= 0) break
                out.write(buf, 0, n)
                cursor += n
            }
        }
        firstConn.disconnect()

        while (finalEnd == null || cursor <= finalEnd) {
            val nextEnd = if (finalEnd != null) minOf(finalEnd, cursor + chunkBytes - 1) else cursor + chunkBytes - 1
            val cConn = openChunk(cursor, nextEnd)
            val code = cConn.responseCode
            if (code == 416 || code !in 200..299) {
                cConn.disconnect()
                break
            }
            var readThisChunk = 0L
            cConn.inputStream.use { inp ->
                while (true) {
                    val n = inp.read(buf)
                    if (n <= 0) break
                    out.write(buf, 0, n)
                    readThisChunk += n
                }
            }
            cConn.disconnect()
            if (readThisChunk == 0L) break
            cursor += readThisChunk
        }
    }

    private fun handleArtwork(rawUrl: String, out: OutputStream) {
        if (!rawUrl.startsWith("https://")) {
            sendJson(out, 400, JSONObject().put("error", "Invalid artwork URL"))
            return
        }
        val conn = (URL(rawUrl).openConnection() as HttpURLConnection).apply {
            connectTimeout = 8000
            readTimeout = 8000
        }
        val bytes = conn.inputStream.use { it.readBytes() }
        val ct = conn.contentType ?: "image/jpeg"
        val hdr =
            "HTTP/1.1 200 OK\r\nContent-Type: $ct\r\nAccess-Control-Allow-Origin: *\r\nContent-Length: ${bytes.size}\r\nConnection: close\r\n\r\n"
        out.write(hdr.toByteArray())
        out.write(bytes)
        conn.disconnect()
    }
}
