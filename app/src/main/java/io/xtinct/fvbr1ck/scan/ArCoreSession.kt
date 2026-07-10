package io.xtinct.fvbr1ck.scan

import android.content.Context
import android.util.Log
import com.google.ar.core.ArCoreApk
import com.google.ar.core.Config
import com.google.ar.core.Session
import com.google.ar.core.exceptions.UnavailableException

/**
 * Thin wrapper around an [com.google.ar.core.Session] that handles the
 * `ArCoreApk.checkAvailability` dance and configures the session for
 * depth + body tracking the moment it becomes installable.
 *
 * `ArCoreSession` is intentionally NOT a singleton — each scan run
 * gets its own instance so the underlying Session's resources are
 * released cleanly between attempts.
 */
class ArCoreSession(private val context: Context) {

    enum class Availability { SUPPORTED, NEEDS_INSTALL, UNSUPPORTED, UNKNOWN }

    @Volatile
    private var cachedAvailability: Availability = Availability.UNKNOWN

    @Volatile
    private var installing: Boolean = false

    fun probe(): Availability {
        // The ARCore classes resolve at compile time only — at runtime
        // they're missing unless the user installed the ARCore APK. Look
        // for the Session class first; missing classes throw NoClassDef
        // on first reference, which we catch and report.
        val raw = try {
            ArCoreApk.getInstance().checkAvailability(context)
        } catch (_: NoClassDefFoundError) {
            return Availability.UNSUPPORTED
        } catch (_: Throwable) {
            return Availability.UNKNOWN
        }
        cachedAvailability = when {
            raw.isSupported -> Availability.SUPPORTED
            raw.isTransient -> Availability.UNKNOWN
            else -> Availability.UNSUPPORTED
        }
        return cachedAvailability
    }

    fun maybeRequestInstall(activity: android.app.Activity, userRequestedInstall: Boolean): Boolean {
        return try {
            val status = ArCoreApk.getInstance().requestInstall(activity, userRequestedInstall)
            installing = status == ArCoreApk.InstallStatus.INSTALL_REQUESTED
            installing
        } catch (_: NoClassDefFoundError) {
            // ARCore APK not installed — the scan UI will surface a
            // "tap to fetch ARCore" button instead.
            false
        } catch (t: Throwable) {
            Log.w(TAG, "requestInstall failed", t)
            false
        }
    }

    /**
     * Build a configured session. Caller must already have resolved
     * `checkAvailability` to `SUPPORTED` and (if needed) completed
     * the install.
     */
    fun buildSession(): Session? = try {
        val session = Session(context)
        val config = Config(session).apply {
            updateMode = Config.UpdateMode.LATEST_CAMERA_IMAGE
            planeFindingMode = Config.PlaneFindingMode.HORIZONTAL_AND_VERTICAL
            lightEstimationMode = Config.LightEstimationMode.ENVIRONMENTAL_HDR
            focusMode = Config.FocusMode.AUTO
            if (session.isDepthModeSupported(Config.DepthMode.AUTOMATIC)) {
                depthMode = Config.DepthMode.AUTOMATIC
            }
        }
        session.configure(config)
        session
    } catch (e: UnavailableException) {
        Log.w(TAG, "ARCore unavailable", e)
        null
    } catch (t: Throwable) {
        Log.w(TAG, "session build failed", t)
        null
    }

    fun supportsDepth(session: Session): Boolean =
        session.isDepthModeSupported(Config.DepthMode.AUTOMATIC)

    companion object {
        private const val TAG = "ArCoreSession"
    }
}
