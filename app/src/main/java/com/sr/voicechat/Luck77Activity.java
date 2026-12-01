package com.sr.voicechat;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

public class Luck77Activity extends AppCompatActivity {

    // --- 2 নম্বর ডেমুর আইটেম ---
    // 0=তরমুজ x2, 1=জাম x2, 2=77 x8, 3=তরমুজ, 4=জাম, 5=তরমুজ, 6=জাম, 7=তরমুজ
    private final String[] itemEmoji = {"🍉","🍇","7️⃣7️⃣","🍉","🍇","🍉","🍇","🍉"};
    private final String[] itemLabel = {"WATERMELON","PLUM","77","WATERMELON","PLUM","WATERMELON","PLUM","WATERMELON"};
    private final int[] itemMult = {2,2,8,2,2,2,2,2};
    private final int[] itemColor = {0xFF2E7D32,0xFF6A1B9A,0xFFFFD700,0xFF2E7D32,0xFF6A1B9A,0xFF2E7D32,0xFF6A1B9A,0xFF2E7D32};

    private TextView tvBalance, tvTimer, tvWin, tvRound;
    private WheelView wheelView;
    private LinearLayout historyLayout;
    private TextView tvBetMelon, tvBetSeven, tvBetPlum;
    private TextView tvTotalBet;

    private long balance = 100000;
    private long selectedChip = 100;
    private final Map<String, Long> bets = new HashMap<>();
    private final Map<String, Long> lastBets = new HashMap<>();
    private final List<String> history = new ArrayList<>();

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Random random = new Random();
    private int timeLeft = 15;
    private boolean spinning = false;
    private boolean bettingOpen = true;
    private int roundNo = 1;
    private SharedPreferences prefs;

    // FIX: এগুলা ফিল্ড বানায় দিছি, ল্যাম্বডায় আর সমস্যা হবে না
    private int currentWinIdx = 0;
    private long currentWinAmount = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences("LUCK77_PREFS", Context.MODE_PRIVATE);
        balance = prefs.getLong("LUCK77_BALANCE", 100000);

