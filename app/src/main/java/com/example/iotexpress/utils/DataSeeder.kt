package com.example.iotexpress.utils

import com.example.iotexpress.models.Category
import com.example.iotexpress.models.Product
import com.google.firebase.firestore.FirebaseFirestore

object DataSeeder {

    private val db = FirebaseFirestore.getInstance()

    fun seedCategories() {
        val categories = listOf(
            Category("Microcontrollers", "💻", "#E8F4FD"),
            Category("Sensors", "📡", "#E8F5E9"),
            Category("Modules", "📟", "#F3E5F5"),
            Category("Robotics", "🤖", "#FFF3E0"),
            Category("Power", "🔋", "#FCE4EC"),
            Category("Displays", "🖥️", "#E0F7FA"),
            Category("Wires", "🔌", "#F1F8E9"),
            Category("Smart Home", "🏠", "#E8EAF6")
        )
        categories.forEach { cat ->
            db.collection("categories").document(cat.name).set(cat)
        }
    }

    fun forceSeedData() {
        seedCategories()
        val products = listOf(
            Product(name = "ESP32 DevKit v1", description = "WiFi + Bluetooth microcontroller. Perfect for IoT projects.",
                category = "Microcontrollers", price = 450.0, originalPrice = 680.0,
                imageUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/2/20/ESP32_Espressif_ESP-WROOM-32_Dev_Board.jpg/440px-ESP32_Espressif_ESP-WROOM-32_Dev_Board.jpg",
                stock = 50, rating = 4.8f, ratingCount = 234, deliveryTime = "30 mins"),
            Product(name = "Arduino UNO R3", description = "Classic Arduino board. Beginner-friendly microcontroller.",
                category = "Microcontrollers", price = 650.0, originalPrice = 850.0,
                imageUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/3/38/Arduino_Uno_-_R3.jpg/440px-Arduino_Uno_-_R3.jpg",
                stock = 45, rating = 4.9f, ratingCount = 512, deliveryTime = "30 mins"),
            Product(name = "DHT11 Sensor", description = "Temperature & Humidity sensor. Low cost and reliable.",
                category = "Sensors", price = 80.0, originalPrice = 120.0,
                imageUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/9/91/DHT11-small.jpg/320px-DHT11-small.jpg",
                stock = 100, rating = 4.5f, ratingCount = 189, deliveryTime = "30 mins"),
            Product(name = "HC-SR04 Ultrasonic", description = "Distance measurement sensor. 2cm to 400cm range.",
                category = "Sensors", price = 120.0, originalPrice = 180.0,
                imageUrl = "https://placehold.co/400x400/1565C0/white?text=HC-SR04",
                stock = 80, rating = 4.6f, ratingCount = 112, deliveryTime = "30 mins"),
            Product(name = "Breadboard 830pts", description = "Solderless breadboard for prototyping circuits.",
                category = "Wires", price = 85.0, originalPrice = 130.0,
                imageUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/7/73/400_points_breadboard.jpg/440px-400_points_breadboard.jpg",
                stock = 60, rating = 4.7f, ratingCount = 98, deliveryTime = "30 mins"),
            Product(name = "Motor Driver L298N", description = "Dual H-bridge motor driver. Controls 2 DC motors.",
                category = "Robotics", price = 180.0, originalPrice = 250.0,
                imageUrl = "https://placehold.co/400x400/B71C1C/white?text=L298N",
                stock = 35, rating = 4.4f, ratingCount = 76, deliveryTime = "30 mins"),
            Product(name = "9V Battery", description = "Standard 9V alkaline battery for electronics projects.",
                category = "Power", price = 45.0, originalPrice = 60.0,
                imageUrl = "https://placehold.co/400x400/4A148C/white?text=9V+Battery",
                stock = 200, rating = 4.3f, ratingCount = 67, deliveryTime = "30 mins"),
            Product(name = "Jumper Wires 40pcs", description = "Male-to-Male jumper wires. Essential for prototyping.",
                category = "Wires", price = 150.0, originalPrice = 200.0,
                imageUrl = "https://placehold.co/400x400/2E7D32/white?text=Jumper+Wires",
                stock = 150, rating = 4.6f, ratingCount = 145, deliveryTime = "30 mins"),
            Product(name = "IR Sensor Module", description = "Infrared obstacle detection sensor for robotics.",
                category = "Sensors", price = 55.0, originalPrice = 80.0,
                imageUrl = "https://placehold.co/400x400/E65100/white?text=IR+Sensor",
                stock = 90, rating = 4.4f, ratingCount = 88, deliveryTime = "30 mins"),
            Product(name = "Servo Motor SG90", description = "Mini servo motor. 0-180 degree rotation.",
                category = "Robotics", price = 120.0, originalPrice = 160.0,
                imageUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/6/6f/Micro_servo_mg90.jpg/320px-Micro_servo_mg90.jpg",
                stock = 70, rating = 4.7f, ratingCount = 156, deliveryTime = "30 mins"),
            Product(name = "HC-05 Bluetooth", description = "Serial Bluetooth module for wireless communication.",
                category = "Modules", price = 280.0, originalPrice = 380.0,
                imageUrl = "https://placehold.co/400x400/1A237E/white?text=HC-05",
                stock = 40, rating = 4.5f, ratingCount = 65, deliveryTime = "30 mins"),
            Product(name = "PIR Motion Sensor", description = "Passive infrared sensor for motion detection. Smart home ready.",
                category = "Smart Home", price = 140.0, originalPrice = 190.0,
                imageUrl = "https://placehold.co/400x400/00695C/white?text=PIR+Sensor",
                stock = 55, rating = 4.6f, ratingCount = 78, deliveryTime = "30 mins"),
            Product(name = "OLED Display 0.96\"", description = "128x64 I2C OLED display. Clear and bright.",
                category = "Displays", price = 220.0, originalPrice = 300.0,
                imageUrl = "https://placehold.co/400x400/212121/white?text=OLED+0.96",
                stock = 30, rating = 4.8f, ratingCount = 91, deliveryTime = "30 mins"),
            Product(name = "5V Relay Module", description = "Single channel relay for controlling AC appliances.",
                category = "Smart Home", price = 110.0, originalPrice = 150.0,
                imageUrl = "https://placehold.co/400x400/33691E/white?text=Relay",
                stock = 65, rating = 4.5f, ratingCount = 54, deliveryTime = "30 mins")
        )

        // Clear then reseed
        db.collection("products").get().addOnSuccessListener { snap ->
            snap.documents.forEach { it.reference.delete() }
            products.forEach { product ->
                db.collection("products").add(product)
            }
        }
    }
}
