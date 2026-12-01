package com.sr.voicechat;

import android.animation.ValueAnimator;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

public class Luck77Activity extends AppCompatActivity {

    // ---------- Fields - Lambda te problem hobe na, karon egula field ----------
    private SharedPreferences prefs;
    private long balance = 100000;
    private long selectedChip = 100;
    private final Map<Integer, Long> myBets = new HashMap<>();
    private final Map<Integer, Long> lastBets = new HashMap<>();
    private final List<String> historyList = new ArrayList<>();
    private final Random random = new Random();
    private final Handler handler = new Handler(Looper.getMainLooper());

    private TextView tvBalance, tvTimer, tvWinBanner, tvHistory;
    private TextView tvBetWatermelon, tvBetSeven, tvBetPlum;
    private TextView tvTotalBet;
    private WheelView wheelView;
    private Button btnRepeat, btnClear;
    private CountDownTimer countTimer;
    private boolean isSpinning = false;
    private int currentRotation = 0;

    // Wheel items: 8 ta ghor - 2 number demo er moto
    private final String[] itemEmoji = {"🍉", "🍇", "7️⃣7️⃣", "🍉", "🍇", "🍉", "🍇", "🍉"};
    private final String[] itemLabel = {"WATERMELON", "PLUM", "77", "WATERMELON", "PLUM", "WATERMELON", "PLUM", "WATERMELON"};
    private final int[] itemMult = {2, 2, 8, 2, 2, 2, 2, 2};
    private final int[] itemColor = {0xFF1B2A4A, 0xFF2A1B4E, 0xFFB8860B, 0xFF1B2A4A, 0xFF2A1B4E, 0xFF1B2A4A, 0xFF2A1B4E, 0xFF1B2A4A};

    private String format(long v) {
        return NumberFormat.getNumberInstance(Locale.US).format(v);
    }

    private long totalBet() {
        long t = 0;
        for (Long v : myBets.values()) t += v;
        return t;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences("LUCK77_PREFS", MODE_PRIVATE);
        balance = prefs.getLong("balance", 100000);
        buildUI();
        startRound();
    }

