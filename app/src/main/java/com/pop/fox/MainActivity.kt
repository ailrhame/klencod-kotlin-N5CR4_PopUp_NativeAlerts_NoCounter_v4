package com.pop.fox

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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

class MainActivity : Activity() {
    private val pagesBaseUrl = "https://ailrhame.github.io/klencod-kotlin-N5CR4_PopUp_NativeAlerts_NoCounter_v4/"
    // صور الاستوديو: تُختار من داخل التطبيق فقط ولا تحتاج أي رابط صورة خارجي.
    private val studioImages: List<Pair<String, Int?>> = listOf(
        "بدون صورة" to null,
        "⚠️ تحذير" to R.drawable.studio_warning,
        "😂 ضحك" to R.drawable.studio_laugh,
        "👻 خوف" to R.drawable.studio_ghost,
        "❓ استفهام" to R.drawable.studio_question,
        "💥 انفجار" to R.drawable.studio_explosion,
        "💀 جمجمة" to R.drawable.studio_skull
    )
    private var generatedLink = ""
    private lateinit var linkView: TextView
    private lateinit var copyButton: Button

    override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); buildUI() }

    private fun buildUI() {
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(42, 54, 42, 36) }
        val scroll = ScrollView(this); scroll.addView(root); setContentView(scroll)
        root.addView(TextView(this).apply { text = "POP-UP  @N5CR4"; textSize = 25f; gravity = Gravity.CENTER; setPadding(0,0,0,24) })
        fun field(hintText: String, inputType: Int, lines: Int = 1): EditText = EditText(this).apply { hint = hintText; this.inputType = inputType; minLines = lines; if(lines > 1) gravity = Gravity.TOP }
        val name = field("اسم الرابط (مثلاً N5CR4)", android.text.InputType.TYPE_CLASS_TEXT)
        val target = field("رابط اختياري بعد انتهاء المقلب (اتركه فارغاً)", android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_URI)
        val image = Spinner(this).apply { adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, studioImages.map { it.first }) }
        val count = field("عدد التنبيهات (1 إلى 30) — لا يظهر ترقيم داخل النافذة", android.text.InputType.TYPE_CLASS_NUMBER).apply { setText("8") }
        val mode = Spinner(this).apply { adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, listOf("هجين: رسائل مختلفة ثم تكرار رسالة", "رسالة واحدة مكررة فقط")) }
        val unique = field("الرسائل المختلفة — كل رسالة في سطر", android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE, 4)
        unique.setText("ماذا يحدث هنا؟\nتنبيه!\nهل أنت متأكد؟\nانتظر قليلاً...")
        val repeat = field("الرسالة التي تتكرر", android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE, 2).apply { setText("😂 لن تنتهي بهذه السرعة!") }
        val pause = Spinner(this).apply { adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, listOf("0 ثانية", "1 ثانية", "2 ثانية", "3 ثوانٍ", "4 ثوانٍ", "5 ثوانٍ")) ; setSelection(2) }
        fun label(s: String) { root.addView(TextView(this).apply { text=s; textSize=14f; setPadding(0,14,0,2) }) }
        label("اسم الرابط"); root.addView(name); label("رابط اختياري بعد انتهاء المقلب"); root.addView(target)
        label("صورة اختيارية تظهر مع النوافذ (اختر من الاستوديو)"); root.addView(image)
        label("عدد التنبيهات (دون إظهار العدد داخل نافذة المتصفح)"); root.addView(count); label("نظام الرسائل"); root.addView(mode)
        label("الرسائل الفريدة"); root.addView(unique); label("الرسالة المتكررة"); root.addView(repeat)
        label("مدة الانتظار بين النوافذ"); root.addView(pause)
        root.addView(TextView(this).apply { text = "ملاحظة: عند فتح الرابط تظهر تنبيهات المتصفح الأصلية بالتتابع، ويظهر نص الرسالة فقط دون ترقيم. يمكن إيقاف التسلسل من الصفحة أو بإغلاقها. قد تتطلب بعض المتصفحات الضغط على زر البدء للسماح بعرض التنبيهات."; textSize=12f; setPadding(0,18,0,12) })
        val generate = Button(this).apply { text = "إنشاء رابط المقلب" }; root.addView(generate)
        label("رابط المشاركة"); linkView = TextView(this).apply { setTextIsSelectable(true); textSize=12f }; root.addView(linkView)
        copyButton = Button(this).apply { text="نسخ الرابط"; visibility=View.GONE }; root.addView(copyButton)
        val share = Button(this).apply { text="مشاركة الرابط"; visibility=View.GONE }; root.addView(share)
        generate.setOnClickListener {
            val total = count.text.toString().toIntOrNull() ?: 0
            val destination = normalizeUrl(target.text.toString())
            if(total !in 1..30) { toast("اختر عدداً بين 1 و30"); return@setOnClickListener }
            if(target.text.toString().isNotBlank() && destination.isEmpty()) { toast("اترك خانة الوجهة فارغة أو أدخل رابطاً صحيحاً"); return@setOnClickListener }
            val imageData = studioImageDataUri(studioImages[image.selectedItemPosition].second)
            val uniqueLines = unique.text.toString().lines().map { it.trim() }.filter { it.isNotEmpty() }
            val repeated = repeat.text.toString().trim()
            if(repeated.isEmpty() && uniqueLines.isEmpty()) { toast("أدخل رسالة واحدة على الأقل"); return@setOnClickListener }
            val messages = if(mode.selectedItemPosition == 1) JSONArray() else JSONArray(uniqueLines)
            val payload = JSONObject().put("name", name.text.toString().trim().ifEmpty { "Pop-up" }).put("messages", messages).put("repeat", if(repeated.isNotEmpty()) repeated else uniqueLines.last()).put("count", total).put("pause", pause.selectedItemPosition).put("url", destination).put("image", imageData)
            val encoded = Base64.encodeToString(payload.toString().toByteArray(StandardCharsets.UTF_8), Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
            val slug = name.text.toString().trim().ifEmpty { "Pop-up" }
            generatedLink = Uri.parse(pagesBaseUrl).buildUpon().appendQueryParameter("name", slug).appendQueryParameter("payload", encoded).build().toString()
            linkView.text = generatedLink; copyButton.visibility=View.VISIBLE; share.visibility=View.VISIBLE
        }
        copyButton.setOnClickListener { copy(generatedLink); toast("تم نسخ الرابط") }
        share.setOnClickListener { startActivity(android.content.Intent(android.content.Intent.ACTION_SEND).setType("text/plain").putExtra(android.content.Intent.EXTRA_TEXT, generatedLink)) }
    }

    private fun studioImageDataUri(resId: Int?): String {
        if (resId == null) return ""
        val bitmap: Bitmap = BitmapFactory.decodeResource(resources, resId) ?: return ""
        val stream = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        val encoded = Base64.encodeToString(stream.toByteArray(), Base64.NO_WRAP)
        return "data:image/png;base64,$encoded"
    }

    private fun normalizeUrl(raw: String): String {
        val v=raw.trim(); if(v.isEmpty()) return ""
        val candidate=if(v.startsWith("http://",true)||v.startsWith("https://",true)) v else "https://$v"
        return try { val u=Uri.parse(candidate); if((u.scheme=="http"||u.scheme=="https")&&!u.host.isNullOrBlank()) u.toString() else "" } catch (_:Exception) { "" }
    }
    private fun copy(value: String) { val cm=getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager; cm.setPrimaryClip(ClipData.newPlainText("Pop-up link",value)) }
    private fun toast(s:String) = Toast.makeText(this,s,Toast.LENGTH_SHORT).show()
}