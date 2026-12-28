package io.github.expo.kolibri.compiler

import beverc.Dynamic
import beverc.ParameterSplice
import beverc.ReturnTypeSplice
import beverc.Shape
import beverc.This
import beverc.callFunction
import beverc.callMember
import beverc.fir.ShapeParameter
import beverc.forEachParameter
import beverc.getMember
import beverc.ir.functionRef
import beverc.mapParameters
import beverc.plugin.bevercPlugin
import beverc.shape
import beverc.template
import io.github.expo.kolibri.compiler.KolibriNames.AS_NATIVE_POINTER
import io.github.expo.kolibri.compiler.KolibriNames.AS_NATIVE_POINTER_CLASS_ID
import io.github.expo.kolibri.compiler.KolibriNames.COPY_ANNOTATIONS
import io.github.expo.kolibri.compiler.KolibriNames.MOVE_ANNOTATIONS
import io.github.expo.kolibri.compiler.KolibriNames.NATIVE_METHOD
import io.github.expo.kolibri.compiler.KolibriNames.NATIVE_POINTER
import io.github.expo.kolibri.compiler.KolibriNames.NATIVE_POINTER_OF
import io.github.expo.kolibri.compiler.KolibriNames.REACHABILITY_FENCE_OF
import org.jetbrains.kotlin.GeneratedDeclarationKey
import org.jetbrains.kotlin.fir.declarations.hasAnnotation
import org.jetbrains.kotlin.fir.types.coneType
import org.jetbrains.kotlin.ir.declarations.IrFunction
import org.jetbrains.kotlin.ir.declarations.IrParameterKind
import org.jetbrains.kotlin.ir.expressions.IrGetEnumValue
import org.jetbrains.kotlin.ir.util.deepCopyWithSymbols
import org.jetbrains.kotlin.ir.util.hasAnnotation
import org.jetbrains.kotlin.ir.util.isAnnotation
import org.jetbrains.kotlin.name.FqName

/**
 * The native overload generated next to each `@NativeMethod` function `foo(args): R`:
 * `private external fun foo(pointer: Long, args): R`, with each `@AsNativePointer` handle lowered to
 * its `Long` pointer. It is an *overload* of the original, not a renamed sibling: the two share a name
 * but differ in descriptor, so JNI's name+signature-based `RegisterNatives` binds the `(J…)` overload
 * unambiguously and the C++ side needs no name mangling.
 */
@Shape
private external fun overload(pointer: Long, vararg parameters: ParameterSplice): ReturnTypeSplice

/** Marks the native overloads in FIR and IR. */
object NativeOverloadKey : GeneratedDeclarationKey()

/**
 * The whole `@NativeMethod` / `@AsNativePointer` transform, written with beverc:
 *
 *  - FIR declares the native overload of each `@NativeMethod` function (see [overload]).
 *  - IR rewrites the original, which loses its `external` flag, into a delegate to exactly that overload:
 *    `return foo(nativePointer, args)`, each `@AsNativePointer` argument passed as `nativePointerOf(arg)`
 *    and fenced with `reachabilityFenceOf(arg)` after the call, so the GC cannot free a peer the native
 *    code is still using.
 *  - IR also copies or moves the original's other annotations to the overload, the method that is native,
 *    if `@NativeMethod(nativeAnnotations = ...)` asks for it.
 *
 * The public method's signature is untouched, so consumers in other modules link unchanged. Misuse is
 * reported by `NativePointerCheckers` before IR runs.
 */
val KolibriPlugin = bevercPlugin {
  functionsAnnotatedWith(NATIVE_METHOD) {
    sibling(
      shape = shape(::overload),
      key = NativeOverloadKey,
      returnType = { original.resolvedReturnType },
      parameters = {
        val long = session.builtinTypes.longType.coneType
        original.valueParameterSymbols.map { parameter ->
          val type = if (parameter.hasAnnotation(AS_NATIVE_POINTER_CLASS_ID, session)) long else parameter.resolvedReturnType
          ShapeParameter(parameter.name, type)
        }
      },
    )

    replaceBody {
      // No overload means the function is not a class member: the checker has reported it already.
      val nativeOverload = generatedSibling(NativeOverloadKey) ?: return@replaceBody null
      annotateOverload(original = function, overload = nativeOverload)
      val overload = functionRef(nativeOverload)
      val passesHandles = function.parameters.any {
        it.kind == IrParameterKind.Regular && it.hasAnnotation(AS_NATIVE_POINTER_FQ_NAME)
      }
      if (passesHandles) {
        template { self: This ->
          val result = self.callMember<Dynamic>(
            overload,
            self.getMember<Long>(NATIVE_POINTER),
            mapParameters { p ->
              if (p.hasAnnotation(AS_NATIVE_POINTER)) callFunction<Long>(NATIVE_POINTER_OF, p.value) else p.value
            },
          )
          forEachParameter { p ->
            if (p.hasAnnotation(AS_NATIVE_POINTER)) callFunction<Unit>(REACHABILITY_FENCE_OF, p.value)
          }
          result
        }
      } else {
        template { self: This ->
          self.callMember<Dynamic>(overload, self.getMember<Long>(NATIVE_POINTER), mapParameters { p -> p.value })
        }
      }
    }
  }
}

/** Applies the `NativeAnnotations` of `@NativeMethod` to every annotation but `@NativeMethod` itself. */
private fun annotateOverload(original: IrFunction, overload: IrFunction) {
  val (nativeMethod, others) = original.annotations.partition { it.isAnnotation(NATIVE_METHOD_FQ_NAME) }
  // The only enum argument of `@NativeMethod`; an omitted one is not in the IR and means `EMPTY`.
  val mode = nativeMethod.flatMap { it.arguments }.filterIsInstance<IrGetEnumValue>().singleOrNull()
    ?.symbol?.owner?.name?.asString()

  if (mode == COPY_ANNOTATIONS || mode == MOVE_ANNOTATIONS) {
    overload.annotations += others.map { it.deepCopyWithSymbols(overload) }
  }
  if (mode == MOVE_ANNOTATIONS) original.annotations = nativeMethod
}

private val NATIVE_METHOD_FQ_NAME = FqName(NATIVE_METHOD)
private val AS_NATIVE_POINTER_FQ_NAME = FqName(AS_NATIVE_POINTER)
