package com.quantum_prof.vtscansuite.offline

enum class TrackerCategory(val label: String) {
    ADS("Ads"),
    ANALYTICS("Analytics"),
    ATTRIBUTION("Attribution"),
    CRASH("Crash"),
    SOCIAL("Social"),
    PUSH("Push"),
    PROFILING("Profiling")
}

data class TrackerSignature(
    val id: String,
    val name: String,
    val category: TrackerCategory,
    val needles: List<String>,
    val note: String
)

data class TrackerMatch(
    val signature: TrackerSignature,
    val matchedNeedle: String,
    val sources: List<String>
)

/**
 * Pure JVM database and scanner for common Android ad, analytics, attribution,
 * crash reporting, push, and profiling SDK signatures inside DEX files.
 */
object OfflineTrackerDatabase {

    val signatures: List<TrackerSignature> = listOf(
        // Ads
        TrackerSignature(
            id = "admob",
            name = "Google AdMob",
            category = TrackerCategory.ADS,
            needles = listOf("Lcom/google/android/gms/ads/", "Lcom/google/ads/"),
            note = "Serves Google display, interstitial, and rewarded ads."
        ),
        TrackerSignature(
            id = "meta_ads",
            name = "Meta Audience Network",
            category = TrackerCategory.ADS,
            needles = listOf("Lcom/facebook/ads/"),
            note = "Ad network operated by Meta."
        ),
        TrackerSignature(
            id = "unity_ads",
            name = "Unity Ads",
            category = TrackerCategory.ADS,
            needles = listOf("Lcom/unity3d/ads/", "Lcom/unity3d/services/ads/"),
            note = "Mobile game ad monetization SDK."
        ),
        TrackerSignature(
            id = "applovin",
            name = "AppLovin MAX",
            category = TrackerCategory.ADS,
            needles = listOf("Lcom/applovin/"),
            note = "Ad mediation and bidding network."
        ),
        TrackerSignature(
            id = "ironsource",
            name = "ironSource / Unity LevelPlay",
            category = TrackerCategory.ADS,
            needles = listOf("Lcom/ironsource/"),
            note = "Ad mediation and monetization platform."
        ),
        TrackerSignature(
            id = "pangle",
            name = "Pangle (ByteDance Ads)",
            category = TrackerCategory.ADS,
            needles = listOf("Lcom/bytedance/sdk/openadsdk/"),
            note = "Advertising SDK from ByteDance."
        ),
        TrackerSignature(
            id = "mintegral",
            name = "Mintegral",
            category = TrackerCategory.ADS,
            needles = listOf("Lcom/mbridge/msdk/"),
            note = "Programmatic mobile advertising network."
        ),
        TrackerSignature(
            id = "vungle",
            name = "Liftoff / Vungle",
            category = TrackerCategory.ADS,
            needles = listOf("Lcom/vungle/"),
            note = "In-app video ad network."
        ),
        TrackerSignature(
            id = "inmobi",
            name = "InMobi",
            category = TrackerCategory.ADS,
            needles = listOf("Lcom/inmobi/"),
            note = "Mobile ad and audience monetization SDK."
        ),
        TrackerSignature(
            id = "chartboost",
            name = "Chartboost",
            category = TrackerCategory.ADS,
            needles = listOf("Lcom/chartboost/sdk/"),
            note = "Mobile ad network focused on games."
        ),
        TrackerSignature(
            id = "startapp",
            name = "Start.io (StartApp)",
            category = TrackerCategory.ADS,
            needles = listOf("Lcom/startapp/sdk/", "Lcom/startapp/android/"),
            note = "Advertising and data monetization SDK."
        ),
        TrackerSignature(
            id = "digital_turbine",
            name = "Digital Turbine / Fyber",
            category = TrackerCategory.ADS,
            needles = listOf("Lcom/fyber/inneractive/", "Lcom/digitalturbine/"),
            note = "Ad monetization and offerwall SDK."
        ),
        TrackerSignature(
            id = "yandex_ads",
            name = "Yandex Mobile Ads",
            category = TrackerCategory.ADS,
            needles = listOf("Lcom/yandex/mobile/ads/"),
            note = "Yandex ad monetization framework."
        ),
        TrackerSignature(
            id = "hms_ads",
            name = "Huawei Ads",
            category = TrackerCategory.ADS,
            needles = listOf("Lcom/huawei/hms/ads/"),
            note = "Huawei Mobile Services advertising SDK."
        ),

        // Analytics
        TrackerSignature(
            id = "firebase_analytics",
            name = "Google Firebase Analytics",
            category = TrackerCategory.ANALYTICS,
            needles = listOf("Lcom/google/firebase/analytics/", "Lcom/google/android/gms/measurement/"),
            note = "Tracks app events, sessions, and user properties."
        ),
        TrackerSignature(
            id = "mixpanel",
            name = "Mixpanel",
            category = TrackerCategory.ANALYTICS,
            needles = listOf("Lcom/mixpanel/android/"),
            note = "Product and behavioral event analytics."
        ),
        TrackerSignature(
            id = "amplitude",
            name = "Amplitude",
            category = TrackerCategory.ANALYTICS,
            needles = listOf("Lcom/amplitude/android/", "Lcom/amplitude/api/"),
            note = "User journey and funnel analytics."
        ),
        TrackerSignature(
            id = "segment",
            name = "Twilio Segment",
            category = TrackerCategory.ANALYTICS,
            needles = listOf("Lcom/segment/analytics/"),
            note = "Customer data router forwarding events to analytics tools."
        ),
        TrackerSignature(
            id = "flurry",
            name = "Flurry Analytics",
            category = TrackerCategory.ANALYTICS,
            needles = listOf("Lcom/flurry/android/"),
            note = "Mobile analytics and audience insights."
        ),
        TrackerSignature(
            id = "appmetrica",
            name = "Yandex AppMetrica",
            category = TrackerCategory.ANALYTICS,
            needles = listOf("Lio/appmetrica/analytics/", "Lcom/yandex/metrica/"),
            note = "Usage analytics and attribution SDK."
        ),
        TrackerSignature(
            id = "countly",
            name = "Countly",
            category = TrackerCategory.ANALYTICS,
            needles = listOf("Lly/count/android/sdk/"),
            note = "Product analytics and crash tracking."
        ),
        TrackerSignature(
            id = "posthog",
            name = "PostHog",
            category = TrackerCategory.ANALYTICS,
            needles = listOf("Lcom/posthog/"),
            note = "Product analytics and feature flags."
        ),
        TrackerSignature(
            id = "huawei_analytics",
            name = "Huawei HiAnalytics",
            category = TrackerCategory.ANALYTICS,
            needles = listOf("Lcom/huawei/hms/analytics/"),
            note = "Huawei Mobile Services event analytics."
        ),

        // Attribution
        TrackerSignature(
            id = "appsflyer",
            name = "AppsFlyer",
            category = TrackerCategory.ATTRIBUTION,
            needles = listOf("Lcom/appsflyer/"),
            note = "Install attribution and marketing analytics."
        ),
        TrackerSignature(
            id = "adjust",
            name = "Adjust",
            category = TrackerCategory.ATTRIBUTION,
            needles = listOf("Lcom/adjust/sdk/"),
            note = "Mobile measurement and install attribution."
        ),
        TrackerSignature(
            id = "branch",
            name = "Branch Metrics",
            category = TrackerCategory.ATTRIBUTION,
            needles = listOf("Lio/branch/referral/"),
            note = "Deep linking and install attribution SDK."
        ),
        TrackerSignature(
            id = "kochava",
            name = "Kochava",
            category = TrackerCategory.ATTRIBUTION,
            needles = listOf("Lcom/kochava/tracker/", "Lcom/kochava/base/"),
            note = "Attribution and audience measurement."
        ),
        TrackerSignature(
            id = "singular",
            name = "Singular",
            category = TrackerCategory.ATTRIBUTION,
            needles = listOf("Lcom/singular/sdk/"),
            note = "Marketing attribution and ROI analytics."
        ),
        TrackerSignature(
            id = "tenjin",
            name = "Tenjin",
            category = TrackerCategory.ATTRIBUTION,
            needles = listOf("Lcom/tenjin/android/"),
            note = "Mobile attribution for apps and games."
        ),

        // Crash Reporting
        TrackerSignature(
            id = "crashlytics",
            name = "Firebase Crashlytics",
            category = TrackerCategory.CRASH,
            needles = listOf("Lcom/google/firebase/crashlytics/", "Lcom/crashlytics/android/"),
            note = "Collects crash stack traces and device diagnostics."
        ),
        TrackerSignature(
            id = "sentry",
            name = "Sentry",
            category = TrackerCategory.CRASH,
            needles = listOf("Lio/sentry/"),
            note = "Error monitoring and performance tracing."
        ),
        TrackerSignature(
            id = "bugsnag",
            name = "Bugsnag",
            category = TrackerCategory.CRASH,
            needles = listOf("Lcom/bugsnag/android/"),
            note = "Crash and stability telemetry."
        ),
        TrackerSignature(
            id = "bugly",
            name = "Tencent Bugly",
            category = TrackerCategory.CRASH,
            needles = listOf("Lcom/tencent/bugly/"),
            note = "Crash and ANR reporting SDK."
        ),

        // Social / Cross-app SDKs
        TrackerSignature(
            id = "facebook_sdk",
            name = "Meta / Facebook Core SDK",
            category = TrackerCategory.SOCIAL,
            needles = listOf("Lcom/facebook/appevents/", "Lcom/facebook/FacebookSdk;"),
            note = "Login, sharing, and Meta app-event tracking."
        ),
        TrackerSignature(
            id = "tiktok_sdk",
            name = "TikTok Business SDK",
            category = TrackerCategory.SOCIAL,
            needles = listOf("Lcom/tiktok/TikTokBusinessSdk", "Lcom/tiktok/appevents/"),
            note = "Tracks app events for TikTok ad attribution."
        ),
        TrackerSignature(
            id = "snap_kit",
            name = "Snap Kit / Snap Pixel",
            category = TrackerCategory.SOCIAL,
            needles = listOf("Lcom/snapchat/kit/", "Lcom/snap/corekit/"),
            note = "Snapchat login, sharing, or conversion tracking."
        ),

        // Push / Engagement
        TrackerSignature(
            id = "onesignal",
            name = "OneSignal",
            category = TrackerCategory.PUSH,
            needles = listOf("Lcom/onesignal/"),
            note = "Push notifications and user segmentation."
        ),
        TrackerSignature(
            id = "braze",
            name = "Braze",
            category = TrackerCategory.PUSH,
            needles = listOf("Lcom/braze/", "Lcom/appboy/"),
            note = "Customer engagement, push, and messaging SDK."
        ),
        TrackerSignature(
            id = "clevertap",
            name = "CleverTap",
            category = TrackerCategory.PUSH,
            needles = listOf("Lcom/clevertap/android/"),
            note = "User retention analytics and push messaging."
        ),
        TrackerSignature(
            id = "moengage",
            name = "MoEngage",
            category = TrackerCategory.PUSH,
            needles = listOf("Lcom/moengage/"),
            note = "Engagement campaigns and behavioral analytics."
        ),

        // Profiling / Fingerprinting
        TrackerSignature(
            id = "fingerprint",
            name = "FingerprintJS",
            category = TrackerCategory.PROFILING,
            needles = listOf("Lcom/fingerprintjs/"),
            note = "Generates device fingerprints for identification."
        ),
        TrackerSignature(
            id = "threatmetrix",
            name = "LexisNexis ThreatMetrix",
            category = TrackerCategory.PROFILING,
            needles = listOf("Lcom/threatmetrix/"),
            note = "Device profiling and fraud-detection telemetry."
        ),
        TrackerSignature(
            id = "datadog",
            name = "Datadog RUM",
            category = TrackerCategory.PROFILING,
            needles = listOf("Lcom/datadog/android/"),
            note = "Real-user monitoring, logs, and session telemetry."
        ),
        TrackerSignature(
            id = "fullstory",
            name = "FullStory",
            category = TrackerCategory.PROFILING,
            needles = listOf("Lcom/fullstory/"),
            note = "Session replay and user interaction recording."
        ),
        TrackerSignature(
            id = "uxcam",
            name = "UXCam",
            category = TrackerCategory.PROFILING,
            needles = listOf("Lcom/uxcam/"),
            note = "Screen recording, heatmaps, and gesture analytics."
        ),
        TrackerSignature(
            id = "logrocket",
            name = "LogRocket",
            category = TrackerCategory.PROFILING,
            needles = listOf("Lcom/logrocket/"),
            note = "Mobile session replay and network telemetry."
        ),
        TrackerSignature(
            id = "new_relic",
            name = "New Relic Mobile",
            category = TrackerCategory.PROFILING,
            needles = listOf("Lcom/newrelic/agent/android/"),
            note = "Performance monitoring and behavioral telemetry."
        ),
        TrackerSignature(
            id = "dynatrace",
            name = "Dynatrace OneAgent",
            category = TrackerCategory.PROFILING,
            needles = listOf("Lcom/dynatrace/android/"),
            note = "Session monitoring, crashes, and request tracing."
        ),
        TrackerSignature(
            id = "appdynamics",
            name = "Cisco AppDynamics",
            category = TrackerCategory.PROFILING,
            needles = listOf("Lcom/appdynamics/eumagent/"),
            note = "End-user monitoring and telemetry SDK."
        ),
        // Additional Ads & Mediation
        TrackerSignature(
            id = "smaato",
            name = "Smaato Ads",
            category = TrackerCategory.ADS,
            needles = listOf("Lcom/smaato/sdk/"),
            note = "Programmatic mobile advertising SDK."
        ),
        TrackerSignature(
            id = "pubmatic",
            name = "PubMatic OpenWrap",
            category = TrackerCategory.ADS,
            needles = listOf("Lcom/pubmatic/sdk/"),
            note = "Header-bidding ad monetization network."
        ),
        TrackerSignature(
            id = "criteo",
            name = "Criteo",
            category = TrackerCategory.ADS,
            needles = listOf("Lcom/criteo/publisher/"),
            note = "Retargeting and commerce ad network."
        ),
        TrackerSignature(
            id = "tapjoy",
            name = "Tapjoy (Unity)",
            category = TrackerCategory.ADS,
            needles = listOf("Lcom/tapjoy/"),
            note = "Rewarded video and offerwall monetization."
        ),
        TrackerSignature(
            id = "bidmachine",
            name = "BidMachine",
            category = TrackerCategory.ADS,
            needles = listOf("Lio/bidmachine/"),
            note = "In-app ad bidding and monetization SDK."
        ),
        TrackerSignature(
            id = "ogury",
            name = "Ogury",
            category = TrackerCategory.ADS,
            needles = listOf("Lcom/ogury/"),
            note = "Mobile advertising and audience data SDK."
        ),
        TrackerSignature(
            id = "moloco",
            name = "Moloco Ads",
            category = TrackerCategory.ADS,
            needles = listOf("Lcom/moloco/sdk/"),
            note = "Machine-learning programmatic ad SDK."
        ),
        // Additional Analytics / Attribution / Push / Crash
        TrackerSignature(
            id = "adobe_analytics",
            name = "Adobe Experience / Analytics",
            category = TrackerCategory.ANALYTICS,
            needles = listOf("Lcom/adobe/marketing/mobile/"),
            note = "Enterprise analytics and audience segmentation."
        ),
        TrackerSignature(
            id = "heap",
            name = "Heap Analytics",
            category = TrackerCategory.ANALYTICS,
            needles = listOf("Lcom/heapanalytics/android/"),
            note = "Automatic interaction and event capture."
        ),
        TrackerSignature(
            id = "clever_push",
            name = "Airship (Urban Airship)",
            category = TrackerCategory.PUSH,
            needles = listOf("Lcom/urbanairship/"),
            note = "Push notifications, messaging, and engagement."
        ),
        TrackerSignature(
            id = "leanplum",
            name = "Leanplum",
            category = TrackerCategory.PUSH,
            needles = listOf("Lcom/leanplum/"),
            note = "Marketing automation and retention messaging."
        ),
        TrackerSignature(
            id = "batch",
            name = "Batch",
            category = TrackerCategory.PUSH,
            needles = listOf("Lcom/batch/android/"),
            note = "Push messaging and customer engagement SDK."
        ),
        TrackerSignature(
            id = "instabug",
            name = "Instabug",
            category = TrackerCategory.CRASH,
            needles = listOf("Lcom/instabug/"),
            note = "Bug reporting, crash logs, and diagnostics."
        ),
        TrackerSignature(
            id = "raygun",
            name = "Raygun",
            category = TrackerCategory.CRASH,
            needles = listOf("Lcom/raygun/raygun4android/"),
            note = "Crash reporting and performance tracking."
        ),
        TrackerSignature(
            id = "acra",
            name = "ACRA Crash Reporting",
            category = TrackerCategory.CRASH,
            needles = listOf("Lorg/acra/"),
            note = "Open-source Android crash reporter."
        ),
        TrackerSignature(
            id = "mytracker",
            name = "VK MyTracker",
            category = TrackerCategory.ATTRIBUTION,
            needles = listOf("Lcom/my/tracker/"),
            note = "Install attribution and marketing analytics."
        ),
        TrackerSignature(
            id = "airbridge",
            name = "Airbridge",
            category = TrackerCategory.ATTRIBUTION,
            needles = listOf("Lco/ab180/airbridge/"),
            note = "Cross-platform attribution and deep-link tracking."
        )
    )

