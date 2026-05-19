package com.example.iotexpress.ui.activities

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.lifecycle.lifecycleScope
import com.example.iotexpress.models.CartItem
import com.example.iotexpress.repository.CartRepository
import com.example.iotexpress.utils.ComponentResult
import com.example.iotexpress.utils.HuggingFaceService
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream
import android.widget.ImageView
import com.example.iotexpress.R

class ComponentScannerActivity : AppCompatActivity() {

    companion object {
        private const val REQUEST_GALLERY = 101
        private const val REQUEST_CAMERA  = 102
    }

    private lateinit var previewImage: ImageView
    private lateinit var placeholderText: TextView
    private lateinit var resultContainer: LinearLayout
    private lateinit var progressBar: ProgressBar
    private lateinit var btnIdentify: Button
    private lateinit var btnCamera: Button
    private lateinit var btnGallery: Button

    private var selectedImageBytes: ByteArray? = null
    private val cartRepository = CartRepository()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildUI()
    }

    private fun buildUI() {
        val scroll = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#F5F7FA"))
        }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        // Header
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(Color.parseColor("#0D1B2A"))
            setPadding(dp(16), dp(48), dp(16), dp(16))
            gravity = Gravity.CENTER_VERTICAL
        }
        val btnBack = ImageView(this).apply {
            setImageResource(R.drawable.ic_back_arrow)
            val lp = LinearLayout.LayoutParams(dp(28), dp(28))
            lp.marginEnd = dp(14)
            layoutParams = lp
            setOnClickListener { finish() }
        }
        val titleTv = TextView(this).apply {
            text = "🔬 Component Scanner"
            textSize = 18f
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
        }
        header.addView(btnBack)
        header.addView(titleTv)

        // Subtitle
        val subtitle = TextView(this).apply {
            text = "Photograph any IoT component to instantly identify it, see specs, price, and add to cart"
            textSize = 12f
            setTextColor(Color.parseColor("#666666"))
            setPadding(dp(16), dp(12), dp(16), dp(4))
        }

        // Preview card
        val previewCard = CardView(this).apply {
            radius = dp(12).toFloat()
            cardElevation = 4f
            setCardBackgroundColor(Color.WHITE)
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(220))
            lp.setMargins(dp(16), dp(8), dp(16), 0)
            layoutParams = lp
        }
        val pFrame = FrameLayout(this)
        placeholderText = TextView(this).apply {
            text = "📷\n\nNo image selected\nTap Camera or Gallery"
            textSize = 14f
            setTextColor(Color.parseColor("#AAAAAA"))
            gravity = Gravity.CENTER
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }
        previewImage = ImageView(this).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            visibility = View.GONE
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }
        pFrame.addView(placeholderText)
        pFrame.addView(previewImage)
        previewCard.addView(pFrame)

        // Camera + Gallery buttons
        val btnRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            weightSum = 2f
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT)
            lp.setMargins(dp(16), dp(12), dp(16), 0)
            layoutParams = lp
        }
        btnCamera = Button(this).apply {
            text = "📷  Camera"
            setBackgroundColor(Color.parseColor("#2979FF"))
            setTextColor(Color.WHITE); isAllCaps = false; textSize = 14f
            val lp = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            lp.marginEnd = dp(6); layoutParams = lp
            setOnClickListener { openCamera() }
        }
        btnGallery = Button(this).apply {
            text = "🖼️  Gallery"
            setBackgroundColor(Color.parseColor("#2979FF"))
            setTextColor(Color.WHITE); isAllCaps = false; textSize = 14f
            val lp = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            lp.marginStart = dp(6); layoutParams = lp
            setOnClickListener { openGallery() }
        }
        btnRow.addView(btnCamera); btnRow.addView(btnGallery)

        // Identify button
        btnIdentify = Button(this).apply {
            text = "🔍  Identify Component"
            setBackgroundColor(Color.parseColor("#00C853"))
            setTextColor(Color.WHITE); isAllCaps = false; textSize = 15f
            isEnabled = false; alpha = 0.5f
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT)
            lp.setMargins(dp(16), dp(10), dp(16), 0)
            layoutParams = lp
            setOnClickListener { identifyImage() }
        }

        // Progress
        progressBar = ProgressBar(this).apply {
            visibility = View.GONE
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT)
            lp.gravity = Gravity.CENTER_HORIZONTAL
            lp.topMargin = dp(12); layoutParams = lp
        }

        // Result container (built dynamically after scan)
        resultContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT)
            lp.setMargins(dp(16), dp(12), dp(16), dp(24))
            layoutParams = lp
            visibility = View.GONE
        }

        root.addView(header)
        root.addView(subtitle)
        root.addView(previewCard)
        root.addView(btnRow)
        root.addView(btnIdentify)
        root.addView(progressBar)
        root.addView(resultContainer)
        scroll.addView(root)
        setContentView(scroll)
    }

    private fun openGallery() {
        startActivityForResult(
            Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI),
            REQUEST_GALLERY
        )
    }

    private fun openCamera() {
        startActivityForResult(Intent(MediaStore.ACTION_IMAGE_CAPTURE), REQUEST_CAMERA)
    }

    private fun identifyImage() {
        val bytes = selectedImageBytes ?: return
        setLoading(true)
        resultContainer.visibility = View.GONE

        lifecycleScope.launch {
            val result = HuggingFaceService.identifyComponent(bytes)
            setLoading(false)
            result.fold(
                onSuccess = { cr -> showResult(cr) },
                onFailure = { err -> showError(err.localizedMessage ?: "Unknown error") }
            )
        }
    }

    private fun showResult(cr: ComponentResult) {
        resultContainer.removeAllViews()

        if (cr.lowConfidence && cr.buyPrice == 0) {
            // Low confidence — retake prompt
            val card = CardView(this).apply {
                radius = dp(12).toFloat(); cardElevation = 4f
                setCardBackgroundColor(Color.parseColor("#FFF8E1"))
            }
            val ll = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(16), dp(16), dp(16), dp(16))
            }
            ll.addView(TextView(this).apply {
                text = "⚠️ Could Not Identify"
                textSize = 16f; typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.parseColor("#E65100"))
            })
            ll.addView(TextView(this).apply {
                text = "\nThe image isn't clear enough to identify the component accurately.\n\nTips for better results:\n• Use a plain white background\n• Ensure good lighting\n• Keep the component in focus\n• Avoid shadows"
                textSize = 13f; setTextColor(Color.parseColor("#555555"))
                setLineSpacing(dp(3).toFloat(), 1f)
            })
            card.addView(ll)
            resultContainer.addView(card)
            resultContainer.visibility = View.VISIBLE
            return
        }

        val card = CardView(this).apply {
            radius = dp(16).toFloat(); cardElevation = 6f
            setCardBackgroundColor(Color.WHITE)
        }
        val inner = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(16))
        }

        // Name + confidence
        inner.addView(TextView(this).apply {
            text = cr.name
            textSize = 18f; typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.parseColor("#0D1B2A"))
        })

        val confColor = when {
            cr.confidence >= 70 -> "#00C853"
            cr.confidence >= 45 -> "#FF9800"
            else -> "#F44336"
        }
        val confLabel = when {
            cr.confidence >= 70 -> "High Confidence"
            cr.confidence >= 45 -> "Medium Confidence"
            else -> "Low Confidence"
        }
        inner.addView(TextView(this).apply {
            text = "🎯 ${cr.confidence}% — $confLabel"
            textSize = 12f; setTextColor(Color.parseColor(confColor))
            setPadding(0, dp(2), 0, dp(10))
        })

        if (cr.lowConfidence) {
            inner.addView(TextView(this).apply {
                text = "⚠️ Low confidence — result may not be accurate. Try a clearer photo."
                textSize = 12f; setTextColor(Color.parseColor("#E65100"))
                setPadding(0, 0, 0, dp(8))
            })
        }

        inner.addView(divider())

        // Description
        inner.addView(sectionLabel("📋 About"))
        inner.addView(bodyText(cr.description))
        inner.addView(divider())

        // Specs
        inner.addView(sectionLabel("⚙️ Specifications"))
        inner.addView(bodyText(cr.specs))
        inner.addView(divider())

        // Pricing row
        inner.addView(sectionLabel("💰 IoT Express Pricing"))
        val priceRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(4), 0, dp(4))
        }
        priceRow.addView(makePriceBadge("Buy: ₹${cr.buyPrice}", "#E3F2FD", "#1565C0"))
        priceRow.addView(View(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(12), 1)
        })
        if (cr.rentPerDay > 0) {
            priceRow.addView(makePriceBadge("Rent: ₹${cr.rentPerDay}/day", "#FFF8E1", "#E65100"))
        }
        inner.addView(priceRow)

        // Availability
        inner.addView(TextView(this).apply {
            text = if (cr.isInStock) "✅ In Stock on IoT Express" else "❌ Not in catalogue"
            textSize = 12f
            setTextColor(if (cr.isInStock) Color.parseColor("#00C853") else Color.parseColor("#F44336"))
            setPadding(0, dp(6), 0, 0)
        })
        inner.addView(divider())

        // Alternatives
        inner.addView(sectionLabel("🔄 Similar Alternatives"))
        inner.addView(bodyText(cr.alternatives.joinToString("  •  ")))
        inner.addView(divider())

        // Action buttons
        if (cr.isInStock) {
            val btnRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                weightSum = 2f
                setPadding(0, dp(8), 0, 0)
            }
            val btnBuy = Button(this).apply {
                text = "🛒 Buy Now  ₹${cr.buyPrice}"
                setBackgroundColor(Color.parseColor("#2979FF"))
                setTextColor(Color.WHITE); isAllCaps = false; textSize = 13f
                val lp = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                lp.marginEnd = dp(6); layoutParams = lp
                setOnClickListener { addToCart(cr, rent = false) }
            }
            val btnRent = Button(this).apply {
                text = "📅 Rent  ₹${cr.rentPerDay}/day"
                setBackgroundColor(Color.parseColor("#FF6F00"))
                setTextColor(Color.WHITE); isAllCaps = false; textSize = 13f
                val lp = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                lp.marginStart = dp(6); layoutParams = lp
                setOnClickListener { addToCart(cr, rent = true) }
            }
            btnRow.addView(btnBuy)
            if (cr.rentPerDay > 0) btnRow.addView(btnRent)
            inner.addView(btnRow)
        }

        card.addView(inner)
        resultContainer.addView(card)
        resultContainer.visibility = View.VISIBLE
    }

    private fun addToCart(cr: ComponentResult, rent: Boolean) {
        lifecycleScope.launch {
            val price = if (rent) cr.rentPerDay.toDouble() else cr.buyPrice.toDouble()
            val cartItem = CartItem(
                productId = cr.name.replace(" ", "_").lowercase(),
                name      = if (rent) "${cr.name} (rental)" else cr.name,
                price     = price,
                imageUrl  = "",
                quantity  = 1
            )
            val result = cartRepository.addToCart(cartItem)
            val msg = if (result is com.example.iotexpress.utils.Resource.Success)
                "✅ ${cr.name} added to cart!"
            else "❌ Failed to add to cart"
            Toast.makeText(this@ComponentScannerActivity, msg, Toast.LENGTH_SHORT).show()
        }
    }

    private fun showError(msg: String) {
        resultContainer.removeAllViews()
        val card = CardView(this).apply {
            radius = dp(12).toFloat(); cardElevation = 4f
            setCardBackgroundColor(Color.parseColor("#FFEBEE"))
        }
        card.addView(TextView(this).apply {
            text = "⚠️ Error\n\n$msg"
            textSize = 13f; setTextColor(Color.parseColor("#C62828"))
            setPadding(dp(16), dp(16), dp(16), dp(16))
        })
        resultContainer.addView(card)
        resultContainer.visibility = View.VISIBLE
    }

    @Suppress("DEPRECATION")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != Activity.RESULT_OK) return
        when (requestCode) {
            REQUEST_GALLERY -> {
                val uri: Uri = data?.data ?: return
                val stream = contentResolver.openInputStream(uri) ?: return
                loadBitmap(BitmapFactory.decodeStream(stream).also { stream.close() })
            }
            REQUEST_CAMERA -> {
                val bmp = data?.extras?.get("data") as? Bitmap ?: return
                loadBitmap(bmp)
            }
        }
    }

    private fun loadBitmap(bitmap: Bitmap) {
        val resized = resizeBitmap(bitmap, 512)
        val out = ByteArrayOutputStream()
        resized.compress(Bitmap.CompressFormat.JPEG, 85, out)
        selectedImageBytes = out.toByteArray()
        previewImage.setImageBitmap(resized)
        previewImage.visibility = View.VISIBLE
        placeholderText.visibility = View.GONE
        btnIdentify.isEnabled = true; btnIdentify.alpha = 1f
        resultContainer.visibility = View.GONE
    }

    private fun resizeBitmap(src: Bitmap, max: Int): Bitmap {
        val w = src.width; val h = src.height
        if (w <= max && h <= max) return src
        val s = max.toFloat() / maxOf(w, h)
        return Bitmap.createScaledBitmap(src, (w * s).toInt(), (h * s).toInt(), true)
    }

    private fun setLoading(loading: Boolean) {
        progressBar.visibility = if (loading) View.VISIBLE else View.GONE
        btnIdentify.isEnabled = !loading; btnIdentify.alpha = if (loading) 0.5f else 1f
        btnCamera.isEnabled = !loading; btnGallery.isEnabled = !loading
    }

    // ── UI helpers ────────────────────────────────────────────────────────
    private fun sectionLabel(text: String) = TextView(this).apply {
        this.text = text; textSize = 13f
        setTextColor(Color.parseColor("#2979FF"))
        typeface = Typeface.DEFAULT_BOLD
        setPadding(0, dp(6), 0, dp(2))
    }

    private fun bodyText(text: String) = TextView(this).apply {
        this.text = text; textSize = 13f
        setTextColor(Color.parseColor("#444444"))
        setLineSpacing(dp(3).toFloat(), 1f)
        setPadding(0, dp(2), 0, dp(2))
    }

    private fun divider() = View(this).apply {
        setBackgroundColor(Color.parseColor("#EEEEEE"))
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(1)
        ).apply { setMargins(0, dp(8), 0, dp(8)) }
    }

    private fun makePriceBadge(text: String, bg: String, textColor: String) =
        TextView(this).apply {
            this.text = text; textSize = 13f
            setTextColor(Color.parseColor(textColor))
            setBackgroundColor(Color.parseColor(bg))
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(12), dp(6), dp(12), dp(6))
        }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
}