package com.karaosman.argeometrikolcum.ar.session

import android.app.Activity
import com.google.ar.core.Config
import com.google.ar.core.Session

class ArSessionManager {

    private var session: Session? = null

    fun createSession(activity: Activity): Session {
        if (session == null) {
            session = Session(activity)

            val config = Config(session).apply {
                planeFindingMode = Config.PlaneFindingMode.HORIZONTAL_AND_VERTICAL
                updateMode = Config.UpdateMode.LATEST_CAMERA_IMAGE
            }

            session?.configure(config)
        }
        return session!!
    }

    fun getSession(): Session? = session

    fun resume() {
        session?.resume()
    }

    fun pause() {
        session?.pause()
    }

    fun destroy() {
        session?.close()
        session = null
    }
}