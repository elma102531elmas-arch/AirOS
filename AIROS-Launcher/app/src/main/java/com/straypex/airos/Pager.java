package com.straypex.airos;

import android.content.Context;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.view.animation.PathInterpolator;
import android.widget.OverScroller;

/** iOS gibi yatay sayfalı ana ekran. */
public class Pager extends ViewGroup {

    public interface Listener {
        void onScroll(float pos);
        void onLongPress();
    }

    Listener listener;
    int page = 0;

    private final OverScroller sc;
    private VelocityTracker vt;
    private final int slop, minFling, longTimeout;
    private float downX, downY, lastX, fx;
    private boolean drag;
    private final Runnable longR = () -> {
        if (listener != null) listener.onLongPress();
    };

    public Pager(Context c) {
        super(c);
        sc = new OverScroller(c, new PathInterpolator(0.22f, 1f, 0.36f, 1f));
        ViewConfiguration vc = ViewConfiguration.get(c);
        slop = vc.getScaledTouchSlop();
        minFling = vc.getScaledMinimumFlingVelocity() * 3;
        longTimeout = ViewConfiguration.getLongPressTimeout();
    }

    @Override
    protected void onMeasure(int ws, int hs) {
        int w = MeasureSpec.getSize(ws), h = MeasureSpec.getSize(hs);
        for (int i = 0; i < getChildCount(); i++) {
            getChildAt(i).measure(MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(h, MeasureSpec.EXACTLY));
        }
        setMeasuredDimension(w, h);
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        int w = r - l, h = b - t;
        for (int i = 0; i < getChildCount(); i++) getChildAt(i).layout(i * w, 0, (i + 1) * w, h);
        if (sc.isFinished() && !drag) {
            int target = clampPage(page) * w;
            if (getScrollX() != target) scrollTo(target, 0);
        }
    }

    int clampPage(int p) {
        return Math.max(0, Math.min(p, getChildCount() - 1));
    }

    int maxX() {
        return Math.max(0, (getChildCount() - 1) * getWidth());
    }

    private void track(MotionEvent e) {
        if (vt == null) vt = VelocityTracker.obtain();
        vt.addMovement(e);
    }

    private void resetTrack() {
        if (vt != null) {
            vt.recycle();
            vt = null;
        }
    }

    private void startDrag(float x) {
        drag = true;
        lastX = x;
        removeCallbacks(longR);
        ViewParent p = getParent();
        if (p != null) p.requestDisallowInterceptTouchEvent(true);
    }

