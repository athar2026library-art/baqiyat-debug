package com.example.data

import com.example.ui.NarrationText

/** Public catalog: only exact, rights-cleared bundled human recordings.
 * The original source catalog remains unchanged for future reviewed additions. */
object RecordedAzkar {
    val revision by lazy { NarrationText.bundledKey(RecordedKeys.hashes.sorted().joinToString(",")) }
    fun contains(item: Zekr): Boolean = NarrationText.bundledKey(item.text) in RecordedKeys.hashes
    private val hiddenCategories = setOf("food", "clothing")
    private fun visibleCategory(category: String): Boolean {
        val topic = if (HisnAlMuslimData.isChapterId(category)) {
            category.removePrefix("hisn_").toIntOrNull()?.let(AzkarData::categoryForHisnChapter)
        } else category
        return topic !in hiddenCategories
    }
    private fun visible(item: Zekr): Boolean = contains(item) && visibleCategory(item.category)
    private val items by lazy { AzkarData.all().filter(::visible) }
    private val itemsById by lazy { items.associateBy { it.id } }
    private val byText by lazy { items.associateBy { it.text } }
    fun all(): List<Zekr> = items
    fun byId(id: Int): Zekr? = itemsById[id]
    fun available(category: String): Boolean = forCategory(category).isNotEmpty()
    fun resolveWird(wird: CustomWird): List<Zekr> = wird.ids.mapNotNull(::byId)
    /** Recover only complete, exact recorded texts from previously saved assistant replies.
     * Do not display unverified prose or partial matches as adhkar. */
    fun fromSavedReply(reply: String): List<Zekr> {
        val numbered = Regex("^\\s*\\d+\\.\\s+(.+)$")
        return reply.lineSequence().mapNotNull { line ->
            val text = numbered.matchEntire(line)?.groupValues?.get(1) ?: line.trim()
            byText[text]
        }.distinctBy { NarrationText.bundledKey(it.text) }.toList()
    }
    fun byIds(ids: Set<Int>): List<Zekr> = items.filter { it.id in ids }
    private val categoryItems by lazy { CategoryDefaults.builtIn.associate { it.id to AzkarData.forCategory(it.id, ::visible) } }
    fun forCategory(category: String): List<Zekr> =
        if (!visibleCategory(category)) emptyList() else categoryItems[category] ?: AzkarData.forCategory(category, ::visible)
    fun search(query: String): List<Zekr> = AzkarData.search(query).filter(::visible)
    val categories by lazy { CategoryDefaults.builtIn.filter { forCategory(it.id).isNotEmpty() } }
}
