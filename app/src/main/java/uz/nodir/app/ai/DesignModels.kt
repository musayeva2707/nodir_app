package uz.nodir.app.ai

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class ItemType(val id: String, val label: String) {
    Ring("ring", "Ring"),
    Earrings("earrings", "Earrings"),
    Pendant("pendant", "Pendant"),
    Bracelet("bracelet", "Bracelet"),
    Necklace("necklace", "Necklace"),
    Chain("chain", "Chain"),
    Brooch("brooch", "Brooch"),
    Set("set", "Set");

    companion object {
        fun from(id: String?): ItemType =
            entries.firstOrNull { it.id.equals(id?.trim(), ignoreCase = true) || it.label.equals(id?.trim(), ignoreCase = true) }
                ?: Ring
    }
}

enum class Metal(val id: String, val label: String, val defaultFineness: String) {
    YellowGold("yellow_gold", "Yellow gold", "585"),
    WhiteGold("white_gold", "White gold", "585"),
    RoseGold("rose_gold", "Rose gold", "585"),
    Silver("silver", "Silver", "925");

    val isGold get() = this != Silver

    companion object {
        fun from(id: String?): Metal {
            val s = id?.lowercase()?.replace(' ', '_') ?: return YellowGold
            return entries.firstOrNull { it.id == s }
                ?: when {
                    "rose" in s -> RoseGold
                    "white" in s -> WhiteGold
                    "silver" in s -> Silver
                    else -> YellowGold
                }
        }
    }
}

enum class StoneColor(val id: String, val label: String) {
    Diamond("diamond", "Diamond white"),
    Ruby("ruby", "Ruby red"),
    Sapphire("sapphire", "Sapphire blue"),
    Emerald("emerald", "Emerald green"),
    Amethyst("amethyst", "Amethyst violet"),
    Pink("pink", "Pink"),
    Topaz("topaz", "Sky blue"),
    Citrine("citrine", "Citrine yellow"),
    Onyx("onyx", "Black");

    companion object {
        fun from(id: String?): StoneColor {
            val s = id?.lowercase() ?: return Diamond
            return entries.firstOrNull { it.id == s }
                ?: when {
                    "ruby" in s || "red" in s -> Ruby
                    "sapph" in s || "blue" in s && "sky" !in s -> Sapphire
                    "emerald" in s || "green" in s -> Emerald
                    "amethyst" in s || "violet" in s || "purple" in s -> Amethyst
                    "pink" in s -> Pink
                    "topaz" in s || "sky" in s || "aqua" in s -> Topaz
                    "citrine" in s || "yellow" in s -> Citrine
                    "onyx" in s || "black" in s -> Onyx
                    else -> Diamond
                }
        }
    }
}

enum class BandWidth(val id: String, val label: String) {
    Thin("thin", "Thin"), Medium("medium", "Medium"), Wide("wide", "Wide");

    companion object {
        fun from(id: String?) = entries.firstOrNull { it.id == id?.lowercase() } ?: Medium
    }
}

enum class Complexity(val id: String, val label: String, val multiplier: Double) {
    Simple("simple", "Simple", 1.0), Medium("medium", "Medium", 1.3), Complex("complex", "Complex", 1.7);

    companion object {
        fun from(id: String?) = entries.firstOrNull { it.id == id?.lowercase() } ?: Medium
    }
}

enum class EngravingFont(val label: String) { Script("Script"), Serif("Serif"), Sans("Sans") }

data class StoneSpec(
    val type: String,
    val colour: String,
    val sizeMm: Double,
    val count: Int,
)

data class Engraving(
    val text: String = "",
    val font: EngravingFont = EngravingFont.Script,
    val inside: Boolean = true,
)

/** The structured spec a master can price (A-07). Filled by the AI, editable by the customer. */
data class DesignSpec(
    val itemType: ItemType = ItemType.Ring,
    val metal: Metal = Metal.YellowGold,
    val fineness: String = "585",
    val colour: String = "Yellow",
    val dimensions: String = "",
    val weightMinG: Double = 2.0,
    val weightMaxG: Double = 3.0,
    val stones: List<StoneSpec> = emptyList(),
    val bandWidth: BandWidth = BandWidth.Medium,
    val engraving: Engraving = Engraving(),
    val complexity: Complexity = Complexity.Medium,
    val size: String = "",
    val styleTags: List<String> = emptyList(),
    val notes: String = "",
) {
    val stoneCount: Int get() = stones.sumOf { it.count }

    fun chips(): List<String> = buildList {
        add(itemType.label)
        add("${if (metal == Metal.Silver) "Silver" else "Gold"} $fineness")
        if (stoneCount > 0) add(if (stoneCount == 1) "1 stone" else "$stoneCount stones")
    }

    fun toJson(): JSONObject = JSONObject().apply {
        put("item_type", itemType.id)
        put("metal", metal.id)
        put("fineness", fineness)
        put("colour", colour)
        put("dimensions_mm", dimensions)
        put("weight_g_min", weightMinG)
        put("weight_g_max", weightMaxG)
        put("stones", JSONArray().apply {
            stones.forEach {
                put(JSONObject().put("type", it.type).put("colour", it.colour).put("size_mm", it.sizeMm).put("count", it.count))
            }
        })
        put("band_width", bandWidth.id)
        put("engraving_text", engraving.text)
        put("engraving_font", engraving.font.name)
        put("engraving_inside", engraving.inside)
        put("complexity", complexity.id)
        put("size", size)
        put("style_tags", JSONArray(styleTags))
        put("notes_to_master", notes)
    }

    companion object {
        fun fromJson(o: JSONObject): DesignSpec {
            val stones = o.optJSONArray("stones")?.let { arr ->
                (0 until arr.length()).mapNotNull { i ->
                    arr.optJSONObject(i)?.let {
                        StoneSpec(
                            type = it.optString("type", "Cubic zirconia"),
                            colour = it.optString("colour", "White"),
                            sizeMm = it.optDouble("size_mm", 2.0).takeIf { d -> !d.isNaN() } ?: 2.0,
                            count = it.optInt("count", 1),
                        )
                    }
                }.filter { it.count > 0 }
            } ?: emptyList()
            val metal = Metal.from(o.optString("metal"))
            val wMin = o.optDouble("weight_g_min", 2.0).takeIf { !it.isNaN() } ?: 2.0
            val wMax = o.optDouble("weight_g_max", wMin + 1).takeIf { !it.isNaN() } ?: (wMin + 1)
            return DesignSpec(
                itemType = ItemType.from(o.optString("item_type")),
                metal = metal,
                fineness = o.optString("fineness").ifBlank { metal.defaultFineness },
                colour = o.optString("colour").ifBlank { metal.label },
                dimensions = o.optString("dimensions_mm"),
                weightMinG = minOf(wMin, wMax),
                weightMaxG = maxOf(wMin, wMax),
                stones = stones,
                bandWidth = BandWidth.from(o.optString("band_width")),
                engraving = Engraving(
                    text = o.optString("engraving_text").take(20),
                    font = runCatching { EngravingFont.valueOf(o.optString("engraving_font")) }.getOrDefault(EngravingFont.Script),
                    inside = o.optBoolean("engraving_inside", true),
                ),
                complexity = Complexity.from(o.optString("complexity")),
                size = o.optString("size"),
                styleTags = o.optJSONArray("style_tags")?.let { a -> (0 until a.length()).map { a.optString(it) } } ?: emptyList(),
                notes = o.optString("notes_to_master"),
            )
        }
    }
}

