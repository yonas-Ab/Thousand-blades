package com.example

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.ui.ArenaViewModel
import com.example.ui.KiloBladeScreen
import com.example.ui.theme.KiloBladeTheme

class MainActivity : ComponentActivity() {

    private val arenaViewModel: ArenaViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Keep phone screen awake during live hand-gesture sessions & TV casting
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        arenaViewModel.attachActivity(this)

        setContent {
            KiloBladeTheme {
                KiloBladeScreen(viewModel = arenaViewModel)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        arenaViewModel.attachActivity(this)
    }

    override fun onDestroy() {
        arenaViewModel.detachActivity()
        super.onDestroy()
    }
}