    private void buildUI() {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(0xFF0A0518);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(20, 20, 20, 20);
        scroll.addView(root);

        // ---- Top Bar ----
        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView tvTitle = new TextView(this);
        tvTitle.setText("🍀 LUCK 77");
        tvTitle.setTextColor(0xFFFFD700);
        tvTitle.setTextSize(22);
        tvTitle.setTypeface(null, android.graphics.Typeface.BOLD);
        LinearLayout.LayoutParams lpTitle = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        top.addView(tvTitle, lpTitle);

        tvBalance = new TextView(this);
        tvBalance.setText("🪙 " + format(balance));
        tvBalance.setTextColor(Color.WHITE);
        tvBalance.setTextSize(16);
        tvBalance.setTypeface(null, android.graphics.Typeface.BOLD);
        tvBalance.setBackgroundColor(0xFF2A1B4E);
        tvBalance.setPadding(24, 12, 24, 12);
        top.addView(tvBalance);
        root.addView(top);

        // ---- Win Banner ----
        tvWinBanner = new TextView(this);
        tvWinBanner.setText("Place Your Bet - Good Luck 🍀");
        tvWinBanner.setTextColor(0xFFFFD700);
        tvWinBanner.setTextSize(15);
        tvWinBanner.setGravity(Gravity.CENTER);
        tvWinBanner.setPadding(0, 16, 0, 8);
        root.addView(tvWinBanner);

        // ---- Wheel + Timer ----
        FrameLayout wheelBox = new FrameLayout(this);
        wheelView = new WheelView(this);
        int wheelSize = 720;
        FrameLayout.LayoutParams wlp = new FrameLayout.LayoutParams(wheelSize, wheelSize);
        wlp.gravity = Gravity.CENTER_HORIZONTAL;
        wheelBox.addView(wheelView, wlp);

        // Center Timer - Gold Circle
        LinearLayout centerBox = new LinearLayout(this);
        centerBox.setOrientation(LinearLayout.VERTICAL);
        centerBox.setGravity(Gravity.CENTER);
        centerBox.setBackgroundColor(0xFFFFD700);
        centerBox.setPadding(20, 20, 20, 20);
        tvTimer = new TextView(this);
        tvTimer.setText("15");
        tvTimer.setTextColor(0xFF000000);
        tvTimer.setTextSize(32);
        tvTimer.setTypeface(null, android.graphics.Typeface.BOLD);
        tvTimer.setGravity(Gravity.CENTER);
        centerBox.addView(tvTimer);
        TextView tvSec = new TextView(this);
        tvSec.setText("SEC");
        tvSec.setTextColor(0xFF000000);
        tvSec.setTextSize(10);
        tvSec.setGravity(Gravity.CENTER);
        centerBox.addView(tvSec);
        FrameLayout.LayoutParams clp = new FrameLayout.LayoutParams(180, 180);
        clp.gravity = Gravity.CENTER;
        wheelBox.addView(centerBox, clp);
        root.addView(wheelBox);

        // ---- History ----
        tvHistory = new TextView(this);
        tvHistory.setText("History: -");
        tvHistory.setTextColor(Color.WHITE);
        tvHistory.setTextSize(14);
        tvHistory.setGravity(Gravity.CENTER);
        tvHistory.setPadding(0, 16, 0, 8);
        root.addView(tvHistory);

        // ---- Bet Cards: Watermelon x2, 77 x8, Plum x2 ----
        LinearLayout betRow = new LinearLayout(this);
        betRow.setOrientation(LinearLayout.HORIZONTAL);
        betRow.setGravity(Gravity.CENTER);

        // Card 0 = Watermelon
        LinearLayout cardW = makeBetCard("🍉", "WATERMELON", "x2", 0);
        // Card 1 = 77 - Gold
        LinearLayout card7 = makeBetCard("7️⃣7️⃣", "LUCKY 77", "x8", 1);
        card7.setBackgroundColor(0xFFB8860B);
        // Card 2 = Plum
        LinearLayout cardP = makeBetCard("🍇", "PLUM", "x2", 2);

        LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        cardLp.setMargins(8, 8, 8, 8);
        betRow.addView(cardW, cardLp);
        betRow.addView(card7, cardLp);
        betRow.addView(cardP, cardLp);
        root.addView(betRow);

        // Bet amount texts
        LinearLayout betAmtRow = new LinearLayout(this);
        betAmtRow.setOrientation(LinearLayout.HORIZONTAL);
        tvBetWatermelon = makeBetAmountText();
        tvBetSeven = makeBetAmountText();
        tvBetPlum = makeBetAmountText();
        LinearLayout.LayoutParams amtLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        amtLp.setMargins(8, 0, 8, 0);
        betAmtRow.addView(tvBetWatermelon, amtLp);
        betAmtRow.addView(tvBetSeven, amtLp);
        betAmtRow.addView(tvBetPlum, amtLp);
        root.addView(betAmtRow);

        // ---- Total Bet ----
        tvTotalBet = new TextView(this);
        tvTotalBet.setText("Total Bet: 0");
        tvTotalBet.setTextColor(Color.WHITE);
        tvTotalBet.setTextSize(14);
        tvTotalBet.setGravity(Gravity.CENTER);
        tvTotalBet.setPadding(0, 12, 0, 8);
        root.addView(tvTotalBet);

        // ---- Chips: 100, 1K, 10K, 100K ----
        LinearLayout chipRow = new LinearLayout(this);
        chipRow.setOrientation(LinearLayout.HORIZONTAL);
        chipRow.setGravity(Gravity.CENTER);
        long[] chips = {100, 1000, 10000, 100000};
        String[] chipLabels = {"100", "1K", "10K", "100K"};
        for (int i = 0; i < chips.length; i++) {
            final long chipVal = chips[i];
            final String chipLab = chipLabels[i];
            Button btn = new Button(this);
            btn.setText("🪙 " + chipLab);
            btn.setTextColor(Color.WHITE);
            btn.setBackgroundColor(0xFF2A1B4E);
            btn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    selectedChip = chipVal;
                    Toast.makeText(Luck77Activity.this, "Chip: " + chipLab + " selected", Toast.LENGTH_SHORT).show();
                    updateChipUI(chipRow);
                }
            });
            LinearLayout.LayoutParams chipLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            chipLp.setMargins(8, 8, 8, 8);
            chipRow.addView(btn, chipLp);
        }
        root.addView(chipRow);

        // ---- Repeat / Clear ----
        LinearLayout actionRow = new LinearLayout(this);
        actionRow.setOrientation(LinearLayout.HORIZONTAL);
        actionRow.setGravity(Gravity.CENTER);
        btnRepeat = new Button(this);
        btnRepeat.setText("↻ REPEAT");
        btnRepeat.setTextColor(Color.WHITE);
        btnRepeat.setBackgroundColor(0xFFE91E63);
        btnRepeat.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                doRepeat();
            }
        });
        btnClear = new Button(this);
        btnClear.setText("CLEAR");
        btnClear.setTextColor(Color.WHITE);
        btnClear.setBackgroundColor(0xFF555555);
        btnClear.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                myBets.clear();
                updateBetUI();
                Toast.makeText(Luck77Activity.this, "Bets cleared", Toast.LENGTH_SHORT).show();
            }
        });
        LinearLayout.LayoutParams actLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        actLp.setMargins(8, 8, 8, 8);
        actionRow.addView(btnRepeat, actLp);
        actionRow.addView(btnClear, actLp);
        root.addView(actionRow);

        setContentView(scroll);
        updateBetUI();
        updateBalanceUI();
    }

    private TextView makeBetAmountText() {
        TextView tv = new TextView(this);
        tv.setText("Bet: 0");
        tv.setTextColor(0xFFFFD700);
        tv.setTextSize(13);
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(0, 8, 0, 0);
        return tv;
    }

    private LinearLayout makeBetCard(String emoji, String name, String mult, int betType) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER);
        card.setBackgroundColor(0xFF1B2A4A);
        card.setPadding(16, 20, 16, 20);
        TextView e = new TextView(this);
        e.setText(emoji);
        e.setTextSize(38);
        e.setGravity(Gravity.CENTER);
        card.addView(e);
        TextView n = new TextView(this);
        n.setText(name);
        n.setTextColor(Color.WHITE);
        n.setTextSize(11);
        n.setTypeface(null, android.graphics.Typeface.BOLD);
        n.setGravity(Gravity.CENTER);
        card.addView(n);
        TextView m = new TextView(this);
        m.setText(mult);
        m.setTextColor(0xFFFFD700);
        m.setTextSize(20);
        m.setTypeface(null, android.graphics.Typeface.BOLD);
        m.setGravity(Gravity.CENTER);
        card.addView(m);

        final int fBetType = betType;
        card.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                placeBet(fBetType);
            }
        });
        return card;
    }

    private void updateChipUI(LinearLayout chipRow) {
        // Simple - no need to change color, just toast already shown
    }

    private void placeBet(int betType) {
        if (isSpinning) {
            Toast.makeText(this, "Spinning... Wait", Toast.LENGTH_SHORT).show();
            return;
        }
        if (balance < selectedChip) {
            Toast.makeText(this, "Not enough Coins! Balance: " + format(balance), Toast.LENGTH_SHORT).show();
            return;
        }
        balance -= selectedChip;
        long old = myBets.containsKey(betType) ? myBets.get(betType) : 0L;
        myBets.put(betType, old + selectedChip);
        saveBalance();
        updateBalanceUI();
        updateBetUI();
    }

    private void doRepeat() {
        if (isSpinning) return;
        if (lastBets.isEmpty()) {
            Toast.makeText(this, "No last bet to repeat", Toast.LENGTH_SHORT).show();
            return;
        }
        long need = 0;
        for (Long v : lastBets.values()) need += v;
        if (balance < need) {
            Toast.makeText(this, "Not enough Coins to Repeat", Toast.LENGTH_SHORT).show();
            return;
        }
        balance -= need;
        myBets.clear();
        myBets.putAll(lastBets);
        saveBalance();
        updateBalanceUI();
        updateBetUI();
        Toast.makeText(this, "Repeat Bet: " + format(need), Toast.LENGTH_SHORT).show();
    }

    private void updateBalanceUI() {
        if (tvBalance != null) tvBalance.setText("🪙 " + format(balance));
    }

    private void updateBetUI() {
        long w = myBets.containsKey(0) ? myBets.get(0) : 0L;
        long s = myBets.containsKey(1) ? myBets.get(1) : 0L;
        long p = myBets.containsKey(2) ? myBets.get(2) : 0L;
        if (tvBetWatermelon != null) tvBetWatermelon.setText("Bet: " + format(w));
        if (tvBetSeven != null) tvBetSeven.setText("Bet: " + format(s));
        if (tvBetPlum != null) tvBetPlum.setText("Bet: " + format(p));
        if (tvTotalBet != null) tvTotalBet.setText("Total Bet: " + format(totalBet()));
    }

    private void saveBalance() {
        prefs.edit().putLong("balance", balance).apply();
    }

    private void startRound() {
        isSpinning = false;
        if (countTimer != null) countTimer.cancel();
        countTimer = new CountDownTimer(15000, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                int sec = (int) (millisUntilFinished / 1000) + 1;
                if (tvTimer != null) tvTimer.setText(String.valueOf(sec));
            }
            @Override
            public void onFinish() {
                if (tvTimer != null) tvTimer.setText("0");
                spinWheel();
            }
        };
        countTimer.start();
    }

    private void spinWheel() {
        if (isSpinning) return;
        isSpinning = true;
        if (tvWinBanner != null) tvWinBanner.setText("🎡 Spinning...");

        // Save last bets for Repeat
        lastBets.clear();
        lastBets.putAll(myBets);

        // ---- FIX: Final copy for lambda - ei khane age Error chilo ----
        final int fWinIdx = random.nextInt(8);
        final String fWinEmoji = itemEmoji[fWinIdx];
        final String fWinLabel = itemLabel[fWinIdx];

        // Target rotation: 5 full rounds + land on fWinIdx
        int segmentAngle = 360 / 8;
        int targetForIndex = 360 - (fWinIdx * segmentAngle) - (segmentAngle / 2);
        int startRot = currentRotation % 360;
        int endRot = currentRotation + (360 * 5) + ((targetForIndex - startRot + 360) % 360);

        ValueAnimator anim = ValueAnimator.ofInt(currentRotation, endRot);
        anim.setDuration(4000);
        anim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator animation) {
                int val = (int) animation.getAnimatedValue();
                currentRotation = val;
                if (wheelView != null) wheelView.setRotationAngle(val);
            }
        });
        anim.start();

        // ---- FIX: Lambda te sudhu FINAL variable use kora hoise ----
        handler.postDelayed(new Runnable() {
            @Override
            public void run() {
                finishRound(fWinIdx, fWinEmoji, fWinLabel);
            }
        }, 4100);
    }

    private void finishRound(int winIdx, String winEmoji, String winLabel) {
        // Win check: betType mapping - 0=Watermelon, 1=77, 2=Plum
        int winBetType;
        if (winLabel.equals("77")) {
            winBetType = 1;
        } else if (winLabel.equals("PLUM")) {
            winBetType = 2;
        } else {
            winBetType = 0;
        }

        int mult = itemMult[winIdx];
        long betOnWin = myBets.containsKey(winBetType) ? myBets.get(winBetType) : 0L;

        // ---- FIX: Final copy ----
        final long fWinAmount = betOnWin * mult;
        final String fEmoji = winEmoji;
        final String fLabel = winLabel;
        final long fBet = betOnWin;

        if (fBet > 0) {
            balance += fWinAmount;
            saveBalance();
            updateBalanceUI();
            if (tvWinBanner != null) tvWinBanner.setText("🎉 YOU WIN " + format(fWinAmount) + "! " + fEmoji + " " + fLabel);
            Toast.makeText(Luck77Activity.this, "🎉 YOU WIN " + format(fWinAmount) + "! " + fEmoji + " " + fLabel, Toast.LENGTH_LONG).show();
        } else {
            if (tvWinBanner != null) tvWinBanner.setText(fEmoji + " " + fLabel + " - Better luck next round!");
            Toast.makeText(Luck77Activity.this, fEmoji + " " + fLabel + " - Better luck next round!", Toast.LENGTH_SHORT).show();
        }

        historyList.add(0, fEmoji);
        if (historyList.size() > 10) historyList.remove(historyList.size() - 1);
        StringBuilder hb = new StringBuilder("History: ");
        for (String h : historyList) hb.append(h).append(" ");
        if (tvHistory != null) tvHistory.setText(hb.toString());

        myBets.clear();
        updateBetUI();
        isSpinning = false;
        startRound();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (countTimer != null) countTimer.cancel();
        handler.removeCallbacksAndMessages(null);
    }

    // ---------- Wheel Drawing ----------
    private class WheelView extends View {
        private int rotationAngle = 0;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        public WheelView(android.content.Context ctx) {
            super(ctx);
            textPaint.setColor(Color.WHITE);
            textPaint.setTextSize(46);
            textPaint.setTextAlign(Paint.Align.CENTER);
            textPaint.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        }

        public void setRotationAngle(int a) {
            rotationAngle = a;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            int w = getWidth();
            int h = getHeight();
            int cx = w / 2;
            int cy = h / 2;
            int r = Math.min(w, h) / 2 - 10;

            // Gold outer ring
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xFFFFD700);
            canvas.drawCircle(cx, cy, r + 8, paint);
            paint.setColor(0xFF0A0518);
            canvas.drawCircle(cx, cy, r, paint);

            canvas.save();
            canvas.rotate(rotationAngle, cx, cy);
            RectF rect = new RectF(cx - r, cy - r, cx + r, cy + r);
            float sweep = 360f / 8f;
            for (int i = 0; i < 8; i++) {
                paint.setColor(itemColor[i]);
                paint.setStyle(Paint.Style.FILL);
                canvas.drawArc(rect, i * sweep - 90, sweep, true, paint);
                // Divider gold line
                paint.setColor(0xFFFFD700);
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(4);
                canvas.drawArc(rect, i * sweep - 90, sweep, true, paint);
                // Emoji in middle of segment
                double ang = Math.toRadians(i * sweep - 90 + sweep / 2);
                float tx = (float) (cx + Math.cos(ang) * (r * 0.68));
                float ty = (float) (cy + Math.sin(ang) * (r * 0.68)) + 16;
                canvas.drawText(itemEmoji[i], tx, ty, textPaint);
            }
            canvas.restore();

            // Top pointer - Gold triangle
            paint.setColor(0xFFFFD700);
            paint.setStyle(Paint.Style.FILL);
            Path p = new Path();
            p.moveTo(cx - 28, 0);
            p.lineTo(cx + 28, 0);
            p.lineTo(cx, 52);
            p.close();
            canvas.drawPath(p, paint);
        }
    }
}
