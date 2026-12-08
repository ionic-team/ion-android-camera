package io.ionic.libs.ioncameralib.view

import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import io.ionic.libs.ioncameralib.R

class IONCAMRLoadingActivity : ComponentActivity() {

    companion object {
        const val DISMISS_INTENT_FILTER = "LoadingActivity_Dismiss"

        /**
         * Set when a dismiss was requested. startActivity is asynchronous, so the dismiss broadcast
         * can be sent before this activity registers its receiver (e.g. small images processed quickly).
         * The activity checks this flag after registering, so the dismiss is never missed.
         */
        @Volatile
        private var dismissRequested = false

        /** Call before starting the activity, to discard any stale dismiss request. */
        internal fun markShown() {
            dismissRequested = false
        }

        /** Call when processing is done. Must be set before the broadcast is sent. */
        internal fun markDismissRequested() {
            dismissRequested = true
        }
    }

    @SuppressLint("UnspecifiedRegisterReceiverFlag")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_loading)
        // starting on API 34, we have to specify if the broadcast is exported or not
        // or the call to registerReceiver will result in a crash
        // we need RECEIVER_EXPORTED so that the receiver can be called from outside the Activity
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            registerReceiver(dismissBroadcastReceiver, IntentFilter(DISMISS_INTENT_FILTER), Context.RECEIVER_EXPORTED)
        } else {
            registerReceiver(dismissBroadcastReceiver, IntentFilter(DISMISS_INTENT_FILTER))
        }
        enableEdgeToEdge()
        // Must be checked after the receiver is registered: a dismiss either sets the flag before this
        // check, or its broadcast arrives after registration. Either way the activity finishes.
        if (dismissRequested) {
            finish()
        }
    }

    private val dismissBroadcastReceiver: BroadcastReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            finish()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        unregisterReceiver(dismissBroadcastReceiver)
    }

}