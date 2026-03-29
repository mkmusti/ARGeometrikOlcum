package com.karaosman.argeometrikolcum.ar.rendering

import android.opengl.GLSurfaceView
import android.util.Log
import com.google.ar.core.Frame
import com.google.ar.core.Session
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10

class ArRenderer(
    private val sessionProvider: () -> Session?
) : GLSurfaceView.Renderer {

    companion object {
        private const val TAG = "ArRenderer"
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        Log.d(TAG, "onSurfaceCreated")
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        Log.d(TAG, "onSurfaceChanged: $width x $height")
    }

    override fun onDrawFrame(gl: GL10?) {
        try {
            val session = sessionProvider() ?: return
            val frame: Frame = session.update()

            val camera = frame.camera
            Log.d(TAG, "Tracking state: ${camera.trackingState}")
        } catch (e: Exception) {
            Log.e(TAG, "Render error: ${e.message}", e)
        }
    }
}