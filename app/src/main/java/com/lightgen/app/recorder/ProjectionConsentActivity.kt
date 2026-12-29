package com.lightgen.app.recorder

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.lightgen.app.data.LightGenStore
import com.lightgen.app.data.RecorderAudioSource

class ProjectionConsentActivity : Activity() {

    private var mode: String = MODE_RECORD

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        mode = intent.getStringExtra(EXTRA_MODE) ?: MODE_RECORD

        val store = LightGenStore(this)
        val audio = store.loadRecorderSettings().audioSource
        val needsMic = mode == MODE_RECORD &&
            (audio == RecorderAudioSource.MIC || audio == RecorderAudioSource.BOTH)

        if (needsMic && ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), REQ_AUDIO)
        } else {
            launchProjectionPrompt()
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQ_AUDIO) {
            launchProjectionPrompt()
        }
    }

    private fun launchProjectionPrompt() {
        val mpm = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        @Suppress("DEPRECATION")
        startActivityForResult(mpm.createScreenCaptureIntent(), REQ_PROJECTION)
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        @Suppress("DEPRECATION")
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQ_PROJECTION && resultCode == RESULT_OK && data != null) {
            if (mode == MODE_SCREENSHOT) {
                LightGenRecorderService.startScreenshot(this, resultCode, data)
            } else {
                LightGenRecorderService.startRecording(this, resultCode, data)
            }
        }
        finish()
    }

    companion object {
        const val EXTRA_MODE = "projection_mode"
        const val MODE_RECORD = "record"
        const val MODE_SCREENSHOT = "screenshot"
        private const val REQ_AUDIO = 4201
        private const val REQ_PROJECTION = 4202

        fun launch(context: Context, mode: String) {
            val intent = Intent(context, ProjectionConsentActivity::class.java).apply {
                putExtra(EXTRA_MODE, mode)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }
}
