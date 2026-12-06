package uz.nodir.app.ai

import java.util.Locale
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * The built-in designer. It draws jewelry concepts as SVG from a few parameters, using the
 * same paint ids as Claude's designs (see [SvgStyler]). It powers:
 *  - demo mode, when no API key is set or the network fails (the spec's "pre-generated
 *    designs as a fallback");
 *  - the catalog art for ready-made pieces on Home and in categories.
 */
object OfflineDesigner {

    private val variantNames = mapOf(
        ItemType.Ring to listOf("Solitaire", "Halo", "Three-stone", "Bezel", "Flower cluster", "Signet"),
        ItemType.Earrings to listOf("Drops", "Studs", "Hoops", "Chandelier"),
        ItemType.Pendant to listOf("Teardrop", "Heart", "Medallion", "Crescent"),
        ItemType.Necklace to listOf("Riviera", "Teardrop", "Medallion", "Crescent"),
        ItemType.Bracelet to listOf("Tennis", "Bangle", "Cuff", "Charm"),
        ItemType.Chain to listOf("Cable chain", "Rope chain", "Box chain", "Figaro chain"),
        ItemType.Brooch to listOf("Flower", "Leaf", "Star", "Bow"),
        ItemType.Set to listOf("Ring and studs", "Pendant and studs", "Ring and drops", "Classic set"),
    )

    fun variantName(type: ItemType, variant: Int): String =
        variantNames[type]?.let { it[variant.mod(it.size)] } ?: type.label

    // ───────────────────────────── Concepts ─────────────────────────────

    /** Four concepts for a brief, in the spirit of the AI's four directions. */
    fun concepts(brief: DesignBrief, seed: Int = 0): List<Concept> {
        val hasStones = brief.stoneColor != null
        val baseVariants = when (brief.itemType) {
            ItemType.Ring -> if (hasStones) listOf(0, 1, 2, 4) else listOf(5, 3, 5, 3)
            else -> listOf(0, 1, 2, 3)
        }
        val directions = listOf("Classic", "Minimal", "Ornate", "Bold")
        return baseVariants.mapIndexed { i, v ->
            val params = OfflineParams(
                itemType = brief.itemType,
                variant = v + seed,
                bandWidth = when (i) { 1 -> BandWidth.Thin; 3 -> BandWidth.Wide; else -> BandWidth.Medium },
                ornament = i == 2 || brief.style.contains("uzbek", true) || brief.symbol.isNotBlank(),
                accentStones = hasStones && i == 3,
                minimal = i == 1,
            )
            val style = DesignStyle(brief.metal, brief.stoneColor ?: StoneColor.Diamond, stonesVisible = hasStones)
            val title = "${directions[i]} ${variantName(params.itemType, params.variant).lowercase(Locale.ROOT)}"
            Concept(
                title = title.replaceFirstChar { it.uppercase() },
                summary = summaryFor(params, style),
                version = version(params, style, prompt = "Concept ${i + 1}: ${directions[i]}", brief = brief),
            )
        }
    }

    fun version(params: OfflineParams, style: DesignStyle, prompt: String, brief: DesignBrief? = null, engraving: Engraving? = null): DesignVersion =
        DesignVersion(
            svg = svg(params),
            style = style,
            spec = spec(params, style, brief, engraving),
            prompt = prompt,
            offline = params,
        )

    private fun summaryFor(p: OfflineParams, style: DesignStyle): String {
        val metal = style.metal.label.lowercase(Locale.ROOT)
        val stone = if (style.stonesVisible) " with ${style.stoneColor.label.lowercase(Locale.ROOT)} stones" else ""
        val extra = when {
            p.ornament -> ", engraved with a traditional Uzbek ornament"
            p.minimal -> ", kept clean and light"
            p.accentStones -> ", with accent stones on the band"
            else -> ""
        }
        return "A ${variantName(p.itemType, p.variant).lowercase(Locale.ROOT)} ${p.itemType.label.lowercase(Locale.ROOT)} in $metal$stone$extra."
    }

    fun spec(p: OfflineParams, style: DesignStyle, brief: DesignBrief? = null, engraving: Engraving? = null): DesignSpec {
        val widthFactor = when (p.bandWidth) { BandWidth.Thin -> 0.75; BandWidth.Medium -> 1.0; BandWidth.Wide -> 1.45 }
        val baseWeight = when (p.itemType) {
            ItemType.Ring -> 2.6; ItemType.Earrings -> 3.2; ItemType.Pendant -> 2.4; ItemType.Necklace -> 7.5
            ItemType.Bracelet -> 9.0; ItemType.Chain -> 6.0; ItemType.Brooch -> 5.0; ItemType.Set -> 7.0
        } * widthFactor * (if (style.metal == Metal.Silver) 0.75 else 1.0)
        val stones = if (!style.stonesVisible) emptyList() else stonesFor(p, style)
        val complexity = when {
            p.ornament || stones.sumOf { it.count } > 8 -> Complexity.Complex
            p.minimal && stones.size <= 1 -> Complexity.Simple
            else -> Complexity.Medium
        }
        val dims = when (p.itemType) {
            ItemType.Ring -> "Band ${when (p.bandWidth) { BandWidth.Thin -> "1.6"; BandWidth.Medium -> "2.2"; BandWidth.Wide -> "4.0" }} mm wide; head about 8 × 8 mm"
            ItemType.Earrings -> "Each about 12 × 24 mm"
            ItemType.Pendant -> "Pendant about 14 × 20 mm; chain 45 cm"
            ItemType.Necklace -> "Length 42–45 cm"
            ItemType.Bracelet -> "Inner diameter about 60 mm; ${if (p.bandWidth == BandWidth.Wide) "12" else "4"} mm wide"
            ItemType.Chain -> "Length 50 cm; links 2.5 mm"
            ItemType.Brooch -> "About 35 × 30 mm"
            ItemType.Set -> "Ring band 2 mm; studs 6 mm"
        }
        return DesignSpec(
            itemType = p.itemType,
            metal = style.metal,
            fineness = style.metal.defaultFineness,
            colour = style.metal.label,
            dimensions = dims,
            weightMinG = (baseWeight * 0.85 * 10).roundToInt() / 10.0,
            weightMaxG = (baseWeight * 1.2 * 10).roundToInt() / 10.0,
            stones = stones,
            bandWidth = p.bandWidth,
            engraving = engraving ?: Engraving(),
            complexity = complexity,
            size = brief?.size?.takeIf { it.isNotBlank() } ?: if (p.itemType == ItemType.Ring) "17" else "",
            styleTags = buildList {
                if (p.minimal) add("minimal")
                if (p.ornament) add("Uzbek ornament")
                if (p.accentStones) add("statement")
                add(variantName(p.itemType, p.variant).lowercase(Locale.ROOT))
            },
            notes = brief?.note.orEmpty(),
        )
    }

    private fun stonesFor(p: OfflineParams, style: DesignStyle): List<StoneSpec> {
        val name = if (style.stoneColor == StoneColor.Diamond) "Lab-grown diamond" else "Natural or lab-grown"
        val colour = style.stoneColor.label
        fun s(size: Double, count: Int) = StoneSpec(name, colour, size, count)
        val main = when (p.itemType) {
            ItemType.Ring -> when (p.variant.mod(6)) {
                0 -> listOf(s(6.5, 1)); 1 -> listOf(s(5.0, 1), s(1.3, 12)); 2 -> listOf(s(5.0, 1), s(3.5, 2))
                3 -> listOf(s(4.0, 1)); 4 -> listOf(s(2.5, 1), s(2.5, 6)); else -> listOf(s(1.8, 1))
            }
            ItemType.Earrings -> when (p.variant.mod(4)) { 0 -> listOf(s(6.0, 2)); 1 -> listOf(s(5.0, 2)); 2 -> listOf(s(1.5, 10)); else -> listOf(s(3.0, 6)) }
            ItemType.Pendant, ItemType.Necklace -> if (p.itemType == ItemType.Necklace && p.variant.mod(4) == 0) listOf(s(3.0, 15)) else listOf(s(5.5, 1))
            ItemType.Bracelet -> when (p.variant.mod(4)) { 0 -> listOf(s(2.5, 24)); 2 -> listOf(s(6.0, 1)); else -> listOf(s(2.0, 3)) }
            ItemType.Chain -> emptyList()
            ItemType.Brooch -> listOf(s(3.0, 7))
            ItemType.Set -> listOf(s(5.0, 1), s(4.0, 2))
        }
        return if (p.accentStones && p.itemType == ItemType.Ring) main + s(1.3, 8) else main
    }

    // ───────────────────────────── Offline edits ─────────────────────────────

    /** Applies a typed instruction without AI, by matching common requests. Returns null when nothing matched. */
    fun edit(version: DesignVersion, instruction: String): DesignVersion? {
        val p = version.offline ?: return null
        val t = instruction.lowercase(Locale.ROOT)
        var params = p
        var style = version.style
        var engraving = version.spec.engraving
        var matched = false
        fun has(vararg words: String) = words.any { it in t }

        if (has("thin", "slim", "delicate", "тонк", "ingichka")) { params = params.copy(bandWidth = BandWidth.Thin); matched = true }
        if (has("wide", "wider", "thick", "chunky", "bold", "шире", "keng")) { params = params.copy(bandWidth = BandWidth.Wide); matched = true }
        if (has("minimal", "simple", "clean", "plain", "минимал", "oddiy")) { params = params.copy(minimal = true, ornament = false, accentStones = false); matched = true }
        if (has("ornament", "uzbek", "pattern", "islimi", "naqsh", "узор")) { params = params.copy(ornament = true, minimal = false); matched = true }
        if (has("add a small stone", "small stone", "accent", "more stones", "sparkle")) { params = params.copy(accentStones = true); style = style.copy(stonesVisible = true); matched = true }
        if (has("no stone", "remove stone", "without stone", "metal only")) { style = style.copy(stonesVisible = false); matched = true }
        if (has("halo")) { params = params.copy(itemType = ItemType.Ring, variant = 1); matched = true }
        if (has("three stone", "three-stone", "trilogy")) { params = params.copy(itemType = ItemType.Ring, variant = 2); matched = true }
        if (has("flower", "gul", "цвет")) { params = params.copy(variant = if (p.itemType == ItemType.Ring) 4 else 0); matched = true }
        if (has("heart", "yurak", "сердц")) { if (p.itemType in listOf(ItemType.Pendant, ItemType.Necklace)) { params = params.copy(variant = 1); matched = true } }
        if (has("rose gold", "rose", "pink gold")) { style = style.copy(metal = Metal.RoseGold); matched = true }
        else if (has("white gold")) { style = style.copy(metal = Metal.WhiteGold); matched = true }
        else if (has("silver", "kumush", "серебр")) { style = style.copy(metal = Metal.Silver); matched = true }
        else if (has("yellow gold", "gold", "oltin", "золот")) { style = style.copy(metal = Metal.YellowGold); matched = true }
        StoneColor.entries.forEach { c ->
            if (c != StoneColor.Diamond && (c.id in t || c.label.lowercase(Locale.ROOT).split(" ").first() in t)) {
                style = style.copy(stoneColor = c, stonesVisible = true); matched = true
            }
        }
        if (has("diamond", "olmos", "бриллиант")) { style = style.copy(stoneColor = StoneColor.Diamond, stonesVisible = true); matched = true }
        if (has("initial", "engrav", "name", "harf", "гравир")) {
            val quoted = Regex("[\"“'«]([^\"”'»]{1,20})[\"”'»]").find(instruction)?.groupValues?.get(1)
            engraving = engraving.copy(text = quoted ?: engraving.text.ifBlank { "A & J" })
            matched = true
        }
        if (!matched) return null
        return version(params, style, prompt = instruction, engraving = engraving).copy(
            spec = spec(params, style, null, engraving).copy(size = version.spec.size, notes = version.spec.notes),
        )
    }

    // ───────────────────────────── Offline chat ─────────────────────────────

    private data class Question(val text: String, val replies: List<String>)

    private val questions = listOf(
        Question("Who is the piece for?", listOf("For me", "My wife", "My mother", "My daughter", "A friend")),
        Question("What's the occasion?", listOf("Engagement", "Birthday", "Anniversary", "Wedding", "Just because")),
        Question("Which piece would you like?", listOf("Ring", "Earrings", "Pendant", "Bracelet", "Set")),
        Question("Which metal?", listOf("Yellow gold", "White gold", "Rose gold", "Silver")),
        Question("Any stones?", listOf("Diamond white", "Ruby red", "Emerald green", "Sapphire blue", "No stones")),
        Question("What's your budget?", listOf("Up to 1 million so'm", "1–3 million so'm", "3–6 million so'm", "No limit")),
        Question("Any style, symbol or name you'd like in it?", listOf("Minimal", "Classic", "Uzbek ornament", "Add initials", "Skip")),
    )

    /** Scripted chat for demo mode: one short question at a time, then it offers to show designs. */
    fun chatReply(history: List<ChatMessage>, brief: DesignBrief): ChatReply {
        val answers = history.filter { it.role == ChatRole.User }.map { it.text }
        var b = brief
        answers.forEachIndexed { i, a ->
            val s = a.lowercase(Locale.ROOT)
            when (i) {
                0 -> b = b.copy(recipient = a)
                1 -> b = b.copy(occasion = a)
                2 -> b = b.copy(itemType = ItemType.from(a.trim().split(" ").first()).let { t ->
                    ItemType.entries.firstOrNull { s.contains(it.id) } ?: t
                })
                3 -> b = b.copy(metal = Metal.from(a))
                4 -> b = b.copy(stoneColor = if ("no" in s) null else StoneColor.from(a))
                5 -> b = when {
                    "up to 1" in s -> b.copy(budgetMin = 0, budgetMax = 1_000_000)
                    "1–3" in s || "1-3" in s -> b.copy(budgetMin = 1_000_000, budgetMax = 3_000_000)
                    "3–6" in s || "3-6" in s -> b.copy(budgetMin = 3_000_000, budgetMax = 6_000_000)
                    else -> b
                }
                6 -> b = when {
                    "skip" in s -> b
                    "initial" in s -> b.copy(symbol = "initials")
                    else -> b.copy(style = a)
                }
            }
        }
        val next = questions.getOrNull(answers.size)
        return if (next != null) {
            ChatReply(next.text, next.replies, readyToGenerate = answers.size >= 4, brief = b)
        } else {
            ChatReply(
                "Thanks! I have everything I need. Tap Show me and I'll draw four designs.",
                listOf("Show me"), readyToGenerate = true, brief = b,
            )
        }
    }

    // ───────────────────────────── SVG drawing ─────────────────────────────

    fun svg(p: OfflineParams): String {
        val body = when (p.itemType) {
            ItemType.Ring -> ring(p, 200.0, 245.0, 1.0)
            ItemType.Earrings -> earrings(p)
            ItemType.Pendant -> pendant(p, withStonesOnChain = false)
            ItemType.Necklace -> if (p.variant.mod(4) == 0) riviera() else pendant(p, withStonesOnChain = false)
            ItemType.Bracelet -> bracelet(p)
            ItemType.Chain -> chain(p)
            ItemType.Brooch -> brooch(p)
            ItemType.Set -> set(p)
        }
        return "<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 400 400\">" +
            "<ellipse cx=\"200\" cy=\"362\" rx=\"120\" ry=\"11\" fill=\"#000000\" opacity=\"0.07\"/>" +
            body + "</svg>"
    }

    private fun f(d: Double) = String.format(Locale.US, "%.1f", d)

    private fun annulus(cx: Double, cy: Double, r1: Double, r2: Double, fill: String, extra: String = ""): String =
        "<path fill-rule=\"evenodd\" fill=\"$fill\" $extra d=\"M${f(cx - r1)},${f(cy)} a${f(r1)},${f(r1)} 0 1,0 ${f(2 * r1)},0 a${f(r1)},${f(r1)} 0 1,0 ${f(-2 * r1)},0 Z " +
            "M${f(cx - r2)},${f(cy)} a${f(r2)},${f(r2)} 0 1,1 ${f(2 * r2)},0 a${f(r2)},${f(r2)} 0 1,1 ${f(-2 * r2)},0 Z\"/>"

    /** A round brilliant-cut stone seen from above. */
    private fun stone(cx: Double, cy: Double, r: Double): String {
        val oct = (0 until 8).joinToString(" ") { i ->
            val a = Math.toRadians(22.5 + i * 45.0)
            "${f(cx + cos(a) * r * 0.55)},${f(cy + sin(a) * r * 0.55)}"
        }
        val lines = (0 until 8).joinToString("") { i ->
            val a = Math.toRadians(22.5 + i * 45.0)
            "<line x1=\"${f(cx + cos(a) * r * 0.55)}\" y1=\"${f(cy + sin(a) * r * 0.55)}\" x2=\"${f(cx + cos(a + 0.39) * r)}\" y2=\"${f(cy + sin(a + 0.39) * r)}\" stroke=\"#FFFFFF\" stroke-opacity=\"0.35\" stroke-width=\"${f(maxOf(0.5, r / 22))}\"/>"
        }
        val spark = if (r >= 8) {
            val sx = cx - r * 0.38; val sy = cy - r * 0.42; val k = r * 0.22
            "<path fill=\"#FFFFFF\" opacity=\"0.9\" d=\"M${f(sx)},${f(sy - k)} L${f(sx + k * 0.25)},${f(sy - k * 0.25)} L${f(sx + k)},${f(sy)} L${f(sx + k * 0.25)},${f(sy + k * 0.25)} L${f(sx)},${f(sy + k)} L${f(sx - k * 0.25)},${f(sy + k * 0.25)} L${f(sx - k)},${f(sy)} L${f(sx - k * 0.25)},${f(sy - k * 0.25)} Z\"/>"
        } else ""
        return "<circle cx=\"${f(cx)}\" cy=\"${f(cy)}\" r=\"${f(r)}\" fill=\"url(#stone)\"/>" +
            "<polygon points=\"$oct\" fill=\"url(#stoneLight)\" opacity=\"0.55\"/>" + lines +
            "<circle cx=\"${f(cx)}\" cy=\"${f(cy)}\" r=\"${f(r)}\" fill=\"none\" stroke=\"url(#stoneShade)\" stroke-width=\"${f(maxOf(0.6, r / 18))}\"/>" + spark
    }

    private fun teardropStone(cx: Double, cy: Double, w: Double, h: Double): String {
        val top = cy - h / 2; val bot = cy + h / 2
        val d = "M${f(cx)},${f(top)} C${f(cx + w * 0.15)},${f(top + h * 0.25)} ${f(cx + w / 2)},${f(cy)} ${f(cx + w / 2)},${f(cy + h * 0.18)} " +
            "A${f(w / 2)},${f(w / 2)} 0 0,1 ${f(cx - w / 2)},${f(cy + h * 0.18)} C${f(cx - w / 2)},${f(cy)} ${f(cx - w * 0.15)},${f(top + h * 0.25)} ${f(cx)},${f(top)} Z"
        return "<path fill=\"url(#stone)\" d=\"$d\"/>" +
            "<path fill=\"url(#stoneLight)\" opacity=\"0.5\" d=\"M${f(cx)},${f(top + h * 0.2)} L${f(cx + w * 0.22)},${f(cy + h * 0.15)} L${f(cx)},${f(bot - h * 0.12)} L${f(cx - w * 0.22)},${f(cy + h * 0.15)} Z\"/>" +
            "<path fill=\"none\" stroke=\"url(#stoneShade)\" stroke-width=\"1.2\" d=\"$d\"/>" +
            "<circle cx=\"${f(cx - w * 0.18)}\" cy=\"${f(cy)}\" r=\"${f(w * 0.06)}\" fill=\"#FFFFFF\" opacity=\"0.85\"/>"
    }

    private fun prong(cx: Double, cy: Double, rx: Double, ry: Double, rot: Double) =
        "<ellipse cx=\"${f(cx)}\" cy=\"${f(cy)}\" rx=\"${f(rx)}\" ry=\"${f(ry)}\" fill=\"url(#metal)\" stroke=\"url(#metalEdge)\" stroke-width=\"0.8\" transform=\"rotate(${f(rot)} ${f(cx)} ${f(cy)})\"/>"

    /** A small eight-pointed star rosette: the ornament motif used on Uzbek tiles and jewelry. */
    private fun rosette(cx: Double, cy: Double, r: Double, paint: String = "url(#metalShade)"): String {
        val pts = (0 until 16).joinToString(" ") { i ->
            val a = Math.toRadians(i * 22.5 - 90)
            val rr = if (i % 2 == 0) r else r * 0.55
            "${f(cx + cos(a) * rr)},${f(cy + sin(a) * rr)}"
        }
        return "<polygon points=\"$pts\" fill=\"none\" stroke=\"$paint\" stroke-width=\"${f(maxOf(0.8, r / 7))}\" stroke-linejoin=\"round\"/>" +
            "<circle cx=\"${f(cx)}\" cy=\"${f(cy)}\" r=\"${f(r * 0.18)}\" fill=\"$paint\"/>"
    }

    private fun ring(p: OfflineParams, cx: Double, cy: Double, scale: Double): String {
        val r = 112.0
        val t = when (p.bandWidth) { BandWidth.Thin -> 8.0; BandWidth.Medium -> 13.0; BandWidth.Wide -> 22.0 }
        val sb = StringBuilder()
        sb.append("<g transform=\"translate(${f(cx)} ${f(cy)}) scale(${f(scale)}) translate(-200 -245)\">")
        // Back of the band (the inside surface), then the front of the band.
        sb.append(annulus(200.0, 235.0, r, r - t, "url(#metalShade)"))
        sb.append(annulus(200.0, 245.0, r, r - t, "url(#metal)", "stroke=\"url(#metalEdge)\" stroke-width=\"1\""))
        // Highlight along the upper-left of the band.
        sb.append("<path fill=\"none\" stroke=\"url(#metalLight)\" stroke-width=\"${f(maxOf(2.0, t / 3))}\" stroke-linecap=\"round\" opacity=\"0.9\" d=\"M${f(200 - (r - t / 2) * 0.94)},${f(245 - (r - t / 2) * 0.34)} A${f(r - t / 2)},${f(r - t / 2)} 0 0,1 ${f(200 - (r - t / 2) * 0.34)},${f(245 - (r - t / 2) * 0.94)}\"/>")
        if (p.ornament) {
            for (i in 0..6) {
                val a = Math.toRadians(40.0 + i * 16.7)
                val rr = r - t / 2
                sb.append(rosette(200 + cos(a) * rr, 245 + sin(a) * rr, minOf(t * 0.42, 7.0)))
            }
        }
        if (p.accentStones) {
            val stones = StringBuilder()
            for (i in 0..7) {
                val a = Math.toRadians(208.0 + i * 8.5).let { if (i >= 4) Math.toRadians(332.0 - (i - 4) * 8.5) else it }
                val rr = r - t / 2
                stones.append(stone(200 + cos(a) * rr, 245 + sin(a) * rr, minOf(t * 0.38, 4.5)))
            }
            sb.append("<g id=\"stones\">").append(stones).append("</g>")
        }
        val topY = 245 - r
        val head = StringBuilder()
        val stonesG = StringBuilder()
        when (p.variant.mod(6)) {
            0 -> { // Solitaire
                head.append("<path fill=\"url(#metalShade)\" d=\"M184,${f(topY - 10)} L216,${f(topY - 10)} L208,${f(topY + 6)} L192,${f(topY + 6)} Z\"/>")
                stonesG.append(stone(200.0, topY - 34, 28.0))
                for (a in listOf(225.0, 315.0, 45.0, 135.0)) {
                    val rad = Math.toRadians(a)
                    head.append(prong(200 + cos(rad) * 27, topY - 34 + sin(rad) * 27, 4.5, 7.0, a + 90))
                }
            }
            1 -> { // Halo
                head.append("<circle cx=\"200\" cy=\"${f(topY - 30)}\" r=\"38\" fill=\"url(#metal)\" stroke=\"url(#metalEdge)\" stroke-width=\"1\"/>")
                for (i in 0 until 14) {
                    val a = Math.toRadians(i * 360.0 / 14)
                    stonesG.append(stone(200 + cos(a) * 31, topY - 30 + sin(a) * 31, 5.2))
                }
                stonesG.append(stone(200.0, topY - 30, 21.0))
            }
            2 -> { // Three-stone
                head.append("<path fill=\"url(#metalShade)\" d=\"M160,${f(topY - 6)} L240,${f(topY - 6)} L226,${f(topY + 8)} L174,${f(topY + 8)} Z\"/>")
                stonesG.append(stone(163.0, topY - 20, 14.0)).append(stone(237.0, topY - 20, 14.0)).append(stone(200.0, topY - 30, 22.0))
                for ((x, y, rr) in listOf(Triple(163.0, topY - 20, 14.0), Triple(237.0, topY - 20, 14.0), Triple(200.0, topY - 30, 22.0))) {
                    head.append(prong(x, y - rr, 3.2, 5.0, 0.0))
                }
            }
            3 -> { // Bezel
                head.append("<circle cx=\"200\" cy=\"${f(topY - 22)}\" r=\"25\" fill=\"url(#metal)\" stroke=\"url(#metalEdge)\" stroke-width=\"1.2\"/>")
                head.append("<circle cx=\"200\" cy=\"${f(topY - 22)}\" r=\"25\" fill=\"none\" stroke=\"url(#metalLight)\" stroke-width=\"2\" stroke-dasharray=\"30 120\"/>")
                stonesG.append(stone(200.0, topY - 22, 17.0))
            }
            4 -> { // Flower cluster
                head.append("<circle cx=\"200\" cy=\"${f(topY - 28)}\" r=\"32\" fill=\"url(#metalShade)\"/>")
                for (i in 0 until 6) {
                    val a = Math.toRadians(i * 60.0 - 90)
                    stonesG.append(stone(200 + cos(a) * 19, topY - 28 + sin(a) * 19, 12.0))
                }
                stonesG.append(stone(200.0, topY - 28, 11.0))
            }
            else -> { // Signet
                head.append("<ellipse cx=\"200\" cy=\"${f(topY - 14)}\" rx=\"44\" ry=\"30\" fill=\"url(#metal)\" stroke=\"url(#metalEdge)\" stroke-width=\"1.4\"/>")
                head.append("<ellipse cx=\"200\" cy=\"${f(topY - 14)}\" rx=\"36\" ry=\"23\" fill=\"none\" stroke=\"url(#metalShade)\" stroke-width=\"1.4\"/>")
                if (!p.minimal) head.append(rosette(200.0, topY - 14, 17.0))
                stonesG.append(stone(200.0, topY - 14, 5.0))
            }
        }
        sb.append(head)
        sb.append("<g id=\"stones\">").append(stonesG).append("</g>")
        sb.append("</g>")
        return sb.toString()
    }

    private fun earring(p: OfflineParams, cx: Double): String {
        val sb = StringBuilder()
        val st = StringBuilder()
        when (p.variant.mod(4)) {
            0 -> { // Drop on a hook
                sb.append("<path fill=\"none\" stroke=\"url(#metal)\" stroke-width=\"4\" stroke-linecap=\"round\" d=\"M${f(cx)},${f(150.0)} C${f(cx)},${f(110.0)} ${f(cx - 30)},${f(80.0)} ${f(cx - 10)},${f(70.0)} C${f(cx + 10)},${f(60.0)} ${f(cx + 26)},${f(90.0)} ${f(cx + 14)},${f(120.0)}\"/>")
                sb.append("<circle cx=\"${f(cx)}\" cy=\"156\" r=\"7\" fill=\"url(#metal)\" stroke=\"url(#metalEdge)\" stroke-width=\"1\"/>")
                sb.append("<path fill=\"url(#metal)\" stroke=\"url(#metalEdge)\" stroke-width=\"1\" d=\"M${f(cx)},164 C${f(cx + 10)},190 ${f(cx + 38)},220 ${f(cx + 38)},250 A38,38 0 0,1 ${f(cx - 38)},250 C${f(cx - 38)},220 ${f(cx - 10)},190 ${f(cx)},164 Z\"/>")
                st.append(teardropStone(cx, 238.0, 62.0, 86.0))
                if (p.ornament) sb.append(rosette(cx, 296.0, 9.0))
            }
            1 -> { // Studs
                sb.append("<rect x=\"${f(cx - 3)}\" y=\"200\" width=\"6\" height=\"60\" rx=\"3\" fill=\"url(#metalShade)\" opacity=\"0.6\"/>")
                for (a in listOf(45.0, 135.0, 225.0, 315.0)) {
                    val rad = Math.toRadians(a)
                    sb.append(prong(cx + cos(rad) * 33, 200 + sin(rad) * 33, 5.0, 7.5, a + 90))
                }
                st.append(stone(cx, 200.0, 34.0))
            }
            2 -> { // Hoops
                sb.append(annulus(cx, 215.0, 62.0, if (p.bandWidth == BandWidth.Wide) 46.0 else 53.0, "url(#metal)", "stroke=\"url(#metalEdge)\" stroke-width=\"1\""))
                sb.append("<path fill=\"none\" stroke=\"url(#metalLight)\" stroke-width=\"2.5\" stroke-linecap=\"round\" d=\"M${f(cx - 52)},190 A57,57 0 0,1 ${f(cx - 10)},159\"/>")
                if (!p.minimal) for (i in 0 until 5) {
                    val a = Math.toRadians(50.0 + i * 20)
                    st.append(stone(cx + cos(a) * 57.5, 215 + sin(a) * 57.5, 4.2))
                }
                if (p.ornament) sb.append(rosette(cx, 156.0, 7.0))
            }
            else -> { // Chandelier
                sb.append("<circle cx=\"${f(cx)}\" cy=\"110\" r=\"9\" fill=\"url(#metal)\" stroke=\"url(#metalEdge)\" stroke-width=\"1\"/>")
                sb.append("<path fill=\"none\" stroke=\"url(#metal)\" stroke-width=\"4\" d=\"M${f(cx - 40)},160 Q${f(cx)},130 ${f(cx + 40)},160\"/>")
                sb.append("<line x1=\"${f(cx)}\" y1=\"118\" x2=\"${f(cx)}\" y2=\"146\" stroke=\"url(#metal)\" stroke-width=\"3\"/>")
                for (dx in listOf(-40.0, 0.0, 40.0)) {
                    val len = if (dx == 0.0) 70.0 else 45.0
                    sb.append("<line x1=\"${f(cx + dx)}\" y1=\"${if (dx == 0.0) 146 else 160}\" x2=\"${f(cx + dx)}\" y2=\"${f(160 + len)}\" stroke=\"url(#metal)\" stroke-width=\"2.5\"/>")
                    st.append(teardropStone(cx + dx, 160 + len + 16, 22.0, 32.0))
                }
                if (p.ornament) sb.append(rosette(cx, 140.0, 8.0))
            }
        }
        return sb.toString() + "<g id=\"stones\">$st</g>"
    }

    private fun earrings(p: OfflineParams): String = earring(p, 128.0) + earring(p, 272.0)

    private fun chainCurve(left: Double, right: Double, bottomY: Double, dash: Boolean = true): String {
        val extra = if (dash) " stroke-dasharray=\"7 3\"" else ""
        return "<path fill=\"none\" stroke=\"url(#metalShade)\" stroke-width=\"4\" stroke-linecap=\"round\"$extra d=\"M${f(left)},0 C${f(left + 10)},${f(bottomY * 0.6)} ${f(200 - 70)},${f(bottomY)} 200,${f(bottomY)}\"/>" +
            "<path fill=\"none\" stroke=\"url(#metalShade)\" stroke-width=\"4\" stroke-linecap=\"round\"$extra d=\"M${f(right)},0 C${f(right - 10)},${f(bottomY * 0.6)} ${f(200 + 70)},${f(bottomY)} 200,${f(bottomY)}\"/>"
    }

    private fun pendant(p: OfflineParams, withStonesOnChain: Boolean): String {
        val sb = StringBuilder(chainCurve(70.0, 330.0, 140.0))
        val st = StringBuilder()
        sb.append("<ellipse cx=\"200\" cy=\"150\" rx=\"8\" ry=\"12\" fill=\"none\" stroke=\"url(#metal)\" stroke-width=\"4\"/>")
        when (p.variant.mod(4)) {
            0 -> { // Teardrop in a frame
                sb.append("<path fill=\"url(#metal)\" stroke=\"url(#metalEdge)\" stroke-width=\"1\" d=\"M200,166 C214,200 252,232 252,268 A52,52 0 0,1 148,268 C148,232 186,200 200,166 Z\"/>")
                st.append(teardropStone(200.0, 250.0, 86.0, 118.0))
                if (!p.minimal) for (i in 0 until 9) {
                    val a = Math.toRadians(20.0 + i * 17.5)
                    st.append(stone(200 + cos(a) * 46, 268 + sin(a) * 46, 3.6))
                }
            }
            1 -> { // Heart
                val d = "M200,312 C140,266 132,222 156,200 C176,182 196,192 200,210 C204,192 224,182 244,200 C268,222 260,266 200,312 Z"
                sb.append("<path fill=\"url(#metal)\" stroke=\"url(#metalEdge)\" stroke-width=\"1.4\" d=\"$d\"/>")
                sb.append("<path fill=\"none\" stroke=\"url(#metalLight)\" stroke-width=\"3\" stroke-linecap=\"round\" d=\"M158,214 C164,198 182,194 192,206\"/>")
                if (p.ornament) sb.append(rosette(200.0, 252.0, 22.0))
                st.append(stone(200.0, 248.0, if (p.ornament) 7.0 else 16.0))
            }
            2 -> { // Medallion with the rosette
                sb.append("<circle cx=\"200\" cy=\"232\" r=\"62\" fill=\"url(#metal)\" stroke=\"url(#metalEdge)\" stroke-width=\"1.4\"/>")
                sb.append("<circle cx=\"200\" cy=\"232\" r=\"53\" fill=\"none\" stroke=\"url(#metalShade)\" stroke-width=\"1.4\"/>")
                if (!p.minimal) {
                    sb.append(rosette(200.0, 232.0, 40.0))
                    for (i in 0 until 8) {
                        val a = Math.toRadians(i * 45.0)
                        sb.append("<circle cx=\"${f(200 + cos(a) * 57.5)}\" cy=\"${f(232 + sin(a) * 57.5)}\" r=\"2.2\" fill=\"url(#metalShade)\"/>")
                    }
                }
                st.append(stone(200.0, 232.0, 11.0))
            }
            else -> { // Crescent
                sb.append("<path fill=\"url(#metal)\" stroke=\"url(#metalEdge)\" stroke-width=\"1.4\" d=\"M200,166 A70,70 0 1,0 268,250 A56,56 0 1,1 200,166 Z\"/>")
                if (p.ornament) sb.append(rosette(170.0, 252.0, 12.0))
                st.append(stone(236.0, 214.0, 13.0))
            }
        }
        if (withStonesOnChain) for (i in 0 until 6) st.append(stone(130.0 + i * 28, 140.0, 5.0))
        return sb.toString() + "<g id=\"stones\">$st</g>"
    }

    private fun riviera(): String {
        val sb = StringBuilder(chainCurve(60.0, 340.0, 210.0, dash = false))
        val st = StringBuilder()
        // Stones along the lower arc.
        for (i in 0 until 15) {
            val t = i / 14.0
            val x = 110 + t * 180
            val y = 210 - 90 * Math.pow((t - 0.5) * 2, 2.0) * 0.55
            val r = 7.0 + 5.0 * (1 - Math.abs(t - 0.5) * 2)
            sb.append("<circle cx=\"${f(x)}\" cy=\"${f(y)}\" r=\"${f(r + 2.2)}\" fill=\"url(#metal)\"/>")
            st.append(stone(x, y, r))
        }
        return sb.toString() + "<g id=\"stones\">$st</g>"
    }

    private fun bracelet(p: OfflineParams): String {
        val sb = StringBuilder()
        val st = StringBuilder()
        val w = when (p.bandWidth) { BandWidth.Thin -> 8.0; BandWidth.Medium -> 12.0; BandWidth.Wide -> 30.0 }
        val variant = p.variant.mod(4)
        val width = if (variant == 2) maxOf(w, 30.0) else w
        // Back half, then front half of an ellipse in perspective.
        sb.append("<path fill=\"none\" stroke=\"url(#metalShade)\" stroke-width=\"${f(width)}\" d=\"M50,210 A150,62 0 0,1 350,210\"/>")
        sb.append("<path fill=\"none\" stroke=\"url(#metal)\" stroke-width=\"${f(width)}\" d=\"M50,210 A150,62 0 0,0 350,210\"/>")
        sb.append("<path fill=\"none\" stroke=\"url(#metalLight)\" stroke-width=\"2.5\" opacity=\"0.8\" d=\"M70,${f(228 - width / 3)} A140,56 0 0,0 200,${f(272 - width / 2.5)}\"/>")
        when (variant) {
            0 -> for (i in 0 until 13) { // Tennis
                val a = Math.toRadians(12.0 + i * 12.8)
                st.append(stone(200 + cos(a) * 150, 210 + sin(a) * 62, 5.6))
            }
            1 -> { // Bangle
                if (p.ornament || !p.minimal) for (i in 0 until 7) {
                    val a = Math.toRadians(30.0 + i * 20)
                    sb.append(rosette(200 + cos(a) * 150, 210 + sin(a) * 62, minOf(width * 0.4, 6.0)))
                }
                for (x in listOf(-1.0, 1.0)) st.append(stone(200 + x * 150 * cos(Math.toRadians(90.0 - 25)), 210 + 62 * sin(Math.toRadians(90.0 - 25)), 4.0))
                st.append(stone(200.0, 272.0, 5.0))
            }
            2 -> { // Cuff with a centre stone
                if (p.ornament) for (i in 0 until 5) {
                    val a = Math.toRadians(45.0 + i * 22.5)
                    if (i != 2) sb.append(rosette(200 + cos(a) * 150, 210 + sin(a) * 62, 9.0))
                }
                sb.append("<ellipse cx=\"200\" cy=\"272\" rx=\"20\" ry=\"18\" fill=\"url(#metal)\" stroke=\"url(#metalEdge)\" stroke-width=\"1\"/>")
                st.append(stone(200.0, 272.0, 13.0))
            }
            else -> { // Charm
                sb.append("<line x1=\"200\" y1=\"272\" x2=\"200\" y2=\"298\" stroke=\"url(#metal)\" stroke-width=\"3\"/>")
                val d = "M200,348 C170,326 166,306 178,296 C188,288 197,292 200,302 C203,292 212,288 222,296 C234,306 230,326 200,348 Z"
                sb.append("<path fill=\"url(#metal)\" stroke=\"url(#metalEdge)\" stroke-width=\"1\" d=\"$d\"/>")
                st.append(stone(200.0, 318.0, 6.0))
            }
        }
        return sb.toString() + "<g id=\"stones\">$st</g>"
    }

    private fun chain(p: OfflineParams): String {
        val sb = StringBuilder()
        val n = 26
        for (i in 0 until n) {
            val t = i / (n - 1.0)
            val x = 60 + t * 280
            val y = 70 + 210 * (1 - Math.pow((t - 0.5) * 2, 2.0))
            val rot = Math.toDegrees(Math.atan2(-420 * (t - 0.5) * 2 / 280, 1.0))
            val (rx, ry) = when (p.variant.mod(4)) { 0 -> 9.0 to 5.5; 1 -> 8.0 to 6.0; 2 -> 7.0 to 7.0; else -> if (i % 4 == 0) 13.0 to 6.0 else 7.0 to 5.0 }
            val paint = if (i % 2 == 0) "url(#metal)" else "url(#metalShade)"
            sb.append("<ellipse cx=\"${f(x)}\" cy=\"${f(y)}\" rx=\"${f(rx)}\" ry=\"${f(ry)}\" fill=\"none\" stroke=\"$paint\" stroke-width=\"3\" transform=\"rotate(${f(rot)} ${f(x)} ${f(y)})\"/>")
        }
        sb.append("<circle cx=\"60\" cy=\"70\" r=\"8\" fill=\"url(#metal)\"/><circle cx=\"340\" cy=\"70\" r=\"6\" fill=\"none\" stroke=\"url(#metal)\" stroke-width=\"3\"/>")
        return sb.toString() + "<g id=\"stones\"></g>"
    }

    private fun brooch(p: OfflineParams): String {
        val sb = StringBuilder()
        val st = StringBuilder()
        val petals = if (p.variant.mod(4) == 2) 8 else 6
        for (i in 0 until petals) {
            val a = i * 360.0 / petals
            sb.append("<ellipse cx=\"200\" cy=\"140\" rx=\"30\" ry=\"62\" fill=\"url(#metal)\" stroke=\"url(#metalEdge)\" stroke-width=\"1.2\" transform=\"rotate(${f(a)} 200 200)\"/>")
            sb.append("<ellipse cx=\"200\" cy=\"150\" rx=\"12\" ry=\"36\" fill=\"none\" stroke=\"url(#metalShade)\" stroke-width=\"1.4\" transform=\"rotate(${f(a)} 200 200)\"/>")
            val rad = Math.toRadians(a - 90)
            st.append(stone(200 + cos(rad) * 70, 200 + sin(rad) * 70, 7.0))
        }
        st.append(stone(200.0, 200.0, 26.0))
        return sb.toString() + "<g id=\"stones\">$st</g>"
    }

    private fun set(p: OfflineParams): String {
        val ringP = p.copy(itemType = ItemType.Ring, variant = if (p.variant.mod(2) == 0) 0 else 1)
        val ringSvg = ring(ringP, 130.0, 250.0, 0.55)
        val studs = StringBuilder()
        val st = StringBuilder()
        for ((x, y) in listOf(255.0 to 170.0, 320.0 to 200.0)) {
            for (a in listOf(45.0, 135.0, 225.0, 315.0)) {
                val rad = Math.toRadians(a)
                studs.append(prong(x + cos(rad) * 22, y + sin(rad) * 22, 3.5, 5.0, a + 90))
            }
            st.append(stone(x, y, 22.0))
        }
        return ringSvg + studs + "<g id=\"stones\">$st</g>"
    }
}
