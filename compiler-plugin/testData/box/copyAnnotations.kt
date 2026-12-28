// FIR_IDENTICAL
// DUMP_IR

package io.github.expo.kolibri

annotation class NativeMethod(val copyAnnotations: Boolean = false)

// Kotlin's default retention, RUNTIME, lets the test read them back.
annotation class Fast

annotation class Tag(val name: String, val sizes: IntArray)

const val COPY = true

class Handle(@JvmField val nativePointer: Long) {
    @NativeMethod(copyAnnotations = true) @Fast @Tag("n", [1, 2]) external fun copied(): Boolean
    @Fast @NativeMethod(COPY) external fun copiedByConstant(): Boolean
    @NativeMethod @Fast external fun notCopied(): Boolean
    @NativeMethod(copyAnnotations = false) @Fast external fun notCopiedExplicitly(): Boolean

    // Only one of two overloads asks for the copy.
    @NativeMethod(copyAnnotations = true) @Fast external fun get(a: Int): Int
    @NativeMethod @Fast external fun get(a: Int, b: Int): Int
}

fun box(): String {
    val cls = Handle::class.javaObjectType
    val long = Long::class.javaPrimitiveType
    val int = Int::class.javaPrimitiveType

    fun annotationsOf(name: String, vararg parameters: Class<*>?): Set<String?> =
        cls.getDeclaredMethod(name, *parameters)!!.annotations.map { it.annotationClass.simpleName }.toSet()

    // Every annotation is copied, except @NativeMethod.
    if (annotationsOf("copied", long) != setOf("Fast", "Tag")) return "Fail: copied(Long) has ${annotationsOf("copied", long)}"
    val tag = cls.getDeclaredMethod("copied", long)!!.annotations.filterIsInstance<Tag>().single()
    if (tag.name != "n" || !tag.sizes.contentEquals(intArrayOf(1, 2))) return "Fail: copied(Long) has $tag"

    if (annotationsOf("copiedByConstant", long) != setOf("Fast")) return "Fail: copiedByConstant(Long)"
    if (annotationsOf("get", long, int) != setOf("Fast")) return "Fail: get(Long, Int)"

    // The original keeps its annotations.
    if (annotationsOf("copied") != setOf("NativeMethod", "Fast", "Tag")) return "Fail: copied() has ${annotationsOf("copied")}"

    if (annotationsOf("notCopied", long).isNotEmpty()) return "Fail: notCopied(Long)"
    if (annotationsOf("notCopiedExplicitly", long).isNotEmpty()) return "Fail: notCopiedExplicitly(Long)"
    if (annotationsOf("get", long, int, int).isNotEmpty()) return "Fail: get(Long, Int, Int)"

    return "OK"
}
