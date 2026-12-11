package com.example.data

import com.example.ui.NarrationText

/** Public catalog: only exact, rights-cleared bundled human recordings.
 * The original source catalog remains unchanged for future reviewed additions. */
object RecordedAzkar {
    val revision by lazy { NarrationText.bundledKey(RecordedKeys.hashes.sorted().joinToString(",")) }
    fun contains(item: Zekr): Boolean = NarrationText.bundledKey(item.text) in RecordedKeys.hashes
    private val items by lazy { AzkarData.all().filter(::contains) }
    fun all(): List<Zekr> = items
    fun byIds(ids: Set<Int>): List<Zekr> = items.filter { it.id in ids }
    fun forCategory(category: String): List<Zekr> = AzkarData.forCategory(category, ::contains)
    fun search(query: String): List<Zekr> = AzkarData.search(query).filter(::contains)
    val categories by lazy { CategoryDefaults.builtIn.filter { forCategory(it.id).isNotEmpty() } }
}
