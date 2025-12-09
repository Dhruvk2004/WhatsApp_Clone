package com.example.whatsapp_sdk_clone.ui.activities

import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.animation.PropertyValuesHolder
import android.animation.ValueAnimator
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.animation.doOnEnd
import androidx.core.app.NotificationManagerCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.cometchat.calls.core.CallAppSettings
import com.cometchat.calls.core.CometChatCalls
import com.cometchat.chat.constants.CometChatConstants
import com.cometchat.chat.core.AppSettings
import com.cometchat.chat.core.Call
import com.cometchat.chat.core.CometChat
import com.cometchat.chat.exceptions.CometChatException
import com.example.whatsapp_sdk_clone.R
import com.example.whatsapp_sdk_clone.utils.RingtonePlayer
import com.example.whatsapp_sdk_clone.utils.AppConstants
import com.squareup.picasso.Picasso

class IncomingCallActivity : AppCompatActivity() {

    companion object {
        var instance : IncomingCallActivity? = null
    }

    private val animationHandler = Handler(Looper.getMainLooper())
    private var pulseAnimationRunnable: Runnable? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        instance = this
        setContentView(R.layout.activity_incoming_call)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val notificationId = intent.getIntExtra("NOTIFICATION_ID", -1)
        if (notificationId != -1) {
            NotificationManagerCompat.from(this).cancel(notificationId)
        }

        if (!CometChat.isInitialized()) {
            Log.d("IncomingCallActivity_Logs", "CometChat not initialized, initializing now")
            initializeCometChat()
        }

        // Get intent extras
        val callerUid = intent.getStringExtra(AppConstants.CALLER_UID)
        val callerName = intent.getStringExtra(AppConstants.CALLER_NAME)
        val avatarUrl = intent.getStringExtra(AppConstants.CALLER_AVATAR)
        val session_id = intent.getStringExtra(AppConstants.SESSION_ID)

        // Set username
        val usernameTextView = findViewById<TextView>(R.id.username_txt)
        usernameTextView.text = callerName ?: "Unknown User"

        // Set avatar image
        val avatarImageView = findViewById<ImageView>(R.id.profile_image)
        if (avatarUrl != null && avatarUrl.isNotEmpty()) {
            Picasso.get()
                .load(avatarUrl)
                .placeholder(R.drawable.profile)
                .error(R.drawable.profile)
                .into(avatarImageView)
        } else {
            avatarImageView.setImageResource(R.drawable.profile)
        }

        // Start animations after UI setup
        startAnimations()

        findViewById<ImageView>(R.id.end_call_btn).setOnClickListener {
            // Add click animation
            animateButtonClick(it) {
                // Handle end call action
                RingtonePlayer.stop()
                CometChat.rejectCall(
                    session_id!!,
                    CometChatConstants.CALL_STATUS_REJECTED,
                    object : CometChat.CallbackListener<Call>() {

                        override fun onSuccess(p0: Call?) {
                            Log.d("IncomingCallActivity_Logs", "Call rejected successfully")
                            finishWithAnimation(false)
                        }

                        override fun onError(p0: CometChatException?) {
                            Log.d("IncomingCallActivity_Logs", "Error rejecting call: ${p0?.message}")
                            finish()
                        }
                    })
            }
        }

