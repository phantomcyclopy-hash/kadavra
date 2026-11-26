package com.kadrava.audio

/** `com.sun.management.ThreadMXBean.getThreadAllocatedBytes`, by reflection (absent from android.jar, present on the JVM). */
internal class AllocationCounter(private val bean: Any, private val get: java.lang.reflect.Method) {
    fun bytes(threadId: Long): Long = get.invoke(bean, threadId) as Long

    companion object {
        fun open(): AllocationCounter? = try {
            val bean = Class.forName("java.lang.management.ManagementFactory").getMethod("getThreadMXBean").invoke(null)
            val api = Class.forName("com.sun.management.ThreadMXBean")
            if (!api.isInstance(bean) || api.getMethod("isThreadAllocatedMemorySupported").invoke(bean) != true) null
            else {
                api.getMethod("setThreadAllocatedMemoryEnabled", java.lang.Boolean.TYPE).invoke(bean, true)
                AllocationCounter(bean, api.getMethod("getThreadAllocatedBytes", java.lang.Long.TYPE))
            }
        } catch (_: ReflectiveOperationException) { null } catch (_: LinkageError) { null }
    }
}
