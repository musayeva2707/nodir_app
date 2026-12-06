package uz.nodir.app.ai

import android.util.Base64
import com.anthropic.client.AnthropicClient
import com.anthropic.client.okhttp.AnthropicOkHttpClient
import com.anthropic.core.JsonValue
import com.anthropic.errors.AnthropicIoException
import com.anthropic.errors.AnthropicServiceException
import com.anthropic.errors.BadRequestException
import com.anthropic.errors.OverloadedException
import com.anthropic.errors.PermissionDeniedException
import com.anthropic.errors.RateLimitException
import com.anthropic.errors.UnauthorizedException
import com.anthropic.models.beta.AnthropicBeta
import com.anthropic.models.beta.messages.BetaBase64ImageSource
import com.anthropic.models.beta.messages.BetaContentBlockParam
import com.anthropic.models.beta.messages.BetaImageBlockParam
import com.anthropic.models.beta.messages.BetaJsonOutputFormat
import com.anthropic.models.beta.messages.BetaMessage
import com.anthropic.models.beta.messages.BetaOutputConfig
import com.anthropic.models.beta.messages.BetaStopReason
import com.anthropic.models.beta.messages.MessageCreateParams
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import uz.nodir.app.ApiConfig
import java.time.Duration
import java.util.Locale

/**
 * Talks to Claude for the AI design studio:
 *  - [generateConcept]: brief + reference images → one concept (SVG + spec);
 *  - [editDesign]: current design + instruction (optionally for one painted area) → next version;
 *  - [chat]: one turn of the design chat (A-06).
 *
 * Every request uses structured outputs (a JSON schema), so the app always gets parseable data,
 * and server-side fallbacks, so a request a safety classifier declines can be retried on a
 * fallback model instead of failing outright.
 */
class ClaudeDesignService(apiKey: String) {

    private val client: AnthropicClient = AnthropicOkHttpClient.builder()
        .apiKey(apiKey)
        .timeout(Duration.ofSeconds(150))
        .maxRetries(2)
        .build()

    suspend fun generateConcept(
        brief: DesignBrief,
        references: List<ReferenceImage>,
        direction: Pair<String, String>,
        language: String,
    ): Concept = withContext(Dispatchers.IO) {
        val blocks = mutableListOf<BetaContentBlockParam>()
        references.forEach { blocks += imageBlock(it) }
        val text = buildString {
            if (references.isNotEmpty()) {
                appendLine("The customer uploaded ${references.size} reference image(s) above: a sketch, a photo of jewelry they like, or a symbol to turn into jewelry. Work from them.")
                appendLine()
            }
            appendLine("Customer's brief:")
            appendLine(brief.describe())
            appendLine()
            appendLine("Design direction for this variation: ${direction.second}")
            appendLine("App language: $language.")
            append("Return the concept as JSON.")
        }
        blocks += BetaContentBlockParam.ofText(text)
        val json = request(Prompts.DESIGNER_SYSTEM, blocks, Prompts.DESIGN_SCHEMA, BetaOutputConfig.Effort.MEDIUM)
        parseConcept(json, prompt = "${direction.first} concept")
    }

    /**
     * Edits the current version. [region] is the painted area for a brush edit, in the
     * 400 × 400 viewBox (left, top, right, bottom); null edits the whole design.
     */
    suspend fun editDesign(
        current: DesignVersion,
        instruction: String,
        region: FloatArray?,
        language: String,
    ): DesignVersion = withContext(Dispatchers.IO) {
        val text = buildString {
            appendLine("Here is the current design.")
            appendLine("Current SVG:")
            appendLine(current.svg)
            appendLine()
            appendLine("Current spec (JSON):")
            appendLine(current.spec.toJson().toString())
            appendLine("Current metal: ${current.style.metal.id}; stone colour: ${current.style.stoneColor.id}; stones shown: ${current.style.stonesVisible}.")
            appendLine()
            if (region != null) {
                val (l, t, r, b) = region.map { it.toInt() }
                appendLine("The customer painted over one area: x from $l to $r and y from $t to $b in the 400 × 400 viewBox.")
                appendLine("Change ONLY that area as described below and keep everything else exactly as it is.")
            }
            appendLine("Requested change: $instruction")
            appendLine()
            appendLine("Return the full updated SVG (same rules as always) and the full updated spec. Keep the same overall piece unless the change asks otherwise.")
            appendLine("App language: $language.")
        }
        val json = request(
            Prompts.DESIGNER_SYSTEM,
            listOf(BetaContentBlockParam.ofText(text)),
            Prompts.DESIGN_SCHEMA,
            BetaOutputConfig.Effort.MEDIUM,
        )
        parseConcept(json, prompt = instruction).version
    }

