package com.example.arioonefactor.ui.components

import android.app.Activity
import android.content.Intent
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions

/** The system grants access only to the selected phone row; no contacts permission or bulk upload. */
@Composable
fun StitchContactPicker(onPicked: (String, String) -> Unit) {
    val context = LocalContext.current
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) result.data?.data?.let { uri ->
            runCatching {
                context.contentResolver.query(uri, arrayOf(Phone.DISPLAY_NAME, Phone.NUMBER), null, null, null)?.use {
                    if (it.moveToFirst()) onPicked(it.getString(0).orEmpty(), it.getString(1).orEmpty())
                }
            }.onFailure { Toast.makeText(context, "خواندن مخاطب ممکن نشد؛ نام و شماره را دستی وارد کنید.", Toast.LENGTH_LONG).show() }
        }
    }
    SowdaOutlinedButton({
        runCatching { picker.launch(Intent(Intent.ACTION_PICK, Phone.CONTENT_URI)) }
            .onFailure { Toast.makeText(context, "برنامهٔ مخاطبین در دسترس نیست.", Toast.LENGTH_LONG).show() }
    }, Modifier.fillMaxWidth()) { Text("انتخاب از مخاطبین تلفن همراه") }
}

@Composable
fun StitchBarcodeButton(onScanned: (String) -> Unit) {
    val context = LocalContext.current
    val scanner = rememberLauncherForActivityResult(ScanContract()) { result ->
        result.contents?.takeIf { it.isNotBlank() }?.let(onScanned)
    }
    SowdaOutlinedButton({
        runCatching { scanner.launch(ScanOptions().setDesiredBarcodeFormats(ScanOptions.ALL_CODE_TYPES)
            .setPrompt("بارکد کالا را داخل کادر بگیرید").setBeepEnabled(false).setOrientationLocked(false)) }
            .onFailure { Toast.makeText(context, "دوربین در دسترس نیست؛ بارکد را دستی وارد کنید.", Toast.LENGTH_LONG).show() }
    }, Modifier.fillMaxWidth()) { Text("بارکدخوان") }
}

fun withProductBarcode(details: String, barcode: String): String =
    details.lines().filterNot { it.startsWith("بارکد: ") }.joinToString("\n").trim().let {
        listOf(it, "بارکد: $barcode").filter(String::isNotBlank).joinToString("\n")
    }