    @Override
    public boolean onInterceptTouchEvent(MotionEvent e) {
        int a = e.getActionMasked();
        if (a == MotionEvent.ACTION_DOWN) {
            resetTrack();
            track(e);
            downX = e.getX();
            downY = e.getY();
            fx = getScrollX();
            drag = false;
            if (!sc.isFinished()) {
                sc.abortAnimation();
                fx = getScrollX();
                startDrag(e.getX());
            }
            return drag;
        }
        track(e);
        if (a == MotionEvent.ACTION_MOVE && !drag) {
            float dx = e.getX() - downX, dy = e.getY() - downY;
            if (Math.abs(dx) > slop && Math.abs(dx) > Math.abs(dy) * 1.1f) startDrag(e.getX());
        }
        if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) drag = false;
        return drag;
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                resetTrack();
                track(e);
                downX = lastX = e.getX();
                downY = e.getY();
                fx = getScrollX();
                if (!sc.isFinished()) {
                    sc.abortAnimation();
                    fx = getScrollX();
                    startDrag(e.getX());
                } else {
                    drag = false;
                    postDelayed(longR, longTimeout);
                }
                return true;
            case MotionEvent.ACTION_MOVE: {
                track(e);
                if (!drag) {
                    float dx = e.getX() - downX, dy = e.getY() - downY;
                    if (Math.abs(dx) > slop || Math.abs(dy) > slop) removeCallbacks(longR);
                    if (Math.abs(dx) > slop && Math.abs(dx) > Math.abs(dy)) startDrag(e.getX());
                    else return true;
                }
                float d = lastX - e.getX();
                lastX = e.getX();
                if (fx < 0 || fx > maxX()) d *= 0.35f;
                fx += d;
                scrollTo(Math.round(fx), 0);
                return true;
            }
            case MotionEvent.ACTION_UP:
                track(e);
                removeCallbacks(longR);
                if (drag && vt != null) {
                    vt.computeCurrentVelocity(1000);
                    fling(vt.getXVelocity());
                }
                drag = false;
                resetTrack();
                return true;
            case MotionEvent.ACTION_CANCEL:
                removeCallbacks(longR);
                if (drag) snap(Math.round(getScrollX() / (float) Math.max(1, getWidth())));
                drag = false;
                resetTrack();
                return true;
        }
        return true;
    }

    private void fling(float v) {
        float pos = getScrollX() / (float) Math.max(1, getWidth());
        int target;
        if (v < -minFling) target = (int) Math.floor(pos) + 1;
        else if (v > minFling) target = (int) Math.ceil(pos) - 1;
        else target = Math.round(pos);
        snap(target);
    }

    void snap(int t) {
        t = clampPage(t);
        page = t;
        int w = Math.max(1, getWidth());
        int dx = t * getWidth() - getScrollX();
        int dur = Math.max(260, Math.min(520, (int) (Math.abs(dx) / (float) w * 600)));
        sc.startScroll(getScrollX(), 0, dx, 0, dur);
        postInvalidateOnAnimation();
    }

    void setPage(int p, boolean animate) {
        if (getWidth() == 0 || !animate) {
            page = clampPage(p);
            if (getWidth() > 0) {
                sc.abortAnimation();
                scrollTo(page * getWidth(), 0);
            }
        } else {
            snap(p);
        }
    }

    @Override
    public void computeScroll() {
        if (sc.computeScrollOffset()) {
            scrollTo(sc.getCurrX(), 0);
            postInvalidateOnAnimation();
        }
    }

    @Override
    protected void onScrollChanged(int l, int t, int ol, int ot) {
        super.onScrollChanged(l, t, ol, ot);
        if (listener != null && getWidth() > 0) listener.onScroll(l / (float) getWidth());
    }

    /** Sabit ızgaralı sayfa: her çocuğun tag'i int[]{hücre, genişlik, yükseklik}. */
    static class CellPage extends ViewGroup {
        final int cols, rows;

        CellPage(Context c, int cols, int rows) {
            super(c);
            this.cols = cols;
            this.rows = rows;
        }

        void addCell(View v, int cell, int sx, int sy) {
            v.setTag(new int[]{cell, sx, sy});
            addView(v);
        }

        @Override
        protected void onMeasure(int ws, int hs) {
            int w = MeasureSpec.getSize(ws), h = MeasureSpec.getSize(hs);
            int cw = (w - getPaddingLeft() - getPaddingRight()) / cols, ch = h / rows;
            for (int i = 0; i < getChildCount(); i++) {
                View v = getChildAt(i);
                int[] t = (int[]) v.getTag();
                v.measure(MeasureSpec.makeMeasureSpec(cw * t[1], MeasureSpec.EXACTLY),
                        MeasureSpec.makeMeasureSpec(ch * t[2], MeasureSpec.EXACTLY));
            }
            setMeasuredDimension(w, h);
        }

        @Override
        protected void onLayout(boolean changed, int l, int t, int r, int b) {
            int w = r - l, h = b - t;
            int cw = (w - getPaddingLeft() - getPaddingRight()) / cols, ch = h / rows;
            for (int i = 0; i < getChildCount(); i++) {
                View v = getChildAt(i);
                int[] tg = (int[]) v.getTag();
                int x = getPaddingLeft() + (tg[0] % cols) * cw, y = (tg[0] / cols) * ch;
                v.layout(x, y, x + v.getMeasuredWidth(), y + v.getMeasuredHeight());
            }
        }
    }
}
