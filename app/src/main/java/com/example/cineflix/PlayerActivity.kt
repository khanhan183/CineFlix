package com.example.cineflix

import android.app.Activity
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.PlaybackException
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import androidx.media3.ui.DefaultTimeBar
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.DocumentReference

@UnstableApi
class PlayerActivity : Activity() {

 private var player: ExoPlayer? = null
 private var ref: DocumentReference? = null
 private var ready = false
 private var position = 0L
 private var positionKnown = false
 private var shouldPlay = true

 private lateinit var playerView: PlayerView
 private lateinit var header: View
 private lateinit var fullscreenButton: TextView

 override fun onCreate(savedInstanceState: Bundle?) {
  super.onCreate(savedInstanceState)
  setContentView(R.layout.activity_player)

  playerView = findViewById(R.id.player)
  header = findViewById(R.id.player_header)
  fullscreenButton = findViewById(R.id.btn_fullscreen)

  val backButton = findViewById<TextView>(R.id.btn_back)
  val titleView = findViewById<TextView>(R.id.player_title)

  val uid = FirebaseAuth.getInstance().currentUser?.uid
  val movie = intent.getStringExtra("movie")

  if (uid == null || movie == null) {
   finish()
   return
  }

  val episode = intent.getStringExtra("episode").orEmpty()

  val db = FirebaseFirestore.getInstance()

  ref = db.collection("users")
   .document(uid)
   .collection("history")
   .document(
    if (episode.isEmpty()) movie
    else "${movie}_$episode"
   )

  position = savedInstanceState?.getLong("position") ?: 0L
  positionKnown =
   savedInstanceState?.getBoolean("positionKnown") ?: false
  shouldPlay =
   savedInstanceState?.getBoolean("shouldPlay", true) ?: true

  // Hiển thị tên phim
  titleView.text =
   intent.getStringExtra("title") ?: "Đang phát phim"

  db.collection("movies")
   .document(movie)
   .get()
   .addOnSuccessListener {
    if (!isDestroyed) {
     titleView.text =
      it.getString("title") ?: "Đang phát phim"
    }
   }

  // Nút quay lại
  backButton.setOnClickListener {
   finish()
  }

  // Nút toàn màn hình
  fullscreenButton.setOnClickListener {
   val landscape =
    resources.configuration.orientation ==
            Configuration.ORIENTATION_LANDSCAPE

   requestedOrientation = if (landscape) {
    ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
   } else {
    ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
   }
  }

  updateFullscreen()

  // Cấu hình thanh điều khiển
  playerView.useController = true
  playerView.controllerShowTimeoutMs = 3500
  playerView.controllerHideOnTouch = true

  playerView.setShowNextButton(false)
  playerView.setShowPreviousButton(false)
  playerView.setShowRewindButton(true)
  playerView.setShowFastForwardButton(true)

  // Tự động ẩn tiêu đề cùng thanh điều khiển
  playerView.setControllerVisibilityListener(
   PlayerView.ControllerVisibilityListener { visibility ->
    header.visibility = visibility
   }
  )

  // Đổi màu thanh tiến trình
  val timeBar = playerView.findViewById<View>(
   androidx.media3.ui.R.id.exo_progress
  )

  if (timeBar is DefaultTimeBar) {
   timeBar.setPlayedColor(
    Color.parseColor("#E50914")
   )

   timeBar.setScrubberColor(
    Color.parseColor("#E50914")
   )

   timeBar.setBufferedColor(
    Color.parseColor("#777777")
   )

   timeBar.setUnplayedColor(
    Color.parseColor("#444444")
   )
  }
 }

 private fun updateFullscreen() {
  val landscape =
   resources.configuration.orientation ==
           Configuration.ORIENTATION_LANDSCAPE

  @Suppress("DEPRECATION")
  if (landscape) {
   window.decorView.systemUiVisibility =
    View.SYSTEM_UI_FLAG_FULLSCREEN or
            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY

   fullscreenButton.text = "⊡"
  } else {
   window.decorView.systemUiVisibility = 0
   fullscreenButton.text = "⛶"
  }
 }

 override fun onConfigurationChanged(
  newConfig: Configuration
 ) {
  super.onConfigurationChanged(newConfig)
  updateFullscreen()
 }

 override fun onStart() {
  super.onStart()

  val r = ref ?: return
  val url = intent.getStringExtra("url") ?: return

  val p = ExoPlayer.Builder(this).build()

  player = p
  ready = false

  playerView.player = p

  p.setMediaItem(MediaItem.fromUri(url))

  p.addListener(object : Player.Listener {

   override fun onPlayerError(
    error: PlaybackException
   ) {
    Toast.makeText(
     this@PlayerActivity,
     "Không thể phát video",
     Toast.LENGTH_LONG
    ).show()
   }
  })

  // Khôi phục vị trí xem phim
  r.get().addOnCompleteListener { task ->

   if (player !== p) {
    return@addOnCompleteListener
   }

   val saved = if (task.isSuccessful) {
    task.result?.getLong("positionMs") ?: 0L
   } else {
    position
   }

   p.seekTo(
    maxOf(
     0L,
     if (positionKnown) position else saved
    )
   )

   p.prepare()
   p.playWhenReady = shouldPlay

   ready = true
  }
 }

 override fun onSaveInstanceState(outState: Bundle) {

  val p = player

  if (p != null && ready) {
   position = if (
    p.playbackState == Player.STATE_ENDED
   ) {
    0L
   } else {
    p.currentPosition
   }

   positionKnown = true
   shouldPlay = p.playWhenReady
  }

  outState.putLong("position", position)
  outState.putBoolean("positionKnown", positionKnown)
  outState.putBoolean("shouldPlay", shouldPlay)

  super.onSaveInstanceState(outState)
 }

 override fun onStop() {

  player?.let { p ->

   if (ready) {

    position = if (
     p.playbackState == Player.STATE_ENDED
    ) {
     0L
    } else {
     p.currentPosition
    }

    positionKnown = true
    shouldPlay = p.playWhenReady

    // Lưu lịch sử xem lên Firebase
    ref?.set(
     mapOf(
      "movieId" to
              intent.getStringExtra("movie").orEmpty(),

      "episodeId" to
              intent.getStringExtra("episode").orEmpty(),

      "positionMs" to position,

      "updatedAt" to
              FieldValue.serverTimestamp()
     )
    )
   }

   playerView.player = null
   p.release()
  }

  player = null
  ready = false

  super.onStop()
 }
}