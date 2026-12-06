package uz.nodir.app.data

import uz.nodir.app.ai.DesignSpec
import uz.nodir.app.ai.ItemType
import uz.nodir.app.ai.Metal
import java.time.LocalDate
import kotlin.math.max
import kotlin.math.roundToLong

/** A master's custom price table (set up in Master setup, edited under Prices). */
data class PriceTable(
    val metalPricePerGram: Map<String, Long>,          // key "${metal.id}:${fineness}" or metal.id
    val baseLabour: Map<ItemType, Long>,
    val complexityMultiplier: Map<String, Double> = mapOf("simple" to 1.0, "medium" to 1.3, "complex" to 1.7),
    val stoneSettingSmall: Long,
    val stoneSettingMedium: Long,
    val stoneSettingLarge: Long,
    val stoneSupplySmall: Long,
    val stoneSupplyMedium: Long,
    val stoneSupplyLarge: Long,
    val engraving: Long,
    val rushPct: Int,
    val minOrder: Long,
) {
    fun metalPrice(metal: Metal, fineness: String): Long? =
        metalPricePerGram["${metal.id}:$fineness"] ?: metalPricePerGram[metal.id]
}

data class Estimate(val min: Long, val max: Long, val readyBy: LocalDate, val days: Int)

/**
 * The instant estimate from the spec ("Matching masters, pricing and quotes"):
 *   estimate = w · p_metal + L_type · k_complexity + n_stones · (s_setting + s_supply) + E_engraving
 * computed at the low and the high weight, so it is shown as a range.
 */
object PriceEstimator {

    /** Average rating across the app (m) and the confidence constant (C) for the adjusted rating. */
    const val APP_AVERAGE_RATING = 4.6
    const val CONFIDENCE = 10.0

    fun estimate(spec: DesignSpec, table: PriceTable, weightG: Double): Long? {
        val metal = table.metalPrice(spec.metal, spec.fineness) ?: return null
        val labour = table.baseLabour[spec.itemType] ?: return null
        val k = table.complexityMultiplier[spec.complexity.id] ?: spec.complexity.multiplier
        val stones = spec.stones.sumOf { s ->
            val (setting, supply) = when {
                s.sizeMm < 2.0 -> table.stoneSettingSmall to table.stoneSupplySmall
                s.sizeMm <= 5.0 -> table.stoneSettingMedium to table.stoneSupplyMedium
                else -> table.stoneSettingLarge to table.stoneSupplyLarge
            }
            s.count.toLong() * (setting + supply)
        }
        val engraving = if (spec.engraving.text.isNotBlank()) table.engraving else 0L
        val total = weightG * metal + labour * k + stones + engraving
        return max(total.roundToLong(), table.minOrder)
    }

    fun estimateRange(spec: DesignSpec, master: Master, today: LocalDate = LocalDate.now()): Estimate? {
        val lo = estimate(spec, master.priceTable, spec.weightMinG) ?: return null
        val hi = estimate(spec, master.priceTable, spec.weightMaxG) ?: return null
        val days = readyDays(spec.itemType, master)
        return Estimate(roundTo(lo, 10_000), roundTo(hi, 10_000), today.plusDays(days.toLong()), days)
    }

    /** Usual days for the item type, plus extra days when the queue is long, plus delivery. */
    fun readyDays(type: ItemType, master: Master): Int {
        val base = master.leadDays[type] ?: 10
        val load = master.activeOrders.toDouble() / master.capacity
        val queue = when {
            load >= 0.8 -> 5
            load >= 0.5 -> 2
            else -> 0
        }
        return base + queue + master.deliveryDays
    }

    fun adjustedRating(ratings: Double, count: Int): Double =
        (CONFIDENCE * APP_AVERAGE_RATING + ratings * count) / (CONFIDENCE + count)

    private fun roundTo(v: Long, step: Long) = ((v + step / 2) / step) * step

    /** Masters who can make this design (all the rules from "Who appears in the list"). */
    fun eligible(spec: DesignSpec, masters: List<Master>, budgetMax: Long? = null): List<Master> = masters.filter { m ->
        m.verified && !m.paused && m.makesCustom &&
            spec.itemType in m.itemTypes &&
            m.priceTable.metalPrice(spec.metal, spec.fineness) != null &&
            (spec.stones.isEmpty() || m.setsStones) &&
            (spec.engraving.text.isBlank() || m.engraves) &&
            m.activeOrders < m.capacity &&
            (budgetMax == null || (estimateRange(spec, m)?.min ?: Long.MAX_VALUE) <= budgetMax)
    }

    /** Best match: style fit, adjusted rating, on-time rate, price, ready date and reply speed. */
    fun bestMatchScore(spec: DesignSpec, master: Master, cheapest: Long, fastest: Int): Double {
        val est = estimateRange(spec, master) ?: return 0.0
        val fit = master.styleTags.count { tag -> spec.styleTags.any { it.contains(tag, true) || tag.contains(it, true) } }
            .coerceAtMost(3) / 3.0
        val rating = (adjustedRating(master.rating, master.reviews) - 3.5) / 1.5
        val price = cheapest.toDouble() / est.min
        val speed = fastest.toDouble() / est.days
        val reply = 1.0 / (1 + master.replyHours / 4.0)
        return 0.20 * fit + 0.30 * rating + 0.15 * master.onTimeRate + 0.15 * price + 0.12 * speed + 0.08 * reply
    }

    fun formatSom(v: Long): String {
        val s = v.toString().reversed().chunked(3).joinToString(" ").reversed()
        return "$s so'm"
    }

    fun formatRange(lo: Long, hi: Long): String =
        if (lo == hi) formatSom(lo) else "${formatSom(lo).removeSuffix(" so'm")} – ${formatSom(hi)}"
}
