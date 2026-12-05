package com.sr.voicechat;

import android.animation.ValueAnimator;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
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
import android.widget.ImageView;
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

public class Luck77Popup extends DialogFragment {

    private SharedPreferences prefs;
    private long balance = 100000;
    private long selectedChip = 1000;
    private int roundNo = 1861;
    private final Map<Integer, Long> myBets = new HashMap<>();
    private final Map<Integer, Long> lastBets = new HashMap<>();
    private final List<String> historyList = new ArrayList<>();
    private final Random random = new Random();
    private final Handler handler = new Handler(Looper.getMainLooper());

    private TextView tvTimer, tvRound, tvWinBanner;
    private TextView tvBetW, tvBet7, tvBetP;
    private TextView tvTopW, tvTop7, tvTopP;
    private TextView tvMyCoins, tvMyName;
    private LinearLayout historyRow;
    private WheelView wheelView;
    private CountDownTimer countTimer;
    private boolean isSpinning = false;
    private int currentRotation = 0;

    private final String[] itemEmoji = {"\uD83C\uDF49", "\uD83C\uDF47", "77", "\uD83C\uDF49", "\uD83C\uDF47", "\uD83C\uDF49", "\uD83C\uDF47", "\uD83C\uDF49", "\uD83C\uDF47", "\uD83C\uDF49", "\uD83C\uDF47", "\uD83C\uDF49"};
    private final String[] itemLabel = {"WATERMELON", "PLUM", "77", "WATERMELON", "PLUM", "WATERMELON", "PLUM", "WATERMELON", "PLUM", "WATERMELON", "PLUM", "WATERMELON"};
    private final int[] itemMult = {2, 2, 8, 2, 2, 2, 2, 2, 2, 2, 2, 2};

    private String format(long v) {
        return NumberFormat.getNumberInstance(Locale.US).format(v);
    }

