package com.example.share

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object StoryCardGenerator {

    private const val WIDTH = 1080
    private const val HEIGHT = 1920

    suspend fun generateStoryBitmap(
        context: Context,
        displayName: String,
        username: String,
        inviteLink: String,
        includeQr: Boolean
    ): Bitmap = withContext(Dispatchers.Default) {
        val bitmap = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // 1. Background Islamic Artwork
        val bgRaw = BitmapFactory.decodeResource(context.resources, R.drawable.img_story_bg_1797329706410)
        if (bgRaw != null) {
            val scale = maxOf(WIDTH.toFloat() / bgRaw.width, HEIGHT.toFloat() / bgRaw.height)
            val scaledW = (bgRaw.width * scale).toInt()
            val scaledH = (bgRaw.height * scale).toInt()
            val left = (WIDTH - scaledW) / 2
            val top = (HEIGHT - scaledH) / 2
            canvas.drawBitmap(bgRaw, null, Rect(left, top, left + scaledW, top + scaledH), null)
        } else {
            canvas.drawColor(Color.parseColor("#0A2E22"))
        }

        // 2. Soft dark emerald readability scrim in center
        val scrimPaint = Paint().apply {
            shader = LinearGradient(
                0f, 380f, 0f, 1750f,
                intArrayOf(
                    Color.argb(60, 10, 46, 34),
                    Color.argb(215, 7, 29, 21),
                    Color.argb(235, 7, 29, 21)
                ),
                floatArrayOf(0f, 0.45f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, WIDTH.toFloat(), HEIGHT.toFloat(), scrimPaint)

        val amiri = ResourcesCompat.getFont(context, R.font.amiri) ?: Typeface.SERIF
        val tajawal = ResourcesCompat.getFont(context, R.font.tajawal) ?: Typeface.SANS_SERIF

        // 3. App Emblem inside golden ring
        val logoSize = 210
        val logoTop = 440f
        val logoLeft = (WIDTH - logoSize) / 2f
        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D9B864")
            style = Paint.Style.STROKE
            strokeWidth = 6f
        }
        canvas.drawCircle(WIDTH / 2f, logoTop + logoSize / 2f, logoSize / 2f + 12f, ringPaint)

        val logoRaw = BitmapFactory.decodeResource(context.resources, R.drawable.app_icon_foreground_1797329703887)
        if (logoRaw != null) {
            val path = android.graphics.Path().apply {
                addOval(RectF(logoLeft, logoTop, logoLeft + logoSize, logoTop + logoSize), android.graphics.Path.Direction.CW)
            }
            canvas.save()
            canvas.clipPath(path)
            canvas.drawBitmap(logoRaw, null, RectF(logoLeft, logoTop, logoLeft + logoSize, logoTop + logoSize), null)
            canvas.restore()
        }

        // 4. App Title
        drawCenteredText(
            canvas = canvas,
            text = "رفقة الذكر",
            y = 705f,
            maxWidth = 860,
            typeface = Typeface.create(amiri, Typeface.BOLD),
            textSize = 94f,
            color = Color.parseColor("#E6C875")
        )

        // 5. Tagline
        drawCenteredText(
            canvas = canvas,
            text = "اجعل الذكر رفيق يومك",
            y = 850f,
            maxWidth = 860,
            typeface = Typeface.create(tajawal, Typeface.BOLD),
            textSize = 46f,
            color = Color.parseColor("#FAF7F0")
        )

        // Gold divider line
        val divPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(170, 217, 184, 100)
            strokeWidth = 3f
        }
        canvas.drawLine(310f, 945f, WIDTH - 310f, 945f, divPaint)

        // 6. Invitation Headline
        drawCenteredText(
            canvas = canvas,
            text = "اقرأ واحفظ وراجع مع أصدقائك",
            y = 995f,
            maxWidth = 860,
            typeface = Typeface.create(amiri, Typeface.BOLD),
            textSize = 54f,
            color = Color.parseColor("#D9B864")
        )

        // 7. User Card Box
        val boxRect = RectF(130f, 1110f, WIDTH - 130f, 1300f)
        val boxBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(175, 16, 63, 47)
        }
        val boxBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(200, 217, 184, 100)
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawRoundRect(boxRect, 32f, 32f, boxBgPaint)
        canvas.drawRoundRect(boxRect, 32f, 32f, boxBorderPaint)

        drawCenteredText(
            canvas = canvas,
            text = "دعوة من: $displayName (@$username)",
            y = 1145f,
            maxWidth = 760,
            typeface = Typeface.create(tajawal, Typeface.BOLD),
            textSize = 36f,
            color = Color.parseColor("#FAF7F0")
        )
        drawCenteredText(
            canvas = canvas,
            text = inviteLink,
            y = 1218f,
            maxWidth = 780,
            typeface = Typeface.MONOSPACE,
            textSize = 24f,
            color = Color.parseColor("#E6C875")
        )

        // 8. Optional QR Code
        if (includeQr) {
            val qrBitmap = createQrBitmap(inviteLink, 310)
            if (qrBitmap != null) {
                val qrBg = RectF(WIDTH / 2f - 175f, 1365f, WIDTH / 2f + 175f, 1715f)
                val qrBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#FAF7F0")
                }
                canvas.drawRoundRect(qrBg, 28f, 28f, qrBgPaint)
                canvas.drawBitmap(qrBitmap, WIDTH / 2f - 155f, 1385f, null)
            }
        }

        drawCenteredText(
            canvas = canvas,
            text = "دعاء الصباح • دعاء كميل • أكاديمية الحفظ • الاستماع دون إنترنت",
            y = 1765f,
            maxWidth = 900,
            typeface = tajawal,
            textSize = 28f,
            color = Color.argb(220, 250, 247, 240)
        )

        bitmap
    }

    private fun drawCenteredText(
        canvas: Canvas,
        text: String,
        y: Float,
        maxWidth: Int,
        typeface: Typeface,
        textSize: Float,
        color: Int
    ) {
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            this.textSize = textSize
            this.color = color
        }
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, maxWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .build()
        canvas.save()
        canvas.translate((WIDTH - maxWidth) / 2f, y)
        layout.draw(canvas)
        canvas.restore()
    }

    private fun createQrBitmap(content: String, sizePx: Int): Bitmap? {
        return try {
            val hints = mapOf(EncodeHintType.MARGIN to 1)
            val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
            val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            val fg = Color.parseColor("#0A2E22")
            val bg = Color.parseColor("#FAF7F0")
            for (x in 0 until sizePx) {
                for (y in 0 until sizePx) {
                    bmp.setPixel(x, y, if (matrix[x, y]) fg else bg)
                }
            }
            bmp
        } catch (_: Exception) {
            null
        }
    }

    suspend fun saveBitmapToCacheUri(context: Context, bitmap: Bitmap): Uri = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "stories").apply { if (!exists()) mkdirs() }
        val file = File(dir, "rifqat_story_card.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    suspend fun saveBitmapToGallery(context: Context, bitmap: Bitmap): Result<String> = withContext(Dispatchers.IO) {
        try {
            val filename = "rifqat_al_dhikr_story_${System.currentTimeMillis()}.png"
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, filename)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/RifqatAlDhikr")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return@withContext Result.failure(IllegalStateException("تعذر إنشاء ملف الصورة"))

            resolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            Result.success(filename)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun copyInviteLink(context: Context, link: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("رابط دعوة رفقة الذكر", link))
    }

    fun shareToInstagramStory(context: Context, imageUri: Uri) {
        val igIntent = Intent("com.instagram.android.share.ADD_TO_STORY").apply {
            setDataAndType(imageUri, "image/png")
            flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
            putExtra("source_application", context.packageName)
            putExtra("top_background_color", "#0A2E22")
            putExtra("bottom_background_color", "#061610")
        }
        val pm = context.packageManager
        if (igIntent.resolveActivity(pm) != null) {
            context.grantUriPermission("com.instagram.android", imageUri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            context.startActivity(igIntent)
        } else {
            shareGeneric(context, imageUri, "تطبيق إنستغرام غير مثبت — مشاركة البطاقة", "")
        }
    }

    fun shareToPackageOrChooser(
        context: Context,
        targetPackage: String,
        imageUri: Uri,
        messageText: String,
        chooserTitle: String
    ) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, imageUri)
            putExtra(Intent.EXTRA_TEXT, messageText)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            `package` = targetPackage
        }
        if (intent.resolveActivity(context.packageManager) != null) {
            context.startActivity(intent)
        } else {
            shareGeneric(context, imageUri, chooserTitle, messageText)
        }
    }

    fun shareGeneric(context: Context, imageUri: Uri, title: String, messageText: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, imageUri)
            if (messageText.isNotBlank()) putExtra(Intent.EXTRA_TEXT, messageText)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, title))
    }
}
