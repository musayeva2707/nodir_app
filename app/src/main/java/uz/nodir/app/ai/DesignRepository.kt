package uz.nodir.app.ai

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.time.LocalDate

/** Saves the customer's designs ("My designs", C-12) and counts today's AI generations. */
class DesignRepository(context: Context) {

    private val file = File(context.filesDir, "designs.json")
    private val prefs = context.getSharedPreferences("studio", Context.MODE_PRIVATE)

    fun load(): List<Design> = runCatching {
        if (!file.exists()) return emptyList()
        val arr = JSONArray(file.readText())
        (0 until arr.length()).mapNotNull { i -> arr.optJSONObject(i)?.let(::designFromJson) }
    }.getOrDefault(emptyList())

    fun save(designs: List<Design>) {
        runCatching {
            val arr = JSONArray()
            designs.forEach { arr.put(designToJson(it)) }
            file.writeText(arr.toString())
        }
    }

    fun generationsUsedToday(): Int {
        val today = LocalDate.now().toString()
        return if (prefs.getString("usage_day", null) == today) prefs.getInt("usage_count", 0) else 0
    }

    fun recordGeneration(): Int {
        val used = generationsUsedToday() + 1
        prefs.edit().putString("usage_day", LocalDate.now().toString()).putInt("usage_count", used).apply()
        return used
    }

    private fun versionToJson(v: DesignVersion) = JSONObject().apply {
        put("id", v.id)
        put("svg", v.svg)
        put("metal", v.style.metal.id)
        put("stone", v.style.stoneColor.id)
        put("stones_visible", v.style.stonesVisible)
        put("spec", v.spec.toJson())
        put("prompt", v.prompt)
        put("warning", v.warning)
        v.offline?.let { p ->
            put("offline", JSONObject().apply {
                put("item_type", p.itemType.id)
                put("variant", p.variant)
                put("band", p.bandWidth.id)
                put("ornament", p.ornament)
                put("accent", p.accentStones)
                put("minimal", p.minimal)
            })
        }
    }

    private fun versionFromJson(o: JSONObject) = DesignVersion(
        id = o.optString("id"),
        svg = o.optString("svg"),
        style = DesignStyle(
            metal = Metal.from(o.optString("metal")),
            stoneColor = StoneColor.from(o.optString("stone")),
            stonesVisible = o.optBoolean("stones_visible", true),
        ),
        spec = DesignSpec.fromJson(o.optJSONObject("spec") ?: JSONObject()),
        prompt = o.optString("prompt"),
        warning = o.optString("warning"),
        offline = o.optJSONObject("offline")?.let { p ->
            OfflineParams(
                itemType = ItemType.from(p.optString("item_type")),
                variant = p.optInt("variant"),
                bandWidth = BandWidth.from(p.optString("band")),
                ornament = p.optBoolean("ornament"),
                accentStones = p.optBoolean("accent"),
                minimal = p.optBoolean("minimal"),
            )
        },
    )

    private fun designToJson(d: Design) = JSONObject().apply {
        put("id", d.id)
        put("title", d.title)
        put("summary", d.summary)
        put("current", d.currentIndex)
        put("status", d.status.name)
        put("source", d.source)
        put("created", d.createdAt)
        put("updated", d.updatedAt)
        put("versions", JSONArray().apply { d.versions.forEach { put(versionToJson(it)) } })
    }

    private fun designFromJson(o: JSONObject): Design? {
        val arr = o.optJSONArray("versions") ?: return null
        val versions = (0 until arr.length()).mapNotNull { arr.optJSONObject(it)?.let(::versionFromJson) }
        if (versions.isEmpty()) return null
        return Design(
            id = o.optString("id"),
            title = o.optString("title"),
            summary = o.optString("summary"),
            versions = versions,
            currentIndex = o.optInt("current", versions.lastIndex).coerceIn(0, versions.lastIndex),
            status = runCatching { DesignStatus.valueOf(o.optString("status")) }.getOrDefault(DesignStatus.Draft),
            source = o.optString("source", "photo"),
            createdAt = o.optLong("created"),
            updatedAt = o.optLong("updated"),
        )
    }
}
