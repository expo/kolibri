package io.github.expo.kolibri

/**
 * Marks an `external` instance method whose native counterpart should receive its object's
 * [NativeObject.nativePointer] as the first argument, instead of recovering it on the native side
 * with a JNI `env->GetLongField(thiz, ...)` call.
 *
 * The kolibri compiler plugin rewrites each annotated method `foo(args): R` into a thin
 * delegate to a generated `private external fun fooNative(pointer: Long, args): R`, passing the raw
 * pointer address. The public method keeps its original signature, so callers (and other modules)
 * are unaffected; only the native binding target changes - the JNI method registered on the native
 * side is `fooNative`, which reads the pointer straight from its first argument.
 *
 * The enclosing class must expose the pointer via a `nativePointer` field - normally by extending
 * [NativeObject].
 *
 * @property copyAnnotations Whether to copy the method's other annotations to the generated one. By
 * default they stay on the public method only, which is no longer native. Set it for annotations that
 * must be on the native method, like `@FastNative` (`dalvik.annotation.optimization`), which ART
 * ignores anywhere else. Use `@FastNative` only for short methods that neither block nor run arbitrary
 * code: the garbage collector cannot suspend the thread during the call. `@CriticalNative` is not
 * supported, because it requires a static method.
 */
@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.BINARY)
annotation class NativeMethod(val copyAnnotations: Boolean = false)
