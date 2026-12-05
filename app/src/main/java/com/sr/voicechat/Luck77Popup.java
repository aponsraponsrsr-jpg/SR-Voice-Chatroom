package com.sr.voicechat;

import android.app.Dialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;
import com.bumptech.glide.Glide;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class Luck77Popup extends DialogFragment {

    // 9 ঘর - 0=জাম, 1=তরমুজ, 2=77
    // সিরিয়াল: জাম, তরমুজ, জাম, তরমুজ, জাম, তরমুজ, জাম, তরমুজ, 77
    private final int[] SLOTS = {0, 1, 0, 1, 0, 1, 0, 1, 2};
    private final String[] SLOT_EMOJI = {"🍇", "🍉", "🍇", "🍉", "🍇", "🍉", "🍇", "🍉", "77"};

    private String myId = "", myName = "User", myPhoto = "";
    private long wallet = 0;
    private long selectedChip = 1000;
    private long betWatermelon = 0, bet77 = 0, betJam = 0;
    private long lastBetW = 0, lastBet77 = 0, lastBetJam = 0;
    private int roundNo = 0;
    private boolean spinning = false;
    private List<String> history = new ArrayList<>();
    private Handler timerHandler = new Handler(Looper.getMainLooper());
    private Runnable timerRunnable;
    private int countdown = 15;

    private TextView tvRound, tvWallet, tvName, tvResult, tvCenter;
    private TextView tvBetW, tvBet77, tvBetP, tvTotalW, tvTotal77, tvTotalP;
    private LinearLayout historyRow;
    private WheelView wheelView;
    private ImageView imgMyPhoto;

    @NonNull @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        Dialog d = super.onCreateDialog(savedInstanceState);
        if (d.getWindow() != null) d.getWindow().requestFeature(Window.FEATURE_NO_TITLE);
        return d;
    }

    private String formatCoins(long v) {
        if (v >= 1000000) {
            long m = v / 1000000; long rem = (v % 1000000) / 100000;
            if (rem == 0) return m + "M"; return m + "." + rem + "M";
        }
        if (v >= 1000) {
            long k = v / 1000; long rem = (v % 1000) / 100;
            if (rem == 0) return k + "K"; return k + "." + rem + "K";
        }
        return String.valueOf(v);
    }

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        LinearLayout root = new LinearLayout(getContext());
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFF2A0A4E);
        root.setPadding(24, 12, 24, 12);

        try {
            SharedPreferences prefs = requireContext().getSharedPreferences("SR_USER", Context.MODE_PRIVATE);
            myId = prefs.getString("PROFILE_ID", "");
            if (myId.isEmpty()) myId = prefs.getString("MY_9DIGIT_ID", "");
            myName = prefs.getString("USER_NAME", "User");
            myPhoto = prefs.getString("USER_PHOTO", "");
            if (myPhoto.isEmpty()) myPhoto = prefs.getString("PROFILE_PHOTO", "");
        } catch (Exception ignored) {}

        // Top - Round
        LinearLayout top = new LinearLayout(getContext());
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView btnBack = new TextView(getContext());
        btnBack.setText("  <  ");
        btnBack.setTextColor(Color.WHITE);
        btnBack.setTextSize(22);
        btnBack.setTypeface(null, android.graphics.Typeface.BOLD);
        btnBack.setOnClickListener(v -> dismiss());
        top.addView(btnBack);
        tvRound = new TextView(getContext());
        tvRound.setText("Round:0");
        tvRound.setTextColor(Color.WHITE);
        tvRound.setTextSize(17);
        tvRound.setTypeface(null, android.graphics.Typeface.BOLD);
        tvRound.setPadding(8, 0, 0, 0);
        LinearLayout.LayoutParams lpRound = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        top.addView(tvRound, lpRound);
        root.addView(top);

        tvResult = new TextView(getContext());
        tvResult.setText("🍉 Place Your Bet!");
        tvResult.setTextColor(0xFFFFD700);
        tvResult.setTextSize(15);
        tvResult.setTypeface(null, android.graphics.Typeface.BOLD);
        tvResult.setGravity(Gravity.CENTER);
        tvResult.setPadding(0, 6, 0, 4);
        root.addView(tvResult);

        // Wheel - Premium Gold Frame + 9 slots
        FrameLayout wheelWrap = new FrameLayout(getContext());
        LinearLayout.LayoutParams lpWheelWrap = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 640);
        lpWheelWrap.gravity = Gravity.CENTER_HORIZONTAL;
        wheelWrap.setLayoutParams(lpWheelWrap);

        wheelView = new WheelView(getContext());
        FrameLayout.LayoutParams lpWheel = new FrameLayout.LayoutParams(580, 580);
        lpWheel.gravity = Gravity.CENTER;
        wheelWrap.addView(wheelView, lpWheel);

        tvCenter = new TextView(getContext());
        tvCenter.setText("15");
        tvCenter.setTextColor(0xFF00FF00);
        tvCenter.setTextSize(30);
        tvCenter.setTypeface(null, android.graphics.Typeface.BOLD);
        tvCenter.setGravity(Gravity.CENTER);
        tvCenter.setBackgroundColor(Color.BLACK);
        FrameLayout.LayoutParams lpC = new FrameLayout.LayoutParams(100, 100);
        lpC.gravity = Gravity.CENTER;
        wheelWrap.addView(tvCenter, lpC);

        TextView pointer = new TextView(getContext());
        pointer.setText("▼");
        pointer.setTextColor(0xFFFFD700);
        pointer.setTextSize(28);
        pointer.setGravity(Gravity.CENTER);
        FrameLayout.LayoutParams lpP = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lpP.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        wheelWrap.addView(pointer, lpP);
        root.addView(wheelWrap);

        // History + Repeat
        LinearLayout histWrap = new LinearLayout(getContext());
        histWrap.setOrientation(LinearLayout.HORIZONTAL);
        histWrap.setGravity(Gravity.CENTER_VERTICAL);
        histWrap.setPadding(0, 4, 0, 4);
        TextView tvNew = new TextView(getContext());
        tvNew.setText(" NEW ");
        tvNew.setTextColor(Color.WHITE);
        tvNew.setBackgroundColor(0xFFE91E63);
        tvNew.setPadding(14, 6, 14, 6);
        histWrap.addView(tvNew);
        historyRow = new LinearLayout(getContext());
        historyRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams lpHist = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        histWrap.addView(historyRow, lpHist);
        TextView btnRepeat = new TextView(getContext());
        btnRepeat.setText(" ↻ Repeat ");
        btnRepeat.setTextColor(Color.WHITE);
        btnRepeat.setBackgroundColor(0xFF7B1FA2);
        btnRepeat.setPadding(14, 8, 14, 8);
        btnRepeat.setTypeface(null, android.graphics.Typeface.BOLD);
        btnRepeat.setOnClickListener(v -> repeatLastBet());
        histWrap.addView(btnRepeat);
        root.addView(histWrap);

        // Bet Boxes - 3 ta
        LinearLayout betRow = new LinearLayout(getContext());
        betRow.setOrientation(LinearLayout.HORIZONTAL);
        betRow.setPadding(0, 8, 0, 6);
        betRow.setWeightSum(3);
        tvTotalW = new TextView(getContext()); tvBetW = new TextView(getContext());
        View boxW = makeBetBox("🍉", "x2", tvTotalW, tvBetW, () -> placeBet(1));
        tvTotal77 = new TextView(getContext()); tvBet77 = new TextView(getContext());
        View box77 = makeBetBox("77", "x8", tvTotal77, tvBet77, () -> placeBet(2));
        tvTotalP = new TextView(getContext()); tvBetP = new TextView(getContext());
        View boxP = makeBetBox("🍇", "x2", tvTotalP, tvBetP, () -> placeBet(0));
        LinearLayout.LayoutParams lpBox = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lpBox.setMargins(6, 0, 6, 0);
        betRow.addView(boxW, lpBox); betRow.addView(box77, lpBox); betRow.addView(boxP, lpBox);
        root.addView(betRow);

        // Wallet - Niche Bাম konay - Photo upore, Name majhe, Coins niche
        LinearLayout walletRow = new LinearLayout(getContext());
        walletRow.setOrientation(LinearLayout.HORIZONTAL);
        walletRow.setGravity(Gravity.CENTER_VERTICAL);
        walletRow.setBackgroundColor(0xFF1A0B2E);
        walletRow.setPadding(14, 12, 14, 12);
        imgMyPhoto = new ImageView(getContext());
        LinearLayout.LayoutParams lpImg = new LinearLayout.LayoutParams(90, 90);
        lpImg.setMargins(0, 0, 10, 0);
        walletRow.addView(imgMyPhoto, lpImg);
        if (myPhoto != null && !myPhoto.isEmpty() && myPhoto.startsWith("http")) {
            try { Glide.with(this).load(myPhoto).circleCrop().into(imgMyPhoto); } catch (Exception ignored) {}
        }
        LinearLayout nameCol = new LinearLayout(getContext());
        nameCol.setOrientation(LinearLayout.VERTICAL);
        tvName = new TextView(getContext());
        tvName.setText(myName);
        tvName.setTextColor(Color.WHITE);
        tvName.setTypeface(null, android.graphics.Typeface.BOLD);
        tvName.setTextSize(15);
        nameCol.addView(tvName);
        tvWallet = new TextView(getContext());
        tvWallet.setText("🪙 0");
        tvWallet.setTextColor(0xFFFFD700);
        tvWallet.setTextSize(14);
        tvWallet.setTypeface(null, android.graphics.Typeface.BOLD);
        nameCol.addView(tvWallet);
        LinearLayout.LayoutParams lpName = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        walletRow.addView(nameCol, lpName);
        TextView btnPlus = new TextView(getContext());
        btnPlus.setText(" + ");
        btnPlus.setTextColor(Color.BLACK);
        btnPlus.setBackgroundColor(0xFFFFD700);
        btnPlus.setTextSize(18);
        btnPlus.setTypeface(null, android.graphics.Typeface.BOLD);
        btnPlus.setPadding(16, 6, 16, 6);
        btnPlus.setOnClickListener(v -> Toast.makeText(getContext(), "Recharge - Coins kinen", Toast.LENGTH_SHORT).show());
        walletRow.addView(btnPlus);
        root.addView(walletRow);

        // Chips - 5 ta - 1K, 5K, 10K, 100K, 1M
        LinearLayout chipRow = new LinearLayout(getContext());
        chipRow.setOrientation(LinearLayout.HORIZONTAL);
        chipRow.setGravity(Gravity.CENTER);
        chipRow.setPadding(0, 12, 0, 8);
        chipRow.setWeightSum(5);
        String[] chipLabels = {"1K", "5K", "10K", "100K", "1M"};
        long[] chipVals = {1000, 5000, 10000, 100000, 1000000};
        int[] chipColors = {0xFFFF9800, 0xFF4CAF50, 0xFF2196F3, 0xFF9C27B0, 0xFFE91E63};
        for (int i = 0; i < 5; i++) {
            final int idx = i; final long val = chipVals[i];
            Button c = new Button(getContext());
            c.setText(chipLabels[idx]);
            c.setTextColor(Color.WHITE);
            c.setTypeface(null, android.graphics.Typeface.BOLD);
            c.setTextSize(13);
            c.setPadding(0, 0, 0, 0);
            GradientDrawable gd = new GradientDrawable();
            gd.setShape(GradientDrawable.OVAL);
            gd.setColor(chipColors[idx]);
            gd.setStroke(6, Color.WHITE);
            c.setBackground(gd);
            c.setOnClickListener(v -> {
                selectedChip = val;
                Toast.makeText(getContext(), "Chip: " + chipLabels[idx], Toast.LENGTH_SHORT).show();
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(112, 112);
            lp.setMargins(6, 0, 6, 0);
            chipRow.addView(c, lp);
        }
        root.addView(chipRow);

        loadWallet();
        updateBetUI();
        startTimer();
        return root;
    }

    private View makeBetBox(String emoji, String mult, TextView tvTotal, TextView tvBet, Runnable onClick) {
        LinearLayout box = new LinearLayout(getContext());
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setBackgroundColor(0xFF7B1FA2);
        box.setPadding(10, 10, 10, 10);
        // Gold Border - Premium
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(0xFF7B1FA2);
        gd.setStroke(4, 0xFFFFD700);
        gd.setCornerRadius(16);
        box.setBackground(gd);
        box.setOnClickListener(v -> onClick.run());
        tvTotal.setText("0");
        tvTotal.setTextColor(Color.WHITE);
        tvTotal.setGravity(Gravity.CENTER);
        box.addView(tvTotal);
        LinearLayout mid = new LinearLayout(getContext());
        mid.setOrientation(LinearLayout.HORIZONTAL);
        mid.setGravity(Gravity.CENTER);
        TextView e = new TextView(getContext());
        e.setText(emoji);
        e.setTextSize(32);
        mid.addView(e);
        TextView m = new TextView(getContext());
        m.setText(mult);
        m.setTextColor(0xFFFFD700);
        m.setTextSize(22);
        m.setTypeface(null, android.graphics.Typeface.BOLD);
        mid.addView(m);
        box.addView(mid);
        tvBet.setText("0");
        tvBet.setTextColor(0xFFFFD700);
        tvBet.setGravity(Gravity.CENTER);
        tvBet.setTypeface(null, android.graphics.Typeface.BOLD);
        box.addView(tvBet);
        return box;
    }

    private void placeBet(int type) {
        if (spinning) return;
        // Coins na thakle Bet hobe na - Recharge asbe - Free Bet hobe na
        if (wallet < selectedChip) {
            Toast.makeText(getContext(), "Coins nai! Recharge koren", Toast.LENGTH_LONG).show();
            return;
        }
        wallet -= selectedChip;
        if (type == 1) betWatermelon += selectedChip;
        else if (type == 2) bet77 += selectedChip;
        else betJam += selectedChip;
        updateBetUI();
    }

    private void repeatLastBet() {
        if (spinning) return;
        if (lastBetW == 0 && lastBet77 == 0 && lastBetJam == 0) {
            Toast.makeText(getContext(), "No last bet", Toast.LENGTH_SHORT).show();
            return;
        }
        long total = lastBetW + lastBet77 + lastBetJam;
        if (wallet < total) {
            Toast.makeText(getContext(), "Coins nai! Recharge koren", Toast.LENGTH_LONG).show();
            return;
        }
        wallet -= total;
        betWatermelon = lastBetW; bet77 = lastBet77; betJam = lastBetJam;
        updateBetUI();
    }

    private void startTimer() {
        countdown = 15;
        if (timerRunnable != null) timerHandler.removeCallbacks(timerRunnable);
        timerRunnable = new Runnable() {
            @Override public void run() {
                if (spinning) { timerHandler.postDelayed(this, 1000); return; }
                if (tvCenter != null) tvCenter.setText(String.valueOf(countdown));
                if (countdown <= 0) {
                    spinWheel();
                    countdown = 15;
                    timerHandler.postDelayed(this, 1000);
                } else {
                    countdown--;
                    timerHandler.postDelayed(this, 1000);
                }
            }
        };
        timerHandler.post(timerRunnable);
    }

    private void spinWheel() {
        if (spinning) return;
        // Bet na thakleo wheel ghurbe - kintu win pabe na - kintu last bet save thakbe
        spinning = true;
        roundNo++;
        if (tvRound != null) tvRound.setText("Round:" + roundNo);
        // Last bet save kore rakhi Repeat er jonno
        if (betWatermelon > 0 || bet77 > 0 || betJam > 0) {
            lastBetW = betWatermelon; lastBet77 = bet77; lastBetJam = betJam;
        }
        int winIdx = new Random().nextInt(9);
        int winType = SLOTS[winIdx];
        wheelView.spinTo(winIdx, () -> {
            spinning = false;
            long win = 0;
            String winName = "";
            if (winType == 1) { win = betWatermelon * 2; winName = "WATERMELON"; }
            else if (winType == 2) { win = bet77 * 8; winName = "77"; }
            else { win = betJam * 2; winName = "JAM"; }
            wallet += win;
            history.add(0, SLOT_EMOJI[winIdx]);
            if (history.size() > 5) history.remove(5);
            updateHistory();
            if (win > 0) tvResult.setText("🎉 " + winName + " WIN! +" + formatCoins(win));
            else tvResult.setText("🍉 " + winName + " - Better luck next round!");
            betWatermelon = 0; bet77 = 0; betJam = 0;
            updateBetUI();
            saveWallet();
        });
    }

    private void updateHistory() {
        if (historyRow == null) return;
        historyRow.removeAllViews();
        for (String h : history) {
            TextView t = new TextView(getContext());
            t.setText(" " + h + " ");
            t.setTextSize(22);
            t.setPadding(10, 4, 10, 4);
            historyRow.addView(t);
        }
    }

    private void updateBetUI() {
        if (tvWallet != null) tvWallet.setText("🪙 " + formatCoins(wallet));
        if (tvBetW != null) tvBetW.setText(formatCoins(betWatermelon));
        if (tvBet77 != null) tvBet77.setText(formatCoins(bet77));
        if (tvBetP != null) tvBetP.setText(formatCoins(betJam));
        if (tvTotalW != null) tvTotalW.setText("0");
        if (tvTotal77 != null) tvTotal77.setText("0");
        if (tvTotalP != null) tvTotalP.setText("0");
    }

    private void loadWallet() {
        if (myId.isEmpty()) return;
        DatabaseReference ref = FirebaseDatabase.getInstance().getReference("users").child(myId);
        ref.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override public void onDataChange(@NonNull DataSnapshot s) {
                try {
                    Object v = s.child("coins").getValue();
                    if (v != null) wallet = Long.parseLong(String.valueOf(v));
                } catch (Exception ignored) {}
                updateBetUI();
            }
            @Override public void onCancelled(@NonNull DatabaseError e) {}
        });
    }

    private void saveWallet() {
        if (myId.isEmpty()) return;
        try {
            FirebaseDatabase.getInstance().getReference("users").child(myId).child("coins").setValue(wallet);
        } catch (Exception ignored) {}
    }

    @Override public void onDestroyView() {
        super.onDestroyView();
        if (timerHandler != null && timerRunnable != null) timerHandler.removeCallbacks(timerRunnable);
    }

    private class WheelView extends View {
        private Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private float currentRotation = 0;
        public WheelView(Context c) { super(c); }
        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            int w = getWidth(), h = getHeight();
            float cx = w / 2f, cy = h / 2f;
            float r = Math.min(w, h) / 2f;
            paint.setStyle(Paint.Style.FILL);
            // Premium Gold Frame
            paint.setColor(0xFFFFD700);
            canvas.drawCircle(cx, cy, r, paint);
            paint.setColor(0xFF87CEEB);
            canvas.drawCircle(cx, cy, r - 26, paint);
            canvas.save();
            canvas.rotate(currentRotation, cx, cy);
            RectF rect = new RectF(cx - r + 26, cy - r + 26, cx + r - 26, cy + r - 26);
            // 9 ghor - 360/9 = 40 degree
            for (int i = 0; i < 9; i++) {
                int type = SLOTS[i];
                if (type == 2) paint.setColor(0xFFFF6EB4); // 77 = Pura Golapi
                else paint.setColor(0xFF87CEEB); // Baki 8 ta - Sob Ek Color Halka Akashi
                canvas.drawArc(rect, i * 40f, 40f, true, paint);
                paint.setColor(0xFFFFD700);
                paint.setStrokeWidth(3);
                paint.setStyle(Paint.Style.STROKE);
                canvas.drawArc(rect, i * 40f, 40f, true, paint);
                paint.setStyle(Paint.Style.FILL);
                float angle = (float) Math.toRadians(i * 40f + 20f - 90);
                float ex = cx + (float) Math.cos(angle) * (r * 0.62f);
                float ey = cy + (float) Math.sin(angle) * (r * 0.62f);
                if (type == 2) paint.setColor(0xFFFF1493); // 77 lekha - Golapi
                else paint.setColor(Color.WHITE);
                paint.setTextSize(type == 2 ? 42 : 50);
                paint.setTextAlign(Paint.Align.CENTER);
                canvas.drawText(SLOT_EMOJI[i], ex, ey + 18, paint);
            }
            canvas.restore();
            paint.setColor(0xFF1A0B2E);
            canvas.drawCircle(cx, cy, 70, paint);
        }

        void spinTo(int targetIdx, Runnable onDone) {
            float sliceCenter = targetIdx * 40f + 20f;
            float target = 360f * 6 + (270f - sliceCenter);
            long start = System.currentTimeMillis();
            Handler handler = new Handler(Looper.getMainLooper());
            float startRot = currentRotation % 360;
            float total = target - startRot;
            if (total < 0) total += 360 * 6;
            final float totalF = total;
            Runnable tick = new Runnable() {
                @Override public void run() {
                    long elapsed = System.currentTimeMillis() - start;
                    float t = Math.min(1f, elapsed / 4200f);
                    float e = 1 - (1 - t) * (1 - t) * (1 - t);
                    currentRotation = startRot + totalF * e;
                    invalidate();
                    if (t < 1) handler.postDelayed(this, 16);
                    else onDone.run();
                }
            };
            handler.post(tick);
        }
    }

    @Override public void onStart() {
        super.onStart();
        if (getDialog() != null && getDialog().getWindow() != null) {
            getDialog().getWindow().setLayout(ViewGroup.LayoutParams.MATCH_PARENT, (int)(getResources().getDisplayMetrics().heightPixels * 0.68));
            getDialog().getWindow().setGravity(Gravity.BOTTOM);
            getDialog().getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }
    }
}
