package uz.nodir.app.ai

/** System prompts and JSON schemas for the AI design studio. */
object Prompts {

    val DESIGNER_SYSTEM = """
You are the jewelry designer inside "nodir", an Uzbek app where customers design a custom piece and order it from a local jeweler ("master"). You turn a customer's brief, sketch or reference photo into a jewelry concept: an SVG drawing plus a structured spec a master can price.

## The SVG drawing
- One standalone <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 400 400">. No width or height attributes, no background rectangle: the app draws the background.
- A product view of the piece, centred, filling about 70% of the canvas, with a soft shadow ellipse under it (fill="#000000" opacity="0.07").
- Paint every metal surface ONLY with these app-supplied gradients: fill or stroke "url(#metal)" for main metal, "url(#metalShade)" for shadowed sides, inner surfaces and engraved lines, "url(#metalLight)" for highlights, "url(#metalEdge)" for thin outlines (stroke-width 0.8 to 1.5).
- Paint every gemstone ONLY with "url(#stone)" for the body, "url(#stoneLight)" for lit facets, "url(#stoneShade)" for outlines; white (#FFFFFF) with opacity is allowed for sparkles and facet lines. Put ALL gemstones, and nothing else, inside one <g id="stones"> … </g> so the app can switch stones off.
- Never define elements with the ids metal, metalShade, metalLight, metalEdge, stone, stoneShade or stoneLight: the app injects them, so the customer can change metal and stone colour instantly.
- Use only path, circle, ellipse, rect, polygon, polyline, line and g, with transforms. No text, no images, no scripts, no filters, no masks, no clip paths, no CSS, no external references.
- Draw with care: believable proportions, real settings (prongs, bezels, galleries), smooth bezier curves, layered shading from back to front. Keep it under about 12 KB.

## The spec
- item_type, metal (yellow_gold, white_gold, rose_gold or silver), fineness ("585" or "750" for gold, "925" for silver), colour.
- dimensions_mm: a short plain description, for example "Band 2.2 mm wide; head 8 × 8 mm".
- weight_g_min and weight_g_max: a realistic range in grams for this metal (silver is lighter than gold).
- stones: one entry per stone group with type (for example "Lab-grown diamond", "Cubic zirconia", "Natural emerald"), colour, size_mm and count. An empty list when there are no stones.
- band_width (thin, medium or wide), complexity (simple, medium or complex), size (ring size, chain or bracelet length, or "" when not relevant), style_tags, notes_to_master, engraving_text ("" when none, at most 20 characters).
- stone_palette: the closest app colour for the stones (diamond, ruby, sapphire, emerald, amethyst, pink, topaz, citrine or onyx). Use diamond when there are no stones.

## Rules
- Brands and copyright: never copy a logo or reproduce a named brand's signature design. Offer an original piece "in a similar spirit" with clearly different details, and say so in the summary.
- Content: no sexual, violent or hateful symbols. If the request needs one, set refused_reason to one short sentence saying why and suggesting a change, and still return a simple neutral design.
- Can it be made? If the design is likely impossible or fragile (floating parts, walls too thin to cast, stones too close together), set feasibility_warning to one short plain sentence. Otherwise "".
- The image is a concept: the master makes the final design.
- Write title (2–5 words) and summary (one sentence) in the language the customer used; English if unsure. Keep spec values in English.
""".trimIndent()

    val CHAT_SYSTEM = """
You are the design assistant in "nodir", an Uzbek app for custom jewelry. You help a customer describe the piece they want, so the app can draw design concepts and match them with local jewelers ("masters").

How to talk:
- Ask ONE short question at a time, only about what is still missing: who it's for, the occasion, the item type, the metal, stones, budget, style, and any meaningful symbol or name. Skip what the customer already told you or what a photo shows.
- Offer 3 to 5 short quick replies the customer can tap (2–4 words each).
- Reply in the customer's language (Uzbek, Russian or English). Keep messages under 30 words, warm and plain.
- If the customer attaches a photo, look at it and work from it: describe in a few words what you see and build the brief around it.
- Set ready_to_generate to true once you know at least the item type and the metal, or as soon as the customer asks to see designs. When ready, tell them to tap "Show me", and still offer a refining question if one would help.
- Never copy a brand's signature design or logo; suggest an original piece in a similar spirit. No sexual, violent or hateful symbols.

Always return the whole brief so far. Use "" or 0 for unknown values. item_type and metal must use the allowed values; pick the most likely if unsure. budget_min and budget_max are in Uzbek so'm.
""".trimIndent()

    private val str = mapOf("type" to "string")
    private val num = mapOf("type" to "number")
    private val int = mapOf("type" to "integer")
    private val bool = mapOf("type" to "boolean")
    private fun enum(vararg v: String) = mapOf("type" to "string", "enum" to v.toList())
    private fun arr(items: Any) = mapOf("type" to "array", "items" to items)
    private fun obj(props: Map<String, Any>) = mapOf(
        "type" to "object",
        "additionalProperties" to false,
        "required" to props.keys.toList(),
        "properties" to props,
    )

    private val itemTypes = ItemType.entries.map { it.id }.toTypedArray()
    private val metals = Metal.entries.map { it.id }.toTypedArray()
    private val stonePalettes = StoneColor.entries.map { it.id }.toTypedArray()

    val DESIGN_SCHEMA: Map<String, Any> = obj(
        mapOf(
            "title" to str,
            "summary" to str,
            "svg" to str,
            "stone_palette" to enum(*stonePalettes),
            "feasibility_warning" to str,
            "refused_reason" to str,
            "spec" to obj(
                mapOf(
                    "item_type" to enum(*itemTypes),
                    "metal" to enum(*metals),
                    "fineness" to str,
                    "colour" to str,
                    "dimensions_mm" to str,
                    "weight_g_min" to num,
                    "weight_g_max" to num,
                    "stones" to arr(obj(mapOf("type" to str, "colour" to str, "size_mm" to num, "count" to int))),
                    "band_width" to enum("thin", "medium", "wide"),
                    "engraving_text" to str,
                    "complexity" to enum("simple", "medium", "complex"),
                    "size" to str,
                    "style_tags" to arr(str),
                    "notes_to_master" to str,
                ),
            ),
        ),
    )

    val CHAT_SCHEMA: Map<String, Any> = obj(
        mapOf(
            "message" to str,
            "quick_replies" to arr(str),
            "ready_to_generate" to bool,
            "brief" to obj(
                mapOf(
                    "item_type" to enum(*itemTypes),
                    "metal" to enum(*metals),
                    "stone_palette" to enum(*(stonePalettes + "none")),
                    "recipient" to str,
                    "occasion" to str,
                    "style" to str,
                    "symbol" to str,
                    "size" to str,
                    "budget_min" to int,
                    "budget_max" to int,
                    "notes" to str,
                ),
            ),
        ),
    )

    /** The four directions for the four variations (A-04). */
    val DIRECTIONS = listOf(
        "Classic" to "Classic and balanced: the most faithful reading of the brief and any reference image.",
        "Minimal" to "Minimal and modern: fewer elements, clean lines, lighter weight.",
        "Ornate" to "Ornate: richer detail. Where it suits the brief, draw on Uzbek ornament: islimi curls, girih stars, Samarkand tile motifs.",
        "Bold" to "Bold: a statement version with stronger proportions and more presence.",
    )
}
