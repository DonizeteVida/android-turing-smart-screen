package com.turing.smart.screen

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat
import androidx.core.content.getSystemService
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.turing.smart.screen.ui.theme.TuringSmartScreenTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

class MainActivity : ComponentActivity() {
    private val refresh = MutableStateFlow(0)

    private val detachReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            refresh.update { it + 1 }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        TuringSmartScreen.init()

        ContextCompat.registerReceiver(
            this,
            detachReceiver,
            IntentFilter(UsbManager.ACTION_USB_DEVICE_DETACHED),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )

        setContent {
            TuringSmartScreenTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    val scope = rememberCoroutineScope()

                    val refresh by refresh.collectAsStateWithLifecycle()
                    val usbManager = getSystemService<UsbManager>()!!
                    val devices = remember(refresh) {
                        usbManager.deviceList.values.toList()
                    }

                    LazyColumn(
                        Modifier.padding(innerPadding),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(8.dp)
                    ) {
                        item {
                            Text(TuringSmartScreen.helloWorld())
                        }

                        item {
                            Text("Refresh count: $refresh")
                        }
                        items(devices) { device ->
                            Card {
                                Text("${device.manufacturerName} ${device.productName}")
                                Button(onClick = {
                                    scope.launch {
                                        val grantedDevice = usbManager
                                            .requestPermission(device) ?: return@launch
                                        val conn = usbManager.openDevice(grantedDevice)
                                        val fd = conn.fileDescriptor
                                        TuringSmartScreen.debug(fd)
                                    }
                                }) {
                                    Text("Request permission for ${device.deviceName}")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        refresh.update { it + 1 }
    }

    context(context: Context)
    private suspend fun UsbManager.requestPermission(
        usbDevice: UsbDevice
    ) = suspendCancellableCoroutine { cont ->
        val id = System.currentTimeMillis().toInt()
        val action = "com.doni.action.USB.$id"
        val filter = IntentFilter(action)
        val i = Intent(action).setPackage(packageName)
        val pi = PendingIntent.getBroadcast(context, id, i, PendingIntent.FLAG_MUTABLE)

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                val device = IntentCompat.getParcelableExtra(
                    intent,
                    UsbManager.EXTRA_DEVICE,
                    UsbDevice::class.java
                )
                val granted = intent.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED, false)

                println("Device $device is ${"not".takeUnless { granted } ?: ""} granted")

                unregisterReceiver(this)
                cont.resume(device.takeIf { granted })
            }
        }

        ContextCompat.registerReceiver(
            context,
            receiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        requestPermission(usbDevice, pi)
    }
}
