package com.example.engine

/**
 * Lightweight pre-allocated object pool to eliminate GC pauses during 60 FPS gameplay.
 */
class ObjectPool<T>(
    capacity: Int,
    factory: () -> T
) {
    private val items: ArrayList<T> = ArrayList(capacity)

    init {
        repeat(capacity) {
            items.add(factory())
        }
    }

    fun acquire(): T? {
        return if (items.isNotEmpty()) items.removeAt(items.lastIndex) else null
    }

    fun release(item: T) {
        items.add(item)
    }
}
