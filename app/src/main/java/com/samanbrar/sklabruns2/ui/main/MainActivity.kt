package com.samanbrar.sklabruns2.ui.main

import android.Manifest
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.viewpager2.widget.ViewPager2
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.tabs.TabLayout
import com.google.android.material.tabs.TabLayoutMediator
import com.samanbrar.sklabruns2.R
import com.samanbrar.sklabruns2.ui.history.HistoryFragment
import com.samanbrar.sklabruns2.ui.settings.SettingsFragment
import com.samanbrar.sklabruns2.ui.start.StartFragment

class MainActivity : AppCompatActivity() {
    private lateinit var fragmentStart: StartFragment
    private lateinit var fragmentHistory: HistoryFragment
    private lateinit var fragmentSettings: SettingsFragment
    private lateinit var viewPager2: ViewPager2
    private lateinit var tabLayout: TabLayout
    private lateinit var myMyFragmentStateAdapter: MyFragmentStateAdapter
    private lateinit var fragments: ArrayList<Fragment>
    private val tabTitles = arrayOf("START", "HISTORY", "SETTINGS") //Tab titles
    private lateinit var tabConfigurationStrategy: TabLayoutMediator.TabConfigurationStrategy
    private lateinit var tabLayoutMediator: TabLayoutMediator

    // when first time app opening after the download
    private val askCameraOnce =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }//do nothing via ignoring request

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val first = getSharedPreferences("app", MODE_PRIVATE)
            .getBoolean("askedCamera", false)
        if (!first) {
            askCameraOnce.launch(Manifest.permission.CAMERA)
            getSharedPreferences("app", MODE_PRIVATE).edit().putBoolean("askedCamera", true).apply()
        }

        // Top app bar
        val toolbar = findViewById<MaterialToolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.title = "MyRuns2"

        viewPager2 = findViewById(R.id.viewPager2)
        tabLayout = findViewById(R.id.tabLayout)

        fragmentStart = StartFragment()
        fragmentHistory = HistoryFragment()
        fragmentSettings = SettingsFragment()

        fragments = ArrayList()
        fragments.add(fragmentStart)
        fragments.add(fragmentHistory)
        fragments.add(fragmentSettings)

        myMyFragmentStateAdapter = MyFragmentStateAdapter(this, fragments)
        viewPager2.adapter = myMyFragmentStateAdapter

        tabConfigurationStrategy =
            TabLayoutMediator.TabConfigurationStrategy { tab: TabLayout.Tab, position: Int ->
                tab.text = tabTitles[position]
            }
        tabLayoutMediator = TabLayoutMediator(tabLayout, viewPager2, tabConfigurationStrategy)
        tabLayoutMediator.attach()
    }

    override fun onDestroy() {
        super.onDestroy()
        tabLayoutMediator.detach()
    }
}