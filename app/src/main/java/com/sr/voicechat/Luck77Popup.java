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

    // FIXED: একটার পর একটা - কোনো ২টা পাশাপাশি এক না
    // 0=Plum, 1=Watermelon, 2=77
    private final int[] SLOTS = {0, 1, 0, 2, 1, 0, 2, 1};
    private final String[] SLOT_EMOJI = {"🍆", "🍉", "🍆", "77", "🍉", "🍆", "77", "🍉"};

    private String myId = "", myName = "User", myPhoto = "";
    private long wallet = 0;
    private long selectedChip = 1000;
    private long betWatermelon = 0, bet77 = 0, betPlum = 0;
    private int roundNo = 0;
    private boolean spinning = false;
    private List<String> history = new ArrayList<>();

    private TextView tvRound, tvWallet, tvName, tvResult;
    private TextView tvBetW, tvBet77, tvBetP, tvTotalW, tvTotal77, tvTotalP;
    private LinearLayout historyRow;
    private WheelView wheelView;
    private ImageView imgMyPhoto;

    // Winner Row - নিচে বাম কোনায়
    private LinearLayout winnerRow;
    private ImageView winPhoto;
    private TextView winName, winWallet;

    @NonNull @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        Dialog d = super.onCreateDialog(savedInstanceState);
        if (d.getWindow() != null) {
            d.getWindow().requestFeature(Window.FEATURE_NO_TITLE);
        }
        return d;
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

        TextView btnSound = new TextView(getContext());
        btnSound.setText("🔊");
        btnSound.setTextSize(18);
        btnSound.setGravity(Gravity.CENTER);
        btnSound.setPadding(14, 14, 14, 14);
        top.addView(btnSound);

        root.addView(top);

        tvResult = new TextView(getContext());
        tvResult.setText("🍉 Place Your Bet!");
        tvResult.setTextColor(0xFFFFD700);
        tvResult.setTextSize(15);
        tvResult.setTypeface(null, android.graphics.Typeface.BOLD);
        tvResult.setGravity(Gravity.CENTER);
        tvResult.setPadding(0, 6, 0, 4);
        root.addView(tvResult);

        FrameLayout wheelWrap = new FrameLayout(getContext());
        LinearLayout.LayoutParams lpWheelWrap = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 640);
        lpWheelWrap.gravity = Gravity.CENTER_HORIZONTAL;
        lpWheelWrap.setMargins(0, 2, 0, 2);
        wheelWrap.setLayoutParams(lpWheelWrap);

        wheelView = new WheelView(getContext());
        FrameLayout.LayoutParams lpWheel = new FrameLayout.LayoutParams(580, 580);
        lpWheel.gravity = Gravity.CENTER;
        wheelWrap.addView(wheelView, lpWheel);

        TextView tvCenter = new TextView(getContext());
        tvCenter.setText("0");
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
        histWrap.addView(historyRow);
        root.addView(histWrap);

        LinearLayout betRow = new LinearLayout(getContext());
        betRow.setOrientation(LinearLayout.HORIZONTAL);
        betRow.setPadding(0, 8, 0, 6);
        betRow.setWeightSum(3);

        tvTotalW = new TextView(getContext());
        tvBetW = new TextView(getContext());
        View boxW = makeBetBox("🍉", "x2", tvTotalW, tvBetW, () -> placeBet(1));

        tvTotal77 = new TextView(getContext());
        tvBet77 = new TextView(getContext());
        View box77 = makeBetBox("77", "x8", tvTotal77, tvBet77, () -> placeBet(2));

        tvTotalP = new TextView(getContext());
        tvBetP = new TextView(getContext());
        View boxP = makeBetBox("🍆", "x2", tvTotalP, tvBetP, () -> placeBet(0));

        LinearLayout.LayoutParams lpBox = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lpBox.setMargins(6, 0, 6, 0);
        betRow.addView(boxW, lpBox);
        betRow.addView(box77, lpBox);
        betRow.addView(boxP, lpBox);
        root.addView(betRow);

        // ===== WALLET ROW - নিচে বাম কোনায় ছবি + নাম + Wallet =====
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
        tvWallet.setTextSize(15);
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
        btnPlus.setOnClickListener(v -> Toast.makeText(getContext(), "Recharge - Coming Soon", Toast.LENGTH_SHORT).show());
        walletRow.addView(btnPlus);

        root.addView(walletRow);

        // ===== WINNER ROW - জিতলে দেখাবে, বামে ছবি, উপরে নাম, নিচে Wallet =====
        winnerRow = new LinearLayout(getContext());
        winnerRow.setOrientation(LinearLayout.HORIZONTAL);
        winnerRow.setGravity(Gravity.CENTER_VERTICAL);
        winnerRow.setBackgroundColor(0xFF0D2A6B);
        winnerRow.setPadding(14, 10, 14, 10);
        winnerRow.setVisibility(View.GONE);

        winPhoto = new ImageView(getContext());
        LinearLayout.LayoutParams lpWin = new LinearLayout.LayoutParams(80, 80);
        lpWin.setMargins(0, 0, 10, 0);
        winnerRow.addView(winPhoto, lpWin);

        LinearLayout winCol = new LinearLayout(getContext());
        winCol.setOrientation(LinearLayout.VERTICAL);
        winName = new TextView(getContext());
        winName.setText(myName);
        winName.setTextColor(Color.WHITE);
        winName.setTypeface(null, android.graphics.Typeface.BOLD);
        winName.setTextSize(15);
        winCol.addView(winName);
        winWallet = new TextView(getContext());
        winWallet.setText("🪙 0");
        winWallet.setTextColor(0xFFFFD700);
        winWallet.setTypeface(null, android.graphics.Typeface.BOLD);
        winWallet.setTextSize(15);
        winCol.addView(winWallet);
        LinearLayout.LayoutParams lpWinCol = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        winnerRow.addView(winCol, lpWinCol);

        TextView winTag = new TextView(getContext());
        winTag.setText(" WINNER ");
        winTag.setTextColor(Color.BLACK);
        winTag.setBackgroundColor(0xFFFFD700);
        winTag.setTypeface(null, android.graphics.Typeface.BOLD);
        winTag.setPadding(10, 6, 10, 6);
        winnerRow.addView(winTag);

        root.addView(winnerRow);

        // ===== CHIP ROW - 1K, 5K, 10K, 100K, 1M =====
        LinearLayout chipRow = new LinearLayout(getContext());
        chipRow.setOrientation(LinearLayout.HORIZONTAL);
        chipRow.setGravity(Gravity.CENTER);
        chipRow.setPadding(0, 12, 0, 8);
        chipRow.setWeightSum(5);
        String[] chipLabels = {"1K", "5K", "10K", "100K", "1M"};
        long[] chipVals = {1000, 5000, 10000, 100000, 1000000};
        int[] chipColors = {0xFFFF9800, 0xFF9C27B0, 0xFF4CAF50, 0xFF2196F3, 0xFFE91E63};
        for (int i = 0; i < 5; i++) {
            final int idx = i;
            final long val = chipVals[i];
            Button c = new Button(getContext());
            c.setText(chipLabels[idx]);
            c.setTextColor(Color.WHITE);
            c.setTypeface(null, android.graphics.Typeface.BOLD);
            c.setTextSize(14);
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

        Button btnSpinSmall = new Button(getContext());
        btnSpinSmall.setText("🎰 SPIN");
        btnSpinSmall.setTextColor(Color.BLACK);
        btnSpinSmall.setTypeface(null, android.graphics.Typeface.BOLD);
        btnSpinSmall.setBackgroundColor(0xFFFFD700);
        btnSpinSmall.setOnClickListener(v -> spinWheel());
        LinearLayout.LayoutParams lpSpin = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 110);
        lpSpin.setMargins(6, 4, 6, 0);
        root.addView(btnSpinSmall, lpSpin);

        loadWallet();
        updateBetUI();
        return root;
    }

    private View makeBetBox(String emoji, String mult, TextView tvTotal, TextView tvBet, Runnable onClick) {
        LinearLayout box = new LinearLayout(getContext());
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        // Premium: Purple + Gold Border
        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.RECTANGLE);
        bg.setColor(0xFF7B1FA2);
        bg.setStroke(4, 0xFFFFD700);
        bg.setCornerRadius(18);
        box.setBackground(bg);
        box.setPadding(10, 10, 10, 10);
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
        if (wallet < selectedChip) {
            Toast.makeText(getContext(), "Not enough Coins!", Toast.LENGTH_SHORT).show();
            return;
        }
        wallet -= selectedChip;
        if (type == 1) betWatermelon += selectedChip;
        else if (type == 2) bet77 += selectedChip;
        else betPlum += selectedChip;
        updateBetUI();
    }

    private void spinWheel() {
        if (spinning) return;
        if (betWatermelon == 0 && bet77 == 0 && betPlum == 0) {
            Toast.makeText(getContext(), "Place bet first!", Toast.LENGTH_SHORT).show();
            return;
        }
        spinning = true;
        if (winnerRow != null) winnerRow.setVisibility(View.GONE);
        roundNo++;
        tvRound.setText("Round:" + roundNo);
        int winIdx = new Random().nextInt(8);
        int winType = SLOTS[winIdx];
        wheelView.spinTo(winIdx, () -> {
            spinning = false;
            long win = 0;
            String winNameStr = "";
            if (winType == 1) { win = betWatermelon * 2; winNameStr = "WATERMELON"; }
            else if (winType == 2) { win = bet77 * 8; winNameStr = "77"; }
            else { win = betPlum * 2; winNameStr = "PLUM"; }
            wallet += win;
            history.add(0, SLOT_EMOJI[winIdx]);
            if (history.size() > 5) history.remove(5);
            updateHistory();
            if (win > 0) {
                tvResult.setText("🎉 " + winNameStr + " WIN! +" + win);
                // Winner Row দেখাও - বামে ছবি, নাম, Wallet
                if (winnerRow != null) {
                    winnerRow.setVisibility(View.VISIBLE);
                    winName.setText(myName);
                    winWallet.setText("🪙 " + wallet);
                    if (myPhoto != null && !myPhoto.isEmpty() && myPhoto.startsWith("http")) {
                        try { Glide.with(this).load(myPhoto).circleCrop().into(winPhoto); } catch (Exception ignored) {}
                    }
                }
            } else tvResult.setText("🍉 " + winNameStr + " - Better luck next round!");
            betWatermelon = 0; bet77 = 0; betPlum = 0;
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
        if (tvWallet != null) tvWallet.setText("🪙 " + wallet);
        if (tvBetW != null) tvBetW.setText(String.valueOf(betWatermelon));
        if (tvBet77 != null) tvBet77.setText(String.valueOf(bet77));
        if (tvBetP != null) tvBetP.setText(String.valueOf(betPlum));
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

    private class WheelView extends View {
        private Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private float currentRotation = 0;
        public WheelView(Context c) { super(c); }
        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            int w = getWidth(), h = getHeight();
            float cx = w / 2f, cy = h / 2f;
            float r = Math.min(w, h) / 2f;

            // Premium Outer Gold Ring
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xFFFFD700);
            canvas.drawCircle(cx, cy, r, paint);
            paint.setColor(0xFF0D2A6B);
            canvas.drawCircle(cx, cy, r - 26, paint);

            // Small Light Dots - Neyvo Style
            paint.setColor(0xFFFFEB3B);
            for (int i = 0; i < 12; i++) {
                double a = Math.toRadians(i * 30);
                float lx = cx + (float) Math.cos(a) * (r - 13);
                float ly = cy + (float) Math.sin(a) * (r - 13);
                canvas.drawCircle(lx, ly, 8, paint);
            }

            canvas.save();
            canvas.rotate(currentRotation, cx, cy);
            RectF rect = new RectF(cx - r + 26, cy - r + 26, cx + r - 26, cy + r - 26);
            for (int i = 0; i < 8; i++) {
                int type = SLOTS[i];
                // 77 = Pink + Gold Feel, বাকি ২টা Deep Blue আলাদা
                if (type == 2) paint.setColor(0xFFD81B60);
                else if (i % 2 == 0) paint.setColor(0xFF0D2A6B);
                else paint.setColor(0xFF1E5AA8);
                canvas.drawArc(rect, i * 45f, 45f, true, paint);
                paint.setColor(0xFFFFD700);
                paint.setStrokeWidth(4);
                paint.setStyle(Paint.Style.STROKE);
                canvas.drawArc(rect, i * 45f, 45f, true, paint);
                paint.setStyle(Paint.Style.FILL);
                float angle = (float) Math.toRadians(i * 45f + 22.5f - 90);
                float ex = cx + (float) Math.cos(angle) * (r * 0.62f);
                float ey = cy + (float) Math.sin(angle) * (r * 0.62f);
                // 77 তে Gold লেখা
                if (type == 2) paint.setColor(0xFFFFD700);
                else paint.setColor(Color.WHITE);
                paint.setTextSize(type == 2 ? 44 : 52);
                paint.setTextAlign(Paint.Align.CENTER);
                paint.setFakeBoldText(type == 2);
                canvas.drawText(SLOT_EMOJI[i], ex, ey + 18, paint);
                paint.setFakeBoldText(false);
            }
            canvas.restore();
            paint.setColor(0xFF1A0B2E);
            canvas.drawCircle(cx, cy, 70, paint);
            paint.setColor(0xFF00FF00);
            paint.setTextSize(48);
            paint.setTextAlign(Paint.Align.CENTER);
            canvas.drawText("0", cx, cy + 16, paint);
        }

        void spinTo(int targetIdx, Runnable onDone) {
            float sliceCenter = targetIdx * 45f + 22.5f;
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
            getDialog().getWindow().setLayout(ViewGroup.LayoutParams.MATCH_PARENT, (int)(getResources().getDisplayMetrics().heightPixels * 0.72));
            getDialog().getWindow().setGravity(Gravity.BOTTOM);
            getDialog().getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }
    }
}
