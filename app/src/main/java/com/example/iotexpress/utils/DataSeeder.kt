package com.example.iotexpress.utils

import com.example.iotexpress.models.Category
import com.example.iotexpress.models.Product
import com.google.firebase.firestore.FirebaseFirestore

object DataSeeder {

    private val db = FirebaseFirestore.getInstance()

    fun seedCategories() {
        val categories = listOf(
            Category("Microcontrollers", "💻", "#E8F4FD"),
            Category("Sensors",          "📡", "#E8F5E9"),
            Category("Modules",          "📟", "#F3E5F5"),
            Category("Robotics",         "🤖", "#FFF3E0"),
            Category("Power",            "🔋", "#FCE4EC"),
            Category("Displays",         "🖥️", "#E0F7FA"),
            Category("Wires",            "🔌", "#F1F8E9"),
            Category("Smart Home",       "🏠", "#E8EAF6")
        )
        categories.forEach { cat ->
            db.collection("categories").document(cat.name).set(cat)
        }
    }

    fun forceSeedData() {
        seedCategories()
        val products = listOf(
            Product(name = "ESP32 DevKit v1",
                description = "WiFi + Bluetooth microcontroller. Perfect for IoT projects.",
                category = "Microcontrollers", price = 450.0, originalPrice = 680.0,
                imageUrl = ProductImages.ESP32_DevKit_v1,
                stock = 50, rating = 4.8f, ratingCount = 234, deliveryTime = "30 mins"),
            Product(name = "Arduino UNO R3",
                description = "Classic Arduino board. Best beginner microcontroller.",
                category = "Microcontrollers", price = 580.0, originalPrice = 850.0,
                imageUrl = ProductImages.Arduino_UNO_R3,
                stock = 45, rating = 4.9f, ratingCount = 512, deliveryTime = "30 mins"),
            Product(name = "Arduino Nano",
                description = "Compact Arduino board. Breadboard friendly.",
                category = "Microcontrollers", price = 290.0, originalPrice = 420.0,
                imageUrl = ProductImages.Arduino_UNO_R3,
                stock = 60, rating = 4.7f, ratingCount = 198, deliveryTime = "30 mins"),
            Product(name = "Raspberry Pi Pico",
                description = "RP2040 based board. Supports MicroPython and C++.",
                category = "Microcontrollers", price = 340.0, originalPrice = 480.0,
                imageUrl = ProductImages.ESP32_DevKit_v1,
                stock = 40, rating = 4.6f, ratingCount = 143, deliveryTime = "30 mins"),
            Product(name = "DHT11 Sensor",
                description = "Temperature & Humidity sensor. Low cost and reliable.",
                category = "Sensors", price = 75.0, originalPrice = 120.0,
                imageUrl = ProductImages.DHT11_Sensor,
                stock = 100, rating = 4.5f, ratingCount = 189, deliveryTime = "30 mins"),
            Product(name = "DHT22 Sensor",
                description = "High accuracy temperature & humidity sensor.",
                category = "Sensors", price = 160.0, originalPrice = 220.0,
                imageUrl = ProductImages.DHT11_Sensor,
                stock = 70, rating = 4.7f, ratingCount = 134, deliveryTime = "30 mins"),
            Product(name = "HC-SR04 Ultrasonic",
                description = "Distance measurement sensor. 2cm to 400cm range.",
                category = "Sensors", price = 110.0, originalPrice = 180.0,
                imageUrl = ProductImages.HC_SR04_Ultrasonic,
                stock = 80, rating = 4.6f, ratingCount = 112, deliveryTime = "30 mins"),
            Product(name = "IR Sensor Module",
                description = "Infrared obstacle detection sensor for robotics.",
                category = "Sensors", price = 50.0, originalPrice = 80.0,
                imageUrl = ProductImages.IR_Sensor_Module,
                stock = 90, rating = 4.4f, ratingCount = 88, deliveryTime = "30 mins"),
            Product(name = "PIR Motion Sensor",
                description = "Passive infrared sensor for motion detection.",
                category = "Smart Home", price = 125.0, originalPrice = 190.0,
                imageUrl = ProductImages.IR_Sensor_Module,
                stock = 55, rating = 4.6f, ratingCount = 78, deliveryTime = "30 mins"),
            Product(name = "Soil Moisture Sensor",
                description = "Detects water content in soil. For smart irrigation.",
                category = "Sensors", price = 80.0, originalPrice = 120.0,
                imageUrl = ProductImages.IR_Sensor_Module,
                stock = 85, rating = 4.4f, ratingCount = 62, deliveryTime = "30 mins"),
            Product(name = "Servo Motor SG90",
                description = "Mini servo motor. 0-180 degree rotation.",
                category = "Robotics", price = 110.0, originalPrice = 160.0,
                imageUrl = ProductImages.Servo_Motor_SG90,
                stock = 70, rating = 4.7f, ratingCount = 156, deliveryTime = "30 mins"),
            Product(name = "Motor Driver L298N",
                description = "Dual H-bridge motor driver. Controls 2 DC motors.",
                category = "Robotics", price = 165.0, originalPrice = 250.0,
                imageUrl = ProductImages.Motor_Driver_L298N,
                stock = 35, rating = 4.4f, ratingCount = 76, deliveryTime = "30 mins"),
            Product(name = "Breadboard 830pts",
                description = "Solderless breadboard for prototyping circuits.",
                category = "Wires", price = 80.0, originalPrice = 130.0,
                imageUrl = ProductImages.Breadboard_830pts,
                stock = 60, rating = 4.7f, ratingCount = 98, deliveryTime = "30 mins"),
            Product(name = "HC-05 Bluetooth",
                description = "Serial Bluetooth module for wireless communication.",
                category = "Modules", price = 255.0, originalPrice = 380.0,
                imageUrl = ProductImages.HC05_Bluetooth,
                stock = 40, rating = 4.5f, ratingCount = 65, deliveryTime = "30 mins"),
            Product(name = "Jumper Wires 40pcs",
                description = "Male-to-Male jumper wires. Essential for prototyping.",
                category = "Wires", price = 135.0, originalPrice = 200.0,
                imageUrl = ProductImages.Jumper_Wires_40pcs,
                stock = 150, rating = 4.6f, ratingCount = 145, deliveryTime = "30 mins"),
            Product(name = "5V Relay Module",
                description = "Single channel relay for controlling AC appliances.",
                category = "Smart Home", price = 95.0, originalPrice = 150.0,
                imageUrl = ProductImages.Motor_Driver_L298N,
                stock = 65, rating = 4.5f, ratingCount = 54, deliveryTime = "30 mins"),
            Product(name = "9V Battery",
                description = "Standard 9V alkaline battery for electronics projects.",
                category = "Power", price = 40.0, originalPrice = 65.0,
                imageUrl = ProductImages.Battery_9V,
                stock = 200, rating = 4.3f, ratingCount = 67, deliveryTime = "30 mins")
        )

        db.collection("products").get().addOnSuccessListener { snap ->
            snap.documents.forEach { it.reference.delete() }
            products.forEach { product ->
                // ✅ KEY FIX: after inserting, update productId field = document ID
                val ref = db.collection("products").document()
                val withId = product.copy(id = ref.id, productId = ref.id)
                ref.set(withId)
            }
        }
    }
}