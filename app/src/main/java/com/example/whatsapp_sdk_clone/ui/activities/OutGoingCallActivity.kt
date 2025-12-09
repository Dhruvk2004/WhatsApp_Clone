package com.example.whatsapp_sdk_clone.ui.activities

import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.annotation.SuppressLint
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.AccelerateInterpolator
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import android.widget.*
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.cometchat.chat.exceptions.CometChatException
import com.cometchat.chat.core.CometChat
import com.cometchat.chat.constants.CometChatConstants
import com.cometchat.chat.core.Call
import com.example.whatsapp_sdk_clone.R
import com.example.whatsapp_sdk_clone.utils.AppConstants
import com.squareup.picasso.Picasso


class OutGoingCallActivity : AppCompatActivity() {
    @SuppressLint("MissingInflatedId")

    companion object {
        var instance : OutGoingCallActivity? = null
    }

    private var pulseAnimator1: AnimatorSet? = null
    private var pulseAnimator2: AnimatorSet? = null
    private var pulseAnimator3: AnimatorSet? = null

    @SuppressLint("MissingInflatedId")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        instance = this
        enableEdgeToEdge()
        setContentView(R.layout.activity_out_going_call)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        // Get intent extras
        val userName = intent.getStringExtra(AppConstants.RECEIVER_NAME)
        val avatarUrl = intent.getStringExtra(AppConstants.RECEIVER_AVATAR)
        val session_id = intent.getStringExtra(AppConstants.SESSION_ID)
        val isVideoCall = intent.getBooleanExtra(AppConstants.IS_VIDEO_CALL, false)

        // Set username
        val usernameTextView = findViewById<TextView>(R.id.username_txt)
        usernameTextView.text = userName ?: "Unknown User"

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

        // Set call type text
        val callTypeTextView = findViewById<TextView>(R.id.tv_calltype)
        if (isVideoCall) {
            callTypeTextView.text = getString(R.string.video_call)
        } else {
            callTypeTextView.text = getString(R.string.voice_call)
        }

        // Set click listener for the end call button
        findViewById<ImageView>(R.id.end_call_btn).setOnClickListener {
            // Add button press animation
            animateButtonPress(it) {
                // Handle end call action
                CometChat.rejectCall(session_id!!, CometChatConstants.CALL_STATUS_CANCELLED, object : CometChat.CallbackListener<Call>() {
                    override fun onSuccess(p0: Call?) {
                        Log.d("OutGoingCallActivity", "Call rejected successfully")
                        finish()
                    }

                    override fun onError(p0: CometChatException?) {
                        Log.d("OutGoingCallActivity", "Error rejecting call: ${p0?.message}")
                    }
                })
                finish()
            }
        }

