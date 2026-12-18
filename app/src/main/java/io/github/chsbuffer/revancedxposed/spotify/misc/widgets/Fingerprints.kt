package io.github.chsbuffer.revancedxposed.spotify.misc.widgets

import io.github.chsbuffer.revancedxposed.Opcode
import io.github.chsbuffer.revancedxposed.fingerprint

/**
 * Method that masks an `android.permission.BIND_APPWIDGET` check with `and-int/lit8` before
 * returning a boolean.
 *
 * The return type is pinned to `boolean` on purpose: the permission string is also present in
 * `MediaProvider.openFile` (which returns a `ParcelFileDescriptor`), and replacing that method's
 * result with `true` would break widget media loading.
 */
val canBindAppWidgetPermissionFingerprint = fingerprint {
    returns("Z")
    strings("android.permission.BIND_APPWIDGET")
    opcodes(Opcode.AND_INT_LIT8)
}