/** How the raw SVG is painted: these settings change instantly, without an AI call. */
data class DesignStyle(
    val metal: Metal = Metal.YellowGold,
    val stoneColor: StoneColor = StoneColor.Diamond,
    val stonesVisible: Boolean = true,
)

/** Parameters for designs made by the built-in offline designer (demo mode and catalog art). */
data class OfflineParams(
    val itemType: ItemType,
    val variant: Int,
    val bandWidth: BandWidth = BandWidth.Medium,
    val ornament: Boolean = false,
    val accentStones: Boolean = false,
    val minimal: Boolean = false,
)

/** One saved state of a design: the version strip shows v1, v2, v3 … */
data class DesignVersion(
    val id: String = UUID.randomUUID().toString(),
    val svg: String,
    val style: DesignStyle,
    val spec: DesignSpec,
    val prompt: String,
    val offline: OfflineParams? = null,
    val warning: String = "",
)

/** One of the 4 variations produced by a generation (A-04). */
data class Concept(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val summary: String,
    val version: DesignVersion,
)

/** A design the customer keeps working on: versions with undo and redo. */
data class Design(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val summary: String,
    val versions: List<DesignVersion>,
    val currentIndex: Int = versions.lastIndex,
    val status: DesignStatus = DesignStatus.Draft,
    val source: String = "photo",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
) {
    val current: DesignVersion get() = versions[currentIndex.coerceIn(0, versions.lastIndex)]
    val canUndo get() = currentIndex > 0
    val canRedo get() = currentIndex < versions.lastIndex
}

enum class DesignStatus(val label: String) { Draft("Draft"), Quoting("Quotes requested"), Ordered("Ordered") }

/** What the customer told the studio, from the Basics form (A-03) or from chat (A-06). */
data class DesignBrief(
    val itemType: ItemType = ItemType.Ring,
    val metal: Metal = Metal.YellowGold,
    val stoneColor: StoneColor? = StoneColor.Diamond,
    val size: String = "",
    val note: String = "",
    val recipient: String = "",
    val occasion: String = "",
    val style: String = "",
    val symbol: String = "",
    val budgetMin: Long? = null,
    val budgetMax: Long? = null,
) {
    fun describe(): String = buildString {
        appendLine("Item type: ${itemType.label}")
        appendLine("Metal: ${metal.label}")
        appendLine("Stones: ${stoneColor?.label ?: "none"}")
        if (size.isNotBlank()) appendLine("Size: $size")
        if (recipient.isNotBlank()) appendLine("Who it's for: $recipient")
        if (occasion.isNotBlank()) appendLine("Occasion: $occasion")
        if (style.isNotBlank()) appendLine("Style: $style")
        if (symbol.isNotBlank()) appendLine("Meaningful symbol or name: $symbol")
        if (budgetMax != null) appendLine("Budget: ${budgetMin ?: 0}–$budgetMax so'm")
        if (note.isNotBlank()) appendLine("Customer's note: $note")
    }.trim()
}

/** A reference image the customer uploaded: a sketch, a photo of jewelry or a symbol. */
data class ReferenceImage(
    val id: String = UUID.randomUUID().toString(),
    val jpeg: ByteArray,
    val width: Int,
    val height: Int,
)

enum class ChatRole { Assistant, User }

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val role: ChatRole,
    val text: String,
    val quickReplies: List<String> = emptyList(),
    val images: List<ReferenceImage> = emptyList(),
    val concepts: List<Concept> = emptyList(),
    val generating: Boolean = false,
)

/** Answer from the chat assistant (A-06). */
data class ChatReply(
    val message: String,
    val quickReplies: List<String>,
    val readyToGenerate: Boolean,
    val brief: DesignBrief,
)

class AiRefusalException(message: String) : Exception(message)