        // Start animations after a short delay to ensure views are laid out
        Handler(Looper.getMainLooper()).postDelayed({
            startEntryAnimations()
            startPulseAnimations()
        }, 100)
    }

    private fun startEntryAnimations() {
        val callInfoSection = findViewById<LinearLayout>(R.id.call_info_section)
        val profileSection = findViewById<RelativeLayout>(R.id.profile_section)
        val userInfoSection = findViewById<LinearLayout>(R.id.user_info_section)
        val callControlsSection = findViewById<LinearLayout>(R.id.call_controls_section)

        // Animate call info section from top
        callInfoSection.alpha = 0f
        callInfoSection.translationY = -100f
        callInfoSection.animate()
            .alpha(1f)
            .translationY(0f)
            .setDuration(600)
            .setInterpolator(DecelerateInterpolator())
            .start()

        // Animate profile section with scale and fade
        profileSection.alpha = 0f
        profileSection.scaleX = 0.8f
        profileSection.scaleY = 0.8f
        profileSection.animate()
            .alpha(1f)
            .scaleX(1f)
            .scaleY(1f)
            .setDuration(800)
            .setStartDelay(200)
            .setInterpolator(OvershootInterpolator(1.1f))
            .start()

        // Animate user info section from bottom
        userInfoSection.alpha = 0f
        userInfoSection.translationY = 50f
        userInfoSection.animate()
            .alpha(1f)
            .translationY(0f)
            .setDuration(600)
            .setStartDelay(400)
            .setInterpolator(DecelerateInterpolator())
            .start()

        // Animate call controls section from bottom
        callControlsSection.alpha = 0f
        callControlsSection.translationY = 100f
        callControlsSection.animate()
            .alpha(1f)
            .translationY(0f)
            .setDuration(700)
            .setStartDelay(600)
            .setInterpolator(OvershootInterpolator(0.8f))
            .start()
    }

    private fun startPulseAnimations() {
        val ring1 = findViewById<View>(R.id.connection_ring_1)
        val ring2 = findViewById<View>(R.id.connection_ring_2)
        val ring3 = findViewById<View>(R.id.connection_ring_3)

        // Pulse animation for ring 1
        pulseAnimator1 = createPulseAnimator(ring1, 0.2f, 0.4f, 2000, 0)

        // Pulse animation for ring 2
        pulseAnimator2 = createPulseAnimator(ring2, 0.3f, 0.5f, 2000, 300)

        // Pulse animation for ring 3
        pulseAnimator3 = createPulseAnimator(ring3, 0.4f, 0.6f, 2000, 600)

        // Start all pulse animations
        pulseAnimator1?.start()
        pulseAnimator2?.start()
        pulseAnimator3?.start()

        // Add breathing animation to profile image
        val profileImage = findViewById<ImageView>(R.id.profile_image)
        val breatheAnimator = ObjectAnimator.ofFloat(profileImage, "scaleX", 1f, 1.03f, 1f)
        breatheAnimator.duration = 3000
        breatheAnimator.repeatCount = ObjectAnimator.INFINITE
        breatheAnimator.interpolator = AccelerateDecelerateInterpolator()

        val breatheAnimatorY = ObjectAnimator.ofFloat(profileImage, "scaleY", 1f, 1.03f, 1f)
        breatheAnimatorY.duration = 3000
        breatheAnimatorY.repeatCount = ObjectAnimator.INFINITE
        breatheAnimatorY.interpolator = AccelerateDecelerateInterpolator()

        val animatorSet = AnimatorSet()
        animatorSet.playTogether(breatheAnimator, breatheAnimatorY)
        animatorSet.start()
    }

    private fun createPulseAnimator(
        view: View,
        startAlpha: Float,
        endAlpha: Float,
        duration: Long,
        startDelay: Long
    ): AnimatorSet {
        val scaleXAnimator = ObjectAnimator.ofFloat(view, "scaleX", 1f, 1.2f, 1f).apply {
            repeatCount = ObjectAnimator.INFINITE
            repeatMode = ObjectAnimator.RESTART
        }

        val scaleYAnimator = ObjectAnimator.ofFloat(view, "scaleY", 1f, 1.2f, 1f).apply {
            repeatCount = ObjectAnimator.INFINITE
            repeatMode = ObjectAnimator.RESTART
        }

        val alphaAnimator = ObjectAnimator.ofFloat(view, "alpha", startAlpha, endAlpha, startAlpha).apply {
            repeatCount = ObjectAnimator.INFINITE
            repeatMode = ObjectAnimator.RESTART
        }

        return AnimatorSet().apply {
            playTogether(scaleXAnimator, scaleYAnimator, alphaAnimator)
            this.duration = duration
            this.startDelay = startDelay
            interpolator = AccelerateDecelerateInterpolator()
            start()
        }
    }

    private fun animateButtonPress(view: View, onComplete: () -> Unit) {
        view.animate()
            .scaleX(0.9f)
            .scaleY(0.9f)
            .setDuration(100)
            .setInterpolator(AccelerateInterpolator())
            .withEndAction {
                view.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(100)
                    .setInterpolator(DecelerateInterpolator())
                    .withEndAction {
                        onComplete()
                    }
                    .start()
            }
            .start()
    }

    private fun addFloatingAnimation() {
        val username = findViewById<TextView>(R.id.username_txt)
        val floatAnimator = ObjectAnimator.ofFloat(username, "translationY", 0f, -10f, 0f)
        floatAnimator.duration = 4000
        floatAnimator.repeatCount = ObjectAnimator.INFINITE
        floatAnimator.interpolator = AccelerateDecelerateInterpolator()
        floatAnimator.start()
    }

    override fun onResume() {
        super.onResume()
        // Add subtle floating animation to username
        addFloatingAnimation()
    }

    override fun onDestroy() {
        super.onDestroy()
        instance = null

        // Clean up animators to prevent memory leaks
        pulseAnimator1?.cancel()
        pulseAnimator2?.cancel()
        pulseAnimator3?.cancel()
        pulseAnimator1 = null
        pulseAnimator2 = null
        pulseAnimator3 = null
    }


}
