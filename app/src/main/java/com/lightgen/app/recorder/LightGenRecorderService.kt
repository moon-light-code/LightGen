package com.lightgen.app.recorder

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.MediaRecorder
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.lightgen.app.MainActivity
import com.lightgen.app.R
import com.lightgen.app.data.LightGenStore
import com.lightgen.app.data.RecorderAudioSource
import com.lightgen.app.data.RecorderCodec
import com.lightgen.app.data.RecorderStatus
import com.lightgen.app.overlay.OverlayStateBus
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class LightGenRecorderService : Service() {

    private val handler = Handler(Looper.getMainLooper())
    private var mediaProjection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var mediaRecorder: MediaRecorder? = null
    private var outputPfd: ParcelFileDescriptor? = null
    private var outputUri: Uri? = null
    private var outputDisplayName: String = ""
    private var recordingStartMs: Long = 0L

    private val projectionCallback = object : MediaProjection.Callback() {
        override fun onStop() {
            stopRecordingAndTearDown()
        }
    }

    private val timerRunnable = object : Runnable {
        override fun run() {
            if (mediaRecorder == null) return
            val elapsed = ((System.currentTimeMillis() - recordingStartMs) / 1000L).toInt().coerceAtLeast(0)
            OverlayStateBus.publishRecorderStatus(
                RecorderStatus(isRecording = true, elapsedSec = elapsed, lastOutputLabel = outputDisplayName)
            )
            handler.postDelayed(this, 1000L)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP_RECORD -> {
                stopRecordingAndTearDown()
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_START_RECORD -> {
                val resultCode = intent.getIntExtra(EXTRA_RESULT_CODE, Activity.RESULT_CANCELED)
                @Suppress("DEPRECATION")
                val resultData = intent.getParcelableExtra<Intent>(EXTRA_RESULT_DATA)
                if (resultCode != Activity.RESULT_OK || resultData == null) {
                    stopSelf()
                    return START_NOT_STICKY
                }
                promoteToMediaProjectionForeground("Recording gameplay in H.265")
                startVideoRecording(resultCode, resultData)
            }
            ACTION_TAKE_SCREENSHOT -> {
                val resultCode = intent.getIntExtra(EXTRA_RESULT_CODE, Activity.RESULT_CANCELED)
                @Suppress("DEPRECATION")
                val resultData = intent.getParcelableExtra<Intent>(EXTRA_RESULT_DATA)
                if (resultCode != Activity.RESULT_OK || resultData == null) {
                    stopSelf()
                    return START_NOT_STICKY
                }
                promoteToMediaProjectionForeground("Capturing clean screenshot")
                captureCleanScreenshot(resultCode, resultData)
            }
        }
        return START_NOT_STICKY
    }

    private fun promoteToMediaProjectionForeground(statusText: String) {
        val notif = buildNotification(statusText)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
        } else {
            startForeground(NOTIFICATION_ID, notif)
        }
    }

    private fun startVideoRecording(resultCode: Int, resultData: Intent) {
        val mpm = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        val proj = mpm.getMediaProjection(resultCode, resultData)
        if (proj == null) {
            Toast.makeText(this, "Screen capture permission unavailable", Toast.LENGTH_SHORT).show()
            stopSelf()
            return
        }
        mediaProjection = proj
        proj.registerCallback(projectionCallback, handler)

        val settings = LightGenStore(this).loadRecorderSettings()
        val dm = resources.displayMetrics
        val (recW, recH) = computeAlignedResolution(dm.widthPixels, dm.heightPixels, settings.resolution.shortEdgePx)
        val useHevc = settings.codec == RecorderCodec.H265
        val bitrate = computeSublinearBitrate(recW, recH, settings.fps.fps, useHevc)

        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        outputDisplayName = "LightGen_$stamp.mp4"

        val values = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, outputDisplayName)
            put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
            put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/LightGen")
        }
        val uri = contentResolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
        if (uri == null) {
            Toast.makeText(this, "Could not open Movies/LightGen", Toast.LENGTH_SHORT).show()
            stopSelf()
            return
        }
        outputUri = uri
        outputPfd = contentResolver.openFileDescriptor(uri, "rw")
        val fd = outputPfd?.fileDescriptor ?: run {
            stopSelf()
            return
        }

        val micPermGranted = ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        val recordMicAudio = (settings.audioSource == RecorderAudioSource.MIC || settings.audioSource == RecorderAudioSource.BOTH) && micPermGranted

        val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(this) else @Suppress("DEPRECATION") MediaRecorder()
        try {
            if (recordMicAudio) {
                recorder.setAudioSource(MediaRecorder.AudioSource.MIC)
            }
            recorder.setVideoSource(MediaRecorder.VideoSource.SURFACE)
            recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            recorder.setOutputFile(fd)
            recorder.setVideoSize(recW, recH)
            recorder.setVideoEncoder(if (useHevc) MediaRecorder.VideoEncoder.HEVC else MediaRecorder.VideoEncoder.H264)
            recorder.setVideoEncodingBitRate(bitrate)
            recorder.setVideoFrameRate(settings.fps.fps)
            if (recordMicAudio) {
                recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                recorder.setAudioEncodingBitRate(192_000)
                recorder.setAudioSamplingRate(48_000)
            }
            recorder.prepare()
        } catch (ex: IOException) {
            recorder.release()
            Toast.makeText(this, "Recorder init failed: ${ex.localizedMessage}", Toast.LENGTH_SHORT).show()
            stopRecordingAndTearDown()
            stopSelf()
            return
        } catch (ex: RuntimeException) {
            recorder.release()
            Toast.makeText(this, "Encoder unavailable on device", Toast.LENGTH_SHORT).show()
            stopRecordingAndTearDown()
            stopSelf()
            return
        }

        mediaRecorder = recorder
        virtualDisplay = proj.createVirtualDisplay(
            "LightGenRecorder",
            recW,
            recH,
            dm.densityDpi,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            recorder.surface,
            null,
            handler
        )
        OverlayStateBus.publishCleanGameplayMask(settings.cleanGameplayHideHud)
        recorder.start()
        recordingStartMs = System.currentTimeMillis()
        handler.post(timerRunnable)
        Toast.makeText(this, "Recording ${settings.resolution.label} ${settings.codec.label}", Toast.LENGTH_SHORT).show()
    }

    @SuppressLint("WrongConstant")
    private fun captureCleanScreenshot(resultCode: Int, resultData: Intent) {
        val mpm = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        val proj = mpm.getMediaProjection(resultCode, resultData) ?: run {
            stopSelf()
            return
        }
        mediaProjection = proj
        proj.registerCallback(projectionCallback, handler)

        OverlayStateBus.publishScreenshotMask(true)
        val dm = resources.displayMetrics
        val w = dm.widthPixels.coerceAtLeast(320)
        val h = dm.heightPixels.coerceAtLeast(320)
        val reader = ImageReader.newInstance(w, h, PixelFormat.RGBA_8888, 2)

        virtualDisplay = proj.createVirtualDisplay(
            "LightGenCleanShot",
            w,
            h,
            dm.densityDpi,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            reader.surface,
            null,
            handler
        )

        handler.postDelayed({
            val image = reader.acquireLatestImage()
            if (image != null) {
                val plane = image.planes[0]
                val buffer = plane.buffer
                val pixelStride = plane.pixelStride
                val rowStride = plane.rowStride
                val rowPadding = rowStride - pixelStride * w
                val bmp = Bitmap.createBitmap(w + rowPadding / pixelStride, h, Bitmap.Config.ARGB_8888)
                bmp.copyPixelsFromBuffer(buffer)
                image.close()

                val cropped = Bitmap.createBitmap(bmp, 0, 0, w, h)
                bmp.recycle()
                savePngScreenshot(cropped)
                cropped.recycle()
            }
            reader.close()
            OverlayStateBus.publishScreenshotMask(false)
            stopRecordingAndTearDown()
            stopSelf()
        }, 220L)
    }

    private fun savePngScreenshot(bitmap: Bitmap) {
        val name = "LightGen_Shot_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())}.png"
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, name)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/LightGen")
        }
        val uri = contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return
        runCatching {
            contentResolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            OverlayStateBus.publishRecorderStatus(
                OverlayStateBus.recorderStatus.value.copy(lastOutputLabel = "Saved $name")
            )
            Toast.makeText(this, "Clean Screenshot saved to Pictures/LightGen", Toast.LENGTH_SHORT).show()
        }
    }

    private fun stopRecordingAndTearDown() {
        handler.removeCallbacks(timerRunnable)
        OverlayStateBus.publishCleanGameplayMask(false)
        OverlayStateBus.publishScreenshotMask(false)

        mediaRecorder?.let { rec ->
            runCatching { rec.stop() }
            runCatching { rec.reset() }
            runCatching { rec.release() }
        }
        mediaRecorder = null

        virtualDisplay?.release()
        virtualDisplay = null

        mediaProjection?.unregisterCallback(projectionCallback)
        mediaProjection?.stop()
        mediaProjection = null

        runCatching { outputPfd?.close() }
        outputPfd = null

        val lastLabel = if (outputDisplayName.isNotBlank()) "Saved $outputDisplayName" else OverlayStateBus.recorderStatus.value.lastOutputLabel
        OverlayStateBus.publishRecorderStatus(RecorderStatus(isRecording = false, elapsedSec = 0, lastOutputLabel = lastLabel))
        outputDisplayName = ""
    }

    override fun onDestroy() {
        stopRecordingAndTearDown()
        super.onDestroy()
    }

    private fun computeAlignedResolution(screenW: Int, screenH: Int, shortEdgeTarget: Int): Pair<Int, Int> {
        val rawW = screenW.coerceAtLeast(320)
        val rawH = screenH.coerceAtLeast(320)
        val scaled = if (shortEdgeTarget <= 0) {
            rawW to rawH
        } else {
            val shortSide = minOf(rawW, rawH).toFloat()
            val scale = (shortEdgeTarget / shortSide).coerceAtMost(1.0f)
            (rawW * scale).toInt() to (rawH * scale).toInt()
        }
        val alignedW = (scaled.first / 16) * 16
        val alignedH = (scaled.second / 16) * 16
        return alignedW.coerceAtLeast(320) to alignedH.coerceAtLeast(320)
    }

    private fun computeSublinearBitrate(width: Int, height: Int, fps: Int, hevc: Boolean): Int {
        val pixelsPerSec = width.toDouble() * height.toDouble() * fps.coerceIn(30, 120)
        val factor = if (hevc) 0.065 else 0.10
        return (pixelsPerSec * factor).toInt().coerceIn(3_000_000, 36_000_000)
    }

    private fun buildNotification(text: String): Notification {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val ch = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.recorder_channel_name),
            NotificationManager.IMPORTANCE_LOW
        )
        nm.createNotificationChannel(ch)

        val openApp = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopRec = PendingIntent.getService(
            this, 1, Intent(this, LightGenRecorderService::class.java).apply { action = ACTION_STOP_RECORD },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.presence_video_online)
            .setContentTitle("LightGen Screen Recorder")
            .setContentText(text)
            .setContentIntent(openApp)
            .addAction(android.R.drawable.ic_media_pause, "Stop", stopRec)
            .setOngoing(true)
            .build()
    }

    companion object {
        const val ACTION_START_RECORD = "com.lightgen.app.ACTION_START_RECORD"
        const val ACTION_STOP_RECORD = "com.lightgen.app.ACTION_STOP_RECORD"
        const val ACTION_TAKE_SCREENSHOT = "com.lightgen.app.ACTION_TAKE_SCREENSHOT"
        const val EXTRA_RESULT_CODE = "result_code"
        const val EXTRA_RESULT_DATA = "result_data"
        private const val CHANNEL_ID = "lightgen_recorder_channel"
        private const val NOTIFICATION_ID = 4420

        fun startRecording(context: Context, resultCode: Int, resultData: Intent) {
            val intent = Intent(context, LightGenRecorderService::class.java).apply {
                action = ACTION_START_RECORD
                putExtra(EXTRA_RESULT_CODE, resultCode)
                putExtra(EXTRA_RESULT_DATA, resultData)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun startScreenshot(context: Context, resultCode: Int, resultData: Intent) {
            val intent = Intent(context, LightGenRecorderService::class.java).apply {
                action = ACTION_TAKE_SCREENSHOT
                putExtra(EXTRA_RESULT_CODE, resultCode)
                putExtra(EXTRA_RESULT_DATA, resultData)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun stopRecording(context: Context) {
            val intent = Intent(context, LightGenRecorderService::class.java).apply {
                action = ACTION_STOP_RECORD
            }
            context.startService(intent)
        }
    }
}
