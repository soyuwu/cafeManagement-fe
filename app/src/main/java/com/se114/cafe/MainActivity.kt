package com.se114.cafe

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.se114.cafe.navigation.AppNavGraph

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Lock system bar style to light so system Dark Mode never flips icons on light screens.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        setContent {
            AppNavGraph(startDestination = "admin")
//            when {
//                BuildConfig.ADMIN_ID > 0 -> AppNavGraph(startDestination = "admin")
//                BuildConfig.STAFF_ID > 0 -> AppNavGraph()
//                else -> AppNavGraphCustomer()
//            }
        }
    }
}
