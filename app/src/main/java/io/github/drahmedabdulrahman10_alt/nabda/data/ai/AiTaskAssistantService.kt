package io.github.drahmedabdulrahman10_alt.nabda.data.ai

import io.github.drahmedabdulrahman10_alt.nabda.data.model.TaskPriority
import io.github.drahmedabdulrahman10_alt.nabda.data.model.UserSettings
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class ParsedTaskDto(
    val title: String,
    val priority: TaskPriority
)

/**
 * AI assistant service supporting both Gemini and OpenRouter
 * to parse natural language or voice-dictated Arabic text into prioritized daily tasks.
 */
class AiTaskAssistantService {

    companion object {
        const val PROVIDER_GEMINI = "GEMINI"
        const val PROVIDER_OPENROUTER = "OPENROUTER"

        const val DEFAULT_GEMINI_MODEL = "gemini-3.8-flash"
        const val FALLBACK_GEMINI_MODEL = "gemini-3.5-flash"
        const val DEFAULT_OPENROUTER_MODEL = "google/gemini-3.8-flash"

        private val FALLBACK_HTTP_STATUSES = setOf(429, 500, 502, 503, 504)

        /** Earlier defaults that Google has retired; settings that still hold one move to today's default. */
        val RETIRED_MODELS = setOf("gemini-2.5-flash", "google/gemini-2.5-flash")

        private const val SYSTEM_PROMPT =
            "أنت مساعد ذكي داخل تطبيق 'نبضة' لإدارة المهام. قم بتحليل النص التالي الذي أملاه المستخدم واستخرج منه قائمة المهام اليومية مع تحديد أولوية كل مهمة (HIGH أو MEDIUM أو LOW) بناءً على أهميتها وسياق الكلام. أخرج النتيجة بصيغة JSON فقط بدون أي نص إضافي أو علامات Markdown، بهذا الشكل:\n" +
                "[{\"title\": \"عنوان المهمة\", \"priority\": \"HIGH\"}]"

        private val SEPARATORS = Regex("[\\n•·؛;،,]+")
        private val LEADING_MARK = Regex("^\\s*([-*–]|\\d+[.)-]|[٠-٩]+[.)-])\\s*")
        private val WORD_BREAK = Regex("[\\s.!?؟:()\"«»]+")
        private val HIGH_WORDS =listOf("ضروري", "عاجل", "مهم", "مهمة جدا", "مستعجل")
        private val LOW_WORDS = listOf("لاحقا", "لاحقًا", "بعدين", "وقت الفراغ", "مش مستعجل", "غير مستعجل")

        /** Returns true when the currently selected AI provider has a non-blank API key. */
        fun hasApiKey(settings: UserSettings): Boolean {
            val key = if (settings.normalizedProvider() == PROVIDER_OPENROUTER) {
                settings.openRouterApiKey
            } else {
                settings.geminiApiKey
            }
            return key.isNotBlank()
        }

        /** Returns true when a failed Gemini call should retry once with [FALLBACK_GEMINI_MODEL]. */
        internal fun shouldFallback(status: Int, model: String): Boolean {
            if (status !in FALLBACK_HTTP_STATUSES) return false
            val cleanModel = model.trim().removePrefix("models/").trim()
            return cleanModel != FALLBACK_GEMINI_MODEL
        }

        /**
         * Splits a pasted or dictated list into tasks on the phone, without any AI service: one task
         * per line, bullet, comma or semicolon, with «ضروري / عاجل» marking it «مهمة» and
         * «بعدين / لاحقًا» marking it «لاحقًا».
         */
        fun splitLocally(text: String): List<ParsedTaskDto> =
            text.split(SEPARATORS)
                .map { it.replace(LEADING_MARK, "").trim() }
                .filter { it.length >= 2 }
                .map { title ->
                    // Whole words only, so «مهمة» (a task) is not read as «مهم» (important).
                    val padded = " " + title.replace(WORD_BREAK, " ") + " "
                    val priority = when {
                        LOW_WORDS.any { " $it " in padded } -> TaskPriority.LOW
                        HIGH_WORDS.any { " $it " in padded } -> TaskPriority.HIGH
                        else -> TaskPriority.MEDIUM
                    }
                    ParsedTaskDto(title.take(300), priority)
                }
    }

