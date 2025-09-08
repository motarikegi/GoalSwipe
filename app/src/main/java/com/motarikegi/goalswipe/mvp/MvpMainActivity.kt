package com.motarikegi.goalswipe.mvp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.navigation.compose.rememberNavController
import com.motarikegi.goalswipe.mvp.navigation.MvpNavGraph

class MvpMainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MvpApp() }
    }
}

@Composable
fun MvpApp() {
    val nav = rememberNavController()
    Surface(color = MaterialTheme.colorScheme.background) {
        MvpNavGraph(nav)
    }
}

