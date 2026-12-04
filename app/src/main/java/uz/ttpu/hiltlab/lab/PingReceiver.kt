package uz.ttpu.hiltlab.lab

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.annotation.CallSuper
import dagger.hilt.android.AndroidEntryPoint
import uz.ttpu.hiltlab.data.logging.Logger
import javax.inject.Inject

/**
 * BroadcastReceiver.onReceive is abstract, so Kotlin won't let us call super.onReceive() on it
 * directly. This empty base class gives us a concrete super to call. Hilt's generated
 * Hilt_PingReceiver sits in between and does the injection in ITS onReceive.
 */
abstract class HiltBroadcastReceiver : BroadcastReceiver() {
    @CallSuper
    override fun onReceive(context: Context, intent: Intent) = Unit
}

/** Q24 */
@AndroidEntryPoint
class PingReceiver : HiltBroadcastReceiver() {

    @Inject lateinit var logger: Logger

    override fun onReceive(context: Context, intent: Intent) {
        // Injection happens HERE. Remove this line -> UninitializedPropertyAccessException on the next line.
        super.onReceive(context, intent)
        logger.log("PingReceiver received ${intent.action}")
    }

    companion object {
        const val ACTION = "uz.ttpu.hiltlab.PING"
    }
}
