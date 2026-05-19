package com.example.iotexpress.ui.activities

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.lifecycle.lifecycleScope
import com.example.iotexpress.databinding.ActivityAiAssistantBinding
import com.example.iotexpress.models.CartItem
import com.example.iotexpress.repository.CartRepository
import com.example.iotexpress.utils.GroqService
import com.example.iotexpress.utils.ProjectPlan
import kotlinx.coroutines.launch

class AIAssistantActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAiAssistantBinding
    private var isWaitingForResponse = false
    private val cartRepository = CartRepository()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAiAssistantBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }
        binding.btnSend.setOnClickListener { sendMessage() }
        binding.etMessage.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEND || actionId == EditorInfo.IME_ACTION_DONE) {
                sendMessage(); true
            } else false
        }
    }

    private fun sendMessage() {
        if (isWaitingForResponse) return
        val query = binding.etMessage.text.toString().trim()
        if (query.isEmpty()) return

        addUserMessage(query)
        binding.etMessage.text?.clear()
        hideKeyboard()

        val typingCard = addTypingIndicator()
        isWaitingForResponse = true

        lifecycleScope.launch {
            val result = GroqService.getProjectPlan(query)
            binding.messagesContainer.removeView(typingCard)

            result.fold(
                onSuccess = { plan -> addProjectCard(plan) },
                onFailure = { error ->
                    addBotMessage("⚠️ Sorry, something went wrong.\n\n${error.localizedMessage}\n\nCheck your internet and Groq API key.")
                }
            )
            isWaitingForResponse = false
            scrollToBottom()
        }
    }

    // ── Rich project result card ─────────────────────────────────────────
    private fun addProjectCard(plan: ProjectPlan) {
        val card = CardView(this).apply {
            radius = dp(16).toFloat()
            cardElevation = 6f
            setCardBackgroundColor(Color.WHITE)
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            lp.setMargins(0, dp(12), dp(60), 0)
            layoutParams = lp
        }

        val inner = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(16))
        }

        // Project name
        inner.addView(TextView(this).apply {
            text = "🚀 ${plan.projectName}"
            textSize = 17f
            setTextColor(Color.parseColor("#0D1B2A"))
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, 0, 0, dp(6))
        })

        // Difficulty + Duration chips row
        val chipRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 0, 0, dp(10))
        }
        chipRow.addView(makeChip(
            when (plan.difficulty) {
                "Beginner" -> "🟢 Beginner"
                "Advanced" -> "🔴 Advanced"
                else -> "🟡 Intermediate"
            },
            when (plan.difficulty) {
                "Beginner" -> "#E8F5E9"
                "Advanced" -> "#FFEBEE"
                else -> "#FFF8E1"
            }
        ))
        chipRow.addView(View(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(8), 1)
        })
        chipRow.addView(makeChip("⏱ ${plan.duration}", "#E3F2FD"))
        inner.addView(chipRow)

        // Overview
        inner.addView(sectionLabel("📋 Overview"))
        inner.addView(bodyText(plan.overview))
        inner.addView(divider())

        // Components list
        inner.addView(sectionLabel("📦 Components Required"))
        plan.components.forEach { comp ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(0, dp(4), 0, dp(4))
            }
            row.addView(TextView(this).apply {
                text = "• ${comp.name} × ${comp.qty}"
                textSize = 13f
                setTextColor(Color.parseColor("#333333"))
                layoutParams = LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            })
            row.addView(TextView(this).apply {
                text = "₹${comp.totalPrice}"
                textSize = 13f
                setTextColor(Color.parseColor("#2979FF"))
                typeface = Typeface.DEFAULT_BOLD
            })
            inner.addView(row)
        }
        inner.addView(divider())

        // Totals
        val totalsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(4), 0, dp(4))
        }
        totalsRow.addView(TextView(this).apply {
            text = "💰 Buy All: ₹${plan.totalBuyPrice}"
            textSize = 14f
            setTextColor(Color.parseColor("#00C853"))
            typeface = Typeface.DEFAULT_BOLD
            layoutParams = LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        totalsRow.addView(TextView(this).apply {
            text = "📅 Rent (7d): ₹${plan.totalRentPrice}"
            textSize = 14f
            setTextColor(Color.parseColor("#FF6F00"))
            typeface = Typeface.DEFAULT_BOLD
        })
        inner.addView(totalsRow)
        inner.addView(divider())

        // Software tools
        inner.addView(sectionLabel("🛠 Software / Tools"))
        inner.addView(bodyText(plan.softwareTools))
        inner.addView(divider())

        // Steps
        inner.addView(sectionLabel("📝 Implementation Steps"))
        inner.addView(bodyText(plan.steps))
        inner.addView(divider())

        // References
        inner.addView(sectionLabel("🔗 Resources"))
        inner.addView(bodyText("GitHub: Search \"${plan.githubRef}\""))
        inner.addView(bodyText("YouTube: Search \"${plan.youtubeRef}\""))
        inner.addView(divider())

        // Buy All / Rent All buttons
        val btnRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(8), 0, 0)
            weightSum = 2f
        }

        val btnBuyAll = Button(this).apply {
            text = "🛒 Buy All  ₹${plan.totalBuyPrice}"
            setBackgroundColor(Color.parseColor("#2979FF"))
            setTextColor(Color.WHITE)
            textSize = 13f
            isAllCaps = false
            val lp = LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            lp.marginEnd = dp(6)
            layoutParams = lp
            setOnClickListener { addAllToCart(plan, rent = false) }
        }

        val btnRentAll = Button(this).apply {
            text = "📅 Rent All  ₹${plan.totalRentPrice}"
            setBackgroundColor(Color.parseColor("#FF6F00"))
            setTextColor(Color.WHITE)
            textSize = 13f
            isAllCaps = false
            val lp = LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            lp.marginStart = dp(6)
            layoutParams = lp
            setOnClickListener { addAllToCart(plan, rent = true) }
        }

        btnRow.addView(btnBuyAll)
        btnRow.addView(btnRentAll)
        inner.addView(btnRow)

        card.addView(inner)
        binding.messagesContainer.addView(card)
        scrollToBottom()
    }

    // ── Add all components to cart ───────────────────────────────────────
    private fun addAllToCart(plan: ProjectPlan, rent: Boolean) {
        lifecycleScope.launch {
            var successCount = 0
            plan.components.forEach { comp ->
                val price = if (rent) comp.rentPerDay.toDouble() * 7 else comp.totalPrice.toDouble()
                val cartItem = CartItem(
                    productId = comp.name.replace(" ", "_").lowercase(),
                    name      = if (rent) "${comp.name} (7-day rental)" else comp.name,
                    price     = price / comp.qty,
                    imageUrl  = "",
                    quantity  = comp.qty
                )
                val result = cartRepository.addToCart(cartItem)
                if (result is com.example.iotexpress.utils.Resource.Success) successCount++
            }
            val label = if (rent) "Rental items" else "Components"
            Toast.makeText(
                this@AIAssistantActivity,
                "✅ $label added to cart! ($successCount/${plan.components.size} items)",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    // ── UI helpers ───────────────────────────────────────────────────────
    private fun addUserMessage(text: String) {
        val card = CardView(this).apply {
            radius = dp(20).toFloat()
            cardElevation = 0f
            setCardBackgroundColor(Color.parseColor("#2979FF"))
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            lp.gravity = Gravity.END
            lp.topMargin = dp(12)
            lp.marginStart = dp(60)
            layoutParams = lp
        }
        card.addView(TextView(this).apply {
            this.text = text
            setTextColor(Color.WHITE)
            textSize = 14f
            setPadding(dp(16), dp(10), dp(16), dp(10))
        })
        binding.messagesContainer.addView(card)
        scrollToBottom()
    }

    private fun addBotMessage(text: String) {
        val card = CardView(this).apply {
            radius = dp(16).toFloat()
            cardElevation = 2f
            setCardBackgroundColor(Color.parseColor("#F5F5F5"))
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            lp.topMargin = dp(12)
            lp.marginEnd = dp(60)
            layoutParams = lp
        }
        card.addView(TextView(this).apply {
            this.text = text
            setTextColor(Color.parseColor("#1A1A1A"))
            textSize = 14f
            setPadding(dp(14), dp(12), dp(14), dp(12))
            setLineSpacing(dp(4).toFloat(), 1f)
        })
        binding.messagesContainer.addView(card)
    }

    private fun addTypingIndicator(): CardView {
        val card = CardView(this).apply {
            radius = dp(16).toFloat()
            cardElevation = 0f
            setCardBackgroundColor(Color.parseColor("#F0F0F0"))
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            lp.topMargin = dp(12)
            layoutParams = lp
        }
        card.addView(TextView(this).apply {
            text = "🤖 Building your project plan..."
            setTextColor(Color.parseColor("#757575"))
            textSize = 13f
            setPadding(dp(14), dp(10), dp(14), dp(10))
        })
        binding.messagesContainer.addView(card)
        scrollToBottom()
        return card
    }

    private fun makeChip(text: String, bgColor: String): TextView {
        return TextView(this).apply {
            this.text = text
            textSize = 11f
            setTextColor(Color.parseColor("#333333"))
            setBackgroundColor(Color.parseColor(bgColor))
            setPadding(dp(10), dp(4), dp(10), dp(4))
        }
    }

    private fun sectionLabel(text: String) = TextView(this).apply {
        this.text = text
        textSize = 13f
        setTextColor(Color.parseColor("#2979FF"))
        typeface = Typeface.DEFAULT_BOLD
        setPadding(0, dp(6), 0, dp(2))
    }

    private fun bodyText(text: String) = TextView(this).apply {
        this.text = text
        textSize = 13f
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

    private fun scrollToBottom() {
        binding.messagesContainer.post {
            val sv = binding.messagesContainer.parent as? View
            sv?.scrollTo(0, binding.messagesContainer.bottom)
        }
    }

    private fun hideKeyboard() {
        val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
        imm.hideSoftInputFromWindow(binding.etMessage.windowToken, 0)
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
}