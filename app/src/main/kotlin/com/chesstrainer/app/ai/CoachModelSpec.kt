package com.chesstrainer.app.ai

/**
 * A language model the AI coach can download and run on the phone.
 *
 * @property bytes expected download size, used for the storage check and progress before the server answers.
 * @property minRamBytes phones with less memory than this are warned that the model may not load.
 */
data class CoachModelSpec(
    val id: String,
    val label: String,
    val description: String,
    val fileName: String,
    val url: String,
    val bytes: Long,
    val minRamBytes: Long,
)

/** The models on offer. Both are Qwen3 (Apache 2.0) converted for LiteRT-LM by Google's litert-community. */
object CoachModels {

    private const val GIB = 1L shl 30
    private const val BASE_URL = "https://huggingface.co/litert-community"

    val QWEN3_1_7B = CoachModelSpec(
        id = "qwen3-1.7b",
        label = "Qwen3 1.7B",
        description = "Best explanations. Needs a phone with 6 GB of memory or more.",
        fileName = "Qwen3-1.7B_dynamic_wi4b32_afp32.litertlm",
        url = "$BASE_URL/Qwen3-1.7B/resolve/main/Qwen3-1.7B_dynamic_wi4b32_afp32.litertlm",
        bytes = 977_184_032L,
        minRamBytes = 6 * GIB,
    )

    val QWEN3_0_6B = CoachModelSpec(
        id = "qwen3-0.6b",
        label = "Qwen3 0.6B",
        description = "Smaller and faster, simpler wording. For phones with 4 GB of memory.",
        fileName = "Qwen3-0.6B_dynamic_wi4b32_afp32.litertlm",
        url = "$BASE_URL/Qwen3-0.6B/resolve/main/Qwen3-0.6B_dynamic_wi4b32_afp32.litertlm",
        bytes = 343_490_560L,
        minRamBytes = 4 * GIB,
    )

    val ALL: List<CoachModelSpec> = listOf(QWEN3_1_7B, QWEN3_0_6B)

    fun byId(id: String?): CoachModelSpec? = ALL.firstOrNull { it.id == id }

    /** The best model this phone has the memory for; the small one when memory is unknown or low. */
    fun recommendedFor(totalRamBytes: Long): CoachModelSpec =
        ALL.firstOrNull { totalRamBytes >= it.minRamBytes } ?: QWEN3_0_6B
}
