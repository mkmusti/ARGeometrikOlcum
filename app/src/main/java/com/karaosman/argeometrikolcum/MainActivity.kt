package com.karaosman.argeometrikolcum

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.Surface
import com.karaosman.argeometrikolcum.feature.navigation.AppNavigation
import com.karaosman.argeometrikolcum.ui.theme.ARGeometrikOlcumTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            ARGeometrikOlcumTheme {
                Surface {
                    AppNavigation()
                }
            }
        }
    }
}