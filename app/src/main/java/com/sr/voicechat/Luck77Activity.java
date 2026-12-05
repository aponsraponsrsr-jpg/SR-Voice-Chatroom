package com.sr.voicechat;

import android.animation.ValueAnimator;
import android.app.Dialog;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

public class Luck77Dialog extends DialogFragment {

    // ---------- Fields - Virtual Coins Only, No Real Money ----------
    private SharedPreferences prefs;
    private long balance = 60000; // Demo er moto 60,000 Coins
    private long selectedChip = 1000;
    private int roundNo = 1807;
    private final Map<Integer, Long> myBets = new HashMap<>();
    private final Map<Integer, Long> lastBets = new HashMap<>();
    private final List<String> historyList = new ArrayList<>();
    private final Random random = new Random();
    private final Handler handler = new Handler(Looper.getMainLooper());

    private TextView tvBalance, tvTimer, tvRound;
    private TextView tvBetWatermelon, tvBetSeven, tvBetPlum;
    private TextView tvBetWatermelonTop, tvBetSevenTop, tvBetPlumTop;
    private LinearLayout historyRow;
    private WheelView wheelView;
    private Button btnRepeat;
    private CountDownTimer countTimer;
    private boolean isSpinning = false;
    private int currentRotation = 0;
    private LinearLayout chipRow;

    // 8 ghor - Demo er moto: 5x Watermelon, 2x Plum, 1x 77
    private final String[] itemEmoji = {"🍉", "🍇", "🍉", "🍇", "🍉", "77", "🍇", "🍉"};
    private final String[] itemLabel = {"WATERMELON", "PLUM", "WATERMELON", "PLUM", "WATERMELON", "77", "PLUM", "WATERMELON"};
    private final int[] itemMult = {2, 2, 2, 2, 2, 8, 2, 2};
    // Demo color: Blue + Pink for 77
    private final int[] itemColor = {0xFF1E90FF, 0xFF1E90FF, 0xFF1E90FF, 0xFF1E90FF, 0xFF1E90FF, 0xFFFF4EC2, 0xFF1E90FF, 0xFF1E90FF};

    private String format(long v) {
        return NumberFormat.getNumberInstance(Locale.US).format(v);
    }

    private long totalBet() {
        long t = 0;
        for (Long v : myBets.values()) t += v;
        return t;
    }

