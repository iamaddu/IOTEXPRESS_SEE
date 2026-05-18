package com.example.iotexpress.utils

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

object GroqService {

    // ⚠️ Add your Groq API key from console.groq.com (free)
    private const val API_KEY = "YOUR_GROQ_API_KEY_HERE"
    private const val API_URL = "https://api.groq.com/openai/v1/chat/completions"

    suspend fun getComponentSuggestions(userQuery: String): Result<String> {
        return withContext(Dispatchers.IO) {
            try {
                val systemPrompt = """
                    You are an expert IoT engineer and component advisor for a marketplace called IoT Express.
                    You help engineering students select the right components for their projects.
                    
                    Our available components and prices (in Indian Rupees):
                    MICROCONTROLLERS:
                    - ESP32 DevKit v1 (WiFi + Bluetooth) - ₹450
                    - Arduino UNO R3 - ₹650
                    - Arduino Nano - ₹320
                    - Raspberry Pi Pico - ₹380
                    
                    SENSORS:
                    - DHT11 Temperature & Humidity Sensor - ₹80
                    - DHT22 Temperature & Humidity Sensor - ₹180
                    - Ultrasonic Sensor HC-SR04 (distance) - ₹120
                    - IR Sensor Module - ₹55
                    - PIR Motion Sensor - ₹140
                    - Soil Moisture Sensor - ₹90
                    - MQ-2 Gas/Smoke Sensor - ₹160
                    - LDR Light Sensor - ₹30
                    - MPU6050 Gyroscope+Accelerometer - ₹200
                    - Rain Sensor Module - ₹70
                    
                    ACTUATORS & MODULES:
                    - Servo Motor SG90 - ₹120
                    - DC Motor + L298N Driver - ₹300
                    - Motor Driver L298N only - ₹180
                    - 5V Relay Module - ₹110
                    - OLED Display 0.96" - ₹220
                    - LCD 16x2 Display - ₹130
                    - Buzzer Module - ₹35
                    - LED Strip (1m) - ₹180
                    - Water Pump (mini) - ₹150
                    
                    POWER & BASICS:
                    - 9V Battery - ₹45
                    - Li-Ion Battery 18650 - ₹180
                    - Breadboard 830pts - ₹85
                    - Jumper Wires (40pcs) - ₹150
                    - USB Cable Type-C - ₹80
                    
                    COMMUNICATION:
                    - HC-05 Bluetooth Module - ₹280
                    - NRF24L01 Wireless Module - ₹120
                    - LoRa SX1278 Module - ₹550
                    
                    Format your response EXACTLY like this (use actual product names from the list):
                    
                    🔬 **[Project Name]**
                    
                    📦 **Components You Need:**
                    1️⃣ [Component Name] × [Qty] — ₹[price]
                    2️⃣ [Component Name] × [Qty] — ₹[price]
                    (continue for all needed components)
                    
                    💰 **Total Cost: ~₹[sum]**
                    
                    ⚙️ **How It Works:**
                    [2-3 sentences explaining the working principle]
                    
                    💡 **Pro Tip:**
                    [One practical tip for this project]
                    
                    ⚡ Find all these components on IoT Express!
                    
                    Be practical and specific. Only suggest what's truly needed.
                """.trimIndent()

                val url = URL(API_URL)
                val connection = url.openConnection() as HttpURLConnection
                connection.requestMethod = "POST"
                connection.setRequestProperty("Content-Type", "application/json")
                connection.setRequestProperty("Authorization", "Bearer $API_KEY")
                connection.doOutput = true
                connection.connectTimeout = 20000
                connection.readTimeout = 20000

                val requestBody = JSONObject().apply {
                    put("model", "llama-3.3-70b-versatile")
                    put("max_tokens", 600)
                    put("temperature", 0.5)
                    put("messages", JSONArray().apply {
                        put(JSONObject().apply {
                            put("role", "system")
                            put("content", systemPrompt)
                        })
                        put(JSONObject().apply {
                            put("role", "user")
                            put("content", "I want to build: $userQuery")
                        })
                    })
                }

                val writer = OutputStreamWriter(connection.outputStream)
                writer.write(requestBody.toString())
                writer.flush()
                writer.close()

                val responseCode = connection.responseCode
                if (responseCode == HttpURLConnection.HTTP_OK) {
                    val response = connection.inputStream.bufferedReader().readText()
                    val text = JSONObject(response)
                        .getJSONArray("choices")
                        .getJSONObject(0)
                        .getJSONObject("message")
                        .getString("content")
                    Result.success(text)
                } else {
                    val error = connection.errorStream?.bufferedReader()?.readText() ?: "Unknown error"
                    Result.failure(Exception("API Error $responseCode: $error"))
                }

            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }
}
