package com.msgguard.listener

/** LRU set of message hashes, so re-posted/updated notifications warn only once. */
class SeenCache(private val capacity: Int = 200) {
    private val entries = object : LinkedHashMap<String, Unit>(capacity, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Unit>?): Boolean =
            size > capacity
    }

    /** Records [hash]; returns true the first time it is seen (within the last [capacity]). */
    @Synchronized
    fun markSeen(hash: String): Boolean = entries.put(hash, Unit) == null

    @Synchronized
    fun size(): Int = entries.size
}