    /**
     * Calls the configured AI provider (Gemini or OpenRouter) with [systemPrompt] and [userText],
     * stripping Markdown JSON fences before returning the response text.
     */
    suspend fun completeJson(
        settings: UserSettings,
        systemPrompt: String,
        userText: String
    ): Result<String> = withContext(Dispatchers.IO) {
        val provider = settings.normalizedProvider()
        val apiKey = if (provider == PROVIDER_OPENROUTER) {
            settings.openRouterApiKey.trim()
        } else {
            settings.geminiApiKey.trim()
        }

        if (apiKey.isEmpty()) {
            return@withContext Result.failure(
                IllegalStateException("محتاج مفتاح Gemini أو OpenRouter من الإعدادات")
            )
        }

        val model = settings.aiModelName.trim().ifBlank {
            if (provider == PROVIDER_OPENROUTER) DEFAULT_OPENROUTER_MODEL else DEFAULT_GEMINI_MODEL
        }

        try {
            val rawResponseText = if (provider == PROVIDER_OPENROUTER) {
                callOpenRouter(apiKey, model, systemPrompt, userText)
            } else {
                callGeminiWithFallback(apiKey, model, systemPrompt, userText).text
            }
            Result.success(rawResponseText.replace(JSON_FENCE, "").trim())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(friendlyError(e), e))
        }
    }

    private data class GeminiResponse(val text: String, val modelUsed: String)
    private data class ParsedTasksResponse(val tasks: List<ParsedTaskDto>, val modelUsed: String)

    /**
     * Parses free-form Arabic text or speech transcript into a list of [ParsedTaskDto].
     */
    suspend fun parseNaturalLanguageTasks(
        userInput: String,
        settings: UserSettings
    ): Result<List<ParsedTaskDto>> =
        parseNaturalLanguageTasksWithModel(userInput, settings).map { it.tasks }

    private suspend fun parseNaturalLanguageTasksWithModel(
        userInput: String,
        settings: UserSettings
    ): Result<ParsedTasksResponse> = withContext(Dispatchers.IO) {
        val cleanInput = userInput.trim()
        if (cleanInput.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("الرجاء إدخال نص أو التحدث بالمهام أولاً."))
        }

        val provider = settings.normalizedProvider()
        val apiKey = if (provider == PROVIDER_OPENROUTER) {
            settings.openRouterApiKey.trim()
        } else {
            settings.geminiApiKey.trim()
        }

        if (apiKey.isEmpty()) {
            // No key: split the text on the phone instead of stopping with an error.
            val local = splitLocally(cleanInput)
            return@withContext if (local.isNotEmpty()) {
                Result.success(ParsedTasksResponse(local, ""))
            } else {
                Result.failure(IllegalArgumentException("لم أجد مهام في النص. اكتب كل مهمة في سطر."))
            }
        }

        val model = settings.aiModelName.trim().ifBlank {
            if (provider == PROVIDER_OPENROUTER) DEFAULT_OPENROUTER_MODEL else DEFAULT_GEMINI_MODEL
        }

        try {
            val (rawResponseText, answeredModel) = if (provider == PROVIDER_OPENROUTER) {
                callOpenRouter(apiKey, model, SYSTEM_PROMPT, cleanInput) to model
            } else {
                val response = callGeminiWithFallback(apiKey, model, SYSTEM_PROMPT, cleanInput)
                response.text to response.modelUsed
            }

            val parsedTasks = parseTasksJsonArray(rawResponseText)
            if (parsedTasks.isEmpty()) {
                Result.failure(IllegalStateException("لم يتم العثور على مهام واضحة في النص المدخل."))
            } else {
                Result.success(ParsedTasksResponse(parsedTasks, answeredModel))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(friendlyError(e), e))
        }
    }

    /**
     * Sends a lightweight test ping to verify the selected AI provider, API key, and model name.
     */
    suspend fun testConnection(settings: UserSettings): Result<String> = withContext(Dispatchers.IO) {
        val isOpenRouter = settings.normalizedProvider() == PROVIDER_OPENROUTER
        val apiKey = if (isOpenRouter) settings.openRouterApiKey else settings.geminiApiKey
        // Without a key the text is split on the phone, which would "succeed" without any test.
        if (apiKey.isBlank()) {
            return@withContext Result.failure(IllegalStateException("أدخل مفتاح الخدمة أولًا ثم اختبر الاتصال."))
        }
        val testSample = "مراجعة ورد القرآن الكريم صباحاً ضروري"
        val res = parseNaturalLanguageTasksWithModel(testSample, settings)
        res.fold(
            onSuccess = { (tasks, answeredModel) ->
                val providerLabel = if (isOpenRouter) "OpenRouter" else "Gemini"
                val requestedModel = settings.aiModelName.trim().ifBlank {
                    if (isOpenRouter) DEFAULT_OPENROUTER_MODEL else DEFAULT_GEMINI_MODEL
                }
                val modelLabel = if (answeredModel != requestedModel) {
                    val cleanRequested = requestedModel.removePrefix("models/").trim()
                    "$answeredModel، لأن $cleanRequested مشغول دلوقتي"
                } else {
                    requestedModel
                }
                Result.success(
                    "تم الاتصال بنجاح عبر $providerLabel ($modelLabel) • استجابة تجريبية: ${tasks.firstOrNull()?.title ?: "جاهز"}"
                )
            },
            onFailure = { err ->
                Result.failure(err)
            }
        )
    }

    private fun callGeminiWithFallback(
        apiKey: String,
        model: String,
        systemPrompt: String,
        userText: String
    ): GeminiResponse = try {
        GeminiResponse(callGemini(apiKey, model, systemPrompt, userText), model)
    } catch (e: AiHttpException) {
        if (shouldFallback(e.status, model)) {
            GeminiResponse(
                text = callGemini(apiKey, FALLBACK_GEMINI_MODEL, systemPrompt, userText),
                modelUsed = FALLBACK_GEMINI_MODEL
            )
        } else {
            throw e
        }
    }

    private fun callGemini(
        apiKey: String,
        model: String,
        systemPrompt: String,
        userText: String
    ): String {
        val cleanModel = model.trim().removePrefix("models/").trim()
        val endpoint = "https://generativelanguage.googleapis.com/v1beta/models/$cleanModel:generateContent"
        val payload = JSONObject().apply {
            put(
                "systemInstruction",
                JSONObject().apply {
                    put(
                        "parts",
                        JSONArray().put(JSONObject().put("text", systemPrompt))
                    )
                }
            )
            put(
                "contents",
                JSONArray().put(
                    JSONObject().apply {
                        put("role", "user")
                        put(
                            "parts",
                            JSONArray().put(JSONObject().put("text", userText))
                        )
                    }
                )
            )
            put(
                "generationConfig",
                JSONObject().apply {
                    put("temperature", 0.2)
                    // Gemini 3 models think at "medium" unless told otherwise, which can outlast the
                    // timeout; splitting a list into tasks needs little thought.
                    if (cleanModel.startsWith("gemini-3")) {
                        put("thinkingConfig", JSONObject().put("thinkingLevel", "low"))
                    }
                }
            )
        }

        val responseStr = executeJsonPost(
            urlString = endpoint,
            headers = mapOf(
                // The key goes in a header so it never appears in URLs or logs.
                "x-goog-api-key" to apiKey,
                "Content-Type" to "application/json; charset=utf-8"
            ),
            bodyJson = payload.toString()
        )

        val root = JSONObject(responseStr)
        val candidates = root.optJSONArray("candidates")
            ?: throw IllegalStateException("لم يُرجع Gemini أي استجابة صالحة.")
        if (candidates.length() == 0) {
            throw IllegalStateException("قائمة الاستجابات من Gemini فارغة.")
        }
        val content = candidates.getJSONObject(0).optJSONObject("content")
        val parts = content?.optJSONArray("parts")
        val textBuilder = StringBuilder()
        if (parts != null) {
            for (i in 0 until parts.length()) {
                textBuilder.append(parts.getJSONObject(i).optString("text", ""))
            }
        }
        return textBuilder.toString()
    }

    private fun callOpenRouter(
        apiKey: String,
        model: String,
        systemPrompt: String,
        userText: String
    ): String {
        val endpoint = "https://openrouter.ai/api/v1/chat/completions"
        val messages = JSONArray().apply {
            put(
                JSONObject().apply {
                    put("role", "system")
                    put("content", systemPrompt)
                }
            )
            put(
                JSONObject().apply {
                    put("role", "user")
                    put("content", userText)
                }
            )
        }
        val payload = JSONObject().apply {
            put("model", model.trim())
            put("messages", messages)
            put("temperature", 0.2)
            if (model.trim().startsWith("google/gemini-3")) put("reasoning", JSONObject().put("effort", "low"))
        }

        val responseStr = executeJsonPost(
            urlString = endpoint,
            headers = mapOf(
                "Authorization" to "Bearer $apiKey",
                "Content-Type" to "application/json; charset=utf-8",
                "X-Title" to "Nabda App"
            ),
            bodyJson = payload.toString()
        )

        val root = JSONObject(responseStr)
        val choices = root.optJSONArray("choices")
            ?: throw IllegalStateException("لم يُرجع OpenRouter أي استجابة صالحة.")
        if (choices.length() == 0) {
            throw IllegalStateException("قائمة الخيارات من OpenRouter فارغة.")
        }
        val messageObj = choices.getJSONObject(0).optJSONObject("message")
        return messageObj?.optString("content", "") ?: ""
    }

    private fun executeJsonPost(
        urlString: String,
        headers: Map<String, String>,
        bodyJson: String
    ): String {
        val url = URL(urlString)
        val connection = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 20000
            readTimeout = 60000
            doInput = true
            doOutput = true
            headers.forEach { (k, v) -> setRequestProperty(k, v) }
        }

        try {
            OutputStreamWriter(connection.outputStream, StandardCharsets.UTF_8).use { writer ->
                writer.write(bodyJson)
                writer.flush()
            }

            val status = connection.responseCode
            val stream = if (status in 200..299) {
                connection.inputStream
            } else {
                connection.errorStream
            }

            val responseBody = if (stream != null) {
                BufferedReader(InputStreamReader(stream, StandardCharsets.UTF_8)).use { reader ->
                    reader.readText()
                }
            } else {
                ""
            }

            if (status !in 200..299) {
                val friendlyError = try {
                    val errJson = JSONObject(responseBody)
                    errJson.optJSONObject("error")?.optString("message")
                        ?.takeIf { it.isNotBlank() }
                        ?: responseBody.take(200)
                } catch (ignored: Exception) {
                    responseBody.take(200)
                }
                throw AiHttpException(status, friendlyError)
            }

            return responseBody
        } finally {
            connection.disconnect()
        }
    }

    /**
     * Strips Markdown code fences (` ```json ` / ` ``` `) and extracts the JSON array of tasks.
     */
    internal fun parseTasksJsonArray(rawText: String): List<ParsedTaskDto> {
        var cleaned = rawText.replace(JSON_FENCE, "").trim()

        val startBracket = cleaned.indexOf('[')
        val endBracket = cleaned.lastIndexOf(']')
        if (startBracket != -1 && endBracket != -1 && endBracket > startBracket) {
            cleaned = cleaned.substring(startBracket, endBracket + 1)
        }

        val jsonArray = JSONArray(cleaned)
        val results = mutableListOf<ParsedTaskDto>()
        for (i in 0 until jsonArray.length()) {
            val item = jsonArray.optJSONObject(i) ?: continue
            val title = item.optString("title", "").trim()
            val priorityStr = item.optString("priority", "MEDIUM").trim()
            if (title.isNotBlank()) {
                results.add(
                    ParsedTaskDto(
                        title = title.take(300),
                        priority = TaskPriority.fromString(priorityStr)
                    )
                )
            }
        }
        return results
    }
}

