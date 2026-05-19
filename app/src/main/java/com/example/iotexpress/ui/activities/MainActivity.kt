package com.example.iotexpress.ui.activities

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.example.iotexpress.R
import com.example.iotexpress.databinding.ActivityMainBinding
import com.example.iotexpress.ui.fragments.CartFragment
import com.example.iotexpress.ui.fragments.HomeFragment
import com.example.iotexpress.ui.fragments.OrdersFragment
import com.example.iotexpress.ui.fragments.ProfileFragment

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    // ✅ Create once, reuse — never recreate on tab switch
    private val homeFragment = HomeFragment()
    private val cartFragment = CartFragment()
    private val ordersFragment = OrdersFragment()
    private val profileFragment = ProfileFragment()

    private var activeFragment: Fragment = homeFragment

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // ✅ Add all fragments once at start, hide all except home
        supportFragmentManager.beginTransaction().apply {
            add(R.id.fragmentContainer, homeFragment, "home")
            add(R.id.fragmentContainer, cartFragment, "cart")
            add(R.id.fragmentContainer, ordersFragment, "orders")
            add(R.id.fragmentContainer, profileFragment, "profile")
            hide(cartFragment)
            hide(ordersFragment)
            hide(profileFragment)
        }.commit()

        binding.bottomNav.setOnItemSelectedListener { item ->
            val target: Fragment = when (item.itemId) {
                R.id.nav_home -> homeFragment
                R.id.nav_cart -> cartFragment
                R.id.nav_orders -> ordersFragment
                R.id.nav_profile -> profileFragment
                else -> homeFragment
            }
            // ✅ Just show/hide — no destroy, no recreate
            supportFragmentManager.beginTransaction()
                .hide(activeFragment)
                .show(target)
                .commit()
            activeFragment = target
            true
        }

        handleCameraSearch(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleCameraSearch(intent)
    }

    private fun handleCameraSearch(intent: Intent) {
        intent.getStringExtra("search_query")?.let { query ->
            binding.bottomNav.selectedItemId = R.id.nav_home
            binding.root.post {
                homeFragment.setSearchQuery(query)
            }
        }
    }
}