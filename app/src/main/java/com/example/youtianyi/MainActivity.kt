package com.example.youtianyi

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.youtianyi.ui.DiaryApp
import com.example.youtianyi.ui.YouTianYiTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            YouTianYiTheme {
                val vm: MainViewModel = viewModel()
                DiaryApp(vm)
            }
        }
    }
}
