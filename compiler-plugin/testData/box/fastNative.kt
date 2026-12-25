// FIR_IDENTICAL
// DUMP_IR

// FILE: FastNative.kt
package dalvik.annotation.optimization

// Android's annotation has CLASS retention; Kotlin's default, RUNTIME, lets the test read it back.
annotation class FastNative

// FILE: fastNative.kt
package io.github.expo.kolibri

import dalvik.annotation.optimization.FastNative

annotation class NativeMethod

annotation class Other

class Handle(@JvmField val nativePointer: Long) {
    @NativeMethod @FastNative external fun isNumber(): Boolean
    @NativeMethod @Other external fun isString(): Boolean

    // Only the annotated one of two overloads is fast.
    @NativeMethod @FastNative external fun get(a: Int): Int
    @NativeMethod external fun get(a: Int, b: Int): Int
}

fun box(): String {
    val cls = Handle::class.javaObjectType
    val long = Long::class.javaPrimitiveType
    val int = Int::class.javaPrimitiveType
    val fast = FastNative::class.javaObjectType

    // The generated overload is the native method, so ART looks for the annotation there.
    if (!cls.getDeclaredMethod("isNumber", long)!!.isAnnotationPresent(fast)) return "Fail: isNumber(Long) is not fast"
    if (!cls.getDeclaredMethod("get", long, int)!!.isAnnotationPresent(fast)) return "Fail: get(Long, Int) is not fast"

    if (cls.getDeclaredMethod("get", long, int, int)!!.isAnnotationPresent(fast)) return "Fail: get(Long, Int, Int) is fast"

    // No other annotation is copied.
    if (cls.getDeclaredMethod("isString", long)!!.annotations.isNotEmpty()) return "Fail: isString(Long) has annotations"

    return "OK"
}
