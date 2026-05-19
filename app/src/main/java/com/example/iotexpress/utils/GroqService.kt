package com.example.iotexpress.utils

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

// Data class representing one parsed component from Groq response
data class ProjectComponent(
    val name: String,
    val qty: Int,
    val unitPrice: Int,
    val totalPrice: Int,
    val rentPerDay: Int
)

// Full parsed project plan
data class ProjectPlan(
    val projectName: String,
    val overview: String,
    val difficulty: String,       // Beginner / Intermediate / Advanced
    val duration: String,         // e.g. "2–3 days"
    val components: List<ProjectComponent>,
    val totalBuyPrice: Int,
    val totalRentPrice: Int,      // total rent for 7 days
    val softwareTools: String,
    val steps: String,
    val githubRef: String,
    val youtubeRef: String,
    val rawText: String           // full formatted string for display
)

object GroqService {

    // ⚠️ Paste your key from console.groq.com
    private const val API_KEY = ""
    private const val API_URL = "https://api.groq.com/openai/v1/chat/completions"

    // IoT Express product catalogue with prices
    // These are IoT Express prices — 5-10% cheaper than Indian market (Robu/ElectronicsComp)
    val CATALOGUE = mapOf(
        "ESP32 DevKit v1"           to Triple(450,  "Microcontrollers", 30),
        "Arduino UNO R3"            to Triple(580,  "Microcontrollers", 40),
        "Arduino Nano"              to Triple(290,  "Microcontrollers", 25),
        "Raspberry Pi Pico"         to Triple(340,  "Microcontrollers", 30),
        "NodeMCU ESP8266"           to Triple(320,  "Microcontrollers", 25),
        "DHT11 Sensor"              to Triple(75,   "Sensors",          8),
        "DHT22 Sensor"              to Triple(160,  "Sensors",          15),
        "HC-SR04 Ultrasonic Sensor" to Triple(110,  "Sensors",          10),
        "IR Sensor Module"          to Triple(50,   "Sensors",          5),
        "PIR Motion Sensor"         to Triple(125,  "Sensors",          12),
        "Soil Moisture Sensor"      to Triple(80,   "Sensors",          8),
        "MQ-2 Gas Sensor"           to Triple(145,  "Sensors",          12),
        "LDR Light Sensor"          to Triple(25,   "Sensors",          3),
        "MPU6050 Gyroscope"         to Triple(180,  "Sensors",          15),
        "Rain Sensor Module"        to Triple(65,   "Sensors",          6),
        "Servo Motor SG90"          to Triple(110,  "Robotics",         10),
        "L298N Motor Driver"        to Triple(165,  "Robotics",         15),
        "5V Relay Module"           to Triple(95,   "Modules",          8),
        "OLED Display 0.96\""       to Triple(195,  "Displays",         18),
        "LCD 16x2 Display"          to Triple(120,  "Displays",         10),
        "Buzzer Module"             to Triple(30,   "Modules",          3),
        "LED Strip 1m"              to Triple(165,  "Smart Home",       15),
        "Mini Water Pump"           to Triple(135,  "Modules",          12),
        "9V Battery"                to Triple(40,   "Power",            0),
        "Li-Ion Battery 18650"      to Triple(160,  "Power",            0),
        "Breadboard 830pts"         to Triple(80,   "Wires",            7),
        "Jumper Wires 40pcs"        to Triple(135,  "Wires",            12),
        "USB Cable Type-C"          to Triple(70,   "Wires",            0),
        "HC-05 Bluetooth Module"    to Triple(255,  "Modules",          22),
        "NRF24L01 Wireless Module"  to Triple(110,  "Modules",          10),
        "LoRa SX1278 Module"        to Triple(490,  "Modules",          45)
    )