    private val preparedNeedles: List<Triple<TrackerSignature, String, ByteArray>> =
        signatures.flatMap { sig ->
            sig.needles.map { needle -> Triple(sig, needle, needle.toByteArray(Charsets.US_ASCII)) }
        }

    /**
     * Scans raw DEX bytes directly without allocating a full String copy of the DEX file.
     * Mutates [matches] keyed by signature ID so multiple DEX files merge cleanly.
     */
    fun scanDexBytes(
        dexBytes: ByteArray,
        sourceName: String,
        matches: MutableMap<String, Pair<String, MutableSet<String>>>
    ) {
        for ((sig, needle, needleBytes) in preparedNeedles) {
            val existing = matches[sig.id]
            if (existing != null && sourceName in existing.second) continue
            if (containsAscii(dexBytes, needleBytes)) {
                if (existing != null) {
                    existing.second.add(sourceName)
                } else {
                    matches[sig.id] = needle to linkedSetOf(sourceName)
                }
            }
        }
    }

    /** Convenience single-buffer scan returning sorted [TrackerMatch] results. */
    fun scanSingleBuffer(bytes: ByteArray, sourceName: String = "classes.dex"): List<TrackerMatch> {
        val matches = LinkedHashMap<String, Pair<String, MutableSet<String>>>()
        scanDexBytes(bytes, sourceName, matches)
        return finalizeMatches(matches)
    }

