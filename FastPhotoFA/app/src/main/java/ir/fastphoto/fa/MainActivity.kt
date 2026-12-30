package ir.fastphoto.fa

import android.app.Activity
import android.content.ContentValues
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import java.io.BufferedInputStream
import java.io.BufferedOutputStream

class MainActivity : Activity() {
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.layoutDirection = android.view.View.LAYOUT_DIRECTION_RTL

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(28, 32, 28, 32)
            layoutDirection = android.view.View.LAYOUT_DIRECTION_RTL
            setBackgroundColor(0xFFF7F8FA.toInt())
        }

        val title = TextView(this).apply {
            text = "عکس سریع"
            textSize = 28f
            setTextColor(0xFF172033.toInt())
            gravity = Gravity.CENTER
        }
        val subtitle = TextView(this).apply {
            text = "انتخاب و کپی عکس با حفظ فایل اصلی"
            textSize = 16f
            setTextColor(0xFF526071.toInt())
            gravity = Gravity.CENTER
            setPadding(0, 18, 0, 28)
        }
        val pick = Button(this).apply {
            text = "انتخاب عکس از گالری"
            textSize = 16f
            setOnClickListener { openGallery() }
        }
        status = TextView(this).apply {
            text = "عکس انتخاب‌شده بدون فشرده‌سازی در پوشه FastPhoto ذخیره می‌شود."
            textSize = 14f
            setTextColor(0xFF526071.toInt())
            gravity = Gravity.CENTER
            setPadding(0, 24, 0, 0)
        }
        layout.addView(title, LinearLayout.LayoutParams(-1, -2))
        layout.addView(subtitle, LinearLayout.LayoutParams(-1, -2))
        layout.addView(pick, LinearLayout.LayoutParams(-1, -2))
        layout.addView(status, LinearLayout.LayoutParams(-1, -2))
        setContentView(layout)
    }

    private fun openGallery() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "image/*"
        }
        @Suppress("DEPRECATION")
        startActivityForResult(intent, PICK_IMAGE)
    }

    @Deprecated("Uses the compatible activity result callback for a minimal dependency-free app")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != PICK_IMAGE || resultCode != RESULT_OK) return
        val source = data?.data ?: return
        status.text = "در حال ذخیره عکس..."
        Thread {
            try {
                val saved = copyOriginalImage(source)
                runOnUiThread {
                    status.text = "عکس با موفقیت در پوشه تصاویر/FastPhoto ذخیره شد."
                    Toast.makeText(this, "ذخیره عکس انجام شد", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                runOnUiThread {
                    status.text = "ذخیره انجام نشد: ${e.localizedMessage ?: "خطای ناشناخته"}"
                    Toast.makeText(this, "خطا در ذخیره عکس", Toast.LENGTH_LONG).show()
                }
            }
        }.start()
    }

    private fun copyOriginalImage(source: Uri): Uri {
        val resolver = contentResolver
        val mime = resolver.getType(source) ?: "image/jpeg"
        val extension = when (mime.lowercase()) {
            "image/png" -> ".png"
            "image/webp" -> ".webp"
            "image/gif" -> ".gif"
            "image/heic" -> ".heic"
            "image/heif" -> ".heif"
            else -> ".jpg"
        }
        val name = "IMG_${System.currentTimeMillis()}$extension"
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, name)
            put(MediaStore.Images.Media.MIME_TYPE, mime)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/FastPhoto")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }
        val destination = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: error("امکان ایجاد فایل در گالری وجود ندارد")
        try {
            val input = resolver.openInputStream(source) ?: error("خواندن عکس ممکن نیست")
            val output = resolver.openOutputStream(destination, "w") ?: error("نوشتن عکس ممکن نیست")
            input.use { inputStream ->
                output.use { outputStream ->
                    BufferedInputStream(inputStream).use { input ->
                        BufferedOutputStream(outputStream).use { output ->
                            input.copyTo(output, DEFAULT_BUFFER_SIZE)
                            output.flush()
                        }
                    }
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val done = ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }
                resolver.update(destination, done, null, null)
            }
            return destination
        } catch (e: Exception) {
            resolver.delete(destination, null, null)
            throw e
        }
    }

    companion object {
        private const val PICK_IMAGE = 1001
    }
}
