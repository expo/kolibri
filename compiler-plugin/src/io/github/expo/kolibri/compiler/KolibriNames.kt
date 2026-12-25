package io.github.expo.kolibri.compiler

import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.FqName

/**
 * The runtime declarations the plugin looks for. Strings are `const val` so templates can use them:
 * beverc inlines a `const val` when it captures a template.
 */
internal object KolibriNames {
  const val NATIVE_METHOD = "io.github.expo.kolibri.NativeMethod"
  const val AS_NATIVE_POINTER = "io.github.expo.kolibri.AsNativePointer"
  const val NATIVE_OBJECT = "io.github.expo.kolibri.NativeObject"

  /** ART's annotation for faster JNI transitions. It only has an effect on the method that is native. */
  const val FAST_NATIVE = "dalvik.annotation.optimization.FastNative"

  /** `nativePointerOf(obj): Long`: a handle argument's pointer, `0` for null. */
  const val NATIVE_POINTER_OF = "io.github.expo.kolibri.nativePointerOf"

  /** `reachabilityFenceOf(obj)`: keeps a handle alive until the native call returns. */
  const val REACHABILITY_FENCE_OF = "io.github.expo.kolibri.reachabilityFenceOf"

  /** The property holding the C++ address, declared or inherited by every `@NativeMethod` class. */
  const val NATIVE_POINTER = "nativePointer"

  val NATIVE_METHOD_CLASS_ID = ClassId.topLevel(FqName(NATIVE_METHOD))
  val AS_NATIVE_POINTER_CLASS_ID = ClassId.topLevel(FqName(AS_NATIVE_POINTER))
  val NATIVE_OBJECT_CLASS_ID = ClassId.topLevel(FqName(NATIVE_OBJECT))
}
