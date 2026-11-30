package com.example.data.usb

import android.content.Context
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbManager
import com.example.data.model.AppleUsbMode
import com.example.data.model.ConnectedUsbDevice

class UsbDeviceScanner(private val context: Context) {

    companion object {
        const val APPLE_VENDOR_ID = 0x05AC
        const val APPLE_DFU_PID = 0x1227
        const val APPLE_RECOVERY_PID = 0x1281
    }

    fun scanConnectedDevices(): List<ConnectedUsbDevice> {
        val usbManager = context.getSystemService(Context.USB_SERVICE) as? UsbManager
            ?: return emptyList()

        val rawDevices = try {
            usbManager.deviceList?.values?.toList().orEmpty()
        } catch (_: SecurityException) {
            emptyList()
        }

        return rawDevices.map { device ->
            mapDevice(device, usbManager)
        }.sortedByDescending { it.isApple }
    }

    private fun mapDevice(device: UsbDevice, usbManager: UsbManager): ConnectedUsbDevice {
        val isApple = device.vendorId == APPLE_VENDOR_ID
        val mode = when {
            !isApple -> AppleUsbMode.NON_APPLE
            device.productId == APPLE_DFU_PID -> AppleUsbMode.DFU
            device.productId == APPLE_RECOVERY_PID -> AppleUsbMode.RECOVERY
            device.productId in 0x1290..0x12AF -> AppleUsbMode.NORMAL
            else -> AppleUsbMode.APPLE_OTHER
        }

        val product = try {
            device.productName?.takeIf { it.isNotBlank() }
        } catch (_: SecurityException) {
            null
        } ?: if (isApple) "Apple iPhone / iOS Device" else "USB Peripheral"

        val manufacturer = try {
            device.manufacturerName?.takeIf { it.isNotBlank() }
        } catch (_: SecurityException) {
            null
        } ?: if (isApple) "Apple Inc." else "Unknown Vendor"

        val permission = try {
            usbManager.hasPermission(device)
        } catch (_: SecurityException) {
            false
        }

        return ConnectedUsbDevice(
            deviceName = device.deviceName,
            productName = product,
            manufacturerName = manufacturer,
            vendorId = device.vendorId,
            productId = device.productId,
            isApple = isApple,
            mode = mode,
            hasPermission = permission
        )
    }
}