    suspend fun chat(history: List<ChatMessage>, language: String): ChatReply = withContext(Dispatchers.IO) {
        val builder = baseParams(Prompts.CHAT_SYSTEM, Prompts.CHAT_SCHEMA, BetaOutputConfig.Effort.LOW)
        // Rebuild the conversation. The API needs it to start with a user turn and to alternate.
        val turns = mutableListOf<Pair<ChatRole, List<BetaContentBlockParam>>>()
        history.filter { !it.generating }.forEach { m ->
            val blocks = mutableListOf<BetaContentBlockParam>()
            if (m.role == ChatRole.User) m.images.forEach { blocks += imageBlock(it) }
            val text = when {
                m.text.isNotBlank() -> m.text
                m.concepts.isNotEmpty() -> "(Showed ${m.concepts.size} design concepts: ${m.concepts.joinToString { it.title }}.)"
                m.images.isNotEmpty() -> "(Photo attached.)"
                else -> return@forEach
            }
            blocks += BetaContentBlockParam.ofText(text)
            if (turns.isNotEmpty() && turns.last().first == m.role) {
                turns[turns.lastIndex] = m.role to (turns.last().second + blocks)
            } else {
                turns += m.role to blocks
            }
        }
        if (turns.firstOrNull()?.first != ChatRole.User) {
            turns.add(0, ChatRole.User to listOf(BetaContentBlockParam.ofText("Hi, I'd like to design a piece of jewelry. (App language: $language.)")))
        }
        if (turns.last().first != ChatRole.User) {
            turns += ChatRole.User to listOf(BetaContentBlockParam.ofText("(Waiting for your next question.)"))
        }
        turns.forEach { (role, blocks) ->
            if (role == ChatRole.User) builder.addUserMessageOfContentBlockParams(blocks)
            else builder.addAssistantMessageOfContentBlockParams(blocks)
        }
        val json = send(builder.build())
        val b = json.optJSONObject("brief") ?: JSONObject()
        val palette = b.optString("stone_palette")
        ChatReply(
            message = json.optString("message"),
            quickReplies = json.optJSONArray("quick_replies")?.let { a -> (0 until a.length()).map { a.optString(it) } }
                ?.filter { it.isNotBlank() }?.take(5) ?: emptyList(),
            readyToGenerate = json.optBoolean("ready_to_generate"),
            brief = DesignBrief(
                itemType = ItemType.from(b.optString("item_type")),
                metal = Metal.from(b.optString("metal")),
                stoneColor = if (palette == "none" || palette.isBlank()) null else StoneColor.from(palette),
                size = b.optString("size"),
                note = b.optString("notes"),
                recipient = b.optString("recipient"),
                occasion = b.optString("occasion"),
                style = b.optString("style"),
                symbol = b.optString("symbol"),
                budgetMin = b.optLong("budget_min").takeIf { it > 0 },
                budgetMax = b.optLong("budget_max").takeIf { it > 0 },
            ),
        )
    }

    // ───────────────────────────── Plumbing ─────────────────────────────

    private fun baseParams(system: String, schema: Map<String, Any>, effort: BetaOutputConfig.Effort): MessageCreateParams.Builder =
        MessageCreateParams.builder()
            .model(ApiConfig.MODEL)
            .maxTokens(16000L)
            .system(system)
            .outputConfig(
                BetaOutputConfig.builder()
                    .effort(effort)
                    .format(
                        BetaJsonOutputFormat.builder()
                            .schema(
                                BetaJsonOutputFormat.Schema.builder()
                                    .additionalProperties(schema.mapValues { JsonValue.from(it.value) })
                                    .build(),
                            )
                            .build(),
                    )
                    .build(),
            )
            // Server-side refusal fallbacks: a declined request is retried on a fallback model.
            .addBeta(AnthropicBeta.SERVER_SIDE_FALLBACK_2026_07_01)
            .fallbacksDefault()

