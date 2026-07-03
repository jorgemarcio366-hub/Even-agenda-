package com.example.data.api

import com.example.BuildConfig
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

interface GeminiService {
    @POST("v1beta/models/gemini-3.5-flash:generateContent")
    suspend fun generateContent(
        @Query("key") apiKey: String,
        @Body request: GenerateContentRequest
    ): GenerateContentResponse
}

object GeminiClient {
    private const val BASE_URL = "https://generativelanguage.googleapis.com/"

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .addInterceptor(HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        })
        .build()

    private val retrofit: Retrofit = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()

    val service: GeminiService = retrofit.create(GeminiService::class.java)

    /**
     * Parses unstructured text into a structured ParsedProgram using Gemini 3.5 Flash.
     */
    suspend fun parseProgram(unstructuredText: String): ParsedProgram {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            throw IllegalStateException("Gemini API Key is not set or is still the default. Please configure GEMINI_API_KEY in the Secrets panel in AI Studio.")
        }

        val prompt = """
            You are a highly efficient personal tutor and activity scheduler.
            Your task is to take an unstructured course, activity plan, study guide, or training program pasted by the user, and parse it into a neat, structured schedule of specific actionable tasks.
            
            Unstructured Program Text:
            "$unstructuredText"
            
            You MUST return a JSON object that adheres strictly to the following schema:
            {
              "title": "Clear and encouraging name of the course/program",
              "description": "A high-level summary of the program goals and outcomes",
              "durationText": "Estimated duration (e.g., '1 Month', '3 Weeks', '1 Year')",
              "tasks": [
                {
                  "phaseName": "Name of the period or phase (e.g., 'Week 1', 'Day 3', 'Phase 2', 'Month 1')",
                  "title": "Actionable task headline",
                  "description": "Specific detail about what needs to be accomplished in this task",
                  "orderIndex": 0
                }
              ]
            }
            
            Rules:
            1. Extract ALL major topics and break them down into specific actionable tasks.
            2. Assign each task a phase (like "Week 1", "Week 2") to group them chronologically.
            3. Provide clear titles and practical descriptions for each task.
            4. Make sure 'orderIndex' is a sequential integer (0, 1, 2, ...) to keep the correct timeline.
            5. Return ONLY the raw JSON object. Do not wrap in markdown or anything else.
        """.trimIndent()

        val systemInstruction = """
            You are an expert curriculum designer and automated scheduler. Your output must be a perfectly formed JSON object matching the requested schema. No conversational filler, no markdown codeblock wrapping (just pure raw JSON).
        """.trimIndent()

        val request = GenerateContentRequest(
            contents = listOf(
                Content(parts = listOf(Part(text = prompt)))
            ),
            generationConfig = GenerationConfig(
                responseMimeType = "application/json",
                temperature = 0.2
            ),
            systemInstruction = Content(parts = listOf(Part(text = systemInstruction)))
        )

        val response = service.generateContent(apiKey, request)
        val responseText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
            ?: throw Exception("Empty response received from Gemini API.")

        // Clean up markdown code block delimiters if any are present
        val cleanJson = responseText
            .trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()

        val parsedProgramAdapter = moshi.adapter(ParsedProgram::class.java)
        return parsedProgramAdapter.fromJson(cleanJson)
            ?: throw Exception("Failed to parse Gemini output JSON into a structured program.")
    }
}
