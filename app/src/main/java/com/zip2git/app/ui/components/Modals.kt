package com.zip2git.app.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zip2git.app.ui.screens.MinimalSwitchRow
import com.zip2git.app.ui.theme.*

@Composable
fun TokenGuideDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceWhite,
        title = { Text("GitHub Token (PAT) তৈরির নিয়ম", style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("১. GitHub-এ লগইন করে Settings → Developer settings-এ যান।", fontSize = 13.sp)
                Text("২. Personal access tokens → Tokens (classic)-এ গিয়ে Generate new token চাপুন।", fontSize = 13.sp)
                Text("৩. repo পারমিশনে টিক দিয়ে Generate token ক্লিক করুন।", fontSize = 13.sp)
                Text("৪. ghp_... টোকেনটি কপি করে এই অ্যাপের সেটিংসে একবার সেভ করে রাখুন।", fontSize = 13.sp)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("বুঝেছি", color = AccentBlue) }
        }
    )
}

@Composable
fun NewRepoDialog(
    onDismiss: () -> Unit,
    onCreate: (name: String, desc: String, isPrivate: Boolean) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("Uploaded via Zip2Git") }
    var isPublic by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceWhite,
        title = { Text("নতুন GitHub রিপোজিটরি", style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("রিপোজিটরির নাম", fontSize = 12.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text("বিবরণ", fontSize = 12.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                MinimalSwitchRow(
                    title = "Public রিপোজিটরি",
                    subtitle = "jsDelivr CDN-এর জন্য Public রাখুন",
                    checked = isPublic,
                    onCheckedChange = { isPublic = it }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(name, desc, !isPublic) },
                colors = ButtonDefaults.buttonColors(containerColor = AccentBlue)
            ) {
                Text("তৈরি করুন", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("বাতিল", color = InkMuted) }
        }
    )
}
