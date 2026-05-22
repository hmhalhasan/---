package com.example.utils

import com.example.BuildConfig
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class GeminiPart(
    val text: String
)

@JsonClass(generateAdapter = true)
data class GeminiContent(
    val parts: List<GeminiPart>
)

@JsonClass(generateAdapter = true)
data class GeminiRequest(
    val contents: List<GeminiContent>
)

@JsonClass(generateAdapter = true)
data class GeminiCandidate(
    val content: GeminiContent
)

@JsonClass(generateAdapter = true)
data class GeminiResponse(
    val candidates: List<GeminiCandidate>?
)

interface GeminiApi {
    @POST("v1beta/models/gemini-3.5-flash:generateContent")
    suspend fun generateContent(
        @Query("key") key: String,
        @Body request: GeminiRequest
    ): GeminiResponse
}

object GeminiService {
    private val client = OkHttpClient.Builder()
        .connectTimeout(45, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(45, TimeUnit.SECONDS)
        .build()

    private val retrofit = Retrofit.Builder()
        .baseUrl("https://generativelanguage.googleapis.com/")
        .client(client)
        .addConverterFactory(MoshiConverterFactory.create())
        .build()

    val api: GeminiApi = retrofit.create(GeminiApi::class.java)

    suspend fun getReflection(prayerName: String, city: String): String {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            return "يرجى تهيئة مفتاح API الخاص بـ Gemini في إعدادات التطبيق للاستفادة من التأملات اليومية الذكية."
        }
        
        val prompt = """
            أنت مساعد إسلامي ذكي ومبهر في تطبيق لوحة معلومات مواقيت الصلاة للشاشات الذكية.
            يرجى كتابة تأمل أو خاطرة إيمانية قصيرة وجميلة جداً ومؤثرة بمناسبة وقت صلاة ($prayerName) في مدينة ($city).
            يجب أن تتضمن الخاطرة دعاءً لطيفاً أو تذكيراً بفضل الصلاة ووقتها أو آية قرآنية/حديث نبوي شريف، بأسلوب أدبي بليغ ومشرق.
            الارتجال قصير (لا يتجاوز 3 سطور أو 40 كلمة) ليكون مناسباً لقرائته على شاشة التلفاز الذكية بجمالية تامة.
            لا تكتب أي مقدمات أو هوامش، ابدأ بنص الخاطرة مباشرة، واجعل التنسيق جميلاً ومرتباً.
        """.trimIndent()

        return try {
            val response = api.generateContent(
                key = apiKey,
                request = GeminiRequest(
                    contents = listOf(
                        GeminiContent(
                            parts = listOf(GeminiPart(text = prompt))
                        )
                    )
                )
            )
            response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text ?: getFallbackReflection(prayerName)
        } catch (e: Exception) {
            getFallbackReflection(prayerName)
        }
    }

    private fun getFallbackReflection(prayerName: String): String {
        return when (prayerName) {
            "الفجر" -> "أول النهار وبداية صلتك بالله، ركعتا الفجر خيرٌ من الدنيا وما فيها. نورٌ يسعى بين يديك ويوم مبارك يبدأ بالركوع والسجود."
            "الشروق" -> "أشعل يومك بالأمل والتوكل، واذكر ربك يذكرك. أصبحنا وأصبح الملك لله والحمد لله ولا إله إلا الله."
            "الظهر" -> "موسم الاستراحة والسكينة في منتصف صخب الأرض. هنيئاً لمن ألقى شواغل الدنيا خلف ظهره وأقبل لرب العباد بقلب منيب."
            "العصر" -> "حافظوا على الصلوات والصلاة الوسطى. في وقت العصر بركة ومضاعفة للأجور، فاجعله ختاماً طهورا لعمل يومك."
            "المغرب" -> "إقبال الليل وإدبار النهار، عهد يتجدد مع صلوات المساء وشكر الرحمن على وافر نعائمه. عجل بالخير يدركك الفوز."
            "العشاء" -> "سكينة الروح وطمأنينة الليل، بها نختتم نهار الموحدين لنأوي إلى النوم بعهد الإخلاص والتراحم. ختم الله يومكم بغفرانه."
            else -> "إن الصلاة كانت على المؤمنين كتاباً موقوتاً. طهر قلبك من مشاغل الحياة وعلق روحك بالخلق الكريم."
        }
    }
}
