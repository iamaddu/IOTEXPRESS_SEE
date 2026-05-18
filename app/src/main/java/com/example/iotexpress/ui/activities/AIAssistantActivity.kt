package com.example.iotexpress.ui.activities

import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.lifecycle.lifecycleScope
import com.example.iotexpress.databinding.ActivityAiAssistantBinding
import kotlinx.coroutines.launch
import com.example.iotexpress.utils.GroqService
class AIAssistantActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAiAssistantBinding
    private var isWaitingForResponse = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAiAssistantBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }

        binding.btnSend.setOnClickListener { sendMessage() }

        binding.etMessage.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEND ||
                actionId == EditorInfo.IME_ACTION_DONE) {
                sendMessage()
                true
            } else false
        }
    }

    private fun sendMessage() {
        if (isWaitingForResponse) return

        val query = binding.etMessage.text.toString().trim()
        if (query.isEmpty()) return

        // Add user message to UI
        addUserMessage(query)
        binding.etMessage.text?.clear()
        hideKeyboard()

        // Show typing indicator
        val typingCard = addTypingIndicator()

        // Call Gemini API
        isWaitingForResponse = true
        lifecycleScope.launch {
            val result = GroqService.getComponentSuggestions(query)

            // Remove typing indicator
            binding.messagesContainer.removeView(typingCard)

            result.fold(
                onSuccess = { response -> addBotMessage(response) },
                onFailure = { error ->
                    addBotMessage(
                        "⚠️ Sorry, I'm having trouble connecting.\n\n" +
                                "Error: ${error.localizedMessage}\n\n" +
                                "Please check your internet and try again!"
                    )
                }
            )
            isWaitingForResponse = false
            scrollToBottom()
        }
    }

    private fun addUserMessage(text: String) {
        val card = CardView(this).apply {
            radius = 24f
            cardElevation = 0f
            setCardBackgroundColor(Color.parseColor("#FF6B1A"))
        }
        val tv = TextView(this).apply {
            this.text = text
            setTextColor(Color.WHITE)
            textSize = 14f
            setPadding(40, 24, 40, 24)
        }
        card.addView(tv)

        val layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        layoutParams.gravity = Gravity.END
        layoutParams.topMargin = 16
        layoutParams.leftMargin = 80
        card.layoutParams = layoutParams
        binding.messagesContainer.addView(card)
        scrollToBottom()
    }

    private fun addBotMessage(text: String) {
        val card = CardView(this).apply {
            radius = 16f
            cardElevation = 0f
            setCardBackgroundColor(Color.parseColor("#F5F5F5"))
        }
        val tv = TextView(this).apply {
            // Convert markdown-style **bold** to plain text (Gemini sometimes uses markdown)
            this.text = text.replace("**", "")
            setTextColor(Color.parseColor("#1A1A1A"))
            textSize = 14f
            setPadding(32, 24, 32, 24)
            setLineSpacing(8f, 1f)
        }
        card.addView(tv)

        val layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        layoutParams.topMargin = 16
        layoutParams.rightMargin = 80
        card.layoutParams = layoutParams
        binding.messagesContainer.addView(card)
    }

    private fun addTypingIndicator(): CardView {
        val card = CardView(this).apply {
            radius = 16f
            cardElevation = 0f
            setCardBackgroundColor(Color.parseColor("#F5F5F5"))
        }
        val tv = TextView(this).apply {
            this.text = "🤖 Thinking..."
            setTextColor(Color.parseColor("#757575"))
            textSize = 14f
            setPadding(32, 24, 32, 24)
        }
        card.addView(tv)

        val layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        layoutParams.topMargin = 16
        layoutParams.rightMargin = 80
        card.layoutParams = layoutParams
        binding.messagesContainer.addView(card)
        scrollToBottom()
        return card
    }

    private fun scrollToBottom() {
        binding.messagesContainer.post {
            val scrollView = binding.messagesContainer.parent as? View
            scrollView?.scrollTo(0, binding.messagesContainer.bottom)
        }
    }

    private fun hideKeyboard() {
        val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
        imm.hideSoftInputFromWindow(binding.etMessage.windowToken, 0)
    }
}