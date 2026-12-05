package com.sr.voicechat;

import android.animation.ValueAnimator;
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
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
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

    // ---------- Fields - Lambda te problem hobe na ----------
    private SharedPreferences prefs;
    private long balance = 100000;
    private long selectedChip = 100;
    private int roundNo = 1807;
    private final Map<Integer, Long> myBets = new HashMap<>();
    private final Map<Integer, Long> lastBets = new HashMap<>();
    private final List<String> historyList = new ArrayList<>();
    private final Random random = new Random();
    private final Handler handler = new Handler(Looper.getMainLooper());

    private TextView tvBalance, tvTimer, tvWinBanner, tvRound;
    private TextView tvBetWatermelon, tvBetSeven, tvBetPlum;
    private TextView tvBetWatermelonTop, tvBetSevenTop, tvBetPlumTop;
    private TextView tvTotalBet;
    private LinearLayout historyRow;
    private WheelView wheelView;
    private Button btnRepeat, btnClear;
    private CountDownTimer countTimer;
    private boolean isSpinning = false;
    private int currentRotation = 0;

    // 8 ghor - 2 number demo er moto
    private final String[] itemEmoji = {"🍉", "🍇", "7️⃣7️⃣", "🍉", "🍇", "🍉", "🍇", "🍉"};
    private final String[] itemLabel = {"WATERMELON", "PLUM", "77", "WATERMELON", "PLUM", "WATERMELON", "PLUM", "WATERMELON"};
    private final int[] itemMult = {2, 2, 8, 2, 2, 2, 2, 2};
    private final int[] itemColor = {0xFF1A2B5A, 0xFF3A1A5E, 0xFFD4A017, 0xFF1A2B5A, 0xFF3A1A5E, 0xFF1A2B5A, 0xFF3A1A5E, 0xFF1A2B5A};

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
        roundNo = prefs.getInt("round", 1807);
        buildUI();
        startRound();
    }

    private void buildUI() {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(0xFF1B0F3A);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(16, 12, 16, 16);
        scroll.addView(root);

        // ---- Top Bar: LUCK 77 + Balance ----
        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setPadding(4, 4, 4, 10);
        TextView tvTitle = new TextView(this);
        tvTitle.setText("🍀 LUCK 77");
        tvTitle.setTextColor(0xFFFFD700);
        tvTitle.setTextSize(22);
        tvTitle.setTypeface(null, Typeface.BOLD);
        LinearLayout.LayoutParams lpTitle = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        top.addView(tvTitle, lpTitle);

        tvBalance = new TextView(this);
        tvBalance.setText("🪙 " + format(balance));
        tvBalance.setTextColor(Color.WHITE);
        tvBalance.setTextSize(15);
        tvBalance.setTypeface(null, Typeface.BOLD);
        tvBalance.setBackgroundColor(0xFF2A1A5E);
        tvBalance.setPadding(22, 10, 22, 10);
        top.addView(tvBalance);
        root.addView(top);

        // ---- Round + History ----
        LinearLayout roundRow = new LinearLayout(this);
        roundRow.setOrientation(LinearLayout.HORIZONTAL);
        roundRow.setGravity(Gravity.CENTER_VERTICAL);
        tvRound = new TextView(this);
        tvRound.setText("Round: " + roundNo);
        tvRound.setTextColor(Color.WHITE);
        tvRound.setTextSize(13);
        tvRound.setTypeface(null, Typeface.BOLD);
        roundRow.addView(tvRound);

        HorizontalScrollView hScroll = new HorizontalScrollView(this);
        historyRow = new LinearLayout(this);
        historyRow.setOrientation(LinearLayout.HORIZONTAL);
        historyRow.setGravity(Gravity.CENTER_VERTICAL);
        hScroll.addView(historyRow);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        hlp.leftMargin = 12;
        roundRow.addView(hScroll, hlp);
        root.addView(roundRow);
        updateHistoryUI();

        // ---- Win Banner ----
        tvWinBanner = new TextView(this);
        tvWinBanner.setText("Place Your Coin Bet - Good Luck 🍀");
        tvWinBanner.setTextColor(0xFFFFD700);
        tvWinBanner.setTextSize(14);
        tvWinBanner.setTypeface(null, Typeface.BOLD);
        tvWinBanner.setGravity(Gravity.CENTER);
        tvWinBanner.setPadding(0, 12, 0, 6);
        root.addView(tvWinBanner);

        // ---- Wheel + Repeat ----
        LinearLayout wheelRow = new LinearLayout(this);
        wheelRow.setOrientation(LinearLayout.HORIZONTAL);
        wheelRow.setGravity(Gravity.CENTER_VERTICAL);

        FrameLayout wheelBox = new FrameLayout(this);
        wheelView = new WheelView(this);
        int wheelSize = 640;
        FrameLayout.LayoutParams wlp = new FrameLayout.LayoutParams(wheelSize, wheelSize);
        wlp.gravity = Gravity.CENTER;
        wheelBox.addView(wheelView, wlp);

        // Center Timer - Black + Gold
        LinearLayout centerBox = new LinearLayout(this);
        centerBox.setOrientation(LinearLayout.VERTICAL);
        centerBox.setGravity(Gravity.CENTER);
        centerBox.setBackgroundColor(0xFF000000);
        centerBox.setPadding(16, 16, 16, 16);
        tvTimer = new TextView(this);
        tvTimer.setText("15");
        tvTimer.setTextColor(0xFFFFD700);
        tvTimer.setTextSize(34);
        tvTimer.setTypeface(null, Typeface.BOLD);
        tvTimer.setGravity(Gravity.CENTER);
        centerBox.addView(tvTimer);
        TextView tvSec = new TextView(this);
        tvSec.setText("SEC");
        tvSec.setTextColor(Color.WHITE);
        tvSec.setTextSize(10);
        tvSec.setGravity(Gravity.CENTER);
        centerBox.addView(tvSec);
        FrameLayout.LayoutParams clp = new FrameLayout.LayoutParams(170, 170);
        clp.gravity = Gravity.CENTER;
        wheelBox.addView(centerBox, clp);

        LinearLayout.LayoutParams wheelLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        wheelRow.addView(wheelBox, wheelLp);

        // Repeat - Pink vertical
        btnRepeat = new Button(this);
        btnRepeat.setText("↻\nREPEAT");
        btnRepeat.setTextColor(Color.WHITE);
        btnRepeat.setTextSize(11);
        btnRepeat.setTypeface(null, Typeface.BOLD);
        btnRepeat.setBackgroundColor(0xFFE91E63);
        btnRepeat.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) { doRepeat(); }
        });
        wheelRow.addView(btnRepeat);
        root.addView(wheelRow);

        // ---- Bet Cards ----
        LinearLayout betRow = new LinearLayout(this);
        betRow.setOrientation(LinearLayout.HORIZONTAL);
        betRow.setGravity(Gravity.CENTER);
        LinearLayout cardW = makeBetCard("🍉", "WATERMELON", "x2", 0, 0xFF1A2B5A);
        LinearLayout card7 = makeBetCard("77", "LUCKY 77", "x8", 1, 0xFFD4A017);
        LinearLayout cardP = makeBetCard("🍇", "PLUM", "x2", 2, 0xFF3A1A5E);
        LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        cardLp.setMargins(6, 6, 6, 6);
        betRow.addView(cardW, cardLp);
        betRow.addView(card7, cardLp);
        betRow.addView(cardP, cardLp);
        root.addView(betRow);

        // Bet amount bottom
        LinearLayout betAmtRow = new LinearLayout(this);
        betAmtRow.setOrientation(LinearLayout.HORIZONTAL);
        tvBetWatermelon = makeBetAmountText();
        tvBetSeven = makeBetAmountText();
        tvBetPlum = makeBetAmountText();
        LinearLayout.LayoutParams amtLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        amtLp.setMargins(6, 0, 6, 0);
        betAmtRow.addView(tvBetWatermelon, amtLp);
        betAmtRow.addView(tvBetSeven, amtLp);
        betAmtRow.addView(tvBetPlum, amtLp);
        root.addView(betAmtRow);

        tvTotalBet = new TextView(this);
        tvTotalBet.setText("Total Coin Bet: 0");
        tvTotalBet.setTextColor(Color.WHITE);
        tvTotalBet.setTextSize(13);
        tvTotalBet.setTypeface(null, Typeface.BOLD);
        tvTotalBet.setGravity(Gravity.CENTER);
        tvTotalBet.setPadding(0, 10, 0, 6);
        root.addView(tvTotalBet);

        // ---- Chips: 100, 1K, 10K, 100K, 1000K ----
        LinearLayout chipRow = new LinearLayout(this);
        chipRow.setOrientation(LinearLayout.HORIZONTAL);
        chipRow.setGravity(Gravity.CENTER);
        long[] chips = {100, 1000, 10000, 100000, 1000000};
        String[] chipLabels = {"100", "1K", "10K", "100K", "1000K"};
        int[] chipColors = {0xFF2196F3, 0xFFFF9800, 0xFF9C27B0, 0xFFE91E63, 0xFFFFD700};
        for (int i = 0; i < chips.length; i++) {
            final long chipVal = chips[i];
            final String chipLab = chipLabels[i];
            final int chipCol = chipColors[i];
            Button btn = new Button(this);
            btn.setText("🪙 " + chipLab);
            btn.setTextColor(chipVal == 1000000 ? Color.BLACK : Color.WHITE);
            btn.setTextSize(11);
            btn.setTypeface(null, Typeface.BOLD);
            btn.setBackgroundColor(chipCol);
            btn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    selectedChip = chipVal;
                    Toast.makeText(Luck77Activity.this, "Coin Chip: " + chipLab + " selected", Toast.LENGTH_SHORT).show();
                }
            });
            LinearLayout.LayoutParams chipLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            chipLp.setMargins(4, 6, 4, 6);
            chipRow.addView(btn, chipLp);
        }
        root.addView(chipRow);

        // ---- Clear ----
        btnClear = new Button(this);
        btnClear.setText("CLEAR BET");
        btnClear.setTextColor(Color.WHITE);
        btnClear.setBackgroundColor(0xFF555555);
        btnClear.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                myBets.clear();
                updateBetUI();
                Toast.makeText(Luck77Activity.this, "Coin bets cleared", Toast.LENGTH_SHORT).show();
            }
        });
        root.addView(btnClear);

        setContentView(scroll);
        updateBetUI();
        updateBalanceUI();
    }

    private TextView makeBetAmountText() {
        TextView tv = new TextView(this);
        tv.setText("Bet: 0");
        tv.setTextColor(0xFFFFD700);
        tv.setTextSize(12);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(0, 6, 0, 0);
        return tv;
    }

    private LinearLayout makeBetCard(String emoji, String name, String mult, int betType, int bg) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER);
        card.setBackgroundColor(bg);
        card.setPadding(12, 16, 12, 16);
        TextView top = new TextView(this);
        top.setText("0");
        top.setTextColor(0xFFFFD700);
        top.setTextSize(12);
        top.setTypeface(null, Typeface.BOLD);
        top.setGravity(Gravity.CENTER);
        card.addView(top);
        if (betType == 0) tvBetWatermelonTop = top;
        if (betType == 1) tvBetSevenTop = top;
        if (betType == 2) tvBetPlumTop = top;
        TextView e = new TextView(this);
        e.setText(emoji);
        e.setTextSize(emoji.equals("77") ? 30 : 38);
        e.setTypeface(null, Typeface.BOLD);
        e.setTextColor(emoji.equals("77") ? Color.BLACK : Color.WHITE);
        e.setGravity(Gravity.CENTER);
        card.addView(e);
        TextView n = new TextView(this);
        n.setText(name);
        n.setTextColor(Color.WHITE);
        n.setTextSize(10);
        n.setTypeface(null, Typeface.BOLD);
        n.setGravity(Gravity.CENTER);
        card.addView(n);
        TextView m = new TextView(this);
        m.setText(mult);
        m.setTextColor(0xFFFFD700);
        m.setTextSize(20);
        m.setTypeface(null, Typeface.BOLD);
        m.setGravity(Gravity.CENTER);
        card.addView(m);
        final int fBetType = betType;
        card.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) { placeBet(fBetType); }
        });
        return card;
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
            Toast.makeText(this, "No last coin bet to repeat", Toast.LENGTH_SHORT).show();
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
        Toast.makeText(this, "Repeat Coin Bet: " + format(need), Toast.LENGTH_SHORT).show();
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
        if (tvBetWatermelonTop != null) tvBetWatermelonTop.setText(format(w));
        if (tvBetSevenTop != null) tvBetSevenTop.setText(format(s));
        if (tvBetPlumTop != null) tvBetPlumTop.setText(format(p));
        if (tvTotalBet != null) tvTotalBet.setText("Total Coin Bet: " + format(totalBet()));
    }

    private void updateHistoryUI() {
        if (historyRow == null) return;
        historyRow.removeAllViews();
        for (String h : historyList) {
            TextView tv = new TextView(this);
            tv.setText(h);
            tv.setTextSize(16);
            tv.setGravity(Gravity.CENTER);
            tv.setPadding(12, 6, 12, 6);
            tv.setBackgroundColor(0xFF2A1A5E);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(4, 0, 4, 0);
            historyRow.addView(tv, lp);
        }
    }

    private void saveBalance() {
        prefs.edit().putLong("balance", balance).putInt("round", roundNo).apply();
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
        lastBets.clear();
        lastBets.putAll(myBets);

        // FINAL copy - Error fix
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
            @Override
            public void onAnimationUpdate(ValueAnimator animation) {
                int val = (int) animation.getAnimatedValue();
                currentRotation = val;
                if (wheelView != null) wheelView.setRotationAngle(val);
            }
        });
        anim.start();

        handler.postDelayed(new Runnable() {
            @Override
            public void run() {
                finishRound(fWinIdx, fWinEmoji, fWinLabel);
            }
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
        final long fBet = betOnWin;

        if (fBet > 0) {
            balance += fWinAmount;
            saveBalance();
            updateBalanceUI();
            if (tvWinBanner != null) tvWinBanner.setText("🎉 YOU WIN " + format(fWinAmount) + " Coins! " + fEmoji + " " + fLabel);
            Toast.makeText(Luck77Activity.this, "🎉 YOU WIN " + format(fWinAmount) + " Coins! " + fEmoji + " " + fLabel, Toast.LENGTH_LONG).show();
        } else {
            if (tvWinBanner != null) tvWinBanner.setText(fEmoji + " " + fLabel + " - Better luck next round!");
            Toast.makeText(Luck77Activity.this, fEmoji + " " + fLabel + " - Better luck next round!", Toast.LENGTH_SHORT).show();
        }

        historyList.add(0, fEmoji);
        if (historyList.size() > 12) historyList.remove(historyList.size() - 1);
        updateHistoryUI();

        roundNo++;
        if (tvRound != null) tvRound.setText("Round: " + roundNo);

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

    // ---------- Premium Wheel ----------
    private class WheelView extends View {
        private int rotationAngle = 0;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        public WheelView(android.content.Context ctx) {
            super(ctx);
            textPaint.setColor(Color.WHITE);
            textPaint.setTextSize(44);
            textPaint.setTextAlign(Paint.Align.CENTER);
            textPaint.setTypeface(Typeface.DEFAULT_BOLD);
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
            int r = Math.min(w, h) / 2 - 14;

            // Gold outer ring + bulbs
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xFFFFD700);
            canvas.drawCircle(cx, cy, r + 14, paint);
            paint.setColor(0xFFFFF59D);
            for (int i = 0; i < 16; i++) {
                double a = Math.toRadians(i * 22.5);
                float bx = (float) (cx + Math.cos(a) * (r + 14));
                float by = (float) (cy + Math.sin(a) * (r + 14));
                canvas.drawCircle(bx, by, 7, paint);
            }
            paint.setColor(0xFF1B0F3A);
            canvas.drawCircle(cx, cy, r, paint);

            canvas.save();
            canvas.rotate(rotationAngle, cx, cy);
            RectF rect = new RectF(cx - r, cy - r, cx + r, cy + r);
            float sweep = 360f / 8f;
            for (int i = 0; i < 8; i++) {
                paint.setColor(itemColor[i]);
                paint.setStyle(Paint.Style.FILL);
                canvas.drawArc(rect, i * sweep - 90, sweep, true, paint);
                paint.setColor(0xFFFFD700);
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(4);
                canvas.drawArc(rect, i * sweep - 90, sweep, true, paint);
                double ang = Math.toRadians(i * sweep - 90 + sweep / 2);
                float tx = (float) (cx + Math.cos(ang) * (r * 0.66));
                float ty = (float) (cy + Math.sin(ang) * (r * 0.66)) + 15;
                if (itemLabel[i].equals("77")) {
                    textPaint.setColor(0xFFFFD700);
                    textPaint.setTextSize(48);
                    canvas.drawText("77", tx, ty, textPaint);
                    textPaint.setColor(Color.WHITE);
                    textPaint.setTextSize(44);
                } else {
                    canvas.drawText(itemEmoji[i], tx, ty, textPaint);
                }
            }
            canvas.restore();

            // Top pointer
            paint.setColor(0xFFFFD700);
            paint.setStyle(Paint.Style.FILL);
            Path p = new Path();
            p.moveTo(cx - 28, 2);
            p.lineTo(cx + 28, 2);
            p.lineTo(cx, 56);
            p.close();
            canvas.drawPath(p, paint);
        }
    }
}