    // ---------- SMALL POPUP - Full Screen Hobe Na ----------
    @Override
    public void onStart() {
        super.onStart();
        if (getDialog() != null && getDialog().getWindow() != null) {
            Window w = getDialog().getWindow();
            int width = (int) (getResources().getDisplayMetrics().widthPixels * 0.92);
            w.setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT);
            w.setBackgroundDrawableResource(android.R.color.transparent);
            w.setDimAmount(0.6f);
        }
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        Dialog d = super.onCreateDialog(savedInstanceState);
        if (d.getWindow() != null) d.getWindow().requestFeature(Window.FEATURE_NO_TITLE);
        return d;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        prefs = requireActivity().getSharedPreferences("LUCK77_PREFS", 0);
        balance = prefs.getLong("balance", 60000);
        roundNo = prefs.getInt("round", 1807);
        // Demo history
        if (historyList.isEmpty()) {
            historyList.add("🍉"); historyList.add("🍇"); historyList.add("🍉");
            historyList.add("🍉"); historyList.add("🍇"); historyList.add("🍉");
            historyList.add("🍇"); historyList.add("🍉");
        }
        View root = buildUI();
        startRound();
        return root;
    }

    private View buildUI() {
        ScrollView scroll = new ScrollView(requireContext());
        scroll.setBackgroundColor(0xFF2A0A5E);
        LinearLayout root = new LinearLayout(requireContext());
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(14, 12, 14, 14);
        scroll.addView(root);

        // ---- Top: Back + Round + Right Icons ----
        LinearLayout top = new LinearLayout(requireContext());
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView tvBack = new TextView(requireContext());
        tvBack.setText("⬅");
        tvBack.setTextSize(22); tvBack.setTextColor(Color.WHITE);
        tvBack.setBackgroundColor(0xFFD946AD); tvBack.setPadding(16, 8, 16, 8);
        tvBack.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { dismiss(); }
        });
        top.addView(tvBack);

        tvRound = new TextView(requireContext());
        tvRound.setText("Round:" + roundNo);
        tvRound.setTextColor(Color.WHITE); tvRound.setTextSize(15);
        tvRound.setTypeface(null, Typeface.BOLD);
        tvRound.setPadding(12, 0, 0, 0);
        LinearLayout.LayoutParams lpRound = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        top.addView(tvRound, lpRound);

        // Right 2x2 icons - Demo er moto
        LinearLayout rightIcons = new LinearLayout(requireContext());
        rightIcons.setOrientation(LinearLayout.VERTICAL);
        LinearLayout r1 = new LinearLayout(requireContext());
        TextView i1 = makeIconBtn("🔇"); TextView i2 = makeIconBtn("👥");
        r1.addView(i1); r1.addView(i2);
        LinearLayout r2 = new LinearLayout(requireContext());
        TextView i3 = makeIconBtn("?"); TextView i4 = makeIconBtn("📋");
        r2.addView(i3); r2.addView(i4);
        rightIcons.addView(r1); rightIcons.addView(r2);
        top.addView(rightIcons);
        root.addView(top);

        // ---- Balance + Win Banner ----
        LinearLayout balRow = new LinearLayout(requireContext());
        balRow.setGravity(Gravity.CENTER); balRow.setPadding(0, 10, 0, 4);
        tvBalance = new TextView(requireContext());
        tvBalance.setText("🪙 " + format(balance) + " Coins");
        tvBalance.setTextColor(0xFFFFD700); tvBalance.setTextSize(16);
        tvBalance.setTypeface(null, Typeface.BOLD);
        balRow.addView(tvBalance);
        root.addView(balRow);

        // ---- Wheel + Repeat ----
        LinearLayout wheelRow = new LinearLayout(requireContext());
        wheelRow.setOrientation(LinearLayout.HORIZONTAL);
        wheelRow.setGravity(Gravity.CENTER_VERTICAL);
        FrameLayout wheelBox = new FrameLayout(requireContext());
        wheelView = new WheelView(requireContext());
        int wheelSize = 620;
        FrameLayout.LayoutParams wlp = new FrameLayout.LayoutParams(wheelSize, wheelSize);
        wlp.gravity = Gravity.CENTER;
        wheelBox.addView(wheelView, wlp);

        // Center Timer - Demo er moto Black Circle, Gold Border
        LinearLayout centerBox = new LinearLayout(requireContext());
        centerBox.setOrientation(LinearLayout.VERTICAL);
        centerBox.setGravity(Gravity.CENTER);
        centerBox.setBackgroundColor(0xFF1A0B2E);
        centerBox.setPadding(18, 18, 18, 18);
        tvTimer = new TextView(requireContext());
        tvTimer.setText("5"); tvTimer.setTextColor(0xFFFFD700);
        tvTimer.setTextSize(34); tvTimer.setTypeface(null, Typeface.BOLD);
        tvTimer.setGravity(Gravity.CENTER);
        centerBox.addView(tvTimer);
        FrameLayout.LayoutParams clp = new FrameLayout.LayoutParams(150, 150);
        clp.gravity = Gravity.CENTER;
        wheelBox.addView(centerBox, clp);
        LinearLayout.LayoutParams wheelLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        wheelRow.addView(wheelBox, wheelLp);

        btnRepeat = new Button(requireContext());
        btnRepeat.setText("Repeat");
        btnRepeat.setTextColor(Color.WHITE); btnRepeat.setTextSize(13);
        btnRepeat.setTypeface(null, Typeface.BOLD);
        btnRepeat.setBackgroundColor(0xFFFF2E9A);
        btnRepeat.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { doRepeat(); }
        });
        wheelRow.addView(btnRepeat);
        root.addView(wheelRow);

        // ---- History Strip - Demo er moto ----
        HorizontalScrollView hScroll = new HorizontalScrollView(requireContext());
        hScroll.setBackgroundColor(0xFF3D1A7A);
        historyRow = new LinearLayout(requireContext());
        historyRow.setOrientation(LinearLayout.HORIZONTAL);
        historyRow.setGravity(Gravity.CENTER_VERTICAL);
        historyRow.setPadding(8, 8, 8, 8);
        hScroll.addView(historyRow);
        root.addView(hScroll);
        updateHistoryUI();

        // ---- Bet Cards: Demo er moto 3 ta ----
        LinearLayout betRow = new LinearLayout(requireContext());
        betRow.setOrientation(LinearLayout.HORIZONTAL);
        betRow.setGravity(Gravity.CENTER);
        LinearLayout cardW = makeBetCard("🍉", "x2", 0, 0xFF4A0E8A);
        LinearLayout card7 = makeBetCard("77", "x8", 1, 0xFF4A0E8A);
        LinearLayout cardP = makeBetCard("🍇", "x2", 2, 0xFF4A0E8A);
        LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        cardLp.setMargins(4, 10, 4, 4);
        betRow.addView(cardW, cardLp);
        betRow.addView(card7, cardLp);
        betRow.addView(cardP, cardLp);
        root.addView(betRow);

        // ---- Chips: 1K, 10K, 100K, 1000K - Demo er moto Gol Chip ----
        chipRow = new LinearLayout(requireContext());
        chipRow.setOrientation(LinearLayout.HORIZONTAL);
        chipRow.setGravity(Gravity.CENTER);
        chipRow.setPadding(0, 8, 0, 4);
        long[] chips = {1000, 10000, 100000, 1000000};
        String[] chipLabels = {"1K", "10K", "100K", "1000K"};
        int[] chipColors = {0xFFFF9800, 0xFF4CAF50, 0xFF2196F3, 0xFFE91E63};
        for (int i = 0; i < chips.length; i++) {
            final long chipVal = chips[i];
            final String chipLab = chipLabels[i];
            final int chipCol = chipColors[i];
            Button btn = new Button(requireContext());
            btn.setText(chipLab);
            btn.setTextColor(Color.WHITE); btn.setTextSize(12);
            btn.setTypeface(null, Typeface.BOLD);
            btn.setBackgroundColor(chipCol);
            btn.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    selectedChip = chipVal;
                    Toast.makeText(requireContext(), "Coin Chip: " + chipLab, Toast.LENGTH_SHORT).show();
                    updateChipUI();
                }
            });
            LinearLayout.LayoutParams chipLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            chipLp.setMargins(4, 4, 4, 4);
            chipRow.addView(btn, chipLp);
        }
        root.addView(chipRow);

        // Clear Bet - Demo te nai kintu dorkar
        Button btnClear = new Button(requireContext());
        btnClear.setText("CLEAR BET");
        btnClear.setTextColor(Color.WHITE);
        btnClear.setBackgroundColor(0xFF555555);
        btnClear.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                myBets.clear(); updateBetUI();
                Toast.makeText(requireContext(), "Coin bets cleared", Toast.LENGTH_SHORT).show();
            }
        });
        root.addView(btnClear);

        updateBetUI();
        updateBalanceUI();
        return scroll;
    }

    private TextView makeIconBtn(String t) {
        TextView tv = new TextView(requireContext());
        tv.setText(t); tv.setTextSize(16); tv.setGravity(Gravity.CENTER);
        tv.setTextColor(Color.WHITE); tv.setBackgroundColor(0xFFD946AD);
        tv.setPadding(16, 10, 16, 10);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(3, 3, 3, 3);
        tv.setLayoutParams(lp);
        return tv;
    }

    private LinearLayout makeBetCard(String emoji, String mult, int betType, int bg) {
        LinearLayout card = new LinearLayout(requireContext());
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER);
        card.setBackgroundColor(bg);
        card.setPadding(10, 10, 10, 10);
        // Top - Demo er moto 0 / 20000 / 0
        TextView top = new TextView(requireContext());
        top.setText("0"); top.setTextColor(Color.WHITE);
        top.setTextSize(14); top.setTypeface(null, Typeface.BOLD);
        top.setGravity(Gravity.CENTER);
        card.addView(top);
        if (betType == 0) tvBetWatermelonTop = top;
        if (betType == 1) tvBetSevenTop = top;
        if (betType == 2) tvBetPlumTop = top;

        LinearLayout mid = new LinearLayout(requireContext());
        mid.setOrientation(LinearLayout.HORIZONTAL);
        mid.setGravity(Gravity.CENTER);
        TextView e = new TextView(requireContext());
        e.setText(emoji);
        e.setTextSize(emoji.equals("77") ? 26 : 30);
        e.setTypeface(null, Typeface.BOLD);
        e.setTextColor(0xFFFFD700);
        mid.addView(e);
        TextView m = new TextView(requireContext());
        m.setText(mult); m.setTextColor(0xFFFFD700);
        m.setTextSize(24); m.setTypeface(null, Typeface.BOLD);
        mid.addView(m);
        card.addView(mid);

        // Bottom - Demo er moto 0
        TextView bot = new TextView(requireContext());
        bot.setText("0"); bot.setTextColor(0xFFFFD700);
        bot.setTextSize(13); bot.setTypeface(null, Typeface.BOLD);
        bot.setGravity(Gravity.CENTER);
        card.addView(bot);
        if (betType == 0) tvBetWatermelon = bot;
        if (betType == 1) tvBetSeven = bot;
        if (betType == 2) tvBetPlum = bot;

        final int fBetType = betType;
        card.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { placeBet(fBetType); }
        });
        return card;
    }

    private void updateChipUI() { }

    private void placeBet(int betType) {
        if (isSpinning) { Toast.makeText(requireContext(), "Spinning... Wait", Toast.LENGTH_SHORT).show(); return; }
        if (balance < selectedChip) { Toast.makeText(requireContext(), "Not enough Coins!", Toast.LENGTH_SHORT).show(); return; }
        balance -= selectedChip;
        long old = myBets.containsKey(betType) ? myBets.get(betType) : 0L;
        myBets.put(betType, old + selectedChip);
        saveBalance(); updateBalanceUI(); updateBetUI();
    }

    private void doRepeat() {
        if (isSpinning) return;
        if (lastBets.isEmpty()) { Toast.makeText(requireContext(), "No last coin bet", Toast.LENGTH_SHORT).show(); return; }
        long need = 0; for (Long v : lastBets.values()) need += v;
        if (balance < need) { Toast.makeText(requireContext(), "Not enough Coins", Toast.LENGTH_SHORT).show(); return; }
        balance -= need; myBets.clear(); myBets.putAll(lastBets);
        saveBalance(); updateBalanceUI(); updateBetUI();
        Toast.makeText(requireContext(), "Repeat Coin Bet: " + format(need), Toast.LENGTH_SHORT).show();
    }

    private void updateBalanceUI() { if (tvBalance != null) tvBalance.setText("🪙 " + format(balance) + " Coins"); }
    private void updateBetUI() {
        long w = myBets.containsKey(0) ? myBets.get(0) : 0L;
        long s = myBets.containsKey(1) ? myBets.get(1) : 0L;
        long p = myBets.containsKey(2) ? myBets.get(2) : 0L;
        if (tvBetWatermelon != null) tvBetWatermelon.setText(format(w));
        if (tvBetSeven != null) tvBetSeven.setText(format(s));
        if (tvBetPlum != null) tvBetPlum.setText(format(p));
        if (tvBetWatermelonTop != null) tvBetWatermelonTop.setText(format(w));
        if (tvBetSevenTop != null) tvBetSevenTop.setText(format(s));
        if (tvBetPlumTop != null) tvBetPlumTop.setText(format(p));
    }
    private void updateHistoryUI() {
        if (historyRow == null) return;
        historyRow.removeAllViews();
        for (String h : historyList) {
            TextView tv = new TextView(requireContext());
            tv.setText(h); tv.setTextSize(18); tv.setGravity(Gravity.CENTER);
            tv.setPadding(14, 6, 14, 6);
            historyRow.addView(tv);
        }
    }
    private void saveBalance() { prefs.edit().putLong("balance", balance).putInt("round", roundNo).apply(); }

    private void startRound() {
        isSpinning = false;
        if (countTimer != null) countTimer.cancel();
        countTimer = new CountDownTimer(15000, 1000) {
            @Override public void onTick(long millisUntilFinished) {
                int sec = (int) (millisUntilFinished / 1000) + 1;
                if (tvTimer != null) tvTimer.setText(String.valueOf(sec));
            }
            @Override public void onFinish() { if (tvTimer != null) tvTimer.setText("0"); spinWheel(); }
        };
        countTimer.start();
    }

    private void spinWheel() {
        if (isSpinning) return;
        isSpinning = true;
        lastBets.clear(); lastBets.putAll(myBets);
        final int fWinIdx = random.nextInt(8);
        final String fWinEmoji = itemEmoji[fWinIdx];
        final String fWinLabel = itemLabel[fWinIdx];
        int segmentAngle = 360 / 8;
        int targetForIndex = 360 - (fWinIdx * segmentAngle) - (segmentAngle / 2);
        int startRot = currentRotation % 360;
        int endRot = currentRotation + (360 * 5) + ((targetForIndex - startRot + 360) % 360);
        ValueAnimator anim = ValueAnimator.ofInt(currentRotation, endRot);
        anim.setDuration(4000);
        anim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override public void onAnimationUpdate(ValueAnimator animation) {
                int val = (int) animation.getAnimatedValue();
                currentRotation = val;
                if (wheelView != null) wheelView.setRotationAngle(val);
            }
        });
        anim.start();
        handler.postDelayed(new Runnable() {
            @Override public void run() { finishRound(fWinIdx, fWinEmoji, fWinLabel); }
        }, 4100);
    }

    private void finishRound(int winIdx, String winEmoji, String winLabel) {
        int winBetType;
        if (winLabel.equals("77")) winBetType = 1;
        else if (winLabel.equals("PLUM")) winBetType = 2;
        else winBetType = 0;
        int mult = itemMult[winIdx];
        long betOnWin = myBets.containsKey(winBetType) ? myBets.get(winBetType) : 0L;
        final long fWinAmount = betOnWin * mult;
        final String fEmoji = winEmoji;
        final String fLabel = winLabel;
        if (betOnWin > 0) {
            balance += fWinAmount; saveBalance(); updateBalanceUI();
            Toast.makeText(requireContext(), "🎉 YOU WIN " + format(fWinAmount) + " Coins! " + fEmoji, Toast.LENGTH_LONG).show();
        } else {
            Toast.makeText(requireContext(), fEmoji + " " + fLabel, Toast.LENGTH_SHORT).show();
        }
        historyList.add(0, fEmoji);
        if (historyList.size() > 12) historyList.remove(historyList.size() - 1);
        updateHistoryUI();
        roundNo++;
        if (tvRound != null) tvRound.setText("Round:" + roundNo);
        myBets.clear(); updateBetUI(); isSpinning = false; startRound();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (countTimer != null) countTimer.cancel();
        handler.removeCallbacksAndMessages(null);
    }

    // ---------- Premium Wheel - Demo er moto Gold Frame + Bulb ----------
    private class WheelView extends View {
        private int rotationAngle = 0;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        public WheelView(android.content.Context ctx) {
            super(ctx);
            textPaint.setColor(Color.WHITE); textPaint.setTextSize(42);
            textPaint.setTextAlign(Paint.Align.CENTER);
            textPaint.setTypeface(Typeface.DEFAULT_BOLD);
        }
        public void setRotationAngle(int a) { rotationAngle = a; invalidate(); }
        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            int w = getWidth(); int h = getHeight();
            int cx = w / 2; int cy = h / 2;
            int r = Math.min(w, h) / 2 - 18;
            paint.setStyle(Paint.Style.FILL); paint.setColor(0xFFFFD700);
            canvas.drawCircle(cx, cy, r + 16, paint);
            paint.setColor(0xFFFFF59D);
            for (int i = 0; i < 16; i++) {
                double a = Math.toRadians(i * 22.5);
                float bx = (float) (cx + Math.cos(a) * (r + 16));
                float by = (float) (cy + Math.sin(a) * (r + 16));
                canvas.drawCircle(bx, by, 7, paint);
            }
            paint.setColor(0xFF1B0F3A); canvas.drawCircle(cx, cy, r, paint);
            canvas.save(); canvas.rotate(rotationAngle, cx, cy);
            RectF rect = new RectF(cx - r, cy - r, cx + r, cy + r);
            float sweep = 360f / 8f;
            for (int i = 0; i < 8; i++) {
                paint.setColor(itemColor[i]); paint.setStyle(Paint.Style.FILL);
                canvas.drawArc(rect, i * sweep - 90, sweep, true, paint);
                paint.setColor(0xFFFFD700); paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(4);
                canvas.drawArc(rect, i * sweep - 90, sweep, true, paint);
                double ang = Math.toRadians(i * sweep - 90 + sweep / 2);
                float tx = (float) (cx + Math.cos(ang) * (r * 0.66));
                float ty = (float) (cy + Math.sin(ang) * (r * 0.66)) + 15;
                if (itemLabel[i].equals("77")) {
                    textPaint.setColor(0xFFFFD700); textPaint.setTextSize(48);
                    canvas.drawText("77", tx, ty, textPaint);
                    textPaint.setColor(Color.WHITE); textPaint.setTextSize(42);
                } else canvas.drawText(itemEmoji[i], tx, ty, textPaint);
            }
            canvas.restore();
            paint.setColor(0xFFFFD700); paint.setStyle(Paint.Style.FILL);
            Path p = new Path();
            p.moveTo(cx - 28, 2); p.lineTo(cx + 28, 2); p.lineTo(cx, 56); p.close();
            canvas.drawPath(p, paint);
        }
    }
}