        findViewById<ImageView>(R.id.accept_call_btn).setOnClickListener {
            // Add click animation
            animateButtonClick(it) {
                RingtonePlayer.stop()
                CometChat.acceptCall(session_id!!, object : CometChat.CallbackListener<Call>() {

                    override fun onSuccess(call: Call?) {
                        Log.d("IncomingCallActivity_Logs", "Call accepted successfully")

                        val intent = Intent(this@IncomingCallActivity, CallActivity::class.java).apply {
                            putExtra(AppConstants.SESSION_ID, call?.sessionId)
                            putExtra(AppConstants.CALL_TYPE, "user")
                            putExtra(AppConstants.CALLER_UID, call?.sender?.uid)
                            putExtra(AppConstants.CALLER_NAME, call?.sender?.name)
                            putExtra(AppConstants.IS_CALLER,false)
                            putExtra(AppConstants.CALLER_AVATAR, call?.sender?.avatar)
                            putExtra(AppConstants.IS_VIDEO_CALL, call?.type == CometChatConstants.CALL_TYPE_VIDEO)
                        }
                        startActivity(intent)
                        finishWithAnimation(true)
                    }

                    override fun onError(p0: CometChatException?) {
                        Log.d("IncomingCallActivity_Logs", "Error accepting call: ${p0?.message}")
                    }
                })
            }
        }
    }

    private fun startAnimations() {
        // Start all entrance animations
        Handler(Looper.getMainLooper()).postDelayed({
            animateEntranceEffects()
            startPulseAnimation()
            animateProfileImage()
            animateCallButtons()
        }, 100) // Small delay to ensure layout is ready
    }

    private fun animateEntranceEffects() {
        // Find views safely
        val callInfoSection = findViewById<View>(R.id.call_info_section)
        val userInfoSection = findViewById<View>(R.id.user_info_section)
        val callControlsSection = findViewById<View>(R.id.call_controls_section)

        // Animate call info section (if exists)
        callInfoSection?.let { section ->
            section.alpha = 0f
            section.animate()
                .alpha(1f)
                .setDuration(800)
                .setInterpolator(DecelerateInterpolator())
                .start()
        }

        // Animate user info section (if exists)
        userInfoSection?.let { section ->
            section.translationY = 100f
            section.alpha = 0f
            section.animate()
                .translationY(0f)
                .alpha(1f)
                .setDuration(600)
                .setStartDelay(200)
                .setInterpolator(DecelerateInterpolator())
                .start()
        }

        // Animate call controls section (if exists)
        callControlsSection?.let { section ->
            section.translationY = 200f
            section.alpha = 0f
            section.animate()
                .translationY(0f)
                .alpha(1f)
                .setDuration(700)
                .setStartDelay(400)
                .setInterpolator(DecelerateInterpolator())
                .start()
        }

    }

    private fun startPulseAnimation() {
        val pulseRing1 = findViewById<View>(R.id.pulse_ring_1)
        val pulseRing2 = findViewById<View>(R.id.pulse_ring_2)
        val pulseRing3 = findViewById<View>(R.id.pulse_ring_3)

        val pulseRings = listOfNotNull(pulseRing1, pulseRing2, pulseRing3)

        if (pulseRings.isNotEmpty()) {
            pulseAnimationRunnable = object : Runnable {
                override fun run() {
                    pulseRings.forEachIndexed { index, ring ->
                        // Stagger the animation for each ring
                        animationHandler.postDelayed({
                            animatePulseRing(ring)
                        }, (index * 200).toLong())
                    }

                    // Repeat the animation
                    animationHandler.postDelayed(this, 2000)
                }
            }

            animationHandler.post(pulseAnimationRunnable!!)
        }
    }

    private fun animatePulseRing(ring: View) {
        val scaleAnimator = ObjectAnimator.ofFloat(ring, "scaleX", 1f, 1.3f, 1f).apply {
            duration = 1500
            interpolator = DecelerateInterpolator()
        }

        val scaleYAnimator = ObjectAnimator.ofFloat(ring, "scaleY", 1f, 1.3f, 1f).apply {
            duration = 1500
            interpolator = DecelerateInterpolator()
        }

        val alphaAnimator = ObjectAnimator.ofFloat(ring, "alpha", 0.5f, 0.1f, 0.5f).apply {
            duration = 1500
            interpolator = DecelerateInterpolator()
        }

        AnimatorSet().apply {
            playTogether(scaleAnimator, scaleYAnimator, alphaAnimator)
            start()
        }
    }

    private fun animateProfileImage() {
        val profileSection = findViewById<View>(R.id.profile_section)
        val profileImage = findViewById<ImageView>(R.id.profile_image)

        // Scale animation for profile section entrance (if exists)
        profileSection?.let { section ->
            section.scaleX = 0.8f
            section.scaleY = 0.8f
            section.alpha = 0f

            section.animate()
                .scaleX(1f)
                .scaleY(1f)
                .alpha(1f)
                .setDuration(800)
                .setStartDelay(300)
                .setInterpolator(DecelerateInterpolator())
                .start()
        }

        // Subtle breathing animation for profile image
        profileImage?.let { image ->
            val breatheAnimator = ObjectAnimator.ofFloat(image, "scaleX", 1f, 1.05f, 1f).apply {
                duration = 3000
                repeatCount = ValueAnimator.INFINITE
                repeatMode = ValueAnimator.REVERSE
                interpolator = DecelerateInterpolator()
            }

            val breatheYAnimator = ObjectAnimator.ofFloat(image, "scaleY", 1f, 1.05f, 1f).apply {
                duration = 3000
                repeatCount = ValueAnimator.INFINITE
                repeatMode = ValueAnimator.REVERSE
                interpolator = DecelerateInterpolator()
            }

            AnimatorSet().apply {
                playTogether(breatheAnimator, breatheYAnimator)
                startDelay = 1000
                start()
            }
        }
    }

    private fun animateCallButtons() {
        val acceptBtn = findViewById<ImageView>(R.id.accept_call_btn)
        val endBtn = findViewById<ImageView>(R.id.end_call_btn)

        // Animate accept button
        acceptBtn.parent?.let { cardView ->
            (cardView as View).scaleX = 0f
            (cardView as View).scaleY = 0f
            cardView.animate()
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(400)
                .setStartDelay(800)
                .setInterpolator(DecelerateInterpolator())
                .start()
        }

        // Animate decline button
        endBtn.parent?.let { cardView ->
            (cardView as View).scaleX = 0f
            (cardView as View).scaleY = 0f
            cardView.animate()
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(400)
                .setStartDelay(900)
                .setInterpolator(DecelerateInterpolator())
                .start()
        }

        // Add floating animation to buttons
        startButtonFloatAnimation()
    }

    private fun startButtonFloatAnimation() {
        val acceptBtn = findViewById<ImageView>(R.id.accept_call_btn)
        val endBtn = findViewById<ImageView>(R.id.end_call_btn)

        // Float animation for accept button
        acceptBtn.parent?.let { cardView ->
            val acceptFloat = ObjectAnimator.ofFloat(cardView as View, "translationY", 0f, -10f, 0f).apply {
                duration = 2000
                repeatCount = ValueAnimator.INFINITE
                repeatMode = ValueAnimator.REVERSE
                interpolator = DecelerateInterpolator()
            }
            acceptFloat.start()
        }

        // Float animation for decline button (opposite phase)
        endBtn.parent?.let { cardView ->
            val declineFloat = ObjectAnimator.ofFloat(cardView as View, "translationY", 0f, 10f, 0f).apply {
                duration = 2000
                repeatCount = ValueAnimator.INFINITE
                repeatMode = ValueAnimator.REVERSE
                interpolator = DecelerateInterpolator()
                startDelay = 1000 // Offset for natural feel
            }
            declineFloat.start()
        }
    }

    private fun animateButtonClick(view: View, onComplete: () -> Unit) {
        val scaleDown = ObjectAnimator.ofPropertyValuesHolder(
            view,
            PropertyValuesHolder.ofFloat("scaleX", 1f, 0.9f),
            PropertyValuesHolder.ofFloat("scaleY", 1f, 0.9f)
        ).apply {
            duration = 100
        }

        val scaleUp = ObjectAnimator.ofPropertyValuesHolder(
            view,
            PropertyValuesHolder.ofFloat("scaleX", 0.9f, 1f),
            PropertyValuesHolder.ofFloat("scaleY", 0.9f, 1f)
        ).apply {
            duration = 100
        }

        scaleDown.doOnEnd {
            scaleUp.start()
            onComplete()
        }

        scaleDown.start()
    }

    private fun finishWithAnimation(accepted: Boolean) {
        // Stop all animations
        stopAnimations()

        val mainView = findViewById<View>(R.id.main)

        if (accepted) {
            // Fade out for accepted calls
            val fadeOut = ObjectAnimator.ofFloat(mainView, "alpha", 1f, 0f).apply {
                duration = 300
            }

            fadeOut.doOnEnd {
                finish()
            }

            fadeOut.start()
        } else {
            // Slide down for declined calls
            val slideDown = ObjectAnimator.ofFloat(mainView, "translationY", 0f, mainView.height.toFloat()).apply {
                duration = 400
                interpolator = DecelerateInterpolator()
            }

            val fadeOut = ObjectAnimator.ofFloat(mainView, "alpha", 1f, 0f).apply {
                duration = 400
            }

            AnimatorSet().apply {
                playTogether(slideDown, fadeOut)
                doOnEnd {
                    finish()
                }
                start()
            }
        }
    }

    private fun stopAnimations() {
        // Stop pulse animation
        pulseAnimationRunnable?.let { animationHandler.removeCallbacks(it) }

        // Clear all ongoing animations on main view
        val mainView = findViewById<View>(R.id.main)
        mainView.clearAnimation()
    }

    override fun onDestroy() {
        super.onDestroy()
        stopAnimations()
        instance = null
    }

    private fun initializeCometChat() {
        val appSettings = AppSettings.AppSettingsBuilder()
            .subscribePresenceForAllUsers()
            .setRegion(AppConstants.REGION)
            .autoEstablishSocketConnection(true)
            .build()

        CometChat.init(this, AppConstants.APP_ID, appSettings, object : CometChat.CallbackListener<String>() {
            override fun onSuccess(p0: String?) {
                Log.d("Initialization", "CometChat Initialization successful")

                // ✅ Ensure this is posted to the Main Thread
                Handler(Looper.getMainLooper()).post {
                    val callAppSettings = CallAppSettings.CallAppSettingBuilder()
                        .setAppId(AppConstants.APP_ID)
                        .setRegion(AppConstants.REGION)
                        .build()

                    CometChatCalls.init(this@IncomingCallActivity, callAppSettings, object : CometChatCalls.CallbackListener<String>() {
                        override fun onSuccess(s: String?) {
                            Log.d("Call Initialization", "Call initialization completed successfully")
                        }

                        override fun onError(e: com.cometchat.calls.exceptions.CometChatException) {
                            Log.d("Call Initialization", "Call initialization failed: ${e.message}")
                        }
                    })
                }
            }

            override fun onError(p0: CometChatException?) {
                Log.d("Initialization", "CometChat Initialization failed: ${p0?.message}")
            }
        })
    }

}