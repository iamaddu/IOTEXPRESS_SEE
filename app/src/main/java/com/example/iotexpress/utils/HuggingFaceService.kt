package com.example.iotexpress.utils

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL

data class ComponentResult(
    val name: String,
    val confidence: Int,
    val description: String,
    val specs: String,
    val buyPrice: Int,
    val rentPerDay: Int,
    val category: String,
    val alternatives: List<String>,
    val isInStock: Boolean,
    val lowConfidence: Boolean   // true if < 40%
)

object HuggingFaceService {

    // ⚠️ Get free token: https://huggingface.co/settings/tokens
    private const val API_KEY = ""
    private const val MODEL_URL =
        "https://router.huggingface.co/hf-inference/models/google/vit-base-patch16-224"

    // Complete IoT component database
    private data class ComponentInfo(
        val displayName: String,
        val description: String,
        val specs: String,
        val buyPrice: Int,
        val rentPerDay: Int,
        val category: String,
        val alternatives: List<String>
    )

    private val IOT_COMPONENTS = mapOf(
        // -- Microcontrollers --
        "arduino uno" to ComponentInfo(
            "Arduino UNO R3",
            "The most popular microcontroller board for beginners and students. Perfect for learning electronics and IoT projects.",
            "ATmega328P | 14 Digital I/O | 6 Analog | 16MHz | 5V | USB-B",
            580, 40, "Microcontrollers",
            listOf("Arduino Nano", "NodeMCU ESP8266", "ESP32 DevKit v1")
        ),
        "arduino nano" to ComponentInfo(
            "Arduino Nano",
            "Compact Arduino board ideal for space-constrained projects. All features of UNO in a breadboard-friendly form.",
            "ATmega328P | 22 I/O pins | Mini-USB | 5V | 16MHz",
            290, 25, "Microcontrollers",
            listOf("Arduino UNO R3", "NodeMCU ESP8266", "Raspberry Pi Pico")
        ),
        "esp32" to ComponentInfo(
            "ESP32 DevKit v1",
            "Powerful dual-core microcontroller with built-in WiFi and Bluetooth. Best choice for IoT and smart home projects.",
            "Dual-core 240MHz | WiFi 802.11 | BT 4.2 | 30 GPIO | 3.3V",
            450, 30, "Microcontrollers",
            listOf("NodeMCU ESP8266", "Arduino UNO R3", "Raspberry Pi Pico")
        ),
        "nodemcu" to ComponentInfo(
            "NodeMCU ESP8266",
            "WiFi-enabled microcontroller. Great for IoT projects requiring internet connectivity at a low price.",
            "ESP8266 | WiFi 802.11 | 11 GPIO | 80/160MHz | 3.3V",
            320, 25, "Microcontrollers",
            listOf("ESP32 DevKit v1", "Arduino UNO R3", "Raspberry Pi Pico")
        ),
        "raspberry pi pico" to ComponentInfo(
            "Raspberry Pi Pico",
            "Affordable RP2040-based board with excellent performance. Great for both beginners and professionals.",
            "RP2040 | Dual-core ARM | 26 GPIO | USB | 3.3V | MicroPython",
            340, 30, "Microcontrollers",
            listOf("Arduino Nano", "ESP32 DevKit v1", "NodeMCU ESP8266")
        ),

        // -- Sensors --
        "dht11" to ComponentInfo(
            "DHT11 Sensor",
            "Basic temperature and humidity sensor. Ideal for weather stations and environment monitoring projects.",
            "Temp: 0–50°C ±2°C | Humidity: 20–90% ±5% | 3-5V | Digital",
            75, 8, "Sensors",
            listOf("DHT22 Sensor", "BME280", "SHT31")
        ),
        "dht22" to ComponentInfo(
            "DHT22 Sensor",
            "Higher accuracy temperature and humidity sensor than DHT11. Ideal for precision monitoring applications.",
            "Temp: -40–80°C ±0.5°C | Humidity: 0–100% ±2% | 3-5V",
            160, 15, "Sensors",
            listOf("DHT11 Sensor", "BME280", "SHT31")
        ),
        "ultrasonic" to ComponentInfo(
            "HC-SR04 Ultrasonic Sensor",
            "Distance measuring sensor using ultrasonic waves. Used in obstacle avoidance, level detection, and robotics.",
            "Range: 2cm–400cm | Accuracy: 3mm | 5V | Trigger+Echo pins",
            110, 10, "Sensors",
            listOf("IR Sensor Module", "VL53L0X ToF Sensor")
        ),
        "pir" to ComponentInfo(
            "PIR Motion Sensor",
            "Passive infrared sensor that detects human movement. Perfect for security systems and automatic lighting.",
            "Range: up to 7m | 110° FOV | 5V | Digital output | Adjustable sensitivity",
            125, 12, "Sensors",
            listOf("IR Sensor Module", "Microwave Motion Sensor")
        ),
        "soil moisture" to ComponentInfo(
            "Soil Moisture Sensor",
            "Detects water content in soil. Essential for smart irrigation and plant monitoring projects.",
            "Analog + Digital output | 3.3V–5V | Corrosion-resistant probes",
            80, 8, "Sensors",
            listOf("Capacitive Soil Sensor", "DHT11 Sensor")
        ),
        "relay" to ComponentInfo(
            "5V Relay Module",
            "Electrically controlled switch that lets a microcontroller control high-voltage AC/DC devices safely.",
            "5V coil | 10A/250VAC | Optocoupler isolated | LED indicator",
            95, 8, "Modules",
            listOf("Solid State Relay", "L298N Motor Driver")
        ),
        "breadboard" to ComponentInfo(
            "Breadboard 830pts",
            "Solderless prototyping board. Essential for building and testing circuits without permanent connections.",
            "830 tie-points | Standard 0.1\" pitch | 4 power rails | ABS plastic",
            80, 7, "Wires",
            listOf("Mini Breadboard 400pts", "PCB Board")
        ),
        "servo" to ComponentInfo(
            "Servo Motor SG90",
            "Small and lightweight servo motor with 180° rotation. Used in robotics, RC vehicles, and automation.",
            "Torque: 1.8 kg·cm | Speed: 0.1 sec/60° | 4.8V–6V | PWM control",
            110, 10, "Robotics",
            listOf("MG996R Servo", "Stepper Motor 28BYJ-48")
        ),
        "l298n" to ComponentInfo(
            "L298N Motor Driver",
            "Dual H-bridge driver for controlling two DC motors or one stepper motor. Used in robotics and vehicles.",
            "2A per channel | 5–35V motor voltage | PWM speed control | Built-in regulator",
            165, 15, "Robotics",
            listOf("L293D Motor Driver", "TB6612FNG Driver")
        ),
        "bluetooth" to ComponentInfo(
            "HC-05 Bluetooth Module",
            "Classic Bluetooth serial module for wireless communication between microcontrollers and smartphones.",
            "Bluetooth 2.0 | Range: 10m | 3.3V–5V | AT command config | UART",
            255, 22, "Modules",
            listOf("HC-06 Bluetooth", "ESP32 DevKit v1 (built-in BT)")
        ),
        "ir sensor" to ComponentInfo(
            "IR Sensor Module",
            "Infrared obstacle detection and line-following sensor. Widely used in robotics and automation.",
            "Range: 2–30cm | Digital output | 3.3V–5V | Adjustable via potentiometer",
            50, 5, "Sensors",
            listOf("HC-SR04 Ultrasonic Sensor", "PIR Motion Sensor")
        ),
        "lcd" to ComponentInfo(
            "LCD 16x2 Display",
            "Classic character display showing 2 lines of 16 characters. Used in menus, status displays, and readouts.",
            "16×2 characters | Backlight | I2C adapter supported | 5V | HD44780",
            120, 10, "Displays",
            listOf("OLED Display 0.96\"", "7-Segment Display")
        ),
        "oled" to ComponentInfo(
            "OLED Display 0.96\"",
            "Crisp high-contrast organic LED display. Ideal for compact UIs in wearables and IoT devices.",
            "128×64 px | I2C/SPI | 3.3V–5V | SSD1306 driver | Self-lit pixels",
            195, 18, "Displays",
            listOf("LCD 16x2 Display", "TFT 1.8\" Display")
        ),
        "jumper" to ComponentInfo(
            "Jumper Wires 40pcs",
            "Essential connecting wires for breadboard prototyping. Available in M-M, M-F, and F-F types.",
            "40 pieces | 20cm length | M-M/M-F/F-F | PVC insulated | 28 AWG",
            135, 0, "Wires",
            listOf("Dupont Wires", "Ribbon Cable")
        ),
        "water pump" to ComponentInfo(
            "Mini Water Pump",
            "Small submersible DC pump for irrigation, fountains, and aquariums. Easy to integrate with relay modules.",
            "5V–12V | 120L/h flow rate | Submersible | 2-pin DC motor",
            135, 12, "Modules",
            listOf("Peristaltic Pump", "Solenoid Valve")
        ),
        "mq2" to ComponentInfo(
            "MQ-2 Gas Sensor",
            "Detects LPG, smoke, alcohol, propane, and other combustible gases. Ideal for safety and smoke alarm systems.",
            "Analog + Digital output | 5V | Sensitive to: LPG, smoke, alcohol | Warm-up 20s",
            145, 12, "Sensors",
            listOf("MQ-135 Air Quality", "MQ-7 CO Sensor")
        ),

        // Fallback generic terms
        "circuit board" to ComponentInfo(
            "Arduino UNO R3",
            "Identified as a circuit board — most likely an Arduino or similar microcontroller development board.",
            "See specific board for full specs",
            580, 40, "Microcontrollers",
            listOf("ESP32 DevKit v1", "Arduino Nano", "NodeMCU ESP8266")
        ),
        "electronic device" to ComponentInfo(
            "ESP32 DevKit v1",
            "Generic electronic device detected — likely a microcontroller or development board.",
            "See specific board for full specs",
            450, 30, "Microcontrollers",
            listOf("Arduino UNO R3", "NodeMCU ESP8266", "Arduino Nano")
        )
    )