    suspend fun getProjectPlan(userQuery: String): Result<ProjectPlan> {
        return withContext(Dispatchers.IO) {
            try {
                val catalogueList = CATALOGUE.entries.joinToString("\n") { (name, triple) ->
                    "- $name | ₹${triple.first} buy | ₹${triple.third}/day rent | Category: ${triple.second}"
                }

                val systemPrompt = """
You are the AI Project Builder for IoT Express, an IoT components marketplace in India.
A student has described a project. Return ONLY a valid JSON object — no markdown, no explanation, just raw JSON.

IoT Express catalogue (use EXACT names from this list):
$catalogueList

Rules:
1. Only use components from the catalogue above. Use exact names.
2. Quantities must be realistic (e.g. smart irrigation needs 2 soil sensors, not 10).
3. Prices come from the catalogue — never invent prices.
4. Difficulty: "Beginner", "Intermediate", or "Advanced"
5. Duration: realistic time like "1–2 days", "3–5 days", "1 week"
6. steps: numbered implementation steps as a single string with \n between steps
7. githubRef and youtubeRef: suggest realistic search terms (e.g. "arduino smart irrigation github")

Return exactly this JSON structure:
{
  "projectName": "Smart Irrigation System",
  "overview": "2-3 sentence project description",
  "difficulty": "Beginner",
  "duration": "2-3 days",
  "softwareTools": "Arduino IDE, Fritzing",
  "steps": "1. Connect soil sensor to Arduino\n2. Upload code\n3. Test relay",
  "githubRef": "arduino smart irrigation system github",
  "youtubeRef": "smart irrigation system arduino tutorial",
  "components": [
    {"name": "Arduino UNO R3", "qty": 1},
    {"name": "Soil Moisture Sensor", "qty": 2},
    {"name": "5V Relay Module", "qty": 1},
    {"name": "Mini Water Pump", "qty": 1},
    {"name": "Breadboard 830pts", "qty": 1},
    {"name": "Jumper Wires 40pcs", "qty": 1}
  ]
}
                """.trimIndent()

                val url = URL(API_URL)
                val conn = url.openConnection() as HttpURLConnection
                conn.requestMethod = "POST"
                conn.setRequestProperty("Content-Type", "application/json")
                conn.setRequestProperty("Authorization", "Bearer $API_KEY")
                conn.doOutput = true
                conn.connectTimeout = 25000
                conn.readTimeout = 25000

                val body = JSONObject().apply {
                    put("model", "llama-3.3-70b-versatile")
                    put("max_tokens", 1200)
                    put("temperature", 0.3)
                    put("messages", JSONArray().apply {
                        put(JSONObject().apply {
                            put("role", "system")
                            put("content", systemPrompt)
                        })
                        put(JSONObject().apply {
                            put("role", "user")
                            put("content", "Project: $userQuery")
                        })
                    })
                }

                val writer = OutputStreamWriter(conn.outputStream)
                writer.write(body.toString())
                writer.flush(); writer.close()

                if (conn.responseCode == HttpURLConnection.HTTP_OK) {
                    val raw = conn.inputStream.bufferedReader().readText()
                    val content = JSONObject(raw)
                        .getJSONArray("choices")
                        .getJSONObject(0)
                        .getJSONObject("message")
                        .getString("content")
                        .trim()

                    val plan = parseProjectPlan(content)
                    Result.success(plan)
                } else {
                    val err = conn.errorStream?.bufferedReader()?.readText() ?: "Unknown"
                    Result.failure(Exception("API Error ${conn.responseCode}: $err"))
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }

    private fun parseProjectPlan(jsonStr: String): ProjectPlan {
        // Strip markdown fences if present
        val clean = jsonStr
            .replace("```json", "")
            .replace("```", "")
            .trim()

        val j = JSONObject(clean)
        val componentsArray = j.getJSONArray("components")
        val parsedComponents = mutableListOf<ProjectComponent>()
        var totalBuy = 0
        var totalRent = 0

        for (i in 0 until componentsArray.length()) {
            val item = componentsArray.getJSONObject(i)
            val name = item.getString("name")
            val qty = item.optInt("qty", 1)
            val catalogEntry = CATALOGUE[name]
            val unitPrice = catalogEntry?.first ?: 0
            val rentPerDay = catalogEntry?.third ?: 0
            val itemTotal = unitPrice * qty
            val rentTotal = rentPerDay * qty * 7  // 7-day rent
            totalBuy += itemTotal
            totalRent += rentTotal
            parsedComponents.add(ProjectComponent(name, qty, unitPrice, itemTotal, rentPerDay))
        }

        // Build display string
        val sb = StringBuilder()
        sb.append("🚀 ${j.optString("projectName", "IoT Project")}\n\n")
        sb.append("📋 Overview\n${j.optString("overview", "")}\n\n")
        sb.append("⚡ Difficulty: ${j.optString("difficulty", "Intermediate")}   ")
        sb.append("⏱ Duration: ${j.optString("duration", "2-3 days")}\n\n")
        sb.append("📦 Components Required:\n")
        parsedComponents.forEach { c ->
            sb.append("• ${c.name} × ${c.qty}  →  ₹${c.totalPrice}\n")
        }
        sb.append("\n💰 Total Buy: ₹$totalBuy\n")
        sb.append("📅 Total Rent (7 days): ₹$totalRent\n\n")
        sb.append("🛠 Software/Tools: ${j.optString("softwareTools", "Arduino IDE")}\n\n")
        sb.append("📝 Steps:\n${j.optString("steps", "")}\n\n")
        sb.append("🔗 GitHub: Search \"${j.optString("githubRef", "")}\"\n")
        sb.append("▶️  YouTube: Search \"${j.optString("youtubeRef", "")}\"")

        return ProjectPlan(
            projectName   = j.optString("projectName", "IoT Project"),
            overview      = j.optString("overview", ""),
            difficulty    = j.optString("difficulty", "Intermediate"),
            duration      = j.optString("duration", "2-3 days"),
            components    = parsedComponents,
            totalBuyPrice = totalBuy,
            totalRentPrice= totalRent,
            softwareTools = j.optString("softwareTools", "Arduino IDE"),
            steps         = j.optString("steps", ""),
            githubRef     = j.optString("githubRef", ""),
            youtubeRef    = j.optString("youtubeRef", ""),
            rawText       = sb.toString()
        )
    }
}