    fun finalizeMatches(
        matches: Map<String, Pair<String, Set<String>>>
    ): List<TrackerMatch> {
        val byId = signatures.associateBy { it.id }
        return matches.mapNotNull { (id, info) ->
            val sig = byId[id] ?: return@mapNotNull null
            TrackerMatch(
                signature = sig,
                matchedNeedle = info.first,
                sources = info.second.sorted()
            )
        }.sortedWith(compareBy({ it.signature.category.ordinal }, { it.signature.name }))
    }

    /**
     * Computes a heuristic privacy score (0 = heavy tracking, 100 = clean) weighted by SDK category.
     */
    fun computePrivacyScore(matches: List<TrackerMatch>): Int {
        if (matches.isEmpty()) return 100
        var penalty = 0
        for (m in matches) {
            penalty += when (m.signature.category) {
                TrackerCategory.PROFILING -> 22
                TrackerCategory.ADS -> 16
                TrackerCategory.ATTRIBUTION -> 14
                TrackerCategory.SOCIAL -> 12
                TrackerCategory.PUSH -> 8
                TrackerCategory.ANALYTICS -> 7
                TrackerCategory.CRASH -> 3
            }
        }
        return (100 - penalty).coerceIn(0, 100)
    }

    fun privacyLabel(score: Int): String = when {
        score >= 95 -> "Very Clean"
        score >= 75 -> "Light Telemetry"
        score >= 50 -> "Moderate Tracking"
        score >= 25 -> "Heavy Tracking"
        else -> "Aggressive Tracking"
    }

    internal fun containsAscii(haystack: ByteArray, needle: ByteArray): Boolean {
        if (needle.isEmpty()) return true
        val maxStart = haystack.size - needle.size
        if (maxStart < 0) return false
        val first = needle[0]
        var i = 0
        while (i <= maxStart) {
            if (haystack[i] == first) {
                var matched = true
                var j = 1
                while (j < needle.size) {
                    if (haystack[i + j] != needle[j]) {
                        matched = false
                        break
                    }
                    j++
                }
                if (matched) return true
            }
            i++
        }
        return false
    }
}
