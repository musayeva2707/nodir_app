package uz.nodir.app.studio

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.net.Uri
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import uz.nodir.app.ApiConfig
import uz.nodir.app.ai.AiRefusalException
import uz.nodir.app.ai.BandWidth
import uz.nodir.app.ai.ChatMessage
import uz.nodir.app.ai.ChatRole
import uz.nodir.app.ai.ClaudeDesignService
import uz.nodir.app.ai.Concept
import uz.nodir.app.ai.Design
import uz.nodir.app.ai.DesignBrief
import uz.nodir.app.ai.DesignRepository
import uz.nodir.app.ai.DesignSpec
import uz.nodir.app.ai.DesignStatus
import uz.nodir.app.ai.DesignVersion
import uz.nodir.app.ai.Engraving
import uz.nodir.app.ai.ItemType
import uz.nodir.app.ai.Metal
import uz.nodir.app.ai.OfflineDesigner
import uz.nodir.app.ai.Prompts
import uz.nodir.app.ai.ReferenceImage
import uz.nodir.app.ai.StoneColor
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

/** One of the four result tiles while generating. */
sealed interface ConceptSlot {
    data object Loading : ConceptSlot
    data class Ready(val concept: Concept) : ConceptSlot
    data class Failed(val message: String) : ConceptSlot
}

enum class GenerationPhase { Idle, Running, Done, Failed }

data class StudioState(
    val references: List<ReferenceImage> = emptyList(),
    val brief: DesignBrief = DesignBrief(),
    val phase: GenerationPhase = GenerationPhase.Idle,
    val startedAt: Long = 0L,
    val slots: List<ConceptSlot> = emptyList(),
    val generationError: String? = null,
    val compareIds: List<String> = emptyList(),
    val design: Design? = null,
    val editBusy: Boolean = false,
    val chat: List<ChatMessage> = emptyList(),
    val chatBusy: Boolean = false,
    val chatBrief: DesignBrief = DesignBrief(),
    val chatReady: Boolean = false,
    val saved: List<Design> = emptyList(),
    val usedToday: Int = 0,
    val notice: String? = null,
    val language: String = "English",
    val quoteMasterIds: List<String> = emptyList(),
) {
    val demoMode: Boolean get() = !ApiConfig.hasApiKey
    val remaining: Int get() = (ApiConfig.FREE_GENERATIONS_PER_DAY - usedToday).coerceAtLeast(0)
    val readyConcepts: List<Concept> get() = slots.filterIsInstance<ConceptSlot.Ready>().map { it.concept }
}

class StudioViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = DesignRepository(app)
    private val ai: ClaudeDesignService? by lazy {
        if (ApiConfig.hasApiKey) ClaudeDesignService(ApiConfig.apiKey) else null
    }

    private val _state = MutableStateFlow(StudioState(saved = repo.load(), usedToday = repo.generationsUsedToday()))
    val state: StateFlow<StudioState> = _state.asStateFlow()

    private var generationJob: Job? = null
    private var editJob: Job? = null
    private var seed = 0

    fun setLanguage(language: String) = _state.update { it.copy(language = language) }

    fun consumeNotice() = _state.update { it.copy(notice = null) }

    private fun notice(text: String) = _state.update { it.copy(notice = text) }

    /** Shows a short message in the snackbar. */
    fun say(text: String) = notice(text)

    /** A-08 → quote flow: remembers which masters were asked and marks the design as quoting. */
    fun requestQuotes(masterIds: List<String>) {
        _state.update { it.copy(quoteMasterIds = masterIds) }
        saveDesign(DesignStatus.Quoting)
    }

    // ───────────────────────────── Inputs (A-02, A-03) ─────────────────────────────

    /** Starts a fresh photo-or-sketch design, optionally preset to an item type from a quick-start chip. */
    fun startNew(type: ItemType? = null) {
        generationJob?.cancel()
        _state.update {
            it.copy(
                references = emptyList(),
                brief = DesignBrief(itemType = type ?: ItemType.Ring),
                phase = GenerationPhase.Idle, slots = emptyList(), generationError = null, compareIds = emptyList(),
            )
        }
    }

    fun updateBrief(brief: DesignBrief) = _state.update { it.copy(brief = brief) }

    fun addReferences(uris: List<Uri>) {
        viewModelScope.launch {
            val room = 3 - _state.value.references.size
            if (room <= 0) { notice("You can add up to 3 images."); return@launch }
            val images = withContext(Dispatchers.IO) { uris.take(room).mapNotNull { decode(it) } }
            if (images.size < uris.take(room).size) notice("One image couldn't be opened. Use JPG, PNG or HEIC up to 10 MB.")
            _state.update { it.copy(references = (it.references + images).take(3)) }
        }
    }

    fun addReferenceBitmap(bitmap: Bitmap) {
        if (_state.value.references.size >= 3) { notice("You can add up to 3 images."); return }
        viewModelScope.launch {
            val img = withContext(Dispatchers.Default) { toReference(bitmap) }
            _state.update { it.copy(references = (it.references + img).take(3)) }
        }
    }

    fun removeReference(id: String) = _state.update { s -> s.copy(references = s.references.filterNot { it.id == id }) }

    fun rotateReference(id: String) {
        viewModelScope.launch {
            val ref = _state.value.references.firstOrNull { it.id == id } ?: return@launch
            val rotated = withContext(Dispatchers.Default) {
                val bmp = BitmapFactory.decodeByteArray(ref.jpeg, 0, ref.jpeg.size)
                val m = Matrix().apply { postRotate(90f) }
                toReference(Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)).copy(id = ref.id)
            }
            _state.update { s -> s.copy(references = s.references.map { if (it.id == id) rotated else it }) }
        }
    }

    private fun decode(uri: Uri): ReferenceImage? = runCatching {
        val resolver = getApplication<Application>().contentResolver
        val size = resolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: -1L
        if (size > 10L * 1024 * 1024) return null
        val bitmap = if (Build.VERSION.SDK_INT >= 28) {
            ImageDecoder.decodeBitmap(ImageDecoder.createSource(resolver, uri)) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val longest = max(info.size.width, info.size.height)
                if (longest > 1280) {
                    val s = 1280f / longest
                    decoder.setTargetSize((info.size.width * s).roundToInt(), (info.size.height * s).roundToInt())
                }
            }
        } else {
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
        } ?: return null
        toReference(bitmap)
    }.getOrNull()

    /** Downscales to at most 1024 px on the long side and encodes as JPEG for the AI. */
    private fun toReference(src: Bitmap): ReferenceImage {
        val longest = max(src.width, src.height)
        val bmp = if (longest > 1024) {
            val s = 1024f / longest
            Bitmap.createScaledBitmap(src, (src.width * s).roundToInt(), (src.height * s).roundToInt(), true)
        } else src
        val out = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.JPEG, 85, out)
        return ReferenceImage(jpeg = out.toByteArray(), width = bmp.width, height = bmp.height)
    }

    // ───────────────────────────── Generating (A-04) ─────────────────────────────

    fun canGenerate(): Boolean {
        if (_state.value.remaining <= 0) {
            notice("You've used today's free generations. Come back tomorrow.")
            return false
        }
        return true
    }

    fun generate() {
        if (!canGenerate()) return
        val s = _state.value
        runGeneration(s.brief, s.references)
    }

    private fun runGeneration(brief: DesignBrief, references: List<ReferenceImage>, onDone: (List<Concept>) -> Unit = {}) {
        generationJob?.cancel()
        _state.update {
            it.copy(
                phase = GenerationPhase.Running, startedAt = System.currentTimeMillis(), generationError = null,
                slots = List(4) { ConceptSlot.Loading }, compareIds = emptyList(),
            )
        }
        _state.update { it.copy(usedToday = repo.recordGeneration()) }
        val service = ai
        val language = _state.value.language
        generationJob = viewModelScope.launch {
            if (service == null) {
                // Demo mode: the offline designer, paced like the real thing so the progress screen shows.
                delay(2600)
                val concepts = OfflineDesigner.concepts(brief, seed++)
                _state.update { it.copy(slots = concepts.map { c -> ConceptSlot.Ready(c) }, phase = GenerationPhase.Done) }
                onDone(concepts)
                return@launch
            }
            val results = Prompts.DIRECTIONS.mapIndexed { i, direction ->
                async {
                    val slot = try {
                        ConceptSlot.Ready(service.generateConcept(brief, references, direction, language))
                    } catch (e: AiRefusalException) {
                        ConceptSlot.Failed(e.message ?: "This request can't be designed.")
                    } catch (e: kotlinx.coroutines.CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        ConceptSlot.Failed(e.message ?: "Something went wrong.")
                    }
                    _state.update { st -> st.copy(slots = st.slots.toMutableList().also { if (i < it.size) it[i] = slot }) }
                    slot
                }
            }.awaitAll()
            val ready = results.filterIsInstance<ConceptSlot.Ready>().map { it.concept }
            if (ready.isEmpty()) {
                val msg = results.filterIsInstance<ConceptSlot.Failed>().firstOrNull()?.message ?: "Something went wrong."
                _state.update { it.copy(phase = GenerationPhase.Failed, generationError = msg) }
            } else {
                _state.update { it.copy(phase = GenerationPhase.Done) }
            }
            onDone(ready)
        }
    }

    fun cancelGeneration() {
        generationJob?.cancel()
        _state.update { it.copy(phase = GenerationPhase.Idle, slots = emptyList()) }
    }

    /** When the AI can't be reached: show the built-in designs so the demo can go on. */
    fun useOfflineConcepts() {
        val concepts = OfflineDesigner.concepts(_state.value.brief, seed++)
        _state.update { it.copy(slots = concepts.map { c -> ConceptSlot.Ready(c) }, phase = GenerationPhase.Done, generationError = null) }
    }

    fun retrySlot(index: Int) {
        val service = ai ?: return
        val s = _state.value
        val direction = Prompts.DIRECTIONS.getOrNull(index) ?: return
        _state.update { st -> st.copy(slots = st.slots.toMutableList().also { it[index] = ConceptSlot.Loading }) }
        viewModelScope.launch {
            val slot = try {
                ConceptSlot.Ready(service.generateConcept(s.brief, s.references, direction, s.language))
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                ConceptSlot.Failed(e.message ?: "Something went wrong.")
            }
            _state.update { st -> st.copy(slots = st.slots.toMutableList().also { it[index] = slot }) }
        }
    }

    fun toggleCompare(id: String) = _state.update { s ->
        val ids = if (id in s.compareIds) s.compareIds - id else (s.compareIds + id).takeLast(2)
        s.copy(compareIds = ids)
    }

    fun clearCompare() = _state.update { it.copy(compareIds = emptyList()) }

    /** "Keep this one": the concept becomes the design to edit (A-05). */
    fun keep(concept: Concept, source: String = "photo") {
        _state.update {
            it.copy(
                design = Design(title = concept.title, summary = concept.summary, versions = listOf(concept.version), source = source),
                compareIds = emptyList(),
            )
        }
    }

    // ───────────────────────────── Editing (A-05) ─────────────────────────────

    private fun pushVersion(v: DesignVersion) = _state.update { s ->
        val d = s.design ?: return@update s
        val kept = d.versions.take(d.currentIndex + 1)
        val versions = (kept + v).takeLast(30)
        s.copy(design = d.copy(versions = versions, currentIndex = versions.lastIndex, updatedAt = System.currentTimeMillis()))
    }

    private fun replaceCurrent(transform: (DesignVersion) -> DesignVersion) = _state.update { s ->
        val d = s.design ?: return@update s
        val versions = d.versions.toMutableList()
        versions[d.currentIndex] = transform(versions[d.currentIndex])
        s.copy(design = d.copy(versions = versions, updatedAt = System.currentTimeMillis()))
    }

    fun setMetal(metal: Metal) {
        val cur = _state.value.design?.current ?: return
        if (cur.style.metal == metal) return
        pushVersion(
            cur.copy(
                id = java.util.UUID.randomUUID().toString(),
                style = cur.style.copy(metal = metal),
                spec = cur.spec.copy(
                    metal = metal,
                    fineness = if (metal.isGold == cur.spec.metal.isGold) cur.spec.fineness else metal.defaultFineness,
                    colour = metal.label,
                ),
                prompt = metal.label,
            ),
        )
    }

    fun setStoneColor(color: StoneColor) {
        val cur = _state.value.design?.current ?: return
        if (cur.style.stoneColor == color && cur.style.stonesVisible) return
        pushVersion(
            cur.copy(
                id = java.util.UUID.randomUUID().toString(),
                style = cur.style.copy(stoneColor = color, stonesVisible = true),
                spec = cur.spec.copy(stones = cur.spec.stones.map { it.copy(colour = color.label) }),
                prompt = "${color.label} stones",
            ),
        )
    }

    fun setStonesVisible(visible: Boolean) {
        val cur = _state.value.design?.current ?: return
        if (cur.style.stonesVisible == visible) return
        val restored = if (visible) {
            _state.value.design?.versions?.lastOrNull { it.spec.stones.isNotEmpty() }?.spec?.stones.orEmpty()
        } else emptyList()
        pushVersion(
            cur.copy(
                id = java.util.UUID.randomUUID().toString(),
                style = cur.style.copy(stonesVisible = visible),
                spec = cur.spec.copy(stones = restored),
                prompt = if (visible) "Stones on" else "No stones",
            ),
        )
    }

    fun setBandWidth(width: BandWidth) {
        val cur = _state.value.design?.current ?: return
        if (cur.spec.bandWidth == width) return
        val offline = cur.offline
        if (offline != null) {
            val p = offline.copy(bandWidth = width)
            pushVersion(OfflineDesigner.version(p, cur.style, "${width.label} band", engraving = cur.spec.engraving).let {
                it.copy(spec = it.spec.copy(size = cur.spec.size, notes = cur.spec.notes))
            })
        } else {
            applyPrompt("Make the band ${width.label.lowercase()} (${width.id}).", region = null, spec = cur.spec.copy(bandWidth = width))
        }
    }

    fun setSize(size: String) = replaceCurrent { it.copy(spec = it.spec.copy(size = size)) }

    fun setEngraving(engraving: Engraving) =
        replaceCurrent { it.copy(spec = it.spec.copy(engraving = engraving.copy(text = engraving.text.take(20)))) }

    fun updateSpec(spec: DesignSpec) = replaceCurrent { v ->
        v.copy(spec = spec, style = v.style.copy(metal = spec.metal))
    }

    /** A typed change, for the whole design or for one painted area ([region] in viewBox units). */
    fun applyPrompt(instruction: String, region: FloatArray? = null, spec: DesignSpec? = null) {
        val text = instruction.trim()
        if (text.isEmpty()) return
        val cur = _state.value.design?.current ?: return
        val service = ai
        if (service == null) {
            val next = OfflineDesigner.edit(cur, text)
            if (next == null) {
                notice("Demo mode understands changes like “thinner band”, “rose gold”, “add a small stone” or “Uzbek ornament”. Add your API key for any change.")
            } else {
                pushVersion(next.copy(spec = next.spec.copy(size = cur.spec.size, notes = cur.spec.notes)))
            }
            return
        }
        if (!canGenerate()) return
        editJob?.cancel()
        _state.update { it.copy(editBusy = true, usedToday = repo.recordGeneration()) }
        editJob = viewModelScope.launch {
            try {
                val next = service.editDesign(cur, text, region, _state.value.language)
                val merged = next.copy(
                    spec = next.spec.copy(
                        size = next.spec.size.ifBlank { cur.spec.size },
                        engraving = if (next.spec.engraving.text.isBlank()) cur.spec.engraving else next.spec.engraving,
                        bandWidth = spec?.bandWidth ?: next.spec.bandWidth,
                    ),
                    style = next.style.copy(
                        stoneColor = if (text.contains("stone", true) || text.contains("colour", true) || text.contains("color", true)) next.style.stoneColor else cur.style.stoneColor,
                    ),
                )
                pushVersion(merged)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                notice(e.message ?: "The change didn't work. Try again.")
            } finally {
                _state.update { it.copy(editBusy = false) }
            }
        }
    }

    fun cancelEdit() {
        editJob?.cancel()
        _state.update { it.copy(editBusy = false) }
    }

    fun undo() = _state.update { s -> s.design?.takeIf { it.canUndo }?.let { s.copy(design = it.copy(currentIndex = it.currentIndex - 1)) } ?: s }
    fun redo() = _state.update { s -> s.design?.takeIf { it.canRedo }?.let { s.copy(design = it.copy(currentIndex = it.currentIndex + 1)) } ?: s }
    fun selectVersion(index: Int) = _state.update { s -> s.design?.let { s.copy(design = it.copy(currentIndex = index.coerceIn(0, it.versions.lastIndex))) } ?: s }

    // ───────────────────────────── Saving (C-12) ─────────────────────────────

    fun saveDesign(status: DesignStatus? = null) {
        val d = _state.value.design ?: return
        val updated = if (status != null) d.copy(status = status) else d
        _state.update { s ->
            val list = listOf(updated) + s.saved.filterNot { it.id == updated.id }
            repo.save(list)
            s.copy(design = updated, saved = list)
        }
    }

    fun openSaved(id: String) {
        val d = _state.value.saved.firstOrNull { it.id == id } ?: return
        _state.update { it.copy(design = d) }
    }

    fun duplicateSaved(id: String) {
        val d = _state.value.saved.firstOrNull { it.id == id } ?: return
        val copy = d.copy(id = java.util.UUID.randomUUID().toString(), title = d.title + " (copy)", status = DesignStatus.Draft, createdAt = System.currentTimeMillis())
        _state.update { s -> (listOf(copy) + s.saved).also(repo::save).let { s.copy(saved = it) } }
    }

    fun deleteSaved(id: String) = _state.update { s ->
        val list = s.saved.filterNot { it.id == id }
        repo.save(list)
        s.copy(saved = list, design = s.design?.takeIf { it.id != id })
    }

    // ───────────────────────────── Chat (A-06) ─────────────────────────────

    fun startChat(fresh: Boolean = false) {
        if (_state.value.chat.isNotEmpty() && !fresh) return
        _state.update {
            it.copy(
                chatBrief = DesignBrief(), chatReady = false, chatBusy = false,
                chat = listOf(
                    ChatMessage(
                        role = ChatRole.Assistant,
                        text = "Hi! I'll help you design a piece. Who is it for?",
                        quickReplies = listOf("For me", "My wife", "My mother", "My daughter", "A friend"),
                    ),
                ),
            )
        }
    }

    fun sendChat(text: String, images: List<ReferenceImage> = emptyList()) {
        val clean = text.trim()
        if (clean.isEmpty() && images.isEmpty()) return
        if (clean.equals("Show me", ignoreCase = true)) { showMe(); return }
        _state.update { it.copy(chat = it.chat + ChatMessage(role = ChatRole.User, text = clean, images = images), chatBusy = true) }
        val service = ai
        viewModelScope.launch {
            val reply = try {
                if (service == null) {
                    delay(700)
                    OfflineDesigner.chatReply(_state.value.chat, _state.value.chatBrief)
                } else {
                    service.chat(_state.value.chat, _state.value.language)
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        chatBusy = false,
                        chat = it.chat + ChatMessage(role = ChatRole.Assistant, text = (e.message ?: "Something went wrong.") + " Send your message again.", quickReplies = emptyList()),
                    )
                }
                return@launch
            }
            _state.update {
                it.copy(
                    chatBusy = false,
                    chatBrief = reply.brief,
                    chatReady = it.chatReady || reply.readyToGenerate,
                    chat = it.chat + ChatMessage(role = ChatRole.Assistant, text = reply.message, quickReplies = reply.quickReplies),
                )
            }
        }
    }

    /** A picture attached in chat: decoded like an upload, then sent as the customer's message. */
    fun sendChatImage(uri: Uri, caption: String = "") {
        viewModelScope.launch {
            val img = withContext(Dispatchers.IO) { decode(uri) }
            if (img == null) { notice("That picture couldn't be opened. Use JPG, PNG or HEIC up to 10 MB."); return@launch }
            sendChat(caption.ifBlank { "Here's a picture for reference." }, listOf(img))
        }
    }

    /** "Show me": four designs inline in the chat. */
    fun showMe() {
        if (!canGenerate()) return
        val s = _state.value
        val brief = s.chatBrief
        val refs = s.chat.flatMap { it.images }.takeLast(3)
        val placeholder = ChatMessage(role = ChatRole.Assistant, text = "Drawing four designs for you…", generating = true)
        _state.update { it.copy(chat = it.chat + placeholder, brief = brief, references = refs) }
        runGeneration(brief, refs) { concepts ->
            _state.update { st ->
                val msg = if (concepts.isEmpty()) {
                    ChatMessage(role = ChatRole.Assistant, text = st.generationError ?: "I couldn't draw the designs. Try Show me again.", quickReplies = listOf("Show me"))
                } else {
                    ChatMessage(
                        role = ChatRole.Assistant,
                        text = "Here are ${concepts.size} ideas. Tap one to edit it, or tell me what to change.",
                        concepts = concepts,
                        quickReplies = listOf("More minimal", "Add a small stone", "Uzbek ornament", "Show me"),
                    )
                }
                st.copy(chat = st.chat.map { if (it.id == placeholder.id) msg else it })
            }
        }
    }
}
