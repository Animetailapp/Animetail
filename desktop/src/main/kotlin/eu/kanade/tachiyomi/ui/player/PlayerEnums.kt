package eu.kanade.tachiyomi.ui.player

/**
 * Pure JVM player enum definitions matching Android's `PlayerEnums.kt`.
 */
enum class SetAsArt {
    Success,
    AddToLibraryFirst,
    Error,
}

enum class ArtType {
    Cover,
    Background,
    Thumbnail,
}

enum class PlayerOrientation(val titleKey: String, val defaultLabel: String) {
    Free("rotation_free", "Free"),
    Video("rotation_video", "Video"),
    Portrait("rotation_portrait", "Portrait"),
    ReversePortrait("rotation_reverse_portrait", "Reverse portrait"),
    SensorPortrait("rotation_sensor_portrait", "Sensor portrait"),
    Landscape("rotation_landscape", "Landscape"),
    ReverseLandscape("rotation_reverse_landscape", "Reverse landscape"),
    SensorLandscape("rotation_sensor_landscape", "Sensor landscape"),
}

enum class VideoAspect(val titleKey: String, val defaultLabel: String) {
    Crop("video_crop_screen", "Crop"),
    Fit("video_fit_screen", "Fit"),
    Stretch("video_stretch_screen", "Stretch"),
}

enum class HorizontalSwipeGesture(val titleKey: String, val defaultLabel: String) {
    Seek("single_action_seek", "Seek"),
    Speed("horizontal_swipe_speed", "Speed"),
    Off("horizontal_swipe_off", "Off"),
}

enum class SingleActionGesture(val titleKey: String, val defaultLabel: String) {
    None("single_action_none", "None"),
    Seek("single_action_seek", "Seek"),
    PlayPause("single_action_playpause", "Play/Pause"),
    Switch("single_action_switch", "Switch"),
    Custom("single_action_custom", "Custom"),
}

enum class CustomKeyCodes(val keyCode: String) {
    DoubleTapLeft("0x10001"),
    DoubleTapCenter("0x10002"),
    DoubleTapRight("0x10003"),
    MediaPrevious("0x10004"),
    MediaPlay("0x10005"),
    MediaNext("0x10006"),
}

enum class Decoder(val title: String, val value: String) {
    AutoCopy("Auto", "auto-copy"),
    Auto("Auto", "auto"),
    SW("SW", "no"),
    HW("HW", "hwdec"),
    HWPlus("HW+", "hwdec-auto"),
}

fun getDecoderFromValue(value: String): Decoder =
    Decoder.entries.firstOrNull { it.value == value } ?: Decoder.Auto

enum class Debanding {
    None,
    CPU,
    GPU,
}

enum class Sheets {
    None,
    PlaybackSpeed,
    SubtitleTracks,
    AudioTracks,
    QualityTracks,
    HosterPriority,
    Chapters,
    More,
    Screenshot,
}

enum class Panels {
    None,
    SubtitleSettings,
    SubtitleDelay,
    AudioDelay,
    VideoFilters,
}
