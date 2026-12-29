package com.lightgen.app.data

object LightGenConstants {
    const val APP_NAME = "LightGen"
    const val REPO_SLUG = "moon-light-code/LightGen"
    const val GITHUB_REPO_URL = "https://github.com/moon-light-code/LightGen"
    const val GITHUB_RELEASES_URL = "https://github.com/moon-light-code/LightGen/releases"
    const val GITHUB_ISSUES_URL = "https://github.com/moon-light-code/LightGen/issues/new/choose"
    const val VERSION_JSON_URL = "https://raw.githubusercontent.com/moon-light-code/LightGen/main/version.json"
    const val PROBE_SCHEMA_VERSION = 2

    val COMPETITIVE_GAME_PACKAGES: Set<String> = setOf(
        "com.tencent.ig",
        "com.pubg.imobile",
        "com.pubg.krmobile",
        "com.rekoo.pubgm",
        "com.vng.pubgmobile",
        "com.activision.callofduty.shooter",
        "com.garena.game.codm",
        "com.dts.freefireth",
        "com.dts.freefiremax",
        "com.riotgames.league.wildrift",
        "com.mobile.legends",
        "com.sozap.criticalops",
        "com.axlebolt.standoff2"
    )
}
