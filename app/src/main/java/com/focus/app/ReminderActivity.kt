package com.focus.app
import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.*
import android.widget.*

class ReminderActivity : Activity() {
    private var preview = false
    private var done = false
    private var player: VideoView? = null
    private var position = 0
    override fun onCreate(b: Bundle?) { super.onCreate(b); show() }
    override fun onNewIntent(i: Intent) { super.onNewIntent(i); setIntent(i); show() }
    private fun show() {
        val pkg = intent.getStringExtra("pkg") ?: return finish()
        preview = intent.getBooleanExtra("preview", false); done = preview; position = 0
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val root = FrameLayout(this).apply { setBackgroundColor(-0x1000000) }
        val close = Button(this).apply {
            text = if (preview) "Close preview" else "Leave ${label(pkg)}"
            visibility = if (preview) View.VISIBLE else View.GONE
            backgroundTintList = android.content.res.ColorStateList.valueOf(0xFF062634.toInt()); setTextColor(-1)
            setOnClickListener { leave() }
        }
        fun unlock() { done = true; close.visibility = View.VISIBLE }
        val file = video(pkg)
        player = null
        if (file.exists()) {
            val v = VideoView(this); player = v
            root.addView(v, FrameLayout.LayoutParams(-1, -1, Gravity.CENTER))
            v.setOnCompletionListener { unlock() }
            v.setOnErrorListener { _, _, _ -> Toast.makeText(this, "This video format can’t play. Choose another.", 1).show(); unlock(); true }
            v.setVideoPath(file.path); v.start()
        } else {
            root.addView(TextView(this).apply { text = "Time’s up. No video chosen for ${label(pkg)}."; setTextColor(-1); gravity = Gravity.CENTER })
            unlock()
        }
        root.addView(close, FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL).apply { bottomMargin = 120 })
        setContentView(root)
    }
    private fun leave() {
        if (!preview) startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        finish()
    }
    override fun onPause() { super.onPause(); position = player?.currentPosition ?: 0; player?.pause() }
    override fun onResume() { super.onResume(); if (preview || !done) player?.apply { seekTo(position); start() } }
    @Deprecated("Back is blocked until the video ends")
    override fun onBackPressed() { if (done) leave() }
}
