package com.lucianross.emojiwallpaper.i18n

import java.util.Locale

data class AppStrings(
    val code: String,
    val languageLabel: String,
    val tutorialTitle: String,
    val tutorialBullets: List<String>
)

object AppI18n {
    val SUPPORTED = listOf(
        "EN" to "EN",
        "ZH-S" to "简",
        "ZH-T" to "繁",
        "ES" to "ES",
        "JA" to "日",
        "KO" to "한",
        "FR" to "FR"
    )

    private val MAP = mapOf(
        "EN" to AppStrings(
            code = "EN",
            languageLabel = "Language",
            tutorialTitle = "Quick Guide",
            tutorialBullets = listOf(
                "Install the APK and allow \"Install unknown apps\" if prompted.",
                "Tap \"Set Wallpaper\" to apply via Android's live wallpaper picker.",
                "Tune FPS cap (LTPO-friendly), RGB_565 caching, and AMOLED pure black mode in Settings."
            )
        ),
        "ZH-S" to AppStrings(
            code = "ZH-S",
            languageLabel = "语言 / Language",
            tutorialTitle = "使用教程",
            tutorialBullets = listOf(
                "安装 APK 时如遇提示，请允许“安装未知来源应用”。",
                "点击主界面「设为壁纸」，在系统动态壁纸选择器中应用即可实时同步。",
                "可在设置中调节帧率上限（适配 LTPO）、RGB_565 省电缓存及夜间 AMOLED 纯黑底色。"
            )
        ),
        "ZH-T" to AppStrings(
            code = "ZH-T",
            languageLabel = "語言 / Language",
            tutorialTitle = "使用教學",
            tutorialBullets = listOf(
                "安裝 APK 時如遇提示，請允許「安裝未知來源應用程式」。",
                "點擊主畫面「設為桌布」，於系統動態桌布選擇器中套用即可即時同步。",
                "可在設定中調整影格率上限（適配 LTPO）、RGB_565 省電快取及 AMOLED 純黑底色。"
            )
        ),
        "ES" to AppStrings(
            code = "ES",
            languageLabel = "Idioma / Language",
            tutorialTitle = "Guía rápida",
            tutorialBullets = listOf(
                "Instala el APK y permite \"Orígenes desconocidos\" si se solicita.",
                "Pulsa \"Establecer fondo\" para aplicarlo en el selector de fondos animados.",
                "Ajusta FPS (LTPO), caché RGB_565 y modo negro puro AMOLED en Ajustes."
            )
        ),
        "JA" to AppStrings(
            code = "JA",
            languageLabel = "言語 / Language",
            tutorialTitle = "使い方ガイド",
            tutorialBullets = listOf(
                "APK インストール時に「不明なアプリのインストール」を許可してください。",
                "「壁紙に設定」をタップしてライブ壁紙として適用します。",
                "設定から FPS 上限（LTPO 対応）、RGB_565 省電力、AMOLED 純黒モードを調整できます。"
            )
        ),
        "KO" to AppStrings(
            code = "KO",
            languageLabel = "언어 / Language",
            tutorialTitle = "사용 가이드",
            tutorialBullets = listOf(
                "APK 설치 시 \"알 수 없는 앱 설치\" 권한을 허용해 주세요.",
                "앱 내 \"배경화면 설정\"을 눌러 라이브 배경화면으로 적용합니다.",
                "설정에서 FPS 제한(LTPO), RGB_565 절전 캐시, AMOLED 순수 블랙을 조절하세요."
            )
        ),
        "FR" to AppStrings(
            code = "FR",
            languageLabel = "Langue / Language",
            tutorialTitle = "Guide rapide",
            tutorialBullets = listOf(
                "Installez l’APK et autorisez les sources inconnues si nécessaire.",
                "Appuyez sur « Définir le fond » pour l’appliquer via le sélecteur système.",
                "Réglez les FPS (LTPO), le cache RGB_565 et le noir pur AMOLED dans les paramètres."
            )
        )
    )

    fun resolveCode(savedCode: String): String {
        if (savedCode.isNotBlank() && MAP.containsKey(savedCode)) return savedCode
        val loc = Locale.getDefault()
        val lang = loc.language.lowercase()
        val country = loc.country.uppercase()
        return when {
            lang == "zh" && (country == "TW" || country == "HK" || country == "MO") -> "ZH-T"
            lang == "zh" -> "ZH-S"
            lang == "es" -> "ES"
            lang == "ja" -> "JA"
            lang == "ko" -> "KO"
            lang == "fr" -> "FR"
            else -> "EN"
        }
    }

    fun get(savedCode: String): AppStrings = MAP[resolveCode(savedCode)] ?: MAP.getValue("EN")
}
