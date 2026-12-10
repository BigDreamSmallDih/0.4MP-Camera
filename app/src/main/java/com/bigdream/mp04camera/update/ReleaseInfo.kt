package com.bigdream.mp04camera.update

import org.json.JSONObject

data class ReleaseInfo(
    val version: String,
    val notes: String,
    val pageUrl: String,
    val apkUrl: String?,
)

/** Reads the body of GitHub's "latest release" endpoint; null when it is not a usable release. */
fun parseRelease(json: String): ReleaseInfo? = runCatching {
    val release = JSONObject(json)
    val tag = release.getString("tag_name")
    var apkUrl: String? = null
    val assets = release.optJSONArray("assets")
    if (assets != null) {
        for (i in 0 until assets.length()) {
            val asset = assets.getJSONObject(i)
            if (asset.optString("name").endsWith(".apk", ignoreCase = true)) {
                apkUrl = asset.optString("browser_download_url").ifEmpty { null }
                break
            }
        }
    }
    ReleaseInfo(
        version = tag.removePrefix("v").removePrefix("V"),
        notes = release.optString("body"),
        pageUrl = release.optString("html_url"),
        apkUrl = apkUrl,
    )
}.getOrNull()