    private fun request(
        system: String,
        blocks: List<BetaContentBlockParam>,
        schema: Map<String, Any>,
        effort: BetaOutputConfig.Effort,
    ): JSONObject = send(baseParams(system, schema, effort).addUserMessageOfContentBlockParams(blocks).build())

    private fun send(params: MessageCreateParams): JSONObject {
        val message: BetaMessage = try {
            client.beta().messages().create(params)
        } catch (e: UnauthorizedException) {
            throw AiException("The API key was rejected. Check the key in ApiConfig.kt or local.properties.", e)
        } catch (e: PermissionDeniedException) {
            throw AiException("This API key can't use ${ApiConfig.MODEL}.", e)
        } catch (e: RateLimitException) {
            throw AiException("Too many requests right now. Wait a moment and try again.", e)
        } catch (e: OverloadedException) {
            throw AiException("The AI is busy right now. Try again in a minute.", e)
        } catch (e: BadRequestException) {
            throw AiException("The request couldn't be processed: ${e.message?.take(160)}", e)
        } catch (e: AnthropicServiceException) {
            throw AiException("The AI service returned an error (${e.statusCode()}). Try again.", e)
        } catch (e: AnthropicIoException) {
            throw AiException("No connection. Check your internet and try again.", e)
        }

        when (message.stopReason().orElse(null)) {
            BetaStopReason.REFUSAL -> {
                val why = message.stopDetails().flatMap { it.explanation() }.orElse("")
                throw AiRefusalException(
                    "This request can't be designed. Try describing it differently." + if (why.isNotBlank()) " ($why)" else "",
                )
            }
            BetaStopReason.MAX_TOKENS -> throw AiException("The design came out too large. Try again or simplify the request.")
            else -> Unit
        }
        val text = message.content().mapNotNull { block -> block.text().map { it.text() }.orElse(null) }.joinToString("")
        return parseJsonObject(text)
    }

    private fun imageBlock(image: ReferenceImage): BetaContentBlockParam =
        BetaContentBlockParam.ofImage(
            BetaImageBlockParam.builder()
                .source(
                    BetaBase64ImageSource.builder()
                        .mediaType(BetaBase64ImageSource.MediaType.IMAGE_JPEG)
                        .data(Base64.encodeToString(image.jpeg, Base64.NO_WRAP))
                        .build(),
                )
                .build(),
        )

    companion object {
        fun parseJsonObject(text: String): JSONObject {
            val start = text.indexOf('{')
            val end = text.lastIndexOf('}')
            if (start < 0 || end <= start) throw AiException("The AI returned an unexpected answer. Try again.")
            return try {
                JSONObject(text.substring(start, end + 1))
            } catch (e: Exception) {
                throw AiException("The AI returned an unexpected answer. Try again.", e)
            }
        }

        fun parseConcept(json: JSONObject, prompt: String): Concept {
            val refused = json.optString("refused_reason").trim()
            if (refused.isNotEmpty()) throw AiRefusalException(refused)
            val svg = SvgStyler.sanitize(json.optString("svg"))
            if (!SvgStyler.isRenderableSvg(svg)) throw AiException("The AI drawing couldn't be read. Try again.")
            val spec = DesignSpec.fromJson(json.optJSONObject("spec") ?: JSONObject())
            val palette = StoneColor.from(json.optString("stone_palette"))
            val style = DesignStyle(
                metal = spec.metal,
                stoneColor = palette,
                stonesVisible = spec.stones.isNotEmpty() || !SvgStyler.hasStones(svg),
            )
            return Concept(
                title = json.optString("title").ifBlank { spec.itemType.label }.replaceFirstChar { it.titlecase(Locale.ROOT) },
                summary = json.optString("summary"),
                version = DesignVersion(
                    svg = svg,
                    style = style,
                    spec = spec,
                    prompt = prompt,
                    warning = json.optString("feasibility_warning").trim(),
                ),
            )
        }
    }
}

class AiException(message: String, cause: Throwable? = null) : Exception(message, cause)
