package raigen.audiovoicechanger.backgrod.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import kotlin.math.abs
import raigen.audiovoicechanger.backgrod.MainActivity
import raigen.audiovoicechanger.backgrod.R
import raigen.audiovoicechanger.backgrod.model.VoicePresets

class OverlayService : Service() {

    companion object {
        const val ACTION_START = "raigen.audiovoicechanger.action.START_OVERLAY"
        const val ACTION_STOP = "raigen.audiovoicechanger.action.STOP_OVERLAY"
        const val ACTION_CYCLE_PRESET = "raigen.audiovoicechanger.action.CYCLE_PRESET"
        private const val CHANNEL_ID = "raigen_audix_studio_overlay"
        private const val NOTIF_ID = 4077
        @Volatile
        var isRunning: Boolean = false
            private set
    }

    private var wm: WindowManager? = null
    private var bubbleView: View? = null
    private var panelView: View? = null
    private var panelExpanded = false
    private var presetIdx = 0

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        isRunning = true
        createNotificationChannel()
        startForegroundCompat()
        if (Settings.canDrawOverlays(this)) {
            attachFloatingBubble()
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_CYCLE_PRESET -> {
                presetIdx = (presetIdx + 1) % VoicePresets.ALL.size
                refreshPanelLabels()
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        isRunning = false
        detachViews()
        super.onDestroy()
    }

    private fun createNotificationChannel() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val ch = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.overlay_channel_name),
            NotificationManager.IMPORTANCE_LOW
        )
        nm.createNotificationChannel(ch)
    }

    private fun startForegroundCompat() {
        val openPi = PendingIntent.getActivity(
            this,
            1,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopPi = PendingIntent.getService(
            this,
            2,
            Intent(this, OverlayService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notif: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle(getString(R.string.overlay_notif_title))
            .setContentText(getString(R.string.overlay_notif_text))
            .setContentIntent(openPi)
            .addAction(0, "Stop Studio", stopPi)
            .setOngoing(true)
            .build()

        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(
                NOTIF_ID,
                notif,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK or
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
            )
        } else {
            startForeground(NOTIF_ID, notif)
        }
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun attachFloatingBubble() {
        wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val lp = WindowManager.LayoutParams(
            dp(54),
            dp(54),
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = dp(18)
            y = dp(180)
        }

        val container = LinearLayout(this).apply {
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#161922"))
                setStroke(dp(2), Color.parseColor("#A8C7FA"))
            }
            val iv = ImageView(context).apply {
                setImageResource(R.mipmap.ic_launcher_round)
                layoutParams = LinearLayout.LayoutParams(dp(36), dp(36))
            }
            addView(iv)
        }

        var initX = 0
        var initY = 0
        var touchX = 0f
        var touchY = 0f
        var moved = false

        container.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initX = lp.x
                    initY = lp.y
                    touchX = event.rawX
                    touchY = event.rawY
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - touchX).toInt()
                    val dy = (event.rawY - touchY).toInt()
                    if (abs(dx) > 6 || abs(dy) > 6) moved = true
                    lp.x = initX + dx
                    lp.y = initY + dy
                    runCatching { wm?.updateViewLayout(container, lp) }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) togglePanel()
                    true
                }
                else -> false
            }
        }

        bubbleView = container
        runCatching { wm?.addView(container, lp) }
    }

    private var tvPresetLabel: TextView? = null

    private fun togglePanel() {
        if (panelExpanded) {
            runCatching { panelView?.let { wm?.removeView(it) } }
            panelView = null
            panelExpanded = false
            return
        }

        val lp = WindowManager.LayoutParams(
            dp(240),
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = dp(120)
        }

        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = GradientDrawable().apply {
                cornerRadius = dp(18).toFloat()
                setColor(Color.parseColor("#161922"))
                setStroke(dp(1), Color.parseColor("#282E3D"))
            }

            addView(TextView(context).apply {
                text = "RAIGEN AUDIX STUDIO"
                setTextColor(Color.parseColor("#A8C7FA"))
                textSize = 12f
            })

            val presetTv = TextView(context).apply {
                text = "Voice: ${VoicePresets.ALL[presetIdx].name}"
                setTextColor(Color.parseColor("#E3E3E3"))
                textSize = 14f
                setPadding(0, dp(6), 0, dp(10))
            }
            tvPresetLabel = presetTv
            addView(presetTv)

            addView(TextView(context).apply {
                text = "Next Voice Preset"
                setTextColor(Color.parseColor("#062E6F"))
                gravity = Gravity.CENTER
                setPadding(dp(10), dp(10), dp(10), dp(10))
                background = GradientDrawable().apply {
                    cornerRadius = dp(12).toFloat()
                    setColor(Color.parseColor("#A8C7FA"))
                }
                setOnClickListener {
                    presetIdx = (presetIdx + 1) % VoicePresets.ALL.size
                    refreshPanelLabels()
                }
            })

            addView(View(context).apply { layoutParams = LinearLayout.LayoutParams(1, dp(8)) })

            addView(TextView(context).apply {
                text = "Open Full Studio"
                setTextColor(Color.parseColor("#6DD58C"))
                gravity = Gravity.CENTER
                setPadding(dp(10), dp(10), dp(10), dp(10))
                background = GradientDrawable().apply {
                    cornerRadius = dp(12).toFloat()
                    setColor(Color.parseColor("#143521"))
                }
                setOnClickListener {
                    startActivity(
                        Intent(this@OverlayService, MainActivity::class.java)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                    togglePanel()
                }
            })

            addView(View(context).apply { layoutParams = LinearLayout.LayoutParams(1, dp(8)) })

            addView(TextView(context).apply {
                text = "Close Overlay"
                setTextColor(Color.parseColor("#F28B82"))
                gravity = Gravity.CENTER
                setPadding(dp(10), dp(8), dp(10), dp(8))
                setOnClickListener { stopSelf() }
            })
        }

        panelView = panel
        panelExpanded = true
        runCatching { wm?.addView(panel, lp) }
    }

    private fun refreshPanelLabels() {
        tvPresetLabel?.text = "Voice: ${VoicePresets.ALL[presetIdx].name}"
    }

    private fun detachViews() {
        runCatching { bubbleView?.let { wm?.removeView(it) } }
        runCatching { panelView?.let { wm?.removeView(it) } }
        bubbleView = null
        panelView = null
        panelExpanded = false
    }
}