/** The AI service answered with an HTTP error. [detail] is the service's own text, kept for logs only. */
private class AiHttpException(val status: Int, detail: String) : Exception("HTTP $status: $detail")

/** A short Arabic message for an AI call failure, instead of the raw (often English) system text. */
private fun friendlyError(e: Throwable): String = when (e) {
    is java.net.UnknownHostException, is java.net.ConnectException, is java.net.NoRouteToHostException ->
        "لا يوجد اتصال بالإنترنت."
    is java.net.SocketTimeoutException -> "انتهت مهلة الاتصال، جرّب مرة أخرى."
    is AiHttpException -> when (e.status) {
        400 -> "الخدمة رفضت الطلب. تأكد من اسم النموذج."
        401, 403 -> "مفتاح الخدمة غير صحيح أو غير مفعّل."
        404 -> "اسم النموذج غير صحيح."
        429 -> "تجاوزت حد الاستخدام، جرّب بعد قليل."
        503 -> "النموذج عليه ضغط دلوقتي، جرّب بعد شوية أو غيّر اسم النموذج."
        else -> "خطأ من الخدمة (${e.status})، جرّب بعد قليل."
    }
    is org.json.JSONException -> "رد غير مفهوم من الخدمة."
    else -> e.message?.takeIf { msg -> msg.any { it in '؀'..'ۿ' } } ?: "تعذّر الاتصال بالخدمة."
}
