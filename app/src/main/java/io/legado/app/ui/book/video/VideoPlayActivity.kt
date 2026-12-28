package io.legado.app.ui.book.video

import android.os.Bundle
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import io.legado.app.base.BaseActivity
import io.legado.app.constant.AppLog
import io.legado.app.constant.Theme
import io.legado.app.data.appDb
import io.legado.app.data.entities.Book
import io.legado.app.data.entities.BookChapter
import io.legado.app.data.entities.BookSource
import io.legado.app.databinding.ActivityVideoPlayBinding
import io.legado.app.help.exoplayer.ExoPlayerHelper
import io.legado.app.model.webBook.WebBook
import io.legado.app.utils.viewbindingdelegate.viewBinding
import kotlinx.coroutines.Dispatchers.IO
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * 视频/短剧播放页。
 *
 * 适用于 bookSourceType=4：目录规则产出剧集章节，正文规则解析出
 * 「播放直链,{"headers":{...}}」（m3u8/rtsp/rtmp/mp4），由 media3 播放。
 */
class VideoPlayActivity :
    BaseActivity<ActivityVideoPlayBinding>(
        fullScreen = false,
        toolBarTheme = Theme.Dark
    ) {

    override val binding by viewBinding(ActivityVideoPlayBinding::inflate)

    private var bookUrl: String? = null
    private var book: Book? = null
    private var bookSource: BookSource? = null
    private var chapters: List<BookChapter> = emptyList()
    private var chapterIndex = 0
    private var loading = false
    private var player: ExoPlayer? = null

    private val playerListener = object : Player.Listener {
        override fun onPlayerError(error: PlaybackException) {
            val msg = "视频播放出错(${error.errorCode})"
            AppLog.put(msg, error)
            android.widget.Toast.makeText(
                this@VideoPlayActivity,
                msg,
                android.widget.Toast.LENGTH_LONG
            ).show()
        }
    }

    override fun onActivityCreated(savedInstanceState: Bundle?) {
        bookUrl = intent.getStringExtra("bookUrl")
        binding.btnPrev.setOnClickListener { switchEpisode(-1) }
        binding.btnNext.setOnClickListener { switchEpisode(1) }
        initPlayer()
        loadBook()
    }

    private fun initPlayer() {
        val exoPlayer = ExoPlayerHelper.createHttpExoPlayer(this)
        exoPlayer.addListener(playerListener)
        binding.playerView.player = exoPlayer
        player = exoPlayer
    }

    private fun loadBook() {
        val url = bookUrl
        if (url.isNullOrBlank()) {
            finish()
            return
        }
        lifecycleScope.launch {
            val data = withContext(IO) {
                val b = appDb.bookDao.getBook(url) ?: return@withContext null
                val source = appDb.bookSourceDao.getBookSource(b.origin)
                val list = appDb.bookChapterDao.getChapterList(url)
                Triple(b, source, list)
            }
            if (data == null) {
                android.widget.Toast.makeText(
                    this@VideoPlayActivity,
                    "书籍不存在",
                    android.widget.Toast.LENGTH_SHORT
                ).show()
                finish()
                return@launch
            }
            book = data.first
            bookSource = data.second
            chapters = data.third
            chapterIndex = data.first.durChapterIndex
                .coerceIn(0, (chapters.lastIndex).coerceAtLeast(0))
            updateEpisodeUi()
            playCurrent()
        }
    }

    private fun updateEpisodeUi() {
        val chapter = chapters.getOrNull(chapterIndex)
        binding.tvVideoTitle.text = "${book?.name.orEmpty()} ${chapter?.title.orEmpty()}".trim()
        binding.tvEpisode.text = if (chapters.isEmpty()) {
            "0/0"
        } else {
            "${chapterIndex + 1}/${chapters.size}"
        }
        binding.btnPrev.isEnabled = chapterIndex > 0 && !loading
        binding.btnNext.isEnabled = chapterIndex < chapters.lastIndex && !loading
    }

    private fun switchEpisode(delta: Int) {
        if (loading || chapters.isEmpty()) return
        var target = chapterIndex + delta
        // 跳过目录里用于打印直链的调试章节（url 带 #print）
        while (target in chapters.indices) {
            val url = chapters[target].url
            if (!url.contains("#print")) break
            target += delta
        }
        if (target !in chapters.indices || target == chapterIndex) return
        chapterIndex = target
        updateEpisodeUi()
        playCurrent()
    }

    private fun playCurrent() {
        val b = book ?: return
        val source = bookSource
        val chapter = chapters.getOrNull(chapterIndex) ?: return
        if (source == null) {
            android.widget.Toast.makeText(
                this,
                "书源不存在或已被删除",
                android.widget.Toast.LENGTH_LONG
            ).show()
            return
        }
        loading = true
        updateEpisodeUi()
        binding.tvVideoTitle.text = "${b.name} ${chapter.title}（加载中…）"
        b.durChapterIndex = chapterIndex
        lifecycleScope.launch(IO) { appDb.bookDao.update(b) }
        // 播放直链可能带时效签名，不缓存正文解析结果
        WebBook.getContent(lifecycleScope, source, b, chapter, needSave = false)
            .onSuccess { content ->
                loading = false
                updateEpisodeUi()
                prepareStream(content)
            }
            .onError { error ->
                loading = false
                updateEpisodeUi()
                val msg = error.localizedMessage ?: error.toString()
                AppLog.put("视频章节加载失败: $msg", error)
                binding.tvVideoTitle.text = "加载失败：$msg"
                android.widget.Toast.makeText(
                    this@VideoPlayActivity,
                    "视频加载失败：$msg",
                    android.widget.Toast.LENGTH_LONG
                ).show()
            }
            .onFinally {
                loading = false
                updateEpisodeUi()
            }
    }

    private fun prepareStream(content: String?) {
        val raw = content?.trim().orEmpty()
        if (raw.isBlank()) {
            binding.tvVideoTitle.text = "未获取到播放地址"
            return
        }
        val (url, headers) = parseStream(raw)
        if (url == null) {
            // 书源调试章节会返回“直链: ...”之类的文本
            binding.tvVideoTitle.text = raw.take(500)
            android.widget.Toast.makeText(
                this,
                "未解析到可播放地址",
                android.widget.Toast.LENGTH_LONG
            ).show()
            return
        }
        val exoPlayer = player ?: return
        exoPlayer.setMediaItem(ExoPlayerHelper.createMediaItem(url, headers))
        exoPlayer.prepare()
        exoPlayer.playWhenReady = true
    }

    /**
     * 解析正文输出：
     *   播放地址
     *   播放地址,{"headers":{"Referer":"...","User-Agent":"..."}}
     * 也兼容 header 单数与直接多行中第一行 http/rtmp/rtsp 地址。
     */
    private fun parseStream(content: String): Pair<String?, Map<String, String>> {
        var headers: Map<String, String> = emptyMap()
        val optionsStart = content.indexOf(",{")
        val url: String? = if (optionsStart >= 0) {
            val head = content.substring(0, optionsStart).trim()
            val jsonStart = content.indexOf('{', optionsStart)
            val jsonEnd = content.lastIndexOf('}')
            if (jsonStart >= 0 && jsonEnd > jsonStart) {
                runCatching {
                    val obj = JSONObject(content.substring(jsonStart, jsonEnd + 1))
                    val headerObj = obj.optJSONObject("headers")
                        ?: obj.optJSONObject("header")
                    if (headerObj != null) {
                        val map = HashMap<String, String>()
                        val keys = headerObj.keys()
                        while (keys.hasNext()) {
                            val key = keys.next()
                            val value = headerObj.optString(key)
                            if (value.isNotBlank()) map[key] = value
                        }
                        headers = map
                    }
                }
            }
            head
        } else {
            content.lineSequence()
                .map { it.trim() }
                .firstOrNull {
                    it.startsWith("http://", true) ||
                        it.startsWith("https://", true) ||
                        it.startsWith("rtmp://", true) ||
                        it.startsWith("rtmps://", true) ||
                        it.startsWith("rtsp://", true)
                }
        }
        if (url.isNullOrBlank()) return null to headers
        if (!url.startsWith("http://", true) &&
            !url.startsWith("https://", true) &&
            !url.startsWith("rtmp://", true) &&
            !url.startsWith("rtmps://", true) &&
            !url.startsWith("rtsp://", true)
        ) {
            return null to headers
        }
        return url to headers
    }

    override fun onPause() {
        super.onPause()
        player?.pause()
    }

    override fun onDestroy() {
        super.onDestroy()
        binding.playerView.player = null
        player?.release()
        player = null
    }
}
