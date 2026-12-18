package io.github.chsbuffer.revancedxposed.spotify.misc

import app.revanced.extension.shared.Logger
import app.revanced.extension.spotify.misc.UnlockPremiumPatch
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers
import io.github.chsbuffer.revancedxposed.callMethod
import io.github.chsbuffer.revancedxposed.findField
import io.github.chsbuffer.revancedxposed.findFirstFieldByExactType
import io.github.chsbuffer.revancedxposed.spotify.SpotifyHook
import org.luckypray.dexkit.wrap.DexField
import org.luckypray.dexkit.wrap.DexMethod
import java.lang.reflect.Constructor
import java.lang.reflect.Field

@Suppress("UNCHECKED_CAST")
fun SpotifyHook.UnlockPremium() {
    // Override the attributes map in the getter method's return value.
    // Creates a copy for local callers. This does not control how downstream code uses it.
    safeHook("premium.attributesMap") {
        ::productStateProtoFingerprint.hookMethod {
            after { param ->
                val result = param.result as? Map<String, *> ?: return@after
                param.result = UnlockPremiumPatch.createOverriddenAttributesMap(result)
            }
        }
    }

    // Add the query parameter trackRows to show popular tracks in the artist page.
    safeHook("premium.trackRows") {
        ::buildQueryParametersFingerprint.hookMethod {
            after { param ->
                val result = param.result
                val FIELD = "checkDeviceCapability"
                if (result.toString().contains("${FIELD}=")) {
                    param.result = XposedBridge.invokeOriginalMethod(
                        param.method, param.thisObject, arrayOf(param.args[0], true)
                    )
                }
            }
        }
    }

    // Enable choosing a specific song/artist via Google Assistant.
    safeHook("premium.assistantContext") {
        ::contextFromJsonFingerprint.hookMethod {
            fun removeStationString(field: Field, obj: Any) {
                field.set(obj, UnlockPremiumPatch.removeStationString(field.get(obj) as String))
            }

            after { param ->
                val thiz = param.result ?: return@after
                val clazz = thiz.javaClass
                removeStationString(clazz.findField("uri"), thiz)
                removeStationString(clazz.findField("url"), thiz)
            }
        }
    }

    // Disable forced shuffle when asking for an album/playlist via Google Assistant.
    // Wrapped in runCatching so a class name change doesn't crash the entire hook chain.
    safeHook("premium.playerOptionOverrides") {
        runCatching {
            XposedHelpers.findAndHookMethod(
                "com.spotify.player.model.command.options.AutoValue_PlayerOptionOverrides\$Builder",
                classLoader,
                "build",
                object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        param.thisObject.callMethod("shufflingContext", false)
                    }
                })
        }.onFailure { Logger.printDebug { "PlayerOptionOverrides hook failed: ${it.message}" } }
    }

    // Hook the method which adds context menu items and return before adding if the item is a Premium ad.
    safeHook("premium.contextMenu") {
        val contextMenuViewModelClazz = ::contextMenuViewModelClass.clazz
        XposedBridge.hookAllConstructors(
            contextMenuViewModelClazz, object : XC_MethodHook() {
                val isPremiumUpsell = ::isPremiumUpsellField.field

                override fun beforeHookedMethod(param: MethodHookParam) {
                    val parameterTypes = (param.method as Constructor<*>).parameterTypes
                    Logger.printDebug { "ContextMenuViewModel(${parameterTypes.joinToString(",") { it.name }})" }
                    for (i in 0 until param.args.size) {
                        if (parameterTypes[i].name != "java.util.List") continue
                        val original = param.args[i] as? List<*> ?: continue
                        Logger.printDebug { "List value type: ${original.firstOrNull()?.javaClass}" }
                        val filtered = original.filter { item ->
                            item == null || runCatching {
                                isPremiumUpsell.get(item.callMethod("getViewModel")) != true
                            }.getOrDefault(true)
                        }
                        param.args[i] = filtered
                        Logger.printDebug { "Filtered ${original.size - filtered.size} context menu items." }
                    }
                }
            })
    }

    // Remove ads sections from home.
    // Return a filtered copy without mutating the list received by this hook.
    safeHook("ads.homeSections") {
        ::homeStructureGetSectionsFingerprint.hookMethod {
            after { param ->
                val sections = param.result as? List<*> ?: return@after
                param.result = UnlockPremiumPatch.filterHomeSections(sections)
            }
        }
    }
    // Remove ads sections from browser.
    safeHook("ads.browseSections") {
        ::browseStructureGetSectionsFingerprint.hookMethod {
            after { param ->
                val sections = param.result as? List<*> ?: return@after
                param.result = UnlockPremiumPatch.filterBrowseSections(sections)
            }
        }
    }

    // Remove pendragon (pop up ads) requests and return the errors instead.
    // No network request is made — the error value is extracted from the app's own
    // onErrorReturn handler, so this mimics a natural request failure.
    val replaceFetchRequestSingleWithError = object : XC_MethodHook() {
        val justMethod =
            DexMethod("Lio/reactivex/rxjava3/core/Single;->just(Ljava/lang/Object;)Lio/reactivex/rxjava3/core/Single;").toMethod()

        val onErrorField =
            DexField("Lio/reactivex/rxjava3/internal/operators/single/SingleOnErrorReturn;->b:Lio/reactivex/rxjava3/functions/Function;").toField()

        override fun afterHookedMethod(param: MethodHookParam) {
            val result = param.result ?: return
            if (!result.javaClass.name.endsWith("SingleOnErrorReturn")) return
            val justError = justMethod.invoke(null, onErrorField.get(result))
            param.result = justError
        }
    }

    safeHook("ads.pendragonSingle") {
        ::pendragonJsonFetchMessageRequestFingerprint.hookMethod(replaceFetchRequestSingleWithError)
    }
    safeHook("ads.pendragonList") {
        ::pendragonJsonFetchMessageListRequestFingerprint.hookMethod(replaceFetchRequestSingleWithError)
    }
}
