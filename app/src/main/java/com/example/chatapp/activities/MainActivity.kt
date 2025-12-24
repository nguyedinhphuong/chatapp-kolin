// File: activities/MainActivity.kt - UPDATED WITH 4 TABS
package com.example.chatapp.activities

import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.lifecycle.lifecycleScope
import androidx.viewpager2.widget.ViewPager2
import com.example.chatapp.R
import com.example.chatapp.adapters.MainViewPagerAdapter
import com.example.chatapp.repositories.AuthRepository
import com.example.chatapp.utils.SharedPrefsHelper
import com.google.android.material.tabs.TabLayout
import com.google.android.material.tabs.TabLayoutMediator
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var authRepository: AuthRepository
    private lateinit var prefsHelper: SharedPrefsHelper
    private lateinit var toolbar: Toolbar
    private lateinit var tabLayout: TabLayout
    private lateinit var viewPager: ViewPager2

    private val tabTitles = arrayOf(
        "Newsfeed",
        "Bạn bè",
        "Của tôi",
        "Profile"
    )

    private val tabIcons = arrayOf(
        R.drawable.ic_home,
        R.drawable.ic_people,
        R.drawable.ic_book,
        R.drawable.ic_person
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        try {
            setContentView(R.layout.activity_main_new)

            authRepository = AuthRepository()
            prefsHelper = SharedPrefsHelper(this)

            // Kiểm tra đăng nhập
            if (!authRepository.isLoggedIn()) {
                navigateToLogin()
                return
            }

            initViews()
            setupToolbar()
            setupViewPager()

        } catch (e: Exception) {
            Toast.makeText(this, "Lỗi MainActivity: ${e.message}", Toast.LENGTH_LONG).show()
            e.printStackTrace()
            navigateToLogin()
        }
    }

    private fun initViews() {
        toolbar = findViewById(R.id.toolbar)
        tabLayout = findViewById(R.id.tabLayout)
        viewPager = findViewById(R.id.viewPager)
    }

    private fun setupToolbar() {
        setSupportActionBar(toolbar)
        supportActionBar?.title = "Book Market"
    }

    private fun setupViewPager() {
        try {
            val adapter = MainViewPagerAdapter(this)
            viewPager.adapter = adapter

            // Disable swipe between tabs (optional)
            viewPager.isUserInputEnabled = true

            TabLayoutMediator(tabLayout, viewPager) { tab, position ->
                tab.text = tabTitles[position]
                tab.setIcon(tabIcons[position])
            }.attach()

        } catch (e: Exception) {
            Toast.makeText(this, "Lỗi ViewPager: ${e.message}", Toast.LENGTH_LONG).show()
            e.printStackTrace()
        }
    }

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        try {
            menuInflater.inflate(R.menu.menu_main, menu)
            return true
        } catch (e: Exception) {
            Toast.makeText(this, "Lỗi menu: ${e.message}", Toast.LENGTH_SHORT).show()
            return false
        }
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return try {
            when (item.itemId) {
                R.id.action_profile -> {
                    // Switch to profile tab
                    viewPager.currentItem = 3
                    true
                }
                R.id.action_logout -> {
                    showLogoutConfirmation()
                    true
                }
                else -> super.onOptionsItemSelected(item)
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Lỗi: ${e.message}", Toast.LENGTH_SHORT).show()
            false
        }
    }

    private fun showLogoutConfirmation() {
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Đăng xuất")
            .setMessage("Bạn có chắc chắn muốn đăng xuất?")
            .setPositiveButton("Đăng xuất") { _, _ ->
                performLogout()
            }
            .setNegativeButton("Hủy", null)
            .show()
    }

    private fun performLogout() {
        lifecycleScope.launch {
            try {
                authRepository.logout()
                prefsHelper.clearData()
                navigateToLogin()
            } catch (e: Exception) {
                Toast.makeText(this@MainActivity, "Lỗi: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun navigateToLogin() {
        try {
            val intent = Intent(this, LoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        } catch (e: Exception) {
            Toast.makeText(this, "Lỗi navigate: ${e.message}", Toast.LENGTH_LONG).show()
            e.printStackTrace()
        }
    }
}