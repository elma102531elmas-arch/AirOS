package com.straypex.airos;

import android.animation.TimeInterpolator;

/** Fiziksel yay eğrisi: iOS gibi yumuşak, hafif esneyen animasyonlar için. */
class Spring implements TimeInterpolator {

    final double z, w, wd;

    /** damping 0..1 (küçük = daha çok esner), omega = hız */
    Spring(double damping, double omega) {
        z = Math.min(0.99, damping);
        w = omega;
        wd = w * Math.sqrt(1 - z * z);
    }

    @Override
    public float getInterpolation(float t) {
        double e = Math.exp(-z * w * t);
        return (float) (1 - e * (Math.cos(wd * t) + (z * w / wd) * Math.sin(wd * t)));
    }
}
