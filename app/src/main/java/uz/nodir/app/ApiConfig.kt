package uz.nodir.app

/**
 * ─────────────────────────────────────────────────────────────────────────────
 *  API KEY: paste your Anthropic API key below.
 * ─────────────────────────────────────────────────────────────────────────────
 *
 *  Option A (quickest): paste it between the quotes of ANTHROPIC_API_KEY.
 *      Don't commit the file with a real key in it.
 *
 *  Option B (safer): leave it empty and add this line to local.properties
 *  (that file is git-ignored):
 *      ANTHROPIC_API_KEY=sk-ant-...
 *
 *  With no key, the AI studio still works in demo mode: concepts and edits come
 *  from the built-in offline designer instead of Claude.
 *
 *  Note for production: the spec asks for AI calls to go through your backend so
 *  the key never ships inside the app. For this prototype the app calls the
 *  Claude API directly.
 */
object ApiConfig {

    const val ANTHROPIC_API_KEY: String = ""

    /** Claude model used for chat, design generation and edits. */
    const val MODEL: String = "claude-opus-5-5"

    /** Free AI generations per day shown in the studio's usage meter. */
    const val FREE_GENERATIONS_PER_DAY: Int = 20

    val apiKey: String
        get() = ANTHROPIC_API_KEY.trim().ifBlank { BuildConfig.ANTHROPIC_API_KEY.trim() }

    val hasApiKey: Boolean
        get() = apiKey.isNotBlank()
}
