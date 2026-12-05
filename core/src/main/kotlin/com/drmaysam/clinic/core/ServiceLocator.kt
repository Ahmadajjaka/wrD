package com.drmaysam.clinic.core

import java.util.concurrent.ConcurrentHashMap

object ServiceLocator {
    private val instances = ConcurrentHashMap<Class<*>, Any>()

    fun <T : Any> register(clazz: Class<T>, instance: T) {
        instances[clazz] = instance
    }

    inline fun <reified T : Any> register(instance: T) {
        register(T::class.java, instance)
    }

    @Suppress("UNCHECKED_CAST")
    fun <T : Any> get(clazz: Class<T>): T {
        return instances[clazz] as? T
            ?: error("Dependency not registered in ServiceLocator: ${clazz.name}")
    }

    inline fun <reified T : Any> get(): T = get(T::class.java)

    fun clear() {
        instances.clear()
    }
}
