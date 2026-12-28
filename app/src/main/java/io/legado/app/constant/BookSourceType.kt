package io.legado.app.constant

import androidx.annotation.IntDef

object BookSourceType {

    const val default = 0           // 0 文本
    const val audio = 1             // 1 音频
    const val image = 2            // 2 图片
    const val file = 3               // 3 只提供下载服务的网站
    const val video = 4              // 4 视频/短剧（m3u8/rtsp/rtmp 直链）

    @Target(AnnotationTarget.VALUE_PARAMETER)
    @Retention(AnnotationRetention.SOURCE)
    @IntDef(default, audio, image, file, video)
    annotation class Type

}