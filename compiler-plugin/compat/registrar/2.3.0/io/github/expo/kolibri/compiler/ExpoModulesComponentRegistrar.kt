package io.github.expo.kolibri.compiler

import io.github.expo.kolibri.compiler.fir.ExpoModulesFirRegistrar
import org.jetbrains.kotlin.compiler.plugin.CompilerPluginRegistrar
import org.jetbrains.kotlin.config.CompilerConfiguration
import org.jetbrains.kotlin.fir.extensions.FirExtensionRegistrarAdapter

/**
 * Entry point of the Kolibri Kotlin compiler plugin (Kotlin 2.3.0+: [CompilerPluginRegistrar]
 * requires every registrar to declare its `pluginId`).
 *
 * It wires [KolibriPlugin] (the beverc FIR declaration generation and IR body generation that
 * implement the @NativeMethod / @AsNativePointer transform) and the FIR checkers that report misuse.
 */
class ExpoModulesComponentRegistrar : CompilerPluginRegistrar() {
  override val pluginId: String
    get() = BuildConfig.KOTLIN_PLUGIN_ID

  override val supportsK2: Boolean
    get() = true

  override fun ExtensionStorage.registerExtensions(configuration: CompilerConfiguration) {
    KolibriPlugin.registerExtensions(this)
    FirExtensionRegistrarAdapter.registerExtension(ExpoModulesFirRegistrar())
  }
}
