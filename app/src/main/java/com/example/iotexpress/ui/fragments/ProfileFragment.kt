package com.example.iotexpress.ui.fragments

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.util.Base64
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import com.bumptech.glide.Glide
import com.bumptech.glide.load.resource.bitmap.CircleCrop
import com.example.iotexpress.databinding.FragmentProfileBinding
import com.example.iotexpress.ui.activities.AIAssistantActivity
import com.example.iotexpress.ui.activities.AddProductActivity
import com.example.iotexpress.ui.activities.AdminActivity
import com.example.iotexpress.ui.activities.DemandInsightsActivity
import com.example.iotexpress.ui.activities.LoginActivity
import com.example.iotexpress.ui.activities.MyRentalsActivity
import com.example.iotexpress.ui.activities.RentalListActivity
import com.example.iotexpress.ui.activities.SellerDashboardActivity
import com.example.iotexpress.ui.activities.WishlistActivity
import com.google.firebase.auth.FirebaseAuth
import java.io.ByteArrayOutputStream
import com.example.iotexpress.ui.activities.ComponentScannerActivity

class ProfileFragment : Fragment() {

    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!

    // ✅ Gallery image picker
    private val pickImageLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            result.data?.data?.let { uri -> savePhotoFromGallery(uri) }
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val prefs = requireContext().getSharedPreferences("IotExpressPrefs", Context.MODE_PRIVATE)
        val user = FirebaseAuth.getInstance().currentUser
        val email = user?.email ?: prefs.getString("userEmail", "") ?: ""
        val name = user?.displayName ?: prefs.getString("userName", "User") ?: "User"
        val savedRole = prefs.getString("userRole", "buyer") ?: "buyer"

        val isAdmin = email.equals("admin@iotexpress.com", ignoreCase = true) || savedRole == "admin"
        val isSeller = savedRole == "seller"

        binding.tvName.text = name
        binding.tvEmail.text = email
        binding.tvAvatar.text = name.firstOrNull()?.uppercaseChar()?.toString() ?: "U"

        // ✅ Load saved photo (stored as base64)
        val photoBase64 = prefs.getString("profilePhotoBase64", null)
        if (!photoBase64.isNullOrEmpty()) {
            loadPhotoFromBase64(photoBase64)
        } else {
            val photoUrl = user?.photoUrl?.toString()
            if (!photoUrl.isNullOrEmpty()) {
                binding.ivProfilePic.visibility = View.VISIBLE
                binding.tvAvatar.visibility = View.GONE
                Glide.with(this).load(photoUrl).transform(CircleCrop()).into(binding.ivProfilePic)
            }
        }

        // ✅ Tap camera icon — opens GALLERY directly (no URL paste)
        binding.btnChangePic.setOnClickListener {
            val intent = Intent(Intent.ACTION_PICK).apply { type = "image/*" }
            pickImageLauncher.launch(intent)
        }
        binding.tvAvatar.setOnClickListener {
            val intent = Intent(Intent.ACTION_PICK).apply { type = "image/*" }
            pickImageLauncher.launch(intent)
        }
        binding.ivProfilePic.setOnClickListener {
            val intent = Intent(Intent.ACTION_PICK).apply { type = "image/*" }
            pickImageLauncher.launch(intent)
        }

        // MY ACCOUNT buttons
        binding.btnAI.setOnClickListener { startActivity(Intent(requireContext(), AIAssistantActivity::class.java)) }
        binding.btnScanner.setOnClickListener { startActivity(Intent(requireContext(), ComponentScannerActivity::class.java)) }
        binding.btnRentals.setOnClickListener { startActivity(Intent(requireContext(), RentalListActivity::class.java)) }
        binding.btnMyRentals.setOnClickListener { startActivity(Intent(requireContext(), MyRentalsActivity::class.java)) }
        binding.btnWishlist.setOnClickListener { startActivity(Intent(requireContext(), WishlistActivity::class.java)) }

        // SELLER PORTAL — only for sellers
        if (isSeller) {
            binding.tvSellerHeader.visibility = View.VISIBLE
            binding.layoutSeller.visibility = View.VISIBLE
            binding.btnSellerDashboard.setOnClickListener { startActivity(Intent(requireContext(), SellerDashboardActivity::class.java)) }
            binding.btnAddProduct.setOnClickListener { startActivity(Intent(requireContext(), AddProductActivity::class.java)) }
        } else {
            binding.tvSellerHeader.visibility = View.GONE
            binding.layoutSeller.visibility = View.GONE
        }

        // ADMIN PANEL — only for admin
        if (isAdmin) {
            binding.tvAdminHeader.visibility = View.VISIBLE
            binding.layoutAdmin.visibility = View.VISIBLE
            binding.btnAdmin.setOnClickListener { startActivity(Intent(requireContext(), AdminActivity::class.java)) }
            binding.btnDemandInsights.setOnClickListener { startActivity(Intent(requireContext(), DemandInsightsActivity::class.java)) }
        } else {
            binding.tvAdminHeader.visibility = View.GONE
            binding.layoutAdmin.visibility = View.GONE
        }

        binding.btnLogout.setOnClickListener {
            prefs.edit().clear().apply()
            FirebaseAuth.getInstance().signOut()
            startActivity(Intent(requireContext(), LoginActivity::class.java))
            requireActivity().finishAffinity()
        }
    }

    private fun savePhotoFromGallery(uri: Uri) {
        try {
            val inputStream = requireContext().contentResolver.openInputStream(uri)
            val bitmap = BitmapFactory.decodeStream(inputStream)
            inputStream?.close()

            // Compress to save space
            val scaledBitmap = Bitmap.createScaledBitmap(bitmap, 200, 200, true)
            val outputStream = ByteArrayOutputStream()
            scaledBitmap.compress(Bitmap.CompressFormat.JPEG, 70, outputStream)
            val base64 = Base64.encodeToString(outputStream.toByteArray(), Base64.DEFAULT)

            requireContext().getSharedPreferences("IotExpressPrefs", Context.MODE_PRIVATE)
                .edit().putString("profilePhotoBase64", base64).apply()

            loadPhotoFromBase64(base64)
            Toast.makeText(requireContext(), "Profile photo updated!", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(requireContext(), "Failed to update photo", Toast.LENGTH_SHORT).show()
        }
    }

    private fun loadPhotoFromBase64(base64: String) {
        try {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            binding.ivProfilePic.visibility = View.VISIBLE
            binding.tvAvatar.visibility = View.GONE
            Glide.with(this).load(bitmap).transform(CircleCrop()).into(binding.ivProfilePic)
        } catch (e: Exception) {
            // Ignore — keep avatar letter
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
