package org.telegram.fishgram;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.app.Activity;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.ViewGroup;
import android.view.animation.OvershootInterpolator;
import android.widget.FrameLayout;
import android.widget.TextView;

import org.telegram.messenger.LiteMode;
import org.telegram.ui.LaunchActivity;

/** A big gift that pops up in the middle of the screen, with confetti. */
final class DonationAnimation {

    private DonationAnimation() {}

    static void play(Activity activity, String emoji) {
        final LaunchActivity launch = LaunchActivity.instance;
        if (launch != null && launch.getFireworksOverlay() != null) {
            launch.getFireworksOverlay().start();
        }
        if (activity == null || activity.getWindow() == null || LiteMode.isPowerSaverApplied()) {
            return;
        }
        final ViewGroup parent = (ViewGroup) activity.getWindow().getDecorView();
        final TextView view = new TextView(activity);
        view.setText(emoji);
        view.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 110);
        view.setTextColor(0xFF000000);
        view.setGravity(Gravity.CENTER);
        view.setScaleX(0.2f);
        view.setScaleY(0.2f);
        view.setAlpha(0f);
        view.setRotation(-20f);
        parent.addView(view, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));

        view.animate().alpha(1f).scaleX(1f).scaleY(1f).rotation(0f)
            .setDuration(450).setInterpolator(new OvershootInterpolator(2f))
            .setListener(new AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(Animator animation) {
                    view.animate().alpha(0f).scaleX(1.4f).scaleY(1.4f)
                        .setStartDelay(700).setDuration(300)
                        .setListener(new AnimatorListenerAdapter() {
                            @Override
                            public void onAnimationEnd(Animator end) {
                                parent.removeView(view);
                            }
                        }).start();
                }
            }).start();
    }
}
