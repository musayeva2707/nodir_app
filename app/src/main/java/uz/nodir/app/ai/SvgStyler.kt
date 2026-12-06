package uz.nodir.app.ai

/**
 * Every design SVG (from Claude or from the offline designer) paints metal and stones
 * through fixed gradient ids: url(#metal), url(#metalShade), url(#metalLight), url(#metalEdge),
 * url(#stone), url(#stoneShade), url(#stoneLight). Stones sit inside <g id="stones">.
 *
 * This object supplies those gradients for the chosen metal and stone colour, so swapping
 * the metal, the stone colour or hiding the stones is instant and needs no AI call.
 */
object SvgStyler {

    data class MetalPalette(val light: String, val base: String, val shade: String, val edge: String, val highlight: String)
    data class StonePalette(val light: String, val base: String, val shade: String)

    fun metalPalette(metal: Metal): MetalPalette = when (metal) {
        Metal.YellowGold -> MetalPalette("#FBE7A8", "#E2B85A", "#A87A22", "#7E5A16", "#FFF6D6")
        Metal.WhiteGold -> MetalPalette("#F7F7F4", "#D9DADB", "#A3A7AB", "#7C8085", "#FFFFFF")
        Metal.RoseGold -> MetalPalette("#F8D5C6", "#E0A58E", "#A8695A", "#7F4B40", "#FFEDE5")
        Metal.Silver -> MetalPalette("#F4F6F8", "#CDD3D9", "#8F98A1", "#69727B", "#FFFFFF")
    }

    fun stonePalette(stone: StoneColor): StonePalette = when (stone) {
        StoneColor.Diamond -> StonePalette("#FFFFFF", "#E4F0F8", "#A9C3D6")
        StoneColor.Ruby -> StonePalette("#FF6F95", "#D2124F", "#7E0A2C")
        StoneColor.Sapphire -> StonePalette("#7EA2FF", "#2C55C8", "#142A6E")
        StoneColor.Emerald -> StonePalette("#79E0A9", "#23935E", "#0D5233")
        StoneColor.Amethyst -> StonePalette("#D3A8F5", "#9050C8", "#4F237A")
        StoneColor.Pink -> StonePalette("#FFD3E6", "#F194BE", "#B9527F")
        StoneColor.Topaz -> StonePalette("#C9F0FF", "#6CCBEE", "#2786AE")
        StoneColor.Citrine -> StonePalette("#FFF1B0", "#F5C542", "#B8860F")
        StoneColor.Onyx -> StonePalette("#7A7A7A", "#2E2E2E", "#0B0B0B")
    }

    fun defs(style: DesignStyle): String {
        val m = metalPalette(style.metal)
        val s = stonePalette(style.stoneColor)
        return """
<defs>
<linearGradient id="metal" x1="0" y1="0" x2="1" y2="1">
<stop offset="0" stop-color="${m.light}"/><stop offset="0.45" stop-color="${m.base}"/><stop offset="1" stop-color="${m.shade}"/>
</linearGradient>
<linearGradient id="metalShade" x1="0" y1="0" x2="1" y2="1">
<stop offset="0" stop-color="${m.base}"/><stop offset="1" stop-color="${m.edge}"/>
</linearGradient>
<linearGradient id="metalLight" x1="0" y1="0" x2="1" y2="1">
<stop offset="0" stop-color="${m.highlight}"/><stop offset="1" stop-color="${m.light}"/>
</linearGradient>
<linearGradient id="metalEdge" x1="0" y1="0" x2="0" y2="1">
<stop offset="0" stop-color="${m.shade}"/><stop offset="1" stop-color="${m.edge}"/>
</linearGradient>
<radialGradient id="stone" cx="0.35" cy="0.3" r="0.8">
<stop offset="0" stop-color="${s.light}"/><stop offset="0.55" stop-color="${s.base}"/><stop offset="1" stop-color="${s.shade}"/>
</radialGradient>
<linearGradient id="stoneShade" x1="0" y1="0" x2="1" y2="1">
<stop offset="0" stop-color="${s.base}"/><stop offset="1" stop-color="${s.shade}"/>
</linearGradient>
<linearGradient id="stoneLight" x1="0" y1="0" x2="1" y2="1">
<stop offset="0" stop-color="#FFFFFF"/><stop offset="1" stop-color="${s.light}"/>
</linearGradient>
</defs>
""".trimIndent()
    }

    private val reservedIds = listOf("metal", "metalShade", "metalLight", "metalEdge", "stone", "stoneShade", "stoneLight")

    /** Removes anything unsafe or unsupported: scripts, external images, event handlers, foreign content. */
    fun sanitize(raw: String): String {
        var svg = raw.trim()
        // Keep only the <svg>…</svg> element if the model wrapped it in prose or code fences.
        val start = svg.indexOf("<svg")
        val end = svg.lastIndexOf("</svg>")
        if (start >= 0 && end > start) svg = svg.substring(start, end + "</svg>".length)
        svg = svg.replace(Regex("<script[\\s\\S]*?</script>", RegexOption.IGNORE_CASE), "")
            .replace(Regex("<foreignObject[\\s\\S]*?</foreignObject>", RegexOption.IGNORE_CASE), "")
            .replace(Regex("<image[\\s\\S]*?(/>|</image>)", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\son[a-zA-Z]+\\s*=\\s*\"[^\"]*\""), "")
            .replace(Regex("\\son[a-zA-Z]+\\s*=\\s*'[^']*'"), "")
            .replace(Regex("(xlink:)?href\\s*=\\s*\"(?!#)[^\"]*\""), "")
        // Drop any gradient the model defined under one of our reserved ids: ours must win.
        for (id in reservedIds) {
            svg = svg.replace(
                Regex("<(linearGradient|radialGradient)[^>]*\\bid=[\"']$id[\"'][\\s\\S]*?</\\1>"),
                "",
            )
        }
        return svg
    }

    fun isRenderableSvg(svg: String): Boolean =
        svg.contains("<svg") && svg.contains("</svg>") && svg.length in 200..120_000

    /** Returns the SVG ready to render: sanitized, sized, painted for [style]. */
    fun apply(rawSvg: String, style: DesignStyle): String {
        var svg = sanitize(rawSvg)
        val open = Regex("<svg\\b[^>]*>").find(svg) ?: return svg
        var tag = open.value
        if (!tag.contains("viewBox")) tag = tag.replace("<svg", "<svg viewBox=\"0 0 400 400\"")
        if (!tag.contains("xmlns=")) tag = tag.replace("<svg", "<svg xmlns=\"http://www.w3.org/2000/svg\"")
        // Let the view decide the size: remove fixed width/height on the root.
        tag = tag.replace(Regex("\\s(width|height)\\s*=\\s*\"[^\"]*\""), "")
        svg = svg.replaceRange(open.range, tag + defs(style))
        if (!style.stonesVisible) {
            svg = svg.replace(Regex("<g([^>]*)\\bid=([\"'])stones\\2"), "<g$1id=$2stones$2 display=\"none\"")
        }
        return svg
    }

    /** True when the design contains a stones group the user can switch on and off. */
    fun hasStones(rawSvg: String): Boolean = Regex("id=[\"']stones[\"']").containsMatchIn(rawSvg)
}