    suspend fun identifyComponent(imageBytes: ByteArray): Result<ComponentResult> {
        return withContext(Dispatchers.IO) {
            try {
                val url = URL(MODEL_URL)
                val conn = url.openConnection() as HttpURLConnection
                conn.requestMethod = "POST"
                conn.setRequestProperty("Authorization", "Bearer $API_KEY")
                conn.setRequestProperty("Content-Type", "application/octet-stream")
                conn.doOutput = true
                conn.connectTimeout = 30_000
                conn.readTimeout = 30_000
                conn.outputStream.use { it.write(imageBytes) }

                val code = conn.responseCode
                if (code == HttpURLConnection.HTTP_OK) {
                    val text = conn.inputStream.bufferedReader().readText()
                    val result = parseAndMap(text)
                    Result.success(result)
                } else {
                    val err = conn.errorStream?.bufferedReader()?.readText() ?: "Unknown"
                    if (code == 503) Result.failure(Exception("Model warming up. Please wait 20s and retry."))
                    else Result.failure(Exception("Error $code: $err"))
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }

    private fun parseAndMap(json: String): ComponentResult {
        val array = JSONArray(json)
        if (array.length() == 0) return lowConfidenceResult()

        val topLabel = array.getJSONObject(0).getString("label").lowercase()
        val topScore = array.getJSONObject(0).getDouble("score")
        val confidence = (topScore * 100).toInt()

        if (confidence < 30) return lowConfidenceResult()

        // Try to match label against IoT component database
        val matchedKey = IOT_COMPONENTS.keys.firstOrNull { key ->
            topLabel.contains(key) || key.split(" ").any { word -> topLabel.contains(word) && word.length > 3 }
        }

        // Also check labels 2 and 3 if top match fails
        val fallbackKey = if (matchedKey == null && array.length() > 1) {
            val secondLabel = array.getJSONObject(1).getString("label").lowercase()
            IOT_COMPONENTS.keys.firstOrNull { key ->
                secondLabel.contains(key) || key.split(" ").any { word -> secondLabel.contains(word) && word.length > 3 }
            }
        } else null

        val finalKey = matchedKey ?: fallbackKey

        return if (finalKey != null) {
            val info = IOT_COMPONENTS[finalKey]!!
            ComponentResult(
                name        = info.displayName,
                confidence  = confidence,
                description = info.description,
                specs       = info.specs,
                buyPrice    = info.buyPrice,
                rentPerDay  = info.rentPerDay,
                category    = info.category,
                alternatives= info.alternatives,
                isInStock   = true,
                lowConfidence = confidence < 55
            )
        } else {
            // No IoT match found — show generic result with low confidence warning
            ComponentResult(
                name        = topLabel.replaceFirstChar { it.uppercase() },
                confidence  = confidence,
                description = "Component not found in IoT Express catalogue. Try a clearer photo.",
                specs       = "N/A",
                buyPrice    = 0,
                rentPerDay  = 0,
                category    = "Unknown",
                alternatives= listOf("Arduino UNO R3", "ESP32 DevKit v1", "NodeMCU ESP8266"),
                isInStock   = false,
                lowConfidence = true
            )
        }
    }

    private fun lowConfidenceResult() = ComponentResult(
        name        = "Unknown Component",
        confidence  = 0,
        description = "Could not identify the component with enough confidence.",
        specs       = "N/A",
        buyPrice    = 0,
        rentPerDay  = 0,
        category    = "Unknown",
        alternatives= listOf("Arduino UNO R3", "ESP32 DevKit v1", "NodeMCU ESP8266"),
        isInStock   = false,
        lowConfidence = true
    )
}