    private long totalBet() {
        long t = 0;
        for (Long v : myBets.values()) t += v;
        return t;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        prefs = requireContext().getSharedPreferences("LUCK77_PREFS", 0);
        balance = prefs.getLong("balance", 100000);
        roundNo = prefs.getInt("round", 1861);

        ScrollView scroll = new ScrollView(requireContext());
        scroll.setBackgroundColor(0xFF2A0A4A);
        LinearLayout root = new LinearLayout(requireContext());
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(14, 10, 14, 14);
        scroll.addView(root);

        LinearLayout topRow = new LinearLayout(requireContext());
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        topRow.setGravity(Gravity.CENTER_VERTICAL);
        topRow.setPadding(4, 2, 4, 8);
        TextView tvBack = new TextView(requireContext());
        tvBack.setText("<");
        tvBack.setTextColor(Color.WHITE);
        tvBack.setTextSize(20);
        tvBack.setTypeface(null, Typeface.BOLD);
        tvBack.setPadding(6, 0, 14, 0);
        tvBack.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) { dismiss(); }
        });
        topRow.addView(tvBack);
        tvRound = new TextView(requireContext());
        tvRound.setText("Round:" + roundNo);
        tvRound.setTextColor(Color.WHITE);
        tvRound.setTextSize(14);
        tvRound.setTypeface(null, Typeface.BOLD);
        LinearLayout.LayoutParams lpRound = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        topRow.addView(tvRound, lpRound);
        TextView tvSound = new TextView(requireContext());
        tvSound.setText("S");
        tvSound.setTextColor(Color.WHITE);
        tvSound.setTextSize(16);
        tvSound.setTypeface(null, Typeface.BOLD);
        tvSound.setPadding(14, 6, 14, 6);
        tvSound.setBackgroundColor(0xFF7B2CBF);
        topRow.addView(tvSound);
        TextView tvUsers = new TextView(requireContext());
        tvUsers.setText("U");
        tvUsers.setTextColor(Color.WHITE);
        tvUsers.setTextSize(16);
        tvUsers.setTypeface(null, Typeface.BOLD);
        tvUsers.setPadding(14, 6, 14, 6);
        tvUsers.setBackgroundColor(0xFF7B2CBF);
        LinearLayout.LayoutParams lpU = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lpU.leftMargin = 8;
        topRow.addView(tvUsers, lpU);
        TextView tvHelp = new TextView(requireContext());
        tvHelp.setText("?");
        tvHelp.setTextColor(Color.WHITE);
        tvHelp.setTextSize(16);
        tvHelp.setTypeface(null, Typeface.BOLD);
        tvHelp.setPadding(14, 6, 14, 6);
        tvHelp.setBackgroundColor(0xFF7B2CBF);
        LinearLayout.LayoutParams lpH = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lpH.leftMargin = 8;
        topRow.addView(tvHelp, lpH);
        root.addView(topRow);

        tvWinBanner = new TextView(requireContext());
        tvWinBanner.setText("Place Your Bet - Good Luck");
        tvWinBanner.setTextColor(0xFFFFD700);
        tvWinBanner.setTextSize(13);
        tvWinBanner.setTypeface(null, Typeface.BOLD);
        tvWinBanner.setGravity(Gravity.CENTER);
        tvWinBanner.setPadding(0, 0, 0, 8);
        root.addView(tvWinBanner);

        LinearLayout wheelRow = new LinearLayout(requireContext());
        wheelRow.setOrientation(LinearLayout.HORIZONTAL);
        wheelRow.setGravity(Gravity.CENTER_VERTICAL);

        FrameLayout wheelBox = new FrameLayout(requireContext());
        wheelView = new WheelView(requireContext());
        FrameLayout.LayoutParams wlp = new FrameLayout.LayoutParams(660, 660);
        wlp.gravity = Gravity.CENTER;
        wheelBox.addView(wheelView, wlp);

        LinearLayout centerBox = new LinearLayout(requireContext());
        centerBox.setOrientation(LinearLayout.VERTICAL);
        centerBox.setGravity(Gravity.CENTER);
        centerBox.setBackgroundColor(0xFF0A0A0A);
        centerBox.setPadding(10, 10, 10, 10);
        tvTimer = new TextView(requireContext());
        tvTimer.setText("15");
        tvTimer.setTextColor(0xFFFFD700);
        tvTimer.setTextSize(30);
        tvTimer.setTypeface(null, Typeface.BOLD);
        tvTimer.setGravity(Gravity.CENTER);
        centerBox.addView(tvTimer);
        FrameLayout.LayoutParams clp = new FrameLayout.LayoutParams(150, 150);
        clp.gravity = Gravity.CENTER;
        wheelBox.addView(centerBox, clp);

        LinearLayout.LayoutParams wheelLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        wheelRow.addView(wheelBox, wheelLp);

        LinearLayout rightCol = new LinearLayout(requireContext());
        rightCol.setOrientation(LinearLayout.VERTICAL);
        rightCol.setGravity(Gravity.CENTER);
        TextView tvTop2 = new TextView(requireContext());
        tvTop2.setText("2");
        tvTop2.setTextColor(Color.WHITE);
        tvTop2.setTextSize(12);
        tvTop2.setGravity(Gravity.CENTER);
        tvTop2.setPadding(14, 10, 14, 10);
        tvTop2.setBackgroundColor(0xFF7B2CBF);
        rightCol.addView(tvTop2);
        Button btnRepeat = new Button(requireContext());
        btnRepeat.setText("Repeat");
        btnRepeat.setTextColor(Color.WHITE);
        btnRepeat.setTextSize(11);
        btnRepeat.setTypeface(null, Typeface.BOLD);
        btnRepeat.setBackgroundColor(0xFFE91E63);
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rp.topMargin = 10;
        rightCol.addView(btnRepeat, rp);
        btnRepeat.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) { doRepeat(); }
        });
        wheelRow.addView(rightCol);
        root.addView(wheelRow);

        LinearLayout histWrap = new LinearLayout(requireContext());
        histWrap.setOrientation(LinearLayout.HORIZONTAL);
        histWrap.setGravity(Gravity.CENTER_VERTICAL);
        histWrap.setPadding(0, 10, 0, 10);
        TextView tvNew = new TextView(requireContext());
        tvNew.setText("NEW");
        tvNew.setTextColor(Color.WHITE);
        tvNew.setTextSize(10);
        tvNew.setTypeface(null, Typeface.BOLD);
        tvNew.setBackgroundColor(0xFFE91E63);
        tvNew.setPadding(12, 6, 12, 6);
        histWrap.addView(tvNew);
        HorizontalScrollView hScroll = new HorizontalScrollView(requireContext());
        historyRow = new LinearLayout(requireContext());
        historyRow.setOrientation(LinearLayout.HORIZONTAL);
        historyRow.setGravity(Gravity.CENTER_VERTICAL);
        hScroll.addView(historyRow);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        hlp.leftMargin = 10;
        histWrap.addView(hScroll, hlp);
        root.addView(histWrap);
        updateHistoryUI();

        LinearLayout betRow = new LinearLayout(requireContext());
        betRow.setOrientation(LinearLayout.HORIZONTAL);
        betRow.setGravity(Gravity.CENTER);
        LinearLayout cardW = makeBetCard("\uD83C\uDF49", "x2", 0, 0xFF6A1B9A);
        LinearLayout card7 = makeBetCard("77", "x8", 1, 0xFF9C27B0);
        LinearLayout cardP = makeBetCard("\uD83C\uDF47", "x2", 2, 0xFF6A1B9A);
        LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        cardLp.setMargins(5, 5, 5, 5);
        betRow.addView(cardW, cardLp);
        betRow.addView(card7, cardLp);
        betRow.addView(cardP, cardLp);
        root.addView(betRow);

        LinearLayout betAmtRow = new LinearLayout(requireContext());
        betAmtRow.setOrientation(LinearLayout.HORIZONTAL);
        tvBetW = makeBetAmountText();
        tvBet7 = makeBetAmountText();
        tvBetP = makeBetAmountText();
        LinearLayout.LayoutParams amtLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        amtLp.setMargins(5, 0, 5, 0);
        betAmtRow.addView(tvBetW, amtLp);
        betAmtRow.addView(tvBet7, amtLp);
        betAmtRow.addView(tvBetP, amtLp);
        root.addView(betAmtRow);

        LinearLayout bottomRow = new LinearLayout(requireContext());
        bottomRow.setOrientation(LinearLayout.HORIZONTAL);
        bottomRow.setGravity(Gravity.CENTER_VERTICAL);
        bottomRow.setPadding(0, 14, 0, 0);
        LinearLayout meBox = new LinearLayout(requireContext());
        meBox.setOrientation(LinearLayout.HORIZONTAL);
        meBox.setGravity(Gravity.CENTER_VERTICAL);
        meBox.setBackgroundColor(0xFF1B0F3A);
        meBox.setPadding(10, 8, 10, 8);
        ImageView iv = new ImageView(requireContext());
        iv.setBackgroundColor(0xFF7B2CBF);
        LinearLayout.LayoutParams ivLp = new LinearLayout.LayoutParams(72, 72);
        meBox.addView(iv, ivLp);
        LinearLayout meTxt = new LinearLayout(requireContext());
        meTxt.setOrientation(LinearLayout.VERTICAL);
        meTxt.setPadding(8, 0, 0, 0);
        tvMyName = new TextView(requireContext());
        tvMyName.setText("You");
        tvMyName.setTextColor(Color.WHITE);
        tvMyName.setTextSize(12);
        tvMyName.setTypeface(null, Typeface.BOLD);
        meTxt.addView(tvMyName);
        tvMyCoins = new TextView(requireContext());
        tvMyCoins.setText(format(balance));
        tvMyCoins.setTextColor(0xFFFFD700);
        tvMyCoins.setTextSize(12);
        tvMyCoins.setTypeface(null, Typeface.BOLD);
        meTxt.addView(tvMyCoins);
        meBox.addView(meTxt);
        LinearLayout.LayoutParams meLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        bottomRow.addView(meBox, meLp);

        LinearLayout chipRow = new LinearLayout(requireContext());
        chipRow.setOrientation(LinearLayout.HORIZONTAL);
        chipRow.setGravity(Gravity.CENTER);
        long[] chips = {1000, 10000, 100000, 1000000};
        String[] chipLabels = {"1K", "10K", "100K", "1000K"};
        int[] chipColors = {0xFFFF9800, 0xFF9C27B0, 0xFFE91E63, 0xFFFFD700};
        for (int i = 0; i < chips.length; i++) {
            final long chipVal = chips[i];
            final String chipLab = chipLabels[i];
            final int chipCol = chipColors[i];
            Button btn = new Button(requireContext());
            btn.setText(chipLab);
            btn.setTextColor(chipVal == 1000000 ? Color.BLACK : Color.WHITE);
            btn.setTextSize(11);
            btn.setTypeface(null, Typeface.BOLD);
            btn.setBackgroundColor(chipCol);
            btn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    selectedChip = chipVal;
                    Toast.makeText(requireContext(), "Chip: " + chipLab, Toast.LENGTH_SHORT).show();
                }
            });
            LinearLayout.LayoutParams chipLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            chipLp.setMargins(3, 0, 3, 0);
            chipRow.addView(btn, chipLp);
        }
        bottomRow.addView(chipRow);
        root.addView(bottomRow);

        updateBetUI();
        updateBalanceUI();
        startRound();
        return scroll;
    }

    @Override
    public void onStart() {
        super.onStart();
        if (getDialog() != null && getDialog().getWindow() != null) {
            Window w = getDialog().getWindow();
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            int width = (int) (getResources().getDisplayMetrics().widthPixels * 0.96);
            int height = (int) (getResources().getDisplayMetrics().heightPixels * 0.82);
            w.setLayout(width, height);
            w.setGravity(Gravity.BOTTOM);
        }
    }

    private TextView makeBetAmountText() {
        TextView tv = new TextView(requireContext());
        tv.setText("0");
        tv.setTextColor(Color.WHITE);
        tv.setTextSize(12);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(0, 4, 0, 0);
        return tv;
    }

    private LinearLayout makeBetCard(String emoji, String mult, int betType, int bg) {
        LinearLayout card = new LinearLayout(requireContext());
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER);
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(bg);
        gd.setCornerRadius(18);
        gd.setStroke(3, 0xFFFFD700);
        card.setBackground(gd);
        card.setPadding(10, 14, 10, 14);
        TextView top = new TextView(requireContext());
        top.setText("0");
        top.setTextColor(Color.WHITE);
        top.setTextSize(13);
        top.setTypeface(null, Typeface.BOLD);
        top.setGravity(Gravity.CENTER);
        card.addView(top);
        if (betType == 0) tvTopW = top;
        if (betType == 1) tvTop7 = top;
        if (betType == 2) tvTopP = top;
        TextView e = new TextView(requireContext());
        e.setText(emoji);
        e.setTextSize(emoji.equals("77") ? 30 : 34);
        e.setTypeface(null, Typeface.BOLD);
        e.setTextColor(emoji.equals("77") ? 0xFFFFD700 : Color.WHITE);
        e.setGravity(Gravity.CENTER);
        card.addView(e);
        TextView m = new TextView(requireContext());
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
            Toast.makeText(requireContext(), "Spinning... Wait", Toast.LENGTH_SHORT).show();
            return;
        }
        if (balance < selectedChip) {
            Toast.makeText(requireContext(), "Not enough Coins! Balance: " + format(balance), Toast.LENGTH_SHORT).show();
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
            Toast.makeText(requireContext(), "No last bet to repeat", Toast.LENGTH_SHORT).show();
            return;
        }
        long need = 0;
        for (Long v : lastBets.values()) need += v;
        if (balance < need) {
            Toast.makeText(requireContext(), "Not enough Coins to Repeat", Toast.LENGTH_SHORT).show();
            return;
        }
        balance -= need;
        myBets.clear();
        myBets.putAll(lastBets);
        saveBalance();
        updateBalanceUI();
        updateBetUI();
        Toast.makeText(requireContext(), "Repeat Bet: " + format(need), Toast.LENGTH_SHORT).show();
    }

    private void updateBalanceUI() {
        if (tvMyCoins != null) tvMyCoins.setText(format(balance));
    }

    private void updateBetUI() {
        long w = myBets.containsKey(0) ? myBets.get(0) : 0L;
        long s = myBets.containsKey(1) ? myBets.get(1) : 0L;
        long p = myBets.containsKey(2) ? myBets.get(2) : 0L;
        if (tvBetW != null) tvBetW.setText(format(w));
        if (tvBet7 != null) tvBet7.setText(format(s));
        if (tvBetP != null) tvBetP.setText(format(p));
        if (tvTopW != null) tvTopW.setText(format(w));
        if (tvTop7 != null) tvTop7.setText(format(s));
        if (tvTopP != null) tvTopP.setText(format(p));
    }

    private void updateHistoryUI() {
        if (historyRow == null) return;
        historyRow.removeAllViews();
        for (String h : historyList) {
            TextView tv = new TextView(requireContext());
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
        if (tvWinBanner != null) tvWinBanner.setText("Spinning...");
        lastBets.clear();
        lastBets.putAll(myBets);
        final int fWinIdx = random.nextInt(12);
        final String fWinEmoji = itemEmoji[fWinIdx];
        final String fWinLabel = itemLabel[fWinIdx];
        int segmentAngle = 360 / 12;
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
        long winAmount = betOnWin * mult;
        if (betOnWin > 0) {
            balance += winAmount;
            saveBalance();
            updateBalanceUI();
            if (tvWinBanner != null) tvWinBanner.setText("YOU WIN " + format(winAmount) + " Coins! " + winEmoji);
            Toast.makeText(requireContext(), "YOU WIN " + format(winAmount) + " Coins!", Toast.LENGTH_LONG).show();
        } else {
            if (tvWinBanner != null) tvWinBanner.setText(winEmoji + " " + winLabel + " - Better luck next round!");
        }
        historyList.add(0, winEmoji);
        if (historyList.size() > 12) historyList.remove(historyList.size() - 1);
        updateHistoryUI();
        roundNo++;
        if (tvRound != null) tvRound.setText("Round:" + roundNo);
        myBets.clear();
        updateBetUI();
        isSpinning = false;
        startRound();
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (countTimer != null) countTimer.cancel();
        handler.removeCallbacksAndMessages(null);
    }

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
            paint.setColor(0xFF1B5AC8);
            canvas.drawCircle(cx, cy, r, paint);
            canvas.save();
            canvas.rotate(rotationAngle, cx, cy);
            RectF rect = new RectF(cx - r, cy - r, cx + r, cy + r);
            float sweep = 360f / 12f;
            for (int i = 0; i < 12; i++) {
                if (itemLabel[i].equals("77")) {
                    paint.setColor(0xFFE91E63);
                } else if (i % 2 == 0) {
                    paint.setColor(0xFF1B5AC8);
                } else {
                    paint.setColor(0xFF1565C0);
                }
                paint.setStyle(Paint.Style.FILL);
                canvas.drawArc(rect, i * sweep - 90, sweep, true, paint);
                paint.setColor(0xFFFFD700);
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(3);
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