        ScrollView scroll = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFF0B1035);
        root.setPadding(24, 24, 24, 24);
        scroll.addView(root);
        setContentView(scroll);

        // --- Top Bar ---
        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView btnBack = new TextView(this);
        btnBack.setText("  ◀  ");
        btnBack.setTextSize(22);
        btnBack.setTextColor(Color.WHITE);
        btnBack.setOnClickListener(v -> finish());
        TextView title = new TextView(this);
        title.setText("  LUCK 77");
        title.setTextSize(20);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        title.setTextColor(0xFFFFD700);
        title.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        tvBalance = new TextView(this);
        tvBalance.setText("🪙 " + format(balance));
        tvBalance.setTextColor(Color.WHITE);
        tvBalance.setTextSize(16);
        tvBalance.setTypeface(null, android.graphics.Typeface.BOLD);
        tvBalance.setBackgroundColor(0xFF1A2450);
        tvBalance.setPadding(18, 10, 18, 10);
        top.addView(btnBack);
        top.addView(title);
        top.addView(tvBalance);
        root.addView(top);

        // --- Round + Timer ---
        tvRound = new TextView(this);
        tvRound.setText("ROUND #" + roundNo + "  •  BET TIME");
        tvRound.setTextColor(Color.WHITE);
        tvRound.setGravity(Gravity.CENTER);
        tvRound.setPadding(0, 18, 0, 6);
        root.addView(tvRound);

        // --- Wheel ---
        wheelView = new WheelView(this);
        LinearLayout.LayoutParams wheelLp = new LinearLayout.LayoutParams(720, 720);
        wheelLp.gravity = Gravity.CENTER;
        wheelLp.topMargin = 10;
        wheelLp.bottomMargin = 10;
        wheelView.setLayoutParams(wheelLp);
        root.addView(wheelView);

        tvTimer = new TextView(this);
        tvTimer.setText("15");
        tvTimer.setTextSize(30);
        tvTimer.setTypeface(null, android.graphics.Typeface.BOLD);
        tvTimer.setTextColor(0xFFFFD700);
        tvTimer.setGravity(Gravity.CENTER);
        root.addView(tvTimer);

        tvWin = new TextView(this);
        tvWin.setText("Place your bet! Good Luck 🍀");
        tvWin.setTextColor(Color.WHITE);
        tvWin.setGravity(Gravity.CENTER);
        tvWin.setPadding(0, 8, 0, 14);
        root.addView(tvWin);

        // --- History ---
        TextView hTitle = new TextView(this);
        hTitle.setText("Recent Results");
        hTitle.setTextColor(0xFFAAAAAA);
        hTitle.setTextSize(13);
        root.addView(hTitle);
        historyLayout = new LinearLayout(this);
        historyLayout.setOrientation(LinearLayout.HORIZONTAL);
        historyLayout.setPadding(0, 8, 0, 14);
        root.addView(historyLayout);
        refreshHistory();

        // --- 3 Bet Card - 2 নম্বর ডেমুর মতো ---
        LinearLayout betRow = new LinearLayout(this);
        betRow.setOrientation(LinearLayout.HORIZONTAL);
        betRow.setWeightSum(3);

        tvBetMelon = makeBetCard(betRow, "🍉", "WATERMELON", "x2", 0xFF2E7D32, "MELON");
        tvBetSeven = makeBetCard(betRow, "7️⃣7️⃣", "LUCKY 77", "x8", 0xFFB8860B, "SEVEN");
        tvBetPlum = makeBetCard(betRow, "🍇", "PLUM", "x2", 0xFF6A1B9A, "PLUM");

        root.addView(betRow);

        tvTotalBet = new TextView(this);
        tvTotalBet.setText("Total Bet: 0");
        tvTotalBet.setTextColor(Color.WHITE);
        tvTotalBet.setGravity(Gravity.CENTER);
        tvTotalBet.setPadding(0, 12, 0, 8);
        root.addView(tvTotalBet);

        // --- Chips ---
        LinearLayout chipRow = new LinearLayout(this);
        chipRow.setOrientation(LinearLayout.HORIZONTAL);
        chipRow.setGravity(Gravity.CENTER);
        chipRow.setWeightSum(4);
        String[] chipLabels = {"100", "1K", "10K", "100K"};
        long[] chipValues = {100, 1000, 10000, 100000};
        for (int i = 0; i < 4; i++) {
            final long chipVal = chipValues[i];
            final String chipLab = chipLabels[i];
            TextView chip = new TextView(this);
            chip.setText("🪙 " + chipLab);
            chip.setGravity(Gravity.CENTER);
            chip.setTextColor(0xFF000000);
            chip.setTypeface(null, android.graphics.Typeface.BOLD);
            chip.setPadding(10, 18, 10, 18);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
            lp.setMargins(8, 8, 8, 8);
            chip.setLayoutParams(lp);
            chip.setBackgroundColor(chipVal == selectedChip ? 0xFFFFD700 : 0xFFFFFFFF);
            chip.setOnClickListener(v -> {
                selectedChip = chipVal;
                Toast.makeText(Luck77Activity.this, "Chip: " + chipLab, Toast.LENGTH_SHORT).show();
                refreshChipRow(chipRow, chipValues);
            });
            chip.setTag(chipVal);
            chipRow.addView(chip);
        }
        root.addView(chipRow);

        // --- Repeat + Clear ---
        LinearLayout actionRow = new LinearLayout(this);
        actionRow.setOrientation(LinearLayout.HORIZONTAL);
        Button btnRepeat = new Button(this);
        btnRepeat.setText("🔁 REPEAT");
        btnRepeat.setBackgroundColor(0xFFFF4081);
        btnRepeat.setTextColor(Color.WHITE);
        btnRepeat.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        btnRepeat.setOnClickListener(v -> doRepeat());
        Button btnClear = new Button(this);
        btnClear.setText("CLEAR");
        btnClear.setBackgroundColor(0xFF333333);
        btnClear.setTextColor(Color.WHITE);
        btnClear.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        btnClear.setOnClickListener(v -> {
            if (spinning) return;
            bets.clear();
            updateBetUI();
            Toast.makeText(Luck77Activity.this, "Bets cleared", Toast.LENGTH_SHORT).show();
        });
        actionRow.addView(btnRepeat);
        actionRow.addView(btnClear);
        root.addView(actionRow);

        updateBetUI();
        startTimer();
    }

    private void refreshChipRow(LinearLayout chipRow, long[] chipValues) {
        for (int i = 0; i < chipRow.getChildCount(); i++) {
            View c = chipRow.getChildAt(i);
            if (c instanceof TextView) {
                long v = (long) c.getTag();
                ((TextView) c).setBackgroundColor(v == selectedChip ? 0xFFFFD700 : 0xFFFFFFFF);
            }
        }
    }

    private TextView makeBetCard(LinearLayout parent, String emoji, String name, String mult, int color, String key) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER);
        card.setBackgroundColor(color);
        card.setPadding(8, 18, 8, 18);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
        lp.setMargins(8, 8, 8, 8);
        card.setLayoutParams(lp);
        TextView e = new TextView(this);
        e.setText(emoji);
        e.setTextSize(28);
        e.setGravity(Gravity.CENTER);
        TextView n = new TextView(this);
        n.setText(name);
        n.setTextColor(Color.WHITE);
        n.setTypeface(null, android.graphics.Typeface.BOLD);
        n.setGravity(Gravity.CENTER);
        n.setTextSize(12);
        TextView m = new TextView(this);
        m.setText(mult);
        m.setTextColor(0xFFFFD700);
        m.setTypeface(null, android.graphics.Typeface.BOLD);
        m.setGravity(Gravity.CENTER);
        TextView bet = new TextView(this);
        bet.setText("Bet: 0");
        bet.setTextColor(Color.WHITE);
        bet.setGravity(Gravity.CENTER);
        bet.setTag(key);
        card.addView(e);
        card.addView(n);
        card.addView(m);
        card.addView(bet);
        final TextView finalBetView = bet;
        card.setOnClickListener(v -> placeBet(key, finalBetView));
        parent.addView(card);
        if (key.equals("MELON")) return bet;
        if (key.equals("SEVEN")) return bet;
        return bet;
    }

    private void placeBet(String key, TextView betView) {
        if (!bettingOpen || spinning) {
            Toast.makeText(this, "Betting closed! Wait for next round", Toast.LENGTH_SHORT).show();
            return;
        }
        if (balance < selectedChip) {
            Toast.makeText(this, "Not enough coins!", Toast.LENGTH_SHORT).show();
            return;
        }
        balance -= selectedChip;
        long cur = bets.get(key) == null ? 0 : bets.get(key);
        bets.put(key, cur + selectedChip);
        saveBalance();
        updateBetUI();
        tvWin.setText("Bet placed on " + key + " 🪙 " + format(selectedChip));
    }

    private void doRepeat() {
        if (!bettingOpen || spinning) return;
        if (lastBets.isEmpty()) {
            Toast.makeText(this, "No last bet to repeat", Toast.LENGTH_SHORT).show();
            return;
        }
        long total = 0;
        for (Map.Entry<String, Long> e : lastBets.entrySet()) total += e.getValue();
        if (balance < total) {
            Toast.makeText(this, "Not enough coins to repeat!", Toast.LENGTH_SHORT).show();
            return;
        }
        balance -= total;
        bets.clear();
        bets.putAll(lastBets);
        saveBalance();
        updateBetUI();
        Toast.makeText(this, "Last bet repeated!", Toast.LENGTH_SHORT).show();
    }

    private void updateBetUI() {
        tvBalance.setText("🪙 " + format(balance));
        long m = bets.get("MELON") == null ? 0 : bets.get("MELON");
        long s = bets.get("SEVEN") == null ? 0 : bets.get("SEVEN");
        long p = bets.get("PLUM") == null ? 0 : bets.get("PLUM");
        tvBetMelon.setText("Bet: " + format(m));
        tvBetSeven.setText("Bet: " + format(s));
        tvBetPlum.setText("Bet: " + format(p));
        tvTotalBet.setText("Total Bet: " + format(m + s + p));
    }

    private void refreshHistory() {
        historyLayout.removeAllViews();
        if (history.isEmpty()) {
            TextView t = new TextView(this);
            t.setText("No history yet");
            t.setTextColor(0xFF888888);
            historyLayout.addView(t);
            return;
        }
        for (String h : history) {
            TextView t = new TextView(this);
            t.setText(" " + h + " ");
            t.setTextSize(18);
            t.setBackgroundColor(0xFF222222);
            t.setTextColor(Color.WHITE);
            t.setPadding(12, 8, 12, 8);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(4, 0, 4, 0);
            t.setLayoutParams(lp);
            historyLayout.addView(t);
        }
    }

    private void startTimer() {
        timeLeft = 15;
        bettingOpen = true;
        spinning = false;
        tvRound.setText("ROUND #" + roundNo + "  •  BET TIME");
        tvTimer.setText(String.valueOf(timeLeft));
        handler.removeCallbacksAndMessages(null);
        handler.postDelayed(new Runnable() {
            @Override
            public void run() {
                timeLeft--;
                if (timeLeft > 0) {
                    tvTimer.setText(String.valueOf(timeLeft));
                    handler.postDelayed(this, 1000);
                } else {
                    tvTimer.setText("0");
                    doSpin();
                }
            }
        }, 1000);
    }

    private void doSpin() {
        bettingOpen = false;
        spinning = true;
        tvRound.setText("ROUND #" + roundNo + "  •  SPINNING...");
        tvWin.setText("Spinning... Good Luck! 🎡");

        // Random result - 77 কম আসবে, তরমুজ/জাম বেশি আসবে (মজবুত লজিক)
        int r = random.nextInt(100);
        int winIdx;
        if (r < 12) winIdx = 2; // 77 - 12%
        else if (r < 55) winIdx = random.nextInt(4) * 2; // তরমুজ
        else winIdx = random.nextInt(3) * 2 + 1; // জাম
        if (winIdx >= 8) winIdx = 0;

        // FIX: final কপি বানায় দিছি - এটাই Error এর সলভ
        final int fWinIdx = winIdx;
        wheelView.spinTo(fWinIdx, new Runnable() {
            @Override
            public void run() {
                finishRound(fWinIdx);
            }
        });
    }

    private void finishRound(int winIdx) {
        // FIX: এখানেও final কপি - ল্যাম্বডায় আর Error আসবে না
        final int fWinIdx2 = winIdx;
        String winKey;
        if (fWinIdx2 == 2) winKey = "SEVEN";
        else if (fWinIdx2 % 2 == 1) winKey = "PLUM";
        else winKey = "MELON";

        final String fWinKey = winKey;
        long betOnWin = bets.get(fWinKey) == null ? 0 : bets.get(fWinKey);
        int mult = itemMult[fWinIdx2];
        final long fWinAmount = betOnWin * mult;

        currentWinIdx = fWinIdx2;
        currentWinAmount = fWinAmount;

        if (fWinAmount > 0) {
            balance += fWinAmount;
            saveBalance();
        }
        lastBets.clear();
        lastBets.putAll(bets);
        bets.clear();

        history.add(0, itemEmoji[fWinIdx2]);
        if (history.size() > 10) history.remove(history.size() - 1);
        refreshHistory();
        updateBetUI();

        // FIX: Toast এর ভিতরে final ভ্যারিয়েবল ব্যবহার করছি
        final String fToastWin = "🎉 YOU WIN " + format(fWinAmount) + "! " + itemEmoji[fWinIdx2] + " " + itemLabel[fWinIdx2];
        final String fToastLose = itemEmoji[fWinIdx2] + " " + itemLabel[fWinIdx2] + " - Better luck next round!";

        handler.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (fWinAmount > 0) {
                    tvWin.setText(fToastWin);
                    Toast.makeText(Luck77Activity.this, fToastWin, Toast.LENGTH_LONG).show();
                } else {
                    tvWin.setText(fToastLose);
                    Toast.makeText(Luck77Activity.this, fToastLose, Toast.LENGTH_SHORT).show();
                }
                roundNo++;
                startTimer();
            }
        }, 800);
    }

    private void saveBalance() {
        prefs.edit().putLong("LUCK77_BALANCE", balance).apply();
    }

    private String format(long v) {
        if (v >= 1000000) return String.format("%.1fM", v / 1000000.0);
        if (v >= 1000) return String.format("%.1fK", v / 1000.0);
        return String.valueOf(v);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacksAndMessages(null);
    }

    // --- Golden Wheel View ---
    private class WheelView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private float currentAngle = 0;
        private final Handler wheelHandler = new Handler(Looper.getMainLooper());

        public WheelView(Context ctx) {
            super(ctx);
            textPaint.setColor(Color.WHITE);
            textPaint.setTextSize(48);
            textPaint.setTextAlign(Paint.Align.CENTER);
        }

        public void spinTo(final int targetIdx, final Runnable onDone) {
            final float segment = 360f / 8f;
            final float targetAngle = 360f * 6 + (targetIdx * segment) + segment / 2f;
            final long startTime = System.currentTimeMillis();
            final long duration = 4000;
            final float startAngle = currentAngle;
            wheelHandler.post(new Runnable() {
                @Override
                public void run() {
                    long elapsed = System.currentTimeMillis() - startTime;
                    float t = Math.min(1f, elapsed / (float) duration);
                    float ease = 1 - (1 - t) * (1 - t) * (1 - t);
                    currentAngle = startAngle + (targetAngle - startAngle) * ease;
                    invalidate();
                    if (t < 1f) {
                        wheelHandler.postDelayed(this, 16);
                    } else {
                        currentAngle = targetAngle % 360;
                        invalidate();
                        if (onDone != null) onDone.run();
                    }
                }
            });
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float cx = getWidth() / 2f;
            float cy = getHeight() / 2f;
            float radius = Math.min(cx, cy) - 10;

            // Outer Gold Ring
            paint.setColor(0xFFFFD700);
            canvas.drawCircle(cx, cy, radius + 8, paint);
            paint.setColor(0xFF0B1035);
            canvas.drawCircle(cx, cy, radius, paint);

            float segment = 360f / 8f;
            RectF rect = new RectF(cx - radius, cy - radius, cx + radius, cy + radius);
            for (int i = 0; i < 8; i++) {
                float start = currentAngle + i * segment;
                paint.setColor(itemColor[i]);
                canvas.drawArc(rect, start, segment, true, paint);
                // Divider
                paint.setColor(0xFFFFD700);
                paint.setStrokeWidth(4);
                canvas.drawLine(cx, cy, cx + (float) (radius * Math.cos(Math.toRadians(start))), cy + (float) (radius * Math.sin(Math.toRadians(start))), paint);
                // Emoji
                float mid = (float) Math.toRadians(start + segment / 2);
                float tx = cx + (float) (radius * 0.65 * Math.cos(mid));
                float ty = cy + (float) (radius * 0.65 * Math.sin(mid)) + 16;
                canvas.drawText(itemEmoji[i], tx, ty, textPaint);
            }
            // Center
            paint.setColor(0xFFFFD700);
            canvas.drawCircle(cx, cy, 90, paint);
            paint.setColor(0xFF1A2450);
            canvas.drawCircle(cx, cy, 78, paint);
            textPaint.setColor(0xFFFFD700);
            textPaint.setTextSize(42);
            canvas.drawText("77", cx, cy + 14, textPaint);
            textPaint.setColor(Color.WHITE);
            textPaint.setTextSize(48);
            // Pointer Top
            paint.setColor(0xFFFF4081);
            float[] pts = {cx, cy - radius - 6, cx - 28, cy - radius + 40, cx + 28, cy - radius + 40};
            canvas.drawLine(pts[0], pts[1], pts[2], pts[3], paint);
            canvas.drawLine(pts[0], pts[1], pts[4], pts[5], paint);
        }
    }
}
