package com.luciad.imageio.webp

import java.lang.ref.PhantomReference
import java.lang.ref.ReferenceQueue
import java.util.concurrent.ConcurrentHashMap

internal class Java8Cleaner {

    private val queue = ReferenceQueue<Any>()

    private val references =
        ConcurrentHashMap.newKeySet<CleanableReference>()

    init {
        Thread({
            while (true) {
                try {
                    val reference = queue.remove() as CleanableReference

                    references.remove(reference)
                    reference.clean()
                } catch (exception: InterruptedException) {
                    // Continue processing.
                } catch (throwable: Throwable) {
                    throwable.printStackTrace()
                }
            }
        }, "WebP-Cleaner").apply {
            isDaemon = true
            start()
        }
    }

    fun register(referent: Any, action: Runnable) {
        references.add(
            CleanableReference(referent, queue, action),
        )
    }

    private class CleanableReference(
        referent: Any,
        queue: ReferenceQueue<Any>,
        action: Runnable,
    ) : PhantomReference<Any>(referent, queue) {

        private var cleanupAction: Runnable? = action

        @Synchronized
        fun clean() {
            val action = cleanupAction ?: return
            cleanupAction = null

            try {
                action.run()
            } finally {
                clear()
            }
        }
    }
}
