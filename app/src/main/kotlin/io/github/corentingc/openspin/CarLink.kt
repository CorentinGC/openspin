// SPDX-License-Identifier: GPL-3.0-only
package io.github.corentingc.openspin

import android.hardware.usb.UsbAccessory
import android.hardware.usb.UsbManager
import java.io.Closeable
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream

/** An open byte pipe to a car, real or fake. */
class CarLink(
    val name: String,
    val input: InputStream,
    val output: OutputStream,
    private val onClose: () -> Unit,
) : Closeable {
    override fun close() = onClose()

    companion object {
        fun overUsb(usb: UsbManager, accessory: UsbAccessory): CarLink {
            val descriptor = usb.openAccessory(accessory) ?: throw IOException("Android could not open the USB accessory")
            return CarLink(
                name = describe(accessory),
                input = FileInputStream(descriptor.fileDescriptor),
                output = FileOutputStream(descriptor.fileDescriptor),
                onClose = descriptor::close,
            )
        }

        /** Every identity string except the serial number, which identifies one car. */
        private fun describe(accessory: UsbAccessory): String =
            listOf(accessory.manufacturer, accessory.model, accessory.description, accessory.version, accessory.uri)
                .joinToString(" | ") { it.orEmpty() }
    }
}
