package com.sr.voicechat;

import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.animation.ValueAnimator;
import android.app.Dialog;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.Base64;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.RelativeLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import com.bumptech.glide.Glide;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.MutableData;
import com.google.firebase.database.Transaction;
import com.google.firebase.database.ValueEventListener;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TimeZone;

public class CpActivity extends AppCompatActivity {

    // CP Coin Costs
    private static final long CP_INVITE_COIN_COST = 100_000L;
    private static final long CP_REMOVE_COIN_COST = 900_000L;

    // Friends Coin Costs (Invite = 200k, Remove/Cancel = 500k)
    private static final long FRIEND_INVITE_COIN_COST = 200_000L;
    private static final long FRIEND_REMOVE_COIN_COST = 500_000L;

    // CP Weekly Coin Rewards (Friends has NO coin reward)
    private static final long CP_REWARD_TOP_1 = 100_000L;
    private static final long CP_REWARD_TOP_2 = 60_000L;
    private static final long CP_REWARD_TOP_3 = 25_000L;
    private static final long CP_REWARD_4_TO_10_EACH = 20_000L;

    private SharedPreferences prefs;
    private String myId = "";
    private DatabaseReference dbRef;

    private RelativeLayout rootLayout;
    private LinearLayout bondCardBox, loveHousePill, btnOpenCpRankingCard, avatarsBondRow, btnRightInviteSlot;
    private ImageView btnBack, btnOpenRanking, btnRulesIcon, btnMoreMenu;
    private ImageView ivLeftAvatar, ivRightAvatarPlus, ivCenterHeartBadge, ivRankingBannerThumb;
    private TextView tvHeaderTitle, tabCouple, tabFriends, tvBondDaysLabel, tvHiddenNotice;
    private TextView tvLeftName, tvRightName, tvBondLevelStatus, tvLoveHouseTitle, tvLoveHouseSub;
    private TextView tvRankingCardTitle, tvRankingCountdownMini;

    private boolean isCoupleTab = true;
    private boolean isHidden = false;
    private ObjectAnimator heartPulseAnim;
    private final Handler timerHandler = new Handler(Looper.getMainLooper());
    private TextView liveGlobalTimerView;

    private final Runnable globalTimerRunnable = new Runnable() {
        @Override
        public void run() {
            String timerText = formatGlobalWeeklyCountdown();
            if (tvRankingCountdownMini != null) {
                tvRankingCountdownMini.setText(
                    "Global Timer: " + timerText + (isCoupleTab ? " • Top 1–10 Rewards" : " • Top 1–3 Perks (No Coin Reward)")
                );
            }
            if (liveGlobalTimerView != null) {
                liveGlobalTimerView.setText(timerText);
            }
            timerHandler.postDelayed(this, 1000L);
        }
    };

    private static class TopTenPair {
        final int rank;
        final String pairNames;
        final String levelLabel;
        final long points;

        TopTenPair(int rank, String pairNames, String levelLabel, long points) {
            this.rank = rank;
            this.pairNames = pairNames;
            this.levelLabel = levelLabel;
            this.points = points;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_cp);

        prefs = getSharedPreferences("SR_USER", MODE_PRIVATE);
        String rawId = prefs.getString("MY_9_DIGIT_ID", prefs.getString("PROFILE_ID", ""));
        myId = rawId != null ? rawId.trim() : "";

        try {
            dbRef = FirebaseDatabase.getInstance().getReference();
        } catch (Exception ignored) {}

        bindViews();
        applyPinkPremiumTheme();
        loadMyProfile();
        refreshBondDisplay();
        startHeartAnimation();
        bindEvents();
        loadBondDataFromFirebase(true);
        loadBondDataFromFirebase(false);
        timerHandler.post(globalTimerRunnable);
    }

    private long getCurrentInviteCost() {
        return isCoupleTab ? CP_INVITE_COIN_COST : FRIEND_INVITE_COIN_COST;
    }

    private long getCurrentRemoveCost() {
        return isCoupleTab ? CP_REMOVE_COIN_COST : FRIEND_REMOVE_COIN_COST;
    }

    private String getFirebaseRelationPath(boolean coupleMode) {
        return coupleMode ? "cp_relations" : "friend_relations";
    }

    private void bindViews() {
        rootLayout = findViewById(R.id.cpRootLayout);
        btnBack = findViewById(R.id.btnCpBack);
        btnOpenRanking = findViewById(R.id.btnCpOpenRanking);
        tvHeaderTitle = findViewById(R.id.tvCpHeaderTitle);

        tabCouple = findViewById(R.id.tabCouple);
        tabFriends = findViewById(R.id.tabFriends);

        bondCardBox = findViewById(R.id.bondCardBox);
        tvBondDaysLabel = findViewById(R.id.tvBondDaysLabel);
        btnRulesIcon = findViewById(R.id.btnBondRulesIcon);
        btnMoreMenu = findViewById(R.id.btnBondMoreMenu);
        tvHiddenNotice = findViewById(R.id.tvHiddenNotice);
        avatarsBondRow = findViewById(R.id.avatarsBondRow);

        ivLeftAvatar = findViewById(R.id.ivLeftAvatar);
        tvLeftName = findViewById(R.id.tvLeftName);
        ivCenterHeartBadge = findViewById(R.id.ivCenterHeartBadge);
        tvBondLevelStatus = findViewById(R.id.tvBondLevelStatus);
        btnRightInviteSlot = findViewById(R.id.btnRightInviteSlot);
        ivRightAvatarPlus = findViewById(R.id.ivRightAvatarPlus);
        tvRightName = findViewById(R.id.tvRightName);

        loveHousePill = findViewById(R.id.loveHousePill);
        tvLoveHouseTitle = findViewById(R.id.tvLoveHouseTitle);
        tvLoveHouseSub = findViewById(R.id.tvLoveHouseSub);

        btnOpenCpRankingCard = findViewById(R.id.btnOpenCpRankingCard);
        ivRankingBannerThumb = findViewById(R.id.ivRankingBannerThumb);
        tvRankingCardTitle = findViewById(R.id.tvRankingCardTitle);
        tvRankingCountdownMini = findViewById(R.id.tvRankingCountdownMini);
    }

    private void applyPinkPremiumTheme() {
        float d = getResources().getDisplayMetrics().density;

        GradientDrawable pageBg = new GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{
                Color.parseColor("#FFF0F6"),
                Color.parseColor("#FFE0EC"),
                Color.parseColor("#F9CFE2")
            }
        );
        rootLayout.setBackground(pageBg);

        btnBack.setImageDrawable(drawBackArrow(Color.parseColor("#3B0F26")));
        btnOpenRanking.setImageDrawable(drawRankingTrophyIcon());
        btnRulesIcon.setImageDrawable(drawHelpBadgeIcon());
        btnMoreMenu.setImageDrawable(drawThreeDotsIcon(Color.parseColor("#5A223E")));
        ivCenterHeartBadge.setImageDrawable(drawCenterHeart());
        ivRankingBannerThumb.setImageDrawable(drawRankingTrophyIcon());

