package com.example.arioonefactor

import androidx.activity.ComponentActivity
import dagger.hilt.android.AndroidEntryPoint

/** Debug-only host for exercising the real navigation/screens without billing or Bluetooth prompts. */
@AndroidEntryPoint
class DesignTestActivity : ComponentActivity()
