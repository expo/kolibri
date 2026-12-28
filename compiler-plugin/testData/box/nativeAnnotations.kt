// FIR_IDENTICAL
// No DUMP_IR: how a dump prints enums depends on the Kotlin version, and box() checks every annotation.

package io.github.expo.kolibri

enum class NativeAnnotations { EMPTY, COPY, MOVE }

annotation class NativeMethod(val nativeAnnotations: NativeAnnotations = NativeAnnotations.EMPTY)

// Kotlin's default retention, RUNTIME, lets the test read them back.
annotation class Fast

annotation class Tag(val name: String, val sizes: IntArray)

class Handle(@JvmField val nativePointer: Long) {
    @NativeMethod @Fast external fun default(): Boolean
    @NativeMethod(NativeAnnotations.EMPTY) @Fast external fun empty(): Boolean
    @NativeMethod(nativeAnnotations = NativeAnnotations.COPY) @Fast @Tag("n", [1, 2]) external fun copy(): Boolean
    @Fast @Tag("n", [1, 2]) @NativeMethod(nativeAnnotations = NativeAnnotations.MOVE) external fun move(): Boolean

    // Only one of two overloads asks for the copy.
    @NativeMethod(NativeAnnotations.COPY) @Fast external fun get(a: Int): Int
    @NativeMethod @Fast external fun get(a: Int, b: Int): Int
}

fun box(): String {
    val cls = Handle::class.javaObjectType
    val long = Long::class.javaPrimitiveType
    val int = Int::class.javaPrimitiveType

    fun check(name: String, vararg parameters: Class<*>?, expected: String): String? {
        val actual = cls.getDeclaredMethod(name, *parameters)!!.annotations.map {
            if (it is Tag) "Tag(${it.name}, ${it.sizes.toList()})" else it.annotationClass.simpleName!!
        }.sorted().joinToString()
        return if (actual == expected) null else "Fail: $name/${parameters.size} has [$actual], not [$expected]"
    }

    // The original, then its native overload.
    return check("default", expected = "Fast, NativeMethod")
        ?: check("default", long, expected = "")
        ?: check("empty", expected = "Fast, NativeMethod")
        ?: check("empty", long, expected = "")
        ?: check("copy", expected = "Fast, NativeMethod, Tag(n, [1, 2])")
        ?: check("copy", long, expected = "Fast, Tag(n, [1, 2])")
        ?: check("move", expected = "NativeMethod")
        ?: check("move", long, expected = "Fast, Tag(n, [1, 2])")
        ?: check("get", long, int, expected = "Fast")
        ?: check("get", long, int, int, expected = "")
        ?: "OK"
}
