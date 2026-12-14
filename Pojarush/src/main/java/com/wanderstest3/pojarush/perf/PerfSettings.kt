package com.wanderstest3.pojarush.perf

import android.content.Context
import org.json.JSONObject
import java.io.File

enum class PerfPreset(val label: String) {
    POTATO("Potato"), LOW("Low"), BALANCED("Balanced"), HIGH("High"), CUSTOM("Custom")
}

data class PerfSettings(
    val preset: PerfPreset = PerfPreset.BALANCED,
    val renderDistance: Int = 8,          // chunks
    val resolutionScale: Float = 1.0f,    // 0.4 .. 1.0
    val fpsCap: Int = 60,                 // 20 .. 120
    val particles: Int = 1,               // 0 minimal, 1 decreased, 2 all
    val shaderQuality: Int = 1,           // 0 off, 1 low, 2 medium, 3 high
    val smoothLighting: Boolean = true,
    val clouds: Boolean = true,
    val entityDistance: Float = 1.0f,     // 0.5 .. 1.0
    val lowMemoryMode: Boolean = false,   // smaller caches, no sound preload
    val pauseWhenBackgrounded: Boolean = true,
) {
    companion object {
        fun forPreset(p: PerfPreset): PerfSettings = when (p) {
            PerfPreset.POTATO -> PerfSettings(p, 2, 0.5f, 30, 0, 0, false, false, 0.5f, true, true)
            PerfPreset.LOW -> PerfSettings(p, 4, 0.7f, 30, 0, 1, false, false, 0.6f, true, true)
            PerfPreset.BALANCED -> PerfSettings(p, 8, 1.0f, 60, 1, 1, true, true, 1.0f, false, true)
            PerfPreset.HIGH -> PerfSettings(p, 12, 1.0f, 90, 2, 3, true, true, 1.0f, false, false)
            PerfPreset.CUSTOM -> PerfSettings(preset = p)
        }

        fun fromJson(o: JSONObject): PerfSettings {
            val d = PerfSettings()
            return PerfSettings(
                preset = runCatching { PerfPreset.valueOf(o.optString("preset")) }.getOrDefault(d.preset),
                renderDistance = o.optInt("renderDistance", d.renderDistance).coerceIn(2, 32),
                resolutionScale = o.optDouble("resolutionScale", d.resolutionScale.toDouble()).toFloat().coerceIn(0.3f, 1f),
                fpsCap = o.optInt("fpsCap", d.fpsCap).coerceIn(15, 144),
                particles = o.optInt("particles", d.particles).coerceIn(0, 2),
                shaderQuality = o.optInt("shaderQuality", d.shaderQuality).coerceIn(0, 3),
                smoothLighting = o.optBoolean("smoothLighting", d.smoothLighting),
                clouds = o.optBoolean("clouds", d.clouds),
                entityDistance = o.optDouble("entityDistance", d.entityDistance.toDouble()).toFloat().coerceIn(0.3f, 1f),
                lowMemoryMode = o.optBoolean("lowMemoryMode", d.lowMemoryMode),
                pauseWhenBackgrounded = o.optBoolean("pauseWhenBackgrounded", d.pauseWhenBackgrounded),
            )
        }
    }

    fun toJson() = JSONObject().apply {
        put("preset", preset.name); put("renderDistance", renderDistance)
        put("resolutionScale", resolutionScale.toDouble()); put("fpsCap", fpsCap)
        put("particles", particles); put("shaderQuality", shaderQuality)
        put("smoothLighting", smoothLighting); put("clouds", clouds)
        put("entityDistance", entityDistance.toDouble()); put("lowMemoryMode", lowMemoryMode)
        put("pauseWhenBackgrounded", pauseWhenBackgrounded)
    }
}

/**
 * Stored as a JSON file, not SharedPreferences: the game runs in its own
 * process (:horizon), and SharedPreferences is unreliable across processes.
 * Horizon's side reads the same file at startup (see HorizonPerfBridge below).
 */
class PerfStore(context: Context) {
    private val file = File(context.filesDir, "perf_settings.json")

    fun load(): PerfSettings = runCatching { PerfSettings.fromJson(JSONObject(file.readText())) }
        .getOrElse { PerfSettings() }

    fun save(s: PerfSettings) {
        val tmp = File(file.parentFile, "perf_settings.json.tmp")
        tmp.writeText(s.toJson().toString())
        tmp.renameTo(file)
    }
}

/** Suggests a preset from RAM so first launch on a weak phone isn't a slideshow. */
fun suggestPreset(context: Context): PerfPreset {
    val am = context.getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager
    val info = android.app.ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }
    val gb = info.totalMem / (1024.0 * 1024 * 1024)
    return when {
        gb < 3.5 -> PerfPreset.POTATO
        gb < 5.5 -> PerfPreset.LOW
        gb < 9 -> PerfPreset.BALANCED
        else -> PerfPreset.HIGH
    }
}

/**
 * TODO: wire to Horizon. I haven't seen HorizonBridge.kt / the Rust side, so
 * this only exposes the values; pass them as intent extras or read the JSON
 * in horizon-client/src/android.rs, then map to Horizon's real options.
 */
object HorizonPerfBridge {
    fun asIntentExtras(s: PerfSettings): Map<String, Any> = mapOf(
        "perf.renderDistance" to s.renderDistance,
        "perf.resolutionScale" to s.resolutionScale,
        "perf.fpsCap" to s.fpsCap,
        "perf.shaderQuality" to s.shaderQuality,
        "perf.lowMemory" to s.lowMemoryMode,
    )
}
