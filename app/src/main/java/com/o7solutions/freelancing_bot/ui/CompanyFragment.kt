package com.o7solutions.freelancing_bot.ui

import android.graphics.BitmapFactory
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.core.graphics.drawable.RoundedBitmapDrawableFactory
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*
import com.o7solutions.freelancing_bot.R
import com.o7solutions.freelancing_bot.data_classes.User
import com.o7solutions.freelancing_bot.databinding.FragmentCompanyBinding
import com.o7solutions.freelancing_bot.databinding.ItemCompanyBinding
import java.net.URL
import java.util.concurrent.Executors

// 1. Data Class
data class Company(
    val id: String = "",
    val name: String = "",
    val industry: String = "",
    val location: String = "",
    val description: String = "",
    val logoUrl: String = "",
    val ownerId: String = ""
)

// 2. Fragment Class
class CompanyFragment : Fragment() {

    private var _binding: FragmentCompanyBinding? = null
    private val binding get() = _binding!!

    private val auth = FirebaseAuth.getInstance()
    // Pointing to Users node because company data is part of User data class
    private val userRef = FirebaseDatabase.getInstance().getReference("Users")

    private var currentUser: User? = null

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCompanyBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        fetchUserData()

        binding.btnUpdate.setOnClickListener {
            updateCompanyData()
        }
    }

    private fun fetchUserData() {
        val uid = auth.currentUser?.uid ?: return
        binding.progressBar.visibility = View.VISIBLE

        userRef.child(uid).addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (!isAdded) return
                binding.progressBar.visibility = View.GONE

                currentUser = snapshot.getValue(User::class.java)
                currentUser?.let { populateUI(it) }
            }

            override fun onCancelled(error: DatabaseError) {
                binding.progressBar.visibility = View.GONE
                Toast.makeText(context, error.message, Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun populateUI(user: User) {
        binding.apply {
            // View Mode
            tvDisplayCompanyName.text = user.nameCompany.ifEmpty { "No Company Name" }
            tvDisplayIndustry.text = user.industry.ifEmpty { "Industry not set" }

            // Edit Mode (Initial values)
            etName.setText(user.nameCompany)
            etIndustry.setText(user.industry)
            etLocation.setText(user.locationCompany)
            etDescription.setText(user.description)

            if (user.logoUrl.isNotEmpty()) {
                loadImageFromUrl(user.logoUrl, ivCompanyLogo)
            }
        }
    }

    private fun updateCompanyData() {
        val uid = auth.currentUser?.uid ?: return

        val updates = mapOf(
            "nameCompany" to binding.etName.text.toString().trim(),
            "industry" to binding.etIndustry.text.toString().trim(),
            "locationCompany" to binding.etLocation.text.toString().trim(),
            "description" to binding.etDescription.text.toString().trim()
        )

        binding.progressBar.visibility = View.VISIBLE
        userRef.child(uid).updateChildren(updates).addOnCompleteListener { task ->
            binding.progressBar.visibility = View.GONE
            if (task.isSuccessful) {
                Toast.makeText(context, "Company details updated!", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "Update failed.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun loadImageFromUrl(imageUrl: String, imageView: ImageView) {
        val executor = Executors.newSingleThreadExecutor()
        val handler = Handler(Looper.getMainLooper())
        executor.execute {
            try {
                val inputStream = URL(imageUrl).openStream()
                val bitmap = BitmapFactory.decodeStream(inputStream)
                handler.post {
                    val roundedDrawable = RoundedBitmapDrawableFactory.create(imageView.resources, bitmap)
                    roundedDrawable.isCircular = true
                    imageView.setImageDrawable(roundedDrawable)
                }
            } catch (e: Exception) {
                handler.post { imageView.setImageResource(R.drawable.profile3d) }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
// 3. Adapter Class
class CompanyAdapter(
    private val list: List<Company>,
    private val onItemClick: (Company) -> Unit
) : RecyclerView.Adapter<CompanyAdapter.ViewHolder>() {

    class ViewHolder(val binding: ItemCompanyBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemCompanyBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val company = list[position]
        holder.binding.apply {
            tvCompanyName.text = company.name
            tvIndustry.text = company.industry

            if (company.logoUrl.isNotEmpty()) {
                loadImageFromUrl(company.logoUrl, ivCompanyLogo)
            } else {
                ivCompanyLogo.setImageResource(R.drawable.profile3d)
            }

            root.setOnClickListener { onItemClick(company) }
        }
    }

    override fun getItemCount() = list.size

    private fun loadImageFromUrl(imageUrl: String, imageView: ImageView) {
        val executor = Executors.newSingleThreadExecutor()
        val handler = Handler(Looper.getMainLooper())

        executor.execute {
            try {
                val inputStream = URL(imageUrl).openStream()
                val bitmap = BitmapFactory.decodeStream(inputStream)
                handler.post {
                    val roundedDrawable = RoundedBitmapDrawableFactory.create(imageView.resources, bitmap)
                    roundedDrawable.isCircular = true
                    imageView.setImageDrawable(roundedDrawable)
                }
            } catch (e: Exception) {
                handler.post { imageView.setImageResource(R.drawable.profile3d) }
            }
        }
    }
}