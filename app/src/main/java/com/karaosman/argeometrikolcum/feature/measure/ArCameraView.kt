package com.karaosman.argeometrikolcum.feature.measure

import android.app.Activity
import android.opengl.GLSurfaceView
import androidx.compose.runtime.*
import androidx.compose.ui.viewinterop.AndroidView
import com.karaosman.argeometrikolcum.ar.rendering.ArRenderer
import com.karaosman.argeometrikolcum.ar.session.ArSessionManager

@Composable
fun ArCameraView(
    activity: Activity,
    sessionManager: ArSessionManager
) {
    val renderer = remember {
        ArRenderer { sessionManager.getSession() }
    }

    AndroidView(
        factory = { context ->
            GLSurfaceView(context).apply {
                setEGLContextClientVersion(2)
                preserveEGLContextOnPause = true
                setRenderer(renderer)
                renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY

                val session = sessionManager.createSession(activity)
                session.setCameraTextureName(0)
            }
        },
        update = {
            // gerekirse ileride update logic
        }
    )
}