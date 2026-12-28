package io.github.expo.kolibri

/**
 * What happens to the other annotations of a [NativeMethod] function: the compiler plugin turns the
 * function into a delegate, and the method that is native is the one it generates. [NativeMethod] itself
 * always stays on the annotated function only.
 */
enum class NativeAnnotations {
  /** The generated method has no annotations; they all stay on the annotated function. */
  EMPTY,

  /** The annotations are on both methods. */
  COPY,

  /**
   * The annotations are on the generated method only. The compiled public method loses them, so use
   * [COPY] for those that its callers, or tools that inspect it, need to see.
   */
  MOVE,
}