        GradientDrawable cardBg = new GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            new int[]{
                Color.WHITE,
                Color.parseColor("#FFE5F0"),
                Color.parseColor("#FAD1E4")
            }
        );
        cardBg.setCornerRadius(20f * d);
        cardBg.setStroke((int) (1.5f * d), Color.parseColor("#F48FB1"));
        bondCardBox.setBackground(cardBg);

        GradientDrawable hiddenBg = new GradientDrawable();
        hiddenBg.setColor(Color.parseColor("#33FF4081"));
        hiddenBg.setCornerRadius(12f * d);
        tvHiddenNotice.setBackground(hiddenBg);

        GradientDrawable pillBg = new GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            new int[]{Color.parseColor("#FFF9FB"), Color.parseColor("#FCE4EC")}
        );
        pillBg.setCornerRadius(16f * d);
        pillBg.setStroke((int) (1.2f * d), Color.parseColor("#F06292"));
        loveHousePill.setBackground(pillBg);

        GradientDrawable rankCardBg = new GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            new int[]{
                Color.parseColor("#4A0E38"),
                Color.parseColor("#880E4F"),
                Color.parseColor("#311B92")
            }
        );
        rankCardBg.setCornerRadius(18f * d);
        rankCardBg.setStroke((int) (1.6f * d), Color.parseColor("#FFD700"));
        btnOpenCpRankingCard.setBackground(rankCardBg);

        styleAvatarCircle(ivLeftAvatar, Color.parseColor("#FF4081"));
        styleAvatarCircle(ivRightAvatarPlus, Color.parseColor("#EC407A"));

        updateTabVisuals();
    }

    private void styleAvatarCircle(ImageView iv, int strokeColor) {
        if (iv == null) return;
        float d = getResources().getDisplayMetrics().density;
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(Color.parseColor("#FFF0F6"));
        g.setStroke((int) (2.2f * d), strokeColor);
        iv.setBackground(g);
    }

    private void updateTabVisuals() {
        if (isCoupleTab) {
            tabCouple.setTextColor(Color.parseColor("#C2185B"));
            tabCouple.setTypeface(null, Typeface.BOLD);
            tabFriends.setTextColor(Color.parseColor("#8E6E7E"));
            tabFriends.setTypeface(null, Typeface.NORMAL);
            tvLoveHouseTitle.setText("🏡 Love House  •  Couple Points: 0 ~ 5,000,000");
            tvLoveHouseSub.setText("🔒 1 Coin = 1 Point • Gift to unlock Love House & Castle");
            tvRankingCardTitle.setText("👑 CP RANKING (TOP 1 — 10)");
        } else {
            tabFriends.setTextColor(Color.parseColor("#C2185B"));
            tabFriends.setTypeface(null, Typeface.BOLD);
            tabCouple.setTextColor(Color.parseColor("#8E6E7E"));
            tabCouple.setTypeface(null, Typeface.NORMAL);
            tvLoveHouseTitle.setText("🤝 Friends Perks  •  Top 1–3 VIP, Frame, BG & Bubble");
            tvLoveHouseSub.setText("✨ No Coin Reward • Top 1–3 with gifts get VIP, Frame, Background & Chat Bubble");
            tvRankingCardTitle.setText("🏅 FRIENDS RANKING (TOP 1 — 10)");
        }
    }

    private void loadMyProfile() {
        String name = prefs.getString("USER_NAME", "Me");
        if (name == null || name.trim().isEmpty()) name = "Me";
        tvLeftName.setText(name);

        String photo = prefs.getString("USER_PHOTO", "");
        if (photo.isEmpty()) photo = prefs.getString("PROFILE_PHOTO", "");
        if (photo.isEmpty()) photo = prefs.getString("USER_IMAGE", "");

        if (photo != null && !photo.isEmpty() && !photo.equals("null")) {
            try {
                if (photo.startsWith("http")) {
                    Glide.with(this).load(photo).circleCrop().into(ivLeftAvatar);
                } else {
                    byte[] bytes = Base64.decode(photo, Base64.DEFAULT);
                    Bitmap bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
                    if (bmp != null) {
                        Glide.with(this).load(bmp).circleCrop().into(ivLeftAvatar);
                    }
                }
            } catch (Exception ignored) {}
        }
    }

    private void refreshBondDisplay() {
        String prefix = isCoupleTab ? "CP_BOND_" : "FRIEND_BOND_";
        String partner = prefs.getString(prefix + "PARTNER", "");
        int days = prefs.getInt(prefix + "DAYS", 0);
        int level = prefs.getInt(prefix + "LEVEL", 1);
        long pts = prefs.getLong(prefix + "POINTS", 0L);
        isHidden = prefs.getBoolean(prefix + "HIDDEN", false);

        tvHiddenNotice.setVisibility(isHidden ? View.VISIBLE : View.GONE);
        avatarsBondRow.setAlpha(isHidden ? 0.45f : 1.0f);

        String baseTitle = isCoupleTab ? "Group Couple " : "Friends Bond ";
        if (partner != null && !partner.isEmpty()) {
            tvBondDaysLabel.setText(baseTitle + Math.max(1, days) + " Days" + (isHidden ? " • Hidden" : ""));
            tvRightName.setText(partner);
            ivRightAvatarPlus.setImageResource(R.mipmap.ic_launcher);
            tvBondLevelStatus.setText((isCoupleTab ? "CP Lv." : "Friend Lv.") + level + " • " + formatNumber(pts) + " pts");
        } else {
            tvBondDaysLabel.setText(baseTitle + "0 Days" + (isHidden ? " • Hidden" : ""));
            tvRightName.setText("+ Invite");
            ivRightAvatarPlus.setImageDrawable(drawPlusCircleIcon());
            tvBondLevelStatus.setText((isCoupleTab ? "CP Lv." : "Friend Lv.") + level + " • 0 pts");
        }
    }

    private void loadBondDataFromFirebase(final boolean coupleMode) {
        if (dbRef == null || myId.isEmpty()) return;
        dbRef.child(getFirebaseRelationPath(coupleMode)).child(myId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snap) {
                if (!snap.exists()) return;
                Object p = snap.child("partnerId").getValue();
                Object lvl = snap.child("cpLevel").getValue();
                Object pts = snap.child("intimacy").getValue();
                Boolean hiddenVal = snap.child("hidden").getValue(Boolean.class);

                String partner = p != null ? String.valueOf(p).trim() : "";
                int level = 1;
                long intimacy = 0L;
                try {
                    if (lvl != null) level = Integer.parseInt(String.valueOf(lvl));
                } catch (Exception ignored) {}
                try {
                    if (pts != null) intimacy = Long.parseLong(String.valueOf(pts));
                } catch (Exception ignored) {}

                if (!partner.isEmpty() && !partner.equals("Not Bound Yet")) {
                    String prefix = coupleMode ? "CP_BOND_" : "FRIEND_BOND_";
                    prefs.edit()
                        .putString(prefix + "PARTNER", partner)
                        .putInt(prefix + "DAYS", Math.max(1, prefs.getInt(prefix + "DAYS", 1)))
                        .putInt(prefix + "LEVEL", level)
                        .putLong(prefix + "POINTS", intimacy)
                        .putBoolean(prefix + "HIDDEN", hiddenVal != null && hiddenVal)
                        .apply();
                    if (coupleMode == isCoupleTab) {
                        refreshBondDisplay();
                    }
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void bindEvents() {
        btnBack.setOnClickListener(v -> finish());

        tabCouple.setOnClickListener(v -> {
            isCoupleTab = true;
            updateTabVisuals();
            refreshBondDisplay();
        });

        tabFriends.setOnClickListener(v -> {
            isCoupleTab = false;
            updateTabVisuals();
            refreshBondDisplay();
        });

        View.OnClickListener openInvite = v -> showInviteSearchDialog();
        btnRightInviteSlot.setOnClickListener(openInvite);
        ivRightAvatarPlus.setOnClickListener(openInvite);

        btnRulesIcon.setOnClickListener(v -> showRulesPopupDialog());
        btnMoreMenu.setOnClickListener(this::showThreeDotMenu);

        View.OnClickListener openRanking = v -> showRankingDialog();
        btnOpenRanking.setOnClickListener(openRanking);
        btnOpenCpRankingCard.setOnClickListener(openRanking);
    }

    // ===== + INVITE & WALLET COIN DEDUCTION =====
    private void showInviteSearchDialog() {
        if (myId.isEmpty()) {
            Toast.makeText(this, "Profile ID not found", Toast.LENGTH_SHORT).show();
            return;
        }

        final long inviteCost = getCurrentInviteCost();

        final Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }

        float d = getResources().getDisplayMetrics().density;
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding((int) (20 * d), (int) (18 * d), (int) (20 * d), (int) (18 * d));

        GradientDrawable bg = new GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            new int[]{Color.WHITE, Color.parseColor("#FFE4EE")}
        );
        bg.setCornerRadius(20f * d);
        bg.setStroke((int) (1.6f * d), Color.parseColor("#EC407A"));
        box.setBackground(bg);

        TextView title = new TextView(this);
        title.setText(isCoupleTab ? "💞 Search ID & Invite CP" : "🤝 Search ID & Invite Friend");
        title.setTextColor(Color.parseColor("#880E4F"));
        title.setTextSize(17f);
        title.setTypeface(null, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        box.addView(title);

        TextView sub = new TextView(this);
        sub.setText("Enter User ID • Invite Fee: " + formatNumber(inviteCost) + " Coins");
        sub.setTextColor(Color.parseColor("#5D3A4B"));
        sub.setTextSize(12f);
        sub.setGravity(Gravity.CENTER);
        sub.setPadding(0, (int) (6 * d), 0, (int) (12 * d));
        box.addView(sub);

        final EditText etPartnerId = new EditText(this);
        etPartnerId.setHint("Enter User ID...");
        etPartnerId.setTextColor(Color.parseColor("#2A0D1C"));
        etPartnerId.setHintTextColor(Color.parseColor("#9E7B8B"));
        etPartnerId.setPadding((int) (14 * d), (int) (10 * d), (int) (14 * d), (int) (10 * d));
        GradientDrawable inputBg = new GradientDrawable();
        inputBg.setColor(Color.parseColor("#FFF7FA"));
        inputBg.setCornerRadius(12f * d);
        inputBg.setStroke((int) (1.2f * d), Color.parseColor("#F48FB1"));
        etPartnerId.setBackground(inputBg);
        box.addView(etPartnerId);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        );
        rLp.topMargin = (int) (16 * d);
        row.setLayoutParams(rLp);

        Button btnCancel = new Button(this);
        btnCancel.setText("Cancel");
        btnCancel.setAllCaps(false);
        btnCancel.setTextColor(Color.parseColor("#5D3A4B"));
        GradientDrawable cBg = new GradientDrawable();
        cBg.setColor(Color.parseColor("#F3E5F5"));
        cBg.setCornerRadius(12f * d);
        btnCancel.setBackground(cBg);
        LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(0, (int) (42 * d), 1f);
        cLp.setMarginEnd((int) (8 * d));
        btnCancel.setLayoutParams(cLp);
        btnCancel.setOnClickListener(v -> dialog.dismiss());

        Button btnSend = new Button(this);
        btnSend.setText("Send (-" + formatCompact(inviteCost) + ")");
        btnSend.setAllCaps(false);
        btnSend.setTextColor(Color.WHITE);
        btnSend.setTypeface(null, Typeface.BOLD);
        GradientDrawable sBg = new GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            new int[]{Color.parseColor("#FF4081"), Color.parseColor("#C2185B")}
        );
        sBg.setCornerRadius(12f * d);
        btnSend.setBackground(sBg);
        LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(0, (int) (42 * d), 1f);
        sLp.setMarginStart((int) (8 * d));
        btnSend.setLayoutParams(sLp);

        btnSend.setOnClickListener(v -> {
            String targetId = etPartnerId.getText().toString().trim();
            if (targetId.isEmpty() || targetId.equals(myId)) {
                Toast.makeText(this, "Enter a valid User ID", Toast.LENGTH_SHORT).show();
                return;
            }
            dialog.dismiss();
            deductCoinsFromWallet(inviteCost, "Invite sent (-" + formatNumber(inviteCost) + " Coins)");
            showAcceptInviteDialog(targetId);
        });

        row.addView(btnCancel);
        row.addView(btnSend);
        box.addView(row);

        dialog.setContentView(box);
        dialog.show();
    }

    private void showAcceptInviteDialog(String targetId) {
        final Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }

        float d = getResources().getDisplayMetrics().density;
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding((int) (20 * d), (int) (18 * d), (int) (20 * d), (int) (18 * d));

        GradientDrawable bg = new GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            new int[]{Color.WHITE, Color.parseColor("#FFE4EE")}
        );
        bg.setCornerRadius(20f * d);
        bg.setStroke((int) (1.6f * d), Color.parseColor("#EC407A"));
        box.setBackground(bg);

        TextView title = new TextView(this);
        title.setText("💌 Invitation Sent to " + targetId);
        title.setTextColor(Color.parseColor("#880E4F"));
        title.setTextSize(16f);
        title.setTypeface(null, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        box.addView(title);

        TextView desc = new TextView(this);
        desc.setText("Once " + targetId + " accepts the invitation, the bond becomes active.");
        desc.setTextColor(Color.parseColor("#4A1A33"));
        desc.setTextSize(12.5f);
        desc.setGravity(Gravity.CENTER);
        desc.setPadding(0, (int) (10 * d), 0, (int) (16 * d));
        box.addView(desc);

        Button btnAccept = new Button(this);
        btnAccept.setText("✅ Accept Bond");
        btnAccept.setAllCaps(false);
        btnAccept.setTextColor(Color.WHITE);
        btnAccept.setTypeface(null, Typeface.BOLD);
        GradientDrawable aBg = new GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            new int[]{Color.parseColor("#E91E63"), Color.parseColor("#AD1457")}
        );
        aBg.setCornerRadius(12f * d);
        btnAccept.setBackground(aBg);
        btnAccept.setOnClickListener(v -> {
            String prefix = isCoupleTab ? "CP_BOND_" : "FRIEND_BOND_";
            prefs.edit()
                .putString(prefix + "PARTNER", targetId)
                .putInt(prefix + "DAYS", 1)
                .putInt(prefix + "LEVEL", 1)
                .putLong(prefix + "POINTS", 0L)
                .putBoolean(prefix + "HIDDEN", false)
                .apply();

            if (dbRef != null && !myId.isEmpty()) {
                Map<String, Object> data = new HashMap<>();
                data.put("userId", myId);
                data.put("partnerId", targetId);
                data.put("cpLevel", 1);
                data.put("intimacy", 0);
                data.put("hidden", false);
                data.put("updatedAt", System.currentTimeMillis());
                dbRef.child(getFirebaseRelationPath(isCoupleTab)).child(myId).setValue(data);
            }

            refreshBondDisplay();
            dialog.dismiss();
            Toast.makeText(this, "Bound with " + targetId, Toast.LENGTH_SHORT).show();
        });
        box.addView(btnAccept);

        dialog.setContentView(box);
        dialog.show();
    }

    // ===== THREE DOT MENU: SHOW / HIDE & REMOVE =====
    private void showThreeDotMenu(View anchor) {
        long removeCost = getCurrentRemoveCost();
        PopupMenu popup = new PopupMenu(this, anchor);
        popup.getMenu().add(0, 1, 0, isHidden ? "Show" : "Hide");
        popup.getMenu().add(0, 2, 1, "Remove (" + formatNumber(removeCost) + " Coins)");

        popup.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == 1) {
                toggleHideShow();
                return true;
            } else if (item.getItemId() == 2) {
                confirmRemoveBond(removeCost);
                return true;
            }
            return false;
        });
        popup.show();
    }

    private void toggleHideShow() {
        String prefix = isCoupleTab ? "CP_BOND_" : "FRIEND_BOND_";
        isHidden = !isHidden;
        prefs.edit().putBoolean(prefix + "HIDDEN", isHidden).apply();

        if (dbRef != null && !myId.isEmpty()) {
            dbRef.child(getFirebaseRelationPath(isCoupleTab)).child(myId).child("hidden").setValue(isHidden);
        }

        refreshBondDisplay();
        Toast.makeText(this, isHidden ? "Hidden" : "Shown", Toast.LENGTH_SHORT).show();
    }

    private void confirmRemoveBond(final long removeCost) {
        final Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }

        float d = getResources().getDisplayMetrics().density;
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding((int) (20 * d), (int) (18 * d), (int) (20 * d), (int) (18 * d));

        GradientDrawable bg = new GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            new int[]{Color.WHITE, Color.parseColor("#FFE4EE")}
        );
        bg.setCornerRadius(20f * d);
        bg.setStroke((int) (1.6f * d), Color.parseColor("#D81B60"));
        box.setBackground(bg);

        TextView title = new TextView(this);
        title.setText(isCoupleTab ? "Remove Couple?" : "Cancel / Remove Friendship?");
        title.setTextColor(Color.parseColor("#880E4F"));
        title.setTextSize(17f);
        title.setTypeface(null, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        box.addView(title);

        TextView msg = new TextView(this);
        msg.setText(
            "Removing will deduct " + formatNumber(removeCost) + " coins from your wallet.\n" +
            "Items are not refunded and points reset to 0."
        );
        msg.setTextColor(Color.parseColor("#4A1A33"));
        msg.setTextSize(12.5f);
        msg.setGravity(Gravity.CENTER);
        msg.setPadding(0, (int) (10 * d), 0, (int) (16 * d));
        box.addView(msg);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);

        Button btnCancel = new Button(this);
        btnCancel.setText("Cancel");
        btnCancel.setAllCaps(false);
        btnCancel.setTextColor(Color.parseColor("#5D3A4B"));
        GradientDrawable cBg = new GradientDrawable();
        cBg.setColor(Color.parseColor("#F3E5F5"));
        cBg.setCornerRadius(12f * d);
        btnCancel.setBackground(cBg);
        LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(0, (int) (42 * d), 1f);
        cLp.setMarginEnd((int) (8 * d));
        btnCancel.setLayoutParams(cLp);
        btnCancel.setOnClickListener(v -> dialog.dismiss());

        Button btnRemove = new Button(this);
        btnRemove.setText("Remove (-" + formatCompact(removeCost) + ")");
        btnRemove.setAllCaps(false);
        btnRemove.setTextColor(Color.WHITE);
        btnRemove.setTypeface(null, Typeface.BOLD);
        GradientDrawable rBg = new GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            new int[]{Color.parseColor("#D81B60"), Color.parseColor("#880E4F")}
        );
        rBg.setCornerRadius(12f * d);
        btnRemove.setBackground(rBg);
        LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(0, (int) (42 * d), 1f);
        rLp.setMarginStart((int) (8 * d));
        btnRemove.setLayoutParams(rLp);

        btnRemove.setOnClickListener(v -> {
            dialog.dismiss();
            executeRemoveAndDeductCoins(removeCost);
        });

        row.addView(btnCancel);
        row.addView(btnRemove);
        box.addView(row);

        dialog.setContentView(box);
        dialog.show();
    }

    private void executeRemoveAndDeductCoins(final long removeCost) {
        String prefix = isCoupleTab ? "CP_BOND_" : "FRIEND_BOND_";
        prefs.edit()
            .remove(prefix + "PARTNER")
            .putInt(prefix + "DAYS", 0)
            .putInt(prefix + "LEVEL", 1)
            .putLong(prefix + "POINTS", 0L)
            .putBoolean(prefix + "HIDDEN", false)
            .apply();
        refreshBondDisplay();

        if (dbRef != null && !myId.isEmpty()) {
            dbRef.child(getFirebaseRelationPath(isCoupleTab)).child(myId).removeValue();
        }

        deductCoinsFromWallet(removeCost, "Removed • -" + formatNumber(removeCost) + " Coins");
    }

    private void deductCoinsFromWallet(final long amount, final String toastMsg) {
        if (dbRef != null && !myId.isEmpty()) {
            DatabaseReference coinsRef = dbRef.child("wallets").child(myId).child("coins");
            coinsRef.runTransaction(new Transaction.Handler() {
                @NonNull
                @Override
                public Transaction.Result doTransaction(@NonNull MutableData currentData) {
                    Long cur = currentData.getValue(Long.class);
                    long currentCoins = cur != null ? cur : 0L;
                    currentData.setValue(Math.max(0L, currentCoins - amount));
                    return Transaction.success(currentData);
                }

                @Override
                public void onComplete(DatabaseError error, boolean committed, DataSnapshot currentData) {
                    Toast.makeText(CpActivity.this, toastMsg, Toast.LENGTH_SHORT).show();
                }
            });
        } else {
            Toast.makeText(this, toastMsg, Toast.LENGTH_SHORT).show();
        }
    }

    // ===== RULES POPUP =====
    private void showRulesPopupDialog() {
        final Dialog dialog = new Dialog(this, android.R.style.Theme_Translucent_NoTitleBar);
        float d = getResources().getDisplayMetrics().density;

        LinearLayout outer = new LinearLayout(this);
        outer.setOrientation(LinearLayout.VERTICAL);
        outer.setGravity(Gravity.CENTER);
        outer.setBackgroundColor(Color.parseColor("#99000000"));
        outer.setPadding((int) (14 * d), (int) (24 * d), (int) (14 * d), (int) (24 * d));

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding((int) (16 * d), (int) (16 * d), (int) (16 * d), (int) (16 * d));
        GradientDrawable cardBg = new GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{Color.parseColor("#FFF5F8"), Color.parseColor("#FFE0EC")}
        );
        cardBg.setCornerRadius(22f * d);
        cardBg.setStroke((int) (2f * d), Color.parseColor("#FF69B4"));
        card.setBackground(cardBg);
        card.setLayoutParams(new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, (int) (540 * d)
        ));

        TextView title = new TextView(this);
        title.setText(isCoupleTab ? "Couple Rules" : "Friends Rules");
        title.setTextColor(Color.parseColor("#2A0D1C"));
        title.setTextSize(18f);
        title.setTypeface(null, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        card.addView(title);

        TextView body = new TextView(this);
        body.setTextColor(Color.parseColor("#3B1228"));
        body.setTextSize(12.5f);
        body.setLineSpacing(4f, 1.15f);

        if (isCoupleTab) {
            body.setText(
                "1. Sending a CP invitation costs " + formatNumber(CP_INVITE_COIN_COST) + " gold coins.\n\n" +
                "2. Gifting earns intimacy points (1 Gold Coin = 1 Point) to level up.\n\n" +
                "3. Tap ⋮ to Hide or Show your relationship.\n\n" +
                "4. Tap ⋮ to Remove (" + formatNumber(CP_REMOVE_COIN_COST) + " coins deducted; items are not refunded and points reset).\n\n" +
                "5. CP Weekly Coin Rewards (Top 1 — Top 10):\n" +
                "   • Top 1: " + formatNumber(CP_REWARD_TOP_1) + " Coins\n" +
                "   • Top 2: " + formatNumber(CP_REWARD_TOP_2) + " Coins\n" +
                "   • Top 3: " + formatNumber(CP_REWARD_TOP_3) + " Coins\n" +
                "   • Top 4 — Top 10: " + formatNumber(CP_REWARD_4_TO_10_EACH) + " Coins each"
            );
        } else {
            body.setText(
                "1. Sending a Friends invitation costs " + formatNumber(FRIEND_INVITE_COIN_COST) + " gold coins.\n\n" +
                "2. Tap ⋮ to Hide or Show your friend bond.\n\n" +
                "3. Tap ⋮ to Remove/Cancel friendship (" + formatNumber(FRIEND_REMOVE_COIN_COST) + " coins deducted).\n\n" +
                "4. Friends Ranking (Top 1 — Top 10) Perks:\n" +
                "   • No Coin Reward in Friends Ranking.\n" +
                "   • Top 1, Top 2, and Top 3 pairs with gifts receive VIP, Frame, Background, and Chat Bubble perks."
            );
        }

        ScrollView sv = new ScrollView(this);
        LinearLayout.LayoutParams svLp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
        );
        svLp.topMargin = (int) (12 * d);
        sv.setLayoutParams(svLp);
        sv.addView(body);
        card.addView(sv);

        Button closeBtn = new Button(this);
        closeBtn.setText("Close");
        closeBtn.setAllCaps(false);
        closeBtn.setTextColor(Color.WHITE);
        closeBtn.setTypeface(null, Typeface.BOLD);
        GradientDrawable clBg = new GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            new int[]{Color.parseColor("#EC407A"), Color.parseColor("#AD1457")}
        );
        clBg.setCornerRadius(12f * d);
        closeBtn.setBackground(clBg);
        LinearLayout.LayoutParams clLp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, (int) (40 * d)
        );
        clLp.topMargin = (int) (10 * d);
        closeBtn.setLayoutParams(clLp);
        closeBtn.setOnClickListener(v -> dialog.dismiss());
        card.addView(closeBtn);

        outer.addView(card);
        dialog.setContentView(outer);
        dialog.show();
    }

    // ===== RANKING DIALOG (TOP 1 - TOP 10; COINS ONLY FOR CP, PERKS FOR FRIENDS) =====
    private void showRankingDialog() {
        final Dialog dialog = new Dialog(this, android.R.style.Theme_DeviceDefault_NoActionBar_Fullscreen);
        float d = getResources().getDisplayMetrics().density;

        LinearLayout screen = new LinearLayout(this);
        screen.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable screenBg = new GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{
                Color.parseColor("#2A0828"),
                Color.parseColor("#540F3F"),
                Color.parseColor("#190518")
            }
        );
        screen.setBackground(screenBg);

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setPadding((int) (10 * d), (int) (10 * d), (int) (10 * d), (int) (10 * d));
        top.setBackgroundColor(Color.parseColor("#1D061C"));

        ImageView backBtn = new ImageView(this);
        backBtn.setImageDrawable(drawBackArrow(Color.parseColor("#FFD700")));
        backBtn.setLayoutParams(new LinearLayout.LayoutParams((int) (36 * d), (int) (36 * d)));
        backBtn.setOnClickListener(v -> dialog.dismiss());
        top.addView(backBtn);

        TextView hTitle = new TextView(this);
        hTitle.setText(isCoupleTab ? "CP Ranking" : "Friends Ranking");
        hTitle.setTextColor(Color.parseColor("#FFD700"));
        hTitle.setTextSize(18f);
        hTitle.setTypeface(null, Typeface.BOLD);
        hTitle.setGravity(Gravity.CENTER);
        hTitle.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        top.addView(hTitle);

        View spacer = new View(this);
        spacer.setLayoutParams(new LinearLayout.LayoutParams((int) (36 * d), (int) (36 * d)));
        top.addView(spacer);
        screen.addView(top);

        ScrollView scroll = new ScrollView(this);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding((int) (12 * d), (int) (10 * d), (int) (12 * d), (int) (24 * d));

        LinearLayout banner = new LinearLayout(this);
        banner.setOrientation(LinearLayout.VERTICAL);
        banner.setGravity(Gravity.CENTER);
        banner.setPadding((int) (16 * d), (int) (18 * d), (int) (16 * d), (int) (18 * d));
        GradientDrawable banBg = new GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            new int[]{
                Color.parseColor("#880E4F"),
                Color.parseColor("#4A148C"),
                Color.parseColor("#AD1457")
            }
        );
        banBg.setCornerRadius(20f * d);
        banBg.setStroke((int) (2f * d), Color.parseColor("#FFD700"));
        banner.setBackground(banBg);

        ImageView art = new ImageView(this);
        art.setImageDrawable(drawCoupleBannerArt());
        art.setLayoutParams(new LinearLayout.LayoutParams((int) (90 * d), (int) (64 * d)));
        banner.addView(art);

        TextView bTitle = new TextView(this);
        bTitle.setText(isCoupleTab ? "👑 CP RANKING" : "🏅 FRIENDS RANKING");
        bTitle.setTextColor(Color.parseColor("#FFD700"));
        bTitle.setTextSize(20f);
        bTitle.setTypeface(null, Typeface.BOLD);
        bTitle.setGravity(Gravity.CENTER);
        bTitle.setPadding(0, (int) (6 * d), 0, (int) (4 * d));
        banner.addView(bTitle);

        liveGlobalTimerView = new TextView(this);
        liveGlobalTimerView.setText(formatGlobalWeeklyCountdown());
        liveGlobalTimerView.setTextColor(Color.WHITE);
        liveGlobalTimerView.setTextSize(14f);
        liveGlobalTimerView.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        liveGlobalTimerView.setGravity(Gravity.CENTER);
        GradientDrawable tPill = new GradientDrawable();
        tPill.setColor(Color.parseColor("#66000000"));
        tPill.setCornerRadius(12f * d);
        tPill.setStroke((int) (1f * d), Color.parseColor("#FF80AB"));
        liveGlobalTimerView.setBackground(tPill);
        liveGlobalTimerView.setPadding((int) (14 * d), (int) (5 * d), (int) (14 * d), (int) (5 * d));
        banner.addView(liveGlobalTimerView);
        content.addView(banner);

        LinearLayout subTabs = new LinearLayout(this);
        subTabs.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams stLp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, (int) (40 * d)
        );
        stLp.topMargin = (int) (12 * d);
        stLp.bottomMargin = (int) (12 * d);
        subTabs.setLayoutParams(stLp);

        final TextView btnTabRank = new TextView(this);
        btnTabRank.setText("Ranking (1–10)");
        btnTabRank.setGravity(Gravity.CENTER);
        btnTabRank.setTextSize(13f);
        btnTabRank.setTypeface(null, Typeface.BOLD);
        LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f);
        rLp.setMarginEnd((int) (6 * d));
        btnTabRank.setLayoutParams(rLp);

        final TextView btnTabPerks = new TextView(this);
        btnTabPerks.setText(isCoupleTab ? "Weekly Reward" : "Top 1–3 Perks");
        btnTabPerks.setGravity(Gravity.CENTER);
        btnTabPerks.setTextSize(13f);
        btnTabPerks.setTypeface(null, Typeface.BOLD);
        LinearLayout.LayoutParams rwLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f);
        rwLp.setMarginStart((int) (6 * d));
        btnTabPerks.setLayoutParams(rwLp);

        subTabs.addView(btnTabRank);
        subTabs.addView(btnTabPerks);
        content.addView(subTabs);

        final LinearLayout bodyContainer = new LinearLayout(this);
        bodyContainer.setOrientation(LinearLayout.VERTICAL);
        content.addView(bodyContainer);

        Runnable renderRanking = () -> {
            styleRankSubTab(btnTabRank, true, d);
            styleRankSubTab(btnTabPerks, false, d);
            renderTop1To10List(bodyContainer, d);
        };

        Runnable renderPerksOrRewards = () -> {
            styleRankSubTab(btnTabRank, false, d);
            styleRankSubTab(btnTabPerks, true, d);
            if (isCoupleTab) {
                renderCpRewardsList(bodyContainer, d);
            } else {
                renderFriendsTop3Perks(bodyContainer, d);
            }
        };

        btnTabRank.setOnClickListener(v -> renderRanking.run());
        btnTabPerks.setOnClickListener(v -> renderPerksOrRewards.run());

        renderRanking.run();

        scroll.addView(content);
        screen.addView(scroll);

        dialog.setContentView(screen);
        dialog.setOnDismissListener(dInterface -> liveGlobalTimerView = null);
        dialog.show();
    }

    private void styleRankSubTab(TextView tv, boolean active, float d) {
        GradientDrawable gd = new GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            active
                ? new int[]{Color.parseColor("#FF4081"), Color.parseColor("#9C27B0")}
                : new int[]{Color.parseColor("#380D3A"), Color.parseColor("#24082C")}
        );
        gd.setCornerRadius(12f * d);
        gd.setStroke((int) (1.2f * d), active ? Color.parseColor("#FFD700") : Color.parseColor("#6A1B4D"));
        tv.setBackground(gd);
        tv.setTextColor(active ? Color.WHITE : Color.parseColor("#F8BBD0"));
    }

    private void renderTop1To10List(LinearLayout container, float d) {
        container.removeAllViews();
        List<TopTenPair> items = buildTop10Pairs();

        TextView top3Hdr = new TextView(this);
        top3Hdr.setText(isCoupleTab ? "👑 TOP 1 • TOP 2 • TOP 3" : "👑 TOP 1 • TOP 2 • TOP 3 (VIP, Frame, BG & Bubble)");
        top3Hdr.setTextColor(Color.parseColor("#FFD700"));
        top3Hdr.setTextSize(13.5f);
        top3Hdr.setTypeface(null, Typeface.BOLD);
        top3Hdr.setGravity(Gravity.CENTER);
        top3Hdr.setPadding(0, 0, 0, (int) (8 * d));
        container.addView(top3Hdr);

        for (int i = 0; i < items.size(); i++) {
            TopTenPair p = items.get(i);
            boolean isTop3 = p.rank <= 3;

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(
                (int) (12 * d),
                (int) ((isTop3 ? 13 : 10) * d),
                (int) (12 * d),
                (int) ((isTop3 ? 13 : 10) * d)
            );

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            );
            lp.bottomMargin = (int) (7 * d);
            row.setLayoutParams(lp);

            int[] cols;
            int stroke;
            if (p.rank == 1) {
                cols = new int[]{Color.parseColor("#880E4F"), Color.parseColor("#4A148C")};
                stroke = Color.parseColor("#FFD700");
            } else if (p.rank == 2) {
                cols = new int[]{Color.parseColor("#6A1B4D"), Color.parseColor("#380D3A")};
                stroke = Color.parseColor("#E0E0E0");
            } else if (p.rank == 3) {
                cols = new int[]{Color.parseColor("#561142"), Color.parseColor("#2B092E")};
                stroke = Color.parseColor("#FF80AB");
            } else {
                cols = new int[]{Color.parseColor("#3B0C38"), Color.parseColor("#240726")};
                stroke = Color.parseColor("#66FF80AB");
            }

            GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, cols);
            bg.setCornerRadius(14f * d);
            bg.setStroke((int) ((isTop3 ? 1.6f : 1f) * d), stroke);
            row.setBackground(bg);

            TextView tvRk = new TextView(this);
            tvRk.setText(p.rank == 1 ? "🥇 1" : p.rank == 2 ? "🥈 2" : p.rank == 3 ? "🥉 3" : ("#" + p.rank));
            tvRk.setTextColor(p.rank <= 3 ? Color.parseColor("#FFD700") : Color.parseColor("#F8BBD0"));
            tvRk.setTextSize(isTop3 ? 13f : 12.5f);
            tvRk.setTypeface(null, Typeface.BOLD);
            tvRk.setGravity(Gravity.CENTER);
            tvRk.setLayoutParams(new LinearLayout.LayoutParams((int) (46 * d), ViewGroup.LayoutParams.WRAP_CONTENT));
            row.addView(tvRk);

            ImageView hIv = new ImageView(this);
            hIv.setImageDrawable(drawCenterHeart());
            LinearLayout.LayoutParams hLp = new LinearLayout.LayoutParams((int) (32 * d), (int) (32 * d));
            hLp.setMarginEnd((int) (10 * d));
            hIv.setLayoutParams(hLp);
            row.addView(hIv);

            LinearLayout col = new LinearLayout(this);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            TextView tvNm = new TextView(this);
            tvNm.setText(p.pairNames);
            tvNm.setTextColor(Color.WHITE);
            tvNm.setTextSize(13f);
            tvNm.setTypeface(null, Typeface.BOLD);
            tvNm.setMaxLines(1);
            tvNm.setEllipsize(TextUtils.TruncateAt.END);
            col.addView(tvNm);

            TextView tvLv = new TextView(this);
            if (!isCoupleTab && isTop3) {
                tvLv.setText("✨ VIP • Frame • BG • Chat Bubble");
            } else {
                tvLv.setText((isCoupleTab ? "💞 " : "🤝 ") + p.levelLabel);
            }
            tvLv.setTextColor(Color.parseColor("#FF80AB"));
            tvLv.setTextSize(10.5f);
            col.addView(tvLv);

            row.addView(col);

            TextView tvPt = new TextView(this);
            tvPt.setText("♥ " + formatNumber(p.points));
            tvPt.setTextColor(Color.parseColor("#FFD700"));
            tvPt.setTextSize(12f);
            tvPt.setTypeface(null, Typeface.BOLD);
            row.addView(tvPt);

            container.addView(row);

            if (p.rank == 3) {
                TextView serialHdr = new TextView(this);
                serialHdr.setText("✨ Serial Ranking (#4 — #10)");
                serialHdr.setTextColor(Color.parseColor("#FCE4EC"));
                serialHdr.setTextSize(13f);
                serialHdr.setTypeface(null, Typeface.BOLD);
                serialHdr.setPadding(0, (int) (8 * d), 0, (int) (8 * d));
                container.addView(serialHdr);
            }
        }
    }

    private void renderCpRewardsList(LinearLayout container, float d) {
        container.removeAllViews();

        String[][] rows = new String[][]{
            {"👑 Top 1", formatNumber(CP_REWARD_TOP_1) + " Coins"},
            {"🥈 Top 2", formatNumber(CP_REWARD_TOP_2) + " Coins"},
            {"🥉 Top 3", formatNumber(CP_REWARD_TOP_3) + " Coins"},
            {"🏅 Rank #4 — #10", formatNumber(CP_REWARD_4_TO_10_EACH) + " Coins each"}
        };

        for (String[] r : rows) {
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.HORIZONTAL);
            card.setGravity(Gravity.CENTER_VERTICAL);
            card.setPadding((int) (14 * d), (int) (13 * d), (int) (14 * d), (int) (13 * d));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            );
            lp.bottomMargin = (int) (8 * d);
            card.setLayoutParams(lp);

            GradientDrawable bg = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{Color.parseColor("#5C1149"), Color.parseColor("#310930")}
            );
            bg.setCornerRadius(14f * d);
            bg.setStroke((int) (1.3f * d), Color.parseColor("#FFD700"));
            card.setBackground(bg);

            TextView left = new TextView(this);
            left.setText(r[0]);
            left.setTextColor(Color.WHITE);
            left.setTextSize(14f);
            left.setTypeface(null, Typeface.BOLD);
            left.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            card.addView(left);

            TextView right = new TextView(this);
            right.setText("🪙 " + r[1]);
            right.setTextColor(Color.parseColor("#FFD700"));
            right.setTextSize(13.5f);
            right.setTypeface(null, Typeface.BOLD);
            card.addView(right);

            container.addView(card);
        }
    }

    private void renderFriendsTop3Perks(LinearLayout container, float d) {
        container.removeAllViews();

        TextView note = new TextView(this);
        note.setText("🚫 No Coin Reward for Friends Ranking. Top 1, Top 2 & Top 3 pairs with gifts get:");
        note.setTextColor(Color.parseColor("#FFD700"));
        note.setTextSize(12.5f);
        note.setTypeface(null, Typeface.BOLD);
        note.setPadding(0, 0, 0, (int) (10 * d));
        container.addView(note);

        String[][] perks = new String[][]{
            {"👑 Top 1 Friend Pair", "VIP Badge + Golden Frame + Room Background + Chat Bubble"},
            {"🥈 Top 2 Friend Pair", "VIP Badge + Silver Frame + Room Background + Chat Bubble"},
            {"🥉 Top 3 Friend Pair", "VIP Badge + Rose Frame + Room Background + Chat Bubble"}
        };

        for (String[] item : perks) {
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding((int) (14 * d), (int) (12 * d), (int) (14 * d), (int) (12 * d));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            );
            lp.bottomMargin = (int) (8 * d);
            card.setLayoutParams(lp);

            GradientDrawable bg = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{Color.parseColor("#5C1149"), Color.parseColor("#310930")}
            );
            bg.setCornerRadius(14f * d);
            bg.setStroke((int) (1.3f * d), Color.parseColor("#FF80AB"));
            card.setBackground(bg);

            TextView t1 = new TextView(this);
            t1.setText(item[0]);
            t1.setTextColor(Color.parseColor("#FFD700"));
            t1.setTextSize(14f);
            t1.setTypeface(null, Typeface.BOLD);
            card.addView(t1);

            TextView t2 = new TextView(this);
            t2.setText("✨ " + item[1]);
            t2.setTextColor(Color.WHITE);
            t2.setTextSize(12.5f);
            t2.setPadding(0, (int) (4 * d), 0, 0);
            card.addView(t2);

            container.addView(card);
        }
    }

    private List<TopTenPair> buildTop10Pairs() {
        String[][] names = isCoupleTab
            ? new String[][]{
                {"Prince", "Angel"}, {"Ayan", "Diya"}, {"Rafi", "Nila"},
                {"Siam", "Tania"}, {"Arif", "Mahi"}, {"Nabil", "Riya"},
                {"Zayan", "Sadia"}, {"Farhan", "Nusrat"}, {"Tanvir", "Mim"},
                {"Sakib", "Priya"}
            }
            : new String[][]{
                {"Sabbir", "Tanvir"}, {"Ayan", "Rafi"}, {"Nabil", "Siam"},
                {"Farhan", "Zayan"}, {"Sakib", "Tamim"}, {"Rohan", "Adnan"},
                {"Mehedi", "Imran"}, {"Shakil", "Tariq"}, {"Hasan", "Fahim"},
                {"Nayeem", "Sajid"}
            };

        String joiner = isCoupleTab ? " ♥ " : " & ";
        String prefix = isCoupleTab ? "Couple Lv." : "Friend Lv.";

        List<TopTenPair> out = new ArrayList<>(10);
        for (int i = 0; i < 10; i++) {
            int rank = i + 1;
            long pts = (isCoupleTab ? 18_500_000L : 14_200_000L) - (i * 1_450_000L);
            int lv = Math.max(2, 10 - i);
            out.add(new TopTenPair(rank, names[i][0] + joiner + names[i][1], prefix + lv, pts));
        }
        return out;
    }

    private String formatGlobalWeeklyCountdown() {
        Calendar now = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        Calendar target = (Calendar) now.clone();
        target.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY);
        target.set(Calendar.HOUR_OF_DAY, 0);
        target.set(Calendar.MINUTE, 0);
        target.set(Calendar.SECOND, 0);
        target.set(Calendar.MILLISECOND, 0);
        if (!target.after(now)) {
            target.add(Calendar.WEEK_OF_YEAR, 1);
        }
        long diffSec = Math.max(0L, (target.getTimeInMillis() - now.getTimeInMillis()) / 1000L);
        long days = diffSec / 86400L;
        long hours = (diffSec % 86400L) / 3600L;
        long mins = (diffSec % 3600L) / 60L;
        long secs = diffSec % 60L;
        return String.format("%02d : %02d : %02d : %02d", days, hours, mins, secs);
    }

    private void startHeartAnimation() {
        if (ivCenterHeartBadge == null) return;
        PropertyValuesHolder sx = PropertyValuesHolder.ofFloat(View.SCALE_X, 0.94f, 1.12f);
        PropertyValuesHolder sy = PropertyValuesHolder.ofFloat(View.SCALE_Y, 0.94f, 1.12f);
        heartPulseAnim = ObjectAnimator.ofPropertyValuesHolder(ivCenterHeartBadge, sx, sy);
        heartPulseAnim.setDuration(800L);
        heartPulseAnim.setRepeatCount(ValueAnimator.INFINITE);
        heartPulseAnim.setRepeatMode(ValueAnimator.REVERSE);
        heartPulseAnim.start();
    }

    private Drawable drawBackArrow(int color) {
        float d = getResources().getDisplayMetrics().density;
        int sz = Math.round(24 * d);
        Bitmap bmp = Bitmap.createBitmap(sz, sz, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(color);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2.4f * d);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
        Path path = new Path();
        path.moveTo(sz * 0.65f, sz * 0.22f);
        path.lineTo(sz * 0.35f, sz * 0.50f);
        path.lineTo(sz * 0.65f, sz * 0.78f);
        c.drawPath(path, p);
        return new BitmapDrawable(getResources(), bmp);
    }

    private Drawable drawPlusCircleIcon() {
        float d = getResources().getDisplayMetrics().density;
        int sz = Math.round(62 * d);
        Bitmap bmp = Bitmap.createBitmap(sz, sz, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
        bg.setColor(Color.parseColor("#FFE4EE"));
        c.drawCircle(sz / 2f, sz / 2f, sz * 0.45f, bg);

        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(Color.parseColor("#E91E63"));
        p.setStrokeWidth(2.8f * d);
        p.setStrokeCap(Paint.Cap.ROUND);
        c.drawLine(sz * 0.50f, sz * 0.33f, sz * 0.50f, sz * 0.67f, p);
        c.drawLine(sz * 0.33f, sz * 0.50f, sz * 0.67f, sz * 0.50f, p);
        return new BitmapDrawable(getResources(), bmp);
    }

    private Drawable drawCenterHeart() {
        float d = getResources().getDisplayMetrics().density;
        int sz = Math.round(50 * d);
        Bitmap bmp = Bitmap.createBitmap(sz, sz, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);

        Paint aura = new Paint(Paint.ANTI_ALIAS_FLAG);
        aura.setColor(Color.parseColor("#4DFF4081"));
        c.drawCircle(sz / 2f, sz / 2f, sz * 0.46f, aura);

        Paint heart = new Paint(Paint.ANTI_ALIAS_FLAG);
        heart.setColor(Color.parseColor("#FF1744"));
        c.drawCircle(sz * 0.36f, sz * 0.41f, sz * 0.16f, heart);
        c.drawCircle(sz * 0.64f, sz * 0.41f, sz * 0.16f, heart);
        Path tri = new Path();
        tri.moveTo(sz * 0.21f, sz * 0.47f);
        tri.lineTo(sz * 0.50f, sz * 0.80f);
        tri.lineTo(sz * 0.79f, sz * 0.47f);
        tri.close();
        c.drawPath(tri, heart);

        return new BitmapDrawable(getResources(), bmp);
    }

    private Drawable drawHelpBadgeIcon() {
        float d = getResources().getDisplayMetrics().density;
        int sz = Math.round(24 * d);
        Bitmap bmp = Bitmap.createBitmap(sz, sz, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(Color.parseColor("#7A3E5B"));
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2f * d);
        c.drawCircle(sz / 2f, sz / 2f, sz * 0.38f, p);

        Paint q = new Paint(Paint.ANTI_ALIAS_FLAG);
        q.setColor(Color.parseColor("#7A3E5B"));
        q.setTextSize(sz * 0.46f);
        q.setTypeface(Typeface.DEFAULT_BOLD);
        q.setTextAlign(Paint.Align.CENTER);
        c.drawText("?", sz / 2f, sz * 0.66f, q);
        return new BitmapDrawable(getResources(), bmp);
    }

    private Drawable drawThreeDotsIcon(int color) {
        float d = getResources().getDisplayMetrics().density;
        int sz = Math.round(24 * d);
        Bitmap bmp = Bitmap.createBitmap(sz, sz, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(color);
        float r = Math.max(2f, 2.2f * d);
        c.drawCircle(sz / 2f, sz * 0.25f, r, p);
        c.drawCircle(sz / 2f, sz * 0.50f, r, p);
        c.drawCircle(sz / 2f, sz * 0.75f, r, p);
        return new BitmapDrawable(getResources(), bmp);
    }

    private Drawable drawRankingTrophyIcon() {
        float d = getResources().getDisplayMetrics().density;
        int sz = Math.round(28 * d);
        Bitmap bmp = Bitmap.createBitmap(sz, sz, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(Color.parseColor("#FFB300"));
        c.drawRoundRect(new RectF(sz * 0.25f, sz * 0.18f, sz * 0.75f, sz * 0.55f), sz * 0.12f, sz * 0.12f, p);
        c.drawRect(new RectF(sz * 0.44f, sz * 0.55f, sz * 0.56f, sz * 0.74f), p);
        c.drawRect(new RectF(sz * 0.26f, sz * 0.74f, sz * 0.74f, sz * 0.85f), p);
        return new BitmapDrawable(getResources(), bmp);
    }

    private Drawable drawCoupleBannerArt() {
        float d = getResources().getDisplayMetrics().density;
        int w = Math.round(90 * d);
        int h = Math.round(64 * d);
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);

        Paint leftP = new Paint(Paint.ANTI_ALIAS_FLAG);
        leftP.setColor(Color.parseColor("#FF80AB"));
        c.drawCircle(w * 0.34f, h * 0.54f, h * 0.28f, leftP);

        Paint rightP = new Paint(Paint.ANTI_ALIAS_FLAG);
        rightP.setColor(Color.parseColor("#FFD700"));
        c.drawCircle(w * 0.66f, h * 0.54f, h * 0.28f, rightP);

        Paint crown = new Paint(Paint.ANTI_ALIAS_FLAG);
        crown.setColor(Color.parseColor("#FFF59D"));
        Path path = new Path();
        path.moveTo(w * 0.32f, h * 0.24f);
        path.lineTo(w * 0.40f, h * 0.08f);
        path.lineTo(w * 0.50f, h * 0.18f);
        path.lineTo(w * 0.60f, h * 0.08f);
        path.lineTo(w * 0.68f, h * 0.24f);
        path.close();
        c.drawPath(path, crown);

        return new BitmapDrawable(getResources(), bmp);
    }

    private String formatNumber(long n) {
        return String.format("%,d", n);
    }

    private String formatCompact(long n) {
        if (n >= 1_000_000L) {
            return (n / 1_000_000L) + "M";
        }
        if (n >= 1_000L) {
            return (n / 1_000L) + "K";
        }
        return String.valueOf(n);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        timerHandler.removeCallbacks(globalTimerRunnable);
        if (heartPulseAnim != null) {
            heartPulseAnim.cancel();
        }
    }
}
