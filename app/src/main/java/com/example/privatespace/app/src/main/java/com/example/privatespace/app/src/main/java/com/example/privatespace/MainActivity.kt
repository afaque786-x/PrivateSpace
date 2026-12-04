package com.example.privatespace

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            MaterialTheme {
                PrivateSpaceScreen(
                    onFingerprint = { onFingerprintResult ->
                        val executor = ContextCompat.getMainExecutor(this)

                        val prompt = BiometricPrompt(
                            this,
                            executor,
                            object : BiometricPrompt.AuthenticationCallback() {
                                override fun onAuthenticationSucceeded(
                                    result: BiometricPrompt.AuthenticationResult
                                ) {
                                    onFingerprintResult(true)
                                }

                                override fun onAuthenticationError(
                                    errorCode: Int,
                                    errString: CharSequence
                                ) {
                                    onFingerprintResult(false)
                                }

                                override fun onAuthenticationFailed() {
                                    onFingerprintResult(false)
                                }
                            }
                        )

                        val info = BiometricPrompt.PromptInfo.Builder()
                            .setTitle("Private Space")
                            .setSubtitle("Verify your fingerprint")
                            .setNegativeButtonText("Use PIN")
                            .build()

                        prompt.authenticate(info)
                    }
                )
            }
        }
    }
}

@Composable
fun PrivateSpaceScreen(
    onFingerprint: ((Boolean) -> Unit) -> Unit
) {
    val context = LocalContext.current

    var hasPin by remember {
        mutableStateOf(PinStore.hasPin(context))
    }

    var unlocked by remember { mutableStateOf(false) }
    var pin by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }

    Surface(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .padding(24.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                "Private Space",
                style = MaterialTheme.typography.headlineLarge
            )

            if (!hasPin) {
                Text("Create your private PIN")

                OutlinedTextField(
                    value = pin,
                    onValueChange = { if (it.length <= 12) pin = it },
                    label = { Text("Choose a 4–12 digit PIN") },
                    visualTransformation = PasswordVisualTransformation()
                )

                Button(onClick = {
                    if (pin.length >= 4 && pin.all { it.isDigit() }) {
                        PinStore.savePin(context, pin)
                        pin = ""
                        hasPin = true
                        message = "PIN created successfully"
                    } else {
                        message = "Enter at least 4 digits"
                    }
                }) {
                    Text("Create PIN")
                }
            } else if (!unlocked) {
                Text("Enter your PIN")

                OutlinedTextField(
                    value = pin,
                    onValueChange = { if (it.length <= 12) pin = it },
                    label = { Text("PIN") },
                    visualTransformation = PasswordVisualTransformation()
                )

                Button(onClick = {
                    if (PinStore.verifyPin(context, pin)) {
                        unlocked = true
                        pin = ""
                        note = VaultStore.loadNote(context)
                        message = ""
                    } else {
                        pin = ""
                        message = "Incorrect PIN"
                    }
                }) {
                    Text("Unlock")
                }

                OutlinedButton(onClick = {
                    onFingerprint { success ->
                        if (success) {
                            unlocked = true
                            note = VaultStore.loadNote(context)
                            message = ""
                        } else {
                            message = "Fingerprint not verified"
                        }
                    }
                }) {
                    Text("Use fingerprint")
                }
            } else {
                Text(
                    "Your private notes",
                    style = MaterialTheme.typography.titleLarge
                )

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Write a private note") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                )

                Button(onClick = {
                    VaultStore.saveNote(context, note)
                    message = "Note saved securely"
                }) {
                    Text("Save note")
                }

                OutlinedButton(onClick = {
                    unlocked = false
                    note = ""
                }) {
                    Text("Lock Private Space")
                }
            }

            if (message.isNotEmpty()) {
                Text(message)
            }
        }
    }
}
