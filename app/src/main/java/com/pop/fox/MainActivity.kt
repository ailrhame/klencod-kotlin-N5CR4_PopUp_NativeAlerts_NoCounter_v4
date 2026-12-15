package com.pop.fox

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.util.Base64
import android.view.Gravity
import android.view.View
import android.widget.*
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets

@Suppress("DEPRECATION")
class MainActivity : Activity() {

    private val pagesBaseUrl =
        "https://ailrhame.github.io/klencod-kotlin-N5CR4_PopUp_NativeAlerts_NoCounter_v4/"

    private val imagePickerRequest = 4102

    private var selectedImageData = ""
    private var generatedLink = ""

    private lateinit var imagePreview: ImageView
    private lateinit var imageStatus: TextView
    private lateinit var removeImageButton: Button
    private lateinit var linkView: TextView
    private lateinit var copyButton: Button
    private lateinit var shareButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildUI()
    }

    private fun buildUI() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(42, 54, 42, 36)
        }

        val scroll = ScrollView(this)
        scroll.addView(root)
        setContentView(scroll)

        root.addView(
            TextView(this).apply {
                text = "POP-UP  @N5CR4"
                textSize = 25f
                gravity = Gravity.CENTER
                setPadding(0, 0, 0, 24)
            }
        )

        fun field(
            hintText: String,
            inputType: Int,
            lines: Int = 1
        ): EditText {
            return EditText(this).apply {
                hint = hintText
                this.inputType = inputType
                minLines = lines
                if (lines > 1) gravity = Gravity.TOP
            }
        }

        fun label(value: String) {
            root.addView(
                TextView(this).apply {
                    text = value
                    textSize = 14f
                    setPadding(0, 14, 0, 2)
                }
            )
        }

        val name = field(
            "اسم الرابط (مثلاً N5CR4)",
            android.text.InputType.TYPE_CLASS_TEXT
        )

        val target = field(
            "رابط اختياري بعد انتهاء التنبيهات",
            android.text.InputType.TYPE_CLASS_TEXT or
                android.text.InputType.TYPE_TEXT_VARIATION_URI
        )

        val count = field(
            "عدد التنبيهات (1 إلى 30)",
            android.text.InputType.TYPE_CLASS_NUMBER
        ).apply {
            setText("8")
        }

        val mode = Spinner(this).apply {
            adapter = ArrayAdapter(
                this@MainActivity,
                android.R.layout.simple_spinner_dropdown_item,
                listOf(
                    "هجين: رسائل مختلفة ثم تكرار رسالة",
                    "رسالة واحدة مكررة فقط"
                )
            )
        }

        val unique = field(
            "الرسائل المختلفة — كل رسالة في سطر",
            android.text.InputType.TYPE_CLASS_TEXT or
                android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE,
            4
        ).apply {
            setText(
                "ماذا يحدث هنا؟\n" +
                    "تنبيه!\n" +
                    "هل أنت متأكد؟\n" +
                    "انتظر قليلاً..."
            )
        }

        val repeat = field(
            "الرسالة التي تتكرر",
            android.text.InputType.TYPE_CLASS_TEXT or
                android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE,
            2
        ).apply {
            setText("😂 لن تنتهي بهذه السرعة!")
        }

        val pause = Spinner(this).apply {
            adapter = ArrayAdapter(
                this@MainActivity,
                android.R.layout.simple_spinner_dropdown_item,
                listOf(
                    "0 ثانية",
                    "1 ثانية",
                    "2 ثانية",
                    "3 ثوانٍ",
                    "4 ثوانٍ",
                    "5 ثوانٍ"
                )
            )
            setSelection(2)
        }

        label("اسم الرابط")
        root.addView(name)

        label("رابط اختياري بعد انتهاء التنبيهات")
        root.addView(target)

        label("صورة اختيارية من معرض الهاتف")

        val chooseImageButton = Button(this).apply {
            text = "اختيار صورة من الهاتف"
            setOnClickListener {
                openImagePicker()
            }
        }
        root.addView(chooseImageButton)

        imagePreview = ImageView(this).apply {
            visibility = View.GONE
            adjustViewBounds = true
            scaleType = ImageView.ScaleType.FIT_CENTER
            maxHeight = 650
            setPadding(0, 12, 0, 12)
        }
        root.addView(imagePreview)

        imageStatus = TextView(this).apply {
            text = "لم يتم اختيار صورة"
            textSize = 12f
            setPadding(0, 4, 0, 4)
        }
        root.addView(imageStatus)

        removeImageButton = Button(this).apply {
            text = "إزالة الصورة"
            visibility = View.GONE
            setOnClickListener {
                clearSelectedImage()
            }
        }
        root.addView(removeImageButton)

        label("عدد التنبيهات")
        root.addView(count)

        label("نظام الرسائل")
        root.addView(mode)

        label("الرسائل الفريدة")
        root.addView(unique)

        label("الرسالة المتكررة")
        root.addView(repeat)

        label("مدة الانتظار بين النوافذ")
        root.addView(pause)

        root.addView(
            TextView(this).apply {
                text = "ملاحظة: عند فتح الرابط تظهر تنبيهات المتصفح الأصلية بالتتابع. " +
                    "يظهر نص الرسالة دون ترقيم. يمكن إيقاف التسلسل بإغلاق الصفحة. " +
                    "قد تتطلب بعض المتصفحات الضغط على زر البدء للسماح بعرض التنبيهات."
                textSize = 12f
                setPadding(0, 18, 0, 12)
            }
        )

        val generateButton = Button(this).apply {
            text = "إنشاء رابط التنبيهات"
        }
        root.addView(generateButton)

        label("رابط المشاركة")

        linkView = TextView(this).apply {
            setTextIsSelectable(true)
            textSize = 12f
        }
        root.addView(linkView)

        copyButton = Button(this).apply {
            text = "نسخ الرابط"
            visibility = View.GONE
        }
        root.addView(copyButton)

        shareButton = Button(this).apply {
            text = "مشاركة الرابط"
            visibility = View.GONE
        }
        root.addView(shareButton)

        generateButton.setOnClickListener {
            generateLink(
                name = name,
                target = target,
                count = count,
                mode = mode,
                unique = unique,
                repeat = repeat,
                pause = pause
            )
        }

        copyButton.setOnClickListener {
            if (generatedLink.isNotBlank()) {
                copy(generatedLink)
                toast("تم نسخ الرابط")
            }
        }

        shareButton.setOnClickListener {
            if (generatedLink.isNotBlank()) {
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, generatedLink)
                }
                startActivity(Intent.createChooser(intent, "مشاركة الرابط"))
            }
        }
    }

    private fun openImagePicker() {
        try {
            val intent = Intent(Intent.ACTION_GET_CONTENT).apply {
                type = "image/*"
                addCategory(Intent.CATEGORY_OPENABLE)
            }
            startActivityForResult(
                Intent.createChooser(intent, "اختر صورة"),
                imagePickerRequest
            )
        } catch (error: Exception) {
            toast("تعذر فتح معرض الصور")
        }
    }

    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode != imagePickerRequest || resultCode != RESULT_OK) {
            return
        }

        val uri: Uri = data?.data ?: run {
            toast("لم يتم اختيار صورة")
            return
        }

        try {
            val compressedData = imageUriToDataUri(uri)

            if (compressedData.isBlank()) {
                toast("تعذر قراءة الصورة")
                return
            }

            selectedImageData = compressedData

            val previewBitmap = decodePreview(uri)
            if (previewBitmap != null) {
                imagePreview.setImageBitmap(previewBitmap)
                imagePreview.visibility = View.VISIBLE
            }

            imageStatus.text = "تم اختيار الصورة بنجاح"
            removeImageButton.visibility = View.VISIBLE
            toast("تم اختيار الصورة")
        } catch (error: Exception) {
            clearSelectedImage()
            toast("تعذر معالجة الصورة")
        }
    }

    private fun decodePreview(uri: Uri): Bitmap? {
        return contentResolver.openInputStream(uri)?.use { input ->
            BitmapFactory.decodeStream(input)
        }
    }

    private fun imageUriToDataUri(uri: Uri): String {
        val bounds = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }

        contentResolver.openInputStream(uri)?.use { input ->
            BitmapFactory.decodeStream(input, null, bounds)
        } ?: return ""

        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            return ""
        }

        val options = BitmapFactory.Options().apply {
            inSampleSize = calculateSampleSize(
                bounds.outWidth,
                bounds.outHeight,
                1200,
                1200
            )
            inJustDecodeBounds = false
            inPreferredConfig = Bitmap.Config.RGB_565
        }

        var bitmap = contentResolver.openInputStream(uri)?.use { input ->
            BitmapFactory.decodeStream(input, null, options)
        } ?: return ""

        try {
            val maxDimension = 1200
            val largestSide = maxOf(bitmap.width, bitmap.height)

            if (largestSide > maxDimension) {
                val ratio = maxDimension.toFloat() / largestSide.toFloat()
                val resized = Bitmap.createScaledBitmap(
                    bitmap,
                    (bitmap.width * ratio).toInt().coerceAtLeast(1),
                    (bitmap.height * ratio).toInt().coerceAtLeast(1),
                    true
                )
                if (resized !== bitmap) {
                    bitmap.recycle()
                    bitmap = resized
                }
            }

            var quality = 78
            var outputBytes: ByteArray

            while (true) {
                val stream = ByteArrayOutputStream()
                val success = bitmap.compress(
                    Bitmap.CompressFormat.JPEG,
                    quality,
                    stream
                )

                if (!success) {
                    return ""
                }

                outputBytes = stream.toByteArray()

                if (outputBytes.size <= 250 * 1024) {
                    break
                }

                if (quality > 48) {
                    quality -= 10
                } else {
                    val newWidth = (bitmap.width * 0.8f).toInt().coerceAtLeast(1)
                    val newHeight = (bitmap.height * 0.8f).toInt().coerceAtLeast(1)

                    if (newWidth < 200 || newHeight < 200) {
                        break
                    }

                    val resized = Bitmap.createScaledBitmap(
                        bitmap,
                        newWidth,
                        newHeight,
                        true
                    )

                    if (resized !== bitmap) {
                        bitmap.recycle()
                        bitmap = resized
                    }

                    quality = 65
                }
            }

            val encoded = Base64.encodeToString(
                outputBytes,
                Base64.NO_WRAP
            )

            return "data:image/jpeg;base64,$encoded"
        } finally {
            if (!bitmap.isRecycled) {
                bitmap.recycle()
            }
        }
    }

    private fun calculateSampleSize(
        width: Int,
        height: Int,
        requestedWidth: Int,
        requestedHeight: Int
    ): Int {
        var sampleSize = 1

        if (height > requestedHeight || width > requestedWidth) {
            var halfHeight = height / 2
            var halfWidth = width / 2

            while (
                halfHeight / sampleSize >= requestedHeight &&
                halfWidth / sampleSize >= requestedWidth
            ) {
                sampleSize *= 2
            }
        }

        return sampleSize.coerceAtLeast(1)
    }

    private fun clearSelectedImage() {
        selectedImageData = ""
        imagePreview.setImageDrawable(null)
        imagePreview.visibility = View.GONE
        imageStatus.text = "لم يتم اختيار صورة"
        removeImageButton.visibility = View.GONE
        toast("تمت إزالة الصورة")
    }

    private fun generateLink(
        name: EditText,
        target: EditText,
        count: EditText,
        mode: Spinner,
        unique: EditText,
        repeat: EditText,
        pause: Spinner
    ) {
        val total = count.text.toString().toIntOrNull() ?: 0

        if (total !in 1..30) {
            toast("اختر عدداً بين 1 و30")
            return
        }

        val destination = normalizeUrl(target.text.toString())

        if (target.text.toString().isNotBlank() && destination.isEmpty()) {
            toast("أدخل رابط وجهة صحيحاً أو اترك الخانة فارغة")
            return
        }

        val uniqueLines = unique.text.toString()
            .lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        val repeatedMessage = repeat.text.toString().trim()

        if (repeatedMessage.isEmpty() && uniqueLines.isEmpty()) {
            toast("أدخل رسالة واحدة على الأقل")
            return
        }

        val messages = if (mode.selectedItemPosition == 1) {
            JSONArray()
        } else {
            JSONArray(uniqueLines)
        }

        val finalRepeat = if (repeatedMessage.isNotEmpty()) {
            repeatedMessage
        } else {
            uniqueLines.last()
        }

        val payload = JSONObject()
            .put(
                "name",
                name.text.toString().trim().ifEmpty { "Pop-up" }
            )
            .put("messages", messages)
            .put("repeat", finalRepeat)
            .put("count", total)
            .put("pause", pause.selectedItemPosition)
            .put("url", destination)
            .put("image", selectedImageData)

        val encoded = Base64.encodeToString(
            payload.toString().toByteArray(StandardCharsets.UTF_8),
            Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
        )

        val slug = name.text.toString().trim().ifEmpty { "Pop-up" }

        generatedLink = Uri.parse(pagesBaseUrl)
            .buildUpon()
            .appendQueryParameter("name", slug)
            .appendQueryParameter("payload", encoded)
            .build()
            .toString()

        linkView.text = generatedLink
        copyButton.visibility = View.VISIBLE
        shareButton.visibility = View.VISIBLE

        toast("تم إنشاء الرابط")
    }

    private fun normalizeUrl(raw: String): String {
        val value = raw.trim()

        if (value.isEmpty()) return ""

        val candidate = if (
            value.startsWith("http://", true) ||
            value.startsWith("https://", true)
        ) {
            value
        } else {
            "https://$value"
        }

        return try {
            val uri = Uri.parse(candidate)

            if (
                (uri.scheme == "http" || uri.scheme == "https") &&
                !uri.host.isNullOrBlank()
            ) {
                uri.toString()
            } else {
                ""
            }
        } catch (error: Exception) {
            ""
        }
    }

    private fun copy(value: String) {
        val clipboard =
            getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager

        clipboard.setPrimaryClip(
            ClipData.newPlainText("Pop-up link", value)
        )
    }

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
}