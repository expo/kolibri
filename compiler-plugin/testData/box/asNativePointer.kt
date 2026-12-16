// FIR_IDENTICAL
// DUMP_IR

package io.github.expo.kolibri

import java.lang.reflect.Modifier

annotation class NativeMethod
annotation class AsNativePointer

// Mirrors the runtime: the pointer is a volatile @JvmField, and the two helpers the delegate calls
// for each @AsNativePointer argument are public top-level functions of this package.
abstract class NativeObject(pointer: Long) {
    @Volatile
    @JvmField
    var nativePointer: Long = pointer
}

fun nativePointerOf(obj: NativeObject?): Long = obj?.nativePointer ?: 0L

fun reachabilityFenceOf(obj: NativeObject?) {}

class Peer(pointer: Long) : NativeObject(pointer)

class Handle(pointer: Long) : NativeObject(pointer) {
    // A handle argument crosses as its pointer and is fenced after the call.
    @NativeMethod external fun consume(@AsNativePointer peer: Peer?): Boolean

    // Handles mixed with plain arguments: only the handles are lowered and fenced, in order.
    @NativeMethod external fun link(@AsNativePointer first: Peer, count: Int, @AsNativePointer second: Peer?): Long

    // A Unit result still goes through the temporary the fences need.
    @NativeMethod external fun release(@AsNativePointer peer: Peer)
}

// Every `getDeclaredMethod` result gets an explicit `!!` and classes are looked up with
// `javaObjectType`, so the IR dump is the same for every supported Kotlin (see nativePointer.kt).
fun box(): String {
    val cls = Handle::class.javaObjectType
    val long = Long::class.javaPrimitiveType
    val int = Int::class.javaPrimitiveType
    val peer = Peer::class.javaObjectType

    // Handles are lowered to `long` in the native overload; the originals keep their signatures.
    val consume = cls.getDeclaredMethod("consume", long, long)!!
    if (!Modifier.isNative(consume.modifiers)) return "Fail: consume(Long, Long) is not native"
    if (Modifier.isNative(cls.getDeclaredMethod("consume", peer)!!.modifiers)) return "Fail: consume(Peer) is still native"

    val link = cls.getDeclaredMethod("link", long, long, int, long)!!
    if (!Modifier.isNative(link.modifiers)) return "Fail: link(Long, Long, Int, Long) is not native"
    if (link.returnType != Long::class.javaPrimitiveType) return "Fail: link(Long, Long, Int, Long) has wrong return type"

    val release = cls.getDeclaredMethod("release", long, long)!!
    if (!Modifier.isNative(release.modifiers)) return "Fail: release(Long, Long) is not native"

    // The delegate runs (null handle included) up to the native call, which has no implementation here.
    try {
        Handle(1L).consume(null)
        return "Fail: consume(null) did not reach the native overload"
    } catch (e: UnsatisfiedLinkError) {
        if (e.message?.contains("consume") != true) return "Fail: unexpected link error ${e.message}"
    }

    return "OK"
}
