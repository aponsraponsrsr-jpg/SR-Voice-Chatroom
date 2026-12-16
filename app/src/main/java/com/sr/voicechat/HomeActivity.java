package com.sr.voicechat;

import android.app.Dialog;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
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
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Base64;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Button;
import android.widget.EditText;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;
import com.bumptech.glide.Glide;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONObject;

public class HomeActivity extends AppCompatActivity {
    private ImageView btnSearchRoom, btnCreateRoomTop;
    private Button btnHomeTab, btnMomentTab, btnInboxTab, btnMeTab;
    private GridView roomGridView;
    private ArrayList<RoomModel> roomModelList;
    private RoomGridAdapter roomGridAdapter;
    private DatabaseReference activeRoomsRef, roomsRef;
    private SharedPreferences prefs;
    private SwipeRefreshLayout swipeRefresh = null;
    private ValueEventListener activeRoomsListener = null;
    private boolean isRefreshingManual = false;
    private Set<String> syncingIds = new HashSet<>();

    // Matte Black Premium Palette
    private static final int MATTE_BG_DARK = Color.parseColor("#0A0A0C");
    private static final int MATTE_SURFACE = Color.parseColor("#141418");
    private static final int MATTE_ELEVATED = Color.parseColor("#1D1D23");
    private static final int MATTE_CARD_ALT = Color.parseColor("#23232A");
    private static final int GOLD_ACCENT = Color.parseColor("#F5C84C");
    private static final int GOLD_SOFT = Color.parseColor("#E5B94C");
    private static final int TEXT_MUTED = Color.parseColor("#9E9EA8");

    // Slim Banner Carousel
    private TextView bannerTitleView, bannerSubtitleView;
    private View slimBannerBgLayout;
    private final Handler bannerHandler = new Handler(Looper.getMainLooper());
    private int bannerIndex = 0;
    private final String[][] bannerSlides = new String[][]{
        {"👑 SR Voice Chatroom • Matte Black VIP Gala", "Tap to view Top Rank & Weekly Leaderboard"},
        {"💞 CP Space & Partner Binding", "Pair up, build intimacy & unlock exclusive CP badges"},
        {"🏰 Family Hall & Clan Ranking", "Join or create a Family & compete weekly"}
    };
    private final Runnable bannerRunnable = new Runnable() {
        @Override
        public void run() {
            bannerIndex = (bannerIndex + 1) % bannerSlides.length;
            applyBannerSlide(bannerIndex);
            bannerHandler.postDelayed(this, 4000L);
        }
    };

    // ===== GLOBAL + MOJBUT - Retry + Cache =====
    private Handler retryHandler = new Handler(Looper.getMainLooper());
    private int retryCount = 0;
    private boolean isRetrying = false;
    private static final String CACHE_KEY = "CACHED_ROOMS_JSON";

    private ImageView dialogCreatePhoto = null;
    private String pickedCreatePhotoBase64 = null;
    private ActivityResultLauncher<String> pickCreatePhoto = registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
        if (uri != null) {
            try {
                InputStream is = getContentResolver().openInputStream(uri);
                Bitmap bmp = BitmapFactory.decodeStream(is);
                if (is != null) is.close();
                if (bmp != null) {
                    ByteArrayOutputStream baos = new ByteArrayOutputStream();
                    Bitmap scaled = Bitmap.createScaledBitmap(bmp, 400, 400, true);
                    scaled.compress(Bitmap.CompressFormat.JPEG, 70, baos);
                    pickedCreatePhotoBase64 = Base64.encodeToString(baos.toByteArray(), Base64.DEFAULT);
                }
            } catch (Exception e) {
                pickedCreatePhotoBase64 = null;
            }
            if (dialogCreatePhoto != null) {
                try {
                    Glide.with(this).load(uri).circleCrop().into(dialogCreatePhoto);
                } catch (Exception ignored) {}
            }
        }
    });

    private BroadcastReceiver profileReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            doManualRefresh();
        }
    };

    private String getMyId() {
        if (prefs == null) return "";
        String id = prefs.getString("MY_9_DIGIT_ID", "");
        if (id == null || id.isEmpty()) id = prefs.getString("PROFILE_ID", "");
        if (id == null) id = "";
        return id.trim();
    }

    private String extractRoomPhoto(DataSnapshot snap) {
        if (snap == null || !snap.exists()) return "";
        String[] keys = {"photo", "photoUrl", "roomPhoto", "roomOwnerImage", "cover", "coverUrl", "avatar"};
        for (String key : keys) {
            String val = snap.child(key).getValue(String.class);
            if (val != null && !val.trim().isEmpty() && !"null".equalsIgnoreCase(val.trim())) {
                return val.trim();
            }
        }
        return "";
    }

    private void openVoiceRoomPermanent(String ownerId) {
        if (ownerId == null || ownerId.isEmpty()) return;
        try {
            Intent intent = new Intent(HomeActivity.this, VoiceRoomActivity.class);
            intent.putExtra("ROOM_ID", ownerId);
            intent.putExtra("ROOM_OWNER_ID", ownerId);
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, "Unable to open room right now", Toast.LENGTH_SHORT).show();
        }
    }

    private Drawable createCustomIconDrawable(String kind, int tintColor) {
        float d = getResources().getDisplayMetrics().density;
        int size = Math.max(24, Math.round(22 * d));
        Bitmap bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(tintColor);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(2f, 2.2f * d));
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);

        float w = size;
        float h = size;

        switch (kind) {
            case "search": {
                c.drawCircle(w * 0.44f, h * 0.44f, w * 0.25f, p);
                c.drawLine(w * 0.63f, h * 0.63f, w * 0.84f, h * 0.84f, p);
                break;
            }
            case "add": {
                c.drawRoundRect(new RectF(w * 0.14f, h * 0.14f, w * 0.86f, h * 0.86f), w * 0.24f, h * 0.24f, p);
                c.drawLine(w * 0.50f, h * 0.31f, w * 0.50f, h * 0.69f, p);
                c.drawLine(w * 0.31f, h * 0.50f, w * 0.69f, h * 0.50f, p);
                break;
            }
            case "home": {
                Path roof = new Path();
                roof.moveTo(w * 0.16f, h * 0.48f);
                roof.lineTo(w * 0.50f, h * 0.18f);
                roof.lineTo(w * 0.84f, h * 0.48f);
                c.drawPath(roof, p);
                c.drawRect(new RectF(w * 0.25f, h * 0.47f, w * 0.75f, h * 0.83f), p);
                break;
            }
            case "moment": {
                c.drawCircle(w * 0.50f, h * 0.50f, w * 0.22f, p);
                c.drawLine(w * 0.50f, h * 0.10f, w * 0.50f, h * 0.20f, p);
                c.drawLine(w * 0.50f, h * 0.80f, w * 0.50f, h * 0.90f, p);
                c.drawLine(w * 0.10f, h * 0.50f, h * 0.20f, h * 0.50f, p);
                c.drawLine(w * 0.80f, h * 0.50f, h * 0.90f, h * 0.50f, p);
                break;
            }
            case "inbox": {
                c.drawRoundRect(new RectF(w * 0.14f, h * 0.22f, w * 0.86f, h * 0.78f), w * 0.14f, h * 0.14f, p);
                Path flap = new Path();
                flap.moveTo(w * 0.17f, h * 0.26f);
                flap.lineTo(w * 0.50f, h * 0.54f);
                flap.lineTo(w * 0.83f, h * 0.26f);
                c.drawPath(flap, p);
                break;
            }
            case "me": {
                c.drawCircle(w * 0.50f, h * 0.34f, w * 0.18f, p);
                Path body = new Path();
                body.moveTo(w * 0.20f, h * 0.83f);
                body.quadTo(w * 0.50f, h * 0.56f, w * 0.80f, h * 0.83f);
                c.drawPath(body, p);
                break;
            }
            case "cp": {
                Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
                fill.setColor(tintColor);
                c.drawCircle(w * 0.36f, h * 0.44f, w * 0.16f, fill);
                c.drawCircle(w * 0.64f, h * 0.44f, w * 0.16f, fill);
                Path tri = new Path();
                tri.moveTo(w * 0.21f, h * 0.50f);
                tri.lineTo(w * 0.50f, h * 0.84f);
                tri.lineTo(w * 0.79f, h * 0.50f);
                tri.close();
                c.drawPath(tri, fill);
                break;
            }
            case "rank": {
                Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
                fill.setColor(tintColor);
                c.drawRoundRect(new RectF(w * 0.26f, h * 0.20f, w * 0.74f, h * 0.56f), w * 0.12f, h * 0.12f, fill);
                c.drawRect(new RectF(w * 0.44f, h * 0.56f, w * 0.56f, h * 0.74f), fill);
                c.drawRoundRect(new RectF(w * 0.24f, h * 0.74f, w * 0.76f, h * 0.86f), w * 0.06f, h * 0.06f, fill);
                break;
            }
            case "family": {
                Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
                fill.setColor(tintColor);
                c.drawRect(new RectF(w * 0.20f, h * 0.40f, w * 0.80f, h * 0.84f), fill);
                Path crown = new Path();
                crown.moveTo(w * 0.20f, h * 0.40f);
                crown.lineTo(w * 0.28f, h * 0.20f);
                crown.lineTo(w * 0.50f, h * 0.33f);
                crown.lineTo(w * 0.72f, h * 0.20f);
                crown.lineTo(w * 0.80f, h * 0.40f);
                crown.close();
                c.drawPath(crown, fill);
                break;
            }
        }
        return new BitmapDrawable(getResources(), bmp);
    }

    private void applyTopBarIcons() {
        try {
            float d = getResources().getDisplayMetrics().density;
            if (btnSearchRoom != null) {
                btnSearchRoom.setImageDrawable(createCustomIconDrawable("search", GOLD_ACCENT));
                btnSearchRoom.setColorFilter(null);
                GradientDrawable pill = new GradientDrawable();
                pill.setColor(MATTE_ELEVATED);
                pill.setCornerRadius(12f * d);
                pill.setStroke((int) (1f * d), Color.parseColor("#383842"));
                btnSearchRoom.setBackground(pill);
            }
            if (btnCreateRoomTop != null) {
                btnCreateRoomTop.setImageDrawable(createCustomIconDrawable("add", GOLD_ACCENT));
                btnCreateRoomTop.setColorFilter(null);
                GradientDrawable pill = new GradientDrawable();
                pill.setColor(MATTE_CARD_ALT);
                pill.setCornerRadius(12f * d);
                pill.setStroke((int) (1.2f * d), GOLD_SOFT);
                btnCreateRoomTop.setBackground(pill);
            }
        } catch (Exception ignored) {}
    }

    private void applyPremiumTopAndBottomStyling() {
        try {
            float d = getResources().getDisplayMetrics().density;
            LinearLayout topBar = findViewById(R.id.topBarLayout);
            if (topBar != null) {
                GradientDrawable topBg = new GradientDrawable(
                    GradientDrawable.Orientation.LEFT_RIGHT,
                    new int[]{MATTE_BG_DARK, MATTE_SURFACE, MATTE_BG_DARK}
                );
                topBar.setBackground(topBg);
            }
            applyTopBarIcons();

            LinearLayout bottomBar = findViewById(R.id.bottomNavLayout);
            if (bottomBar != null) {
                GradientDrawable botBg = new GradientDrawable(
                    GradientDrawable.Orientation.LEFT_RIGHT,
                    new int[]{MATTE_BG_DARK, MATTE_SURFACE, MATTE_BG_DARK}
                );
                botBg.setStroke((int) (1f * d), Color.parseColor("#2E2E38"));
                bottomBar.setBackground(botBg);
            }
            highlightTab(btnHomeTab);
        } catch (Exception ignored) {}
    }

    private void styleShortcutCard(LinearLayout card, String iconKind, String label, int[] gradColors, int strokeColor) {
        if (card == null) return;
        float d = getResources().getDisplayMetrics().density;
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, gradColors);
        bg.setCornerRadius(14f * d);
        bg.setStroke((int) (1.2f * d), strokeColor);
        card.setBackground(bg);
        card.removeAllViews();
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER);
        card.setPadding((int) (8 * d), (int) (6 * d), (int) (8 * d), (int) (6 * d));

        ImageView iv = new ImageView(this);
        int iconPx = (int) (20 * d);
        LinearLayout.LayoutParams ivLp = new LinearLayout.LayoutParams(iconPx, iconPx);
        ivLp.setMarginEnd((int) (6 * d));
        iv.setLayoutParams(ivLp);
        iv.setImageDrawable(createCustomIconDrawable(iconKind, GOLD_ACCENT));
        card.addView(iv);

        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextColor(Color.parseColor("#FFF8E1"));
        tv.setTextSize(13f);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setMaxLines(1);
        card.addView(tv);
    }

    private void setupBannerAndShortcuts() {
        float d = getResources().getDisplayMetrics().density;
        bannerTitleView = findViewById(R.id.bannerTitle);
        bannerSubtitleView = findViewById(R.id.bannerSubtitle);
        slimBannerBgLayout = findViewById(R.id.slimBannerBg);
        CardView cardBanner = findViewById(R.id.cardSlimBanner);

        if (cardBanner != null) {
            cardBanner.setCardBackgroundColor(MATTE_SURFACE);
            cardBanner.setRadius(14f * d);
        }

        applyBannerSlide(0);

        if (cardBanner != null) {
            cardBanner.setOnClickListener(v -> {
                if (bannerIndex == 1) {
                    startActivity(new Intent(HomeActivity.this, CpActivity.class));
                } else if (bannerIndex == 2) {
                    startActivity(new Intent(HomeActivity.this, FamilyActivity.class));
                } else {
                    startActivity(new Intent(HomeActivity.this, RankActivity.class));
                }
            });
        }

        LinearLayout cpCard = findViewById(R.id.cardCpShortcut);
        LinearLayout rankCard = findViewById(R.id.cardRankShortcut);
        LinearLayout familyCard = findViewById(R.id.cardFamilyShortcut);

        styleShortcutCard(
            cpCard, "cp", "CP",
            new int[]{MATTE_ELEVATED, MATTE_CARD_ALT},
            GOLD_SOFT
        );
        if (cpCard != null) {
            cpCard.setOnClickListener(v -> startActivity(new Intent(HomeActivity.this, CpActivity.class)));
        }

        styleShortcutCard(
            rankCard, "rank", "Rank",
            new int[]{MATTE_CARD_ALT, MATTE_ELEVATED},
            GOLD_ACCENT
        );
        if (rankCard != null) {
            rankCard.setOnClickListener(v -> startActivity(new Intent(HomeActivity.this, RankActivity.class)));
        }

        styleShortcutCard(
            familyCard, "family", "Family",
            new int[]{MATTE_ELEVATED, MATTE_CARD_ALT},
            GOLD_SOFT
        );
        if (familyCard != null) {
            familyCard.setOnClickListener(v -> startActivity(new Intent(HomeActivity.this, FamilyActivity.class)));
        }
    }

    private void applyBannerSlide(int idx) {
        if (bannerTitleView != null) bannerTitleView.setText(bannerSlides[idx][0]);
        if (bannerSubtitleView != null) bannerSubtitleView.setText(bannerSlides[idx][1]);
        if (slimBannerBgLayout != null) {
            float d = getResources().getDisplayMetrics().density;
            int[][] palettes = new int[][]{
                new int[]{MATTE_SURFACE, MATTE_CARD_ALT},
                new int[]{MATTE_ELEVATED, Color.parseColor("#2B2218")},
                new int[]{MATTE_CARD_ALT, MATTE_SURFACE}
            };
            GradientDrawable gd = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, palettes[idx % palettes.length]);
            gd.setCornerRadius(14f * d);
            gd.setStroke((int) (1.2f * d), GOLD_SOFT);
            slimBannerBgLayout.setBackground(gd);
        }
    }

    private void showExitConfirmPopup() {
        try {
            final Dialog dialog = new Dialog(this);
            dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
            if (dialog.getWindow() != null) {
                dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            }
            dialog.setCancelable(true);

            float d = getResources().getDisplayMetrics().density;
            LinearLayout box = new LinearLayout(this);
            box.setOrientation(LinearLayout.VERTICAL);
            box.setPadding((int)(22 * d), (int)(20 * d), (int)(22 * d), (int)(18 * d));
            GradientDrawable boxBg = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{MATTE_ELEVATED, MATTE_BG_DARK}
            );
            boxBg.setCornerRadius(20f * d);
            boxBg.setStroke((int)(1.5f * d), GOLD_ACCENT);
            box.setBackground(boxBg);

            TextView tvTitle = new TextView(this);
            tvTitle.setText("Exit");
            tvTitle.setTextColor(GOLD_ACCENT);
            tvTitle.setTextSize(18f);
            tvTitle.setTypeface(null, Typeface.BOLD);
            tvTitle.setGravity(Gravity.CENTER);
            box.addView(tvTitle);

            TextView tvMsg = new TextView(this);
            tvMsg.setText("Do you want to exit SR Voice Chat?");
            tvMsg.setTextColor(Color.parseColor("#F4F4F6"));
            tvMsg.setTextSize(13f);
            tvMsg.setGravity(Gravity.CENTER);
            tvMsg.setPadding(0, (int)(8 * d), 0, (int)(18 * d));
            box.addView(tvMsg);

            LinearLayout btnRow = new LinearLayout(this);
            btnRow.setOrientation(LinearLayout.HORIZONTAL);
            btnRow.setGravity(Gravity.CENTER);

            Button btnCancel = new Button(this);
            btnCancel.setText("Cancel");
            btnCancel.setAllCaps(false);
            btnCancel.setTextColor(Color.WHITE);
            btnCancel.setTextSize(13f);
            btnCancel.setTypeface(null, Typeface.BOLD);
            GradientDrawable cancelBg = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{MATTE_CARD_ALT, MATTE_SURFACE}
            );
            cancelBg.setCornerRadius(14f * d);
            cancelBg.setStroke((int)(1f * d), Color.parseColor("#44444F"));
            btnCancel.setBackground(cancelBg);
            LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(0, (int)(42 * d), 1f);
            cLp.setMarginEnd((int)(8 * d));
            btnCancel.setLayoutParams(cLp);
            btnCancel.setOnClickListener(v -> dialog.dismiss());

            Button btnExit = new Button(this);
            btnExit.setText("Exit");
            btnExit.setAllCaps(false);
            btnExit.setTextColor(Color.WHITE);
            btnExit.setTextSize(13f);
            btnExit.setTypeface(null, Typeface.BOLD);
            GradientDrawable exitBg = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{Color.parseColor("#D84315"), Color.parseColor("#9E1B32")}
            );
            exitBg.setCornerRadius(14f * d);
            exitBg.setStroke((int)(1f * d), GOLD_ACCENT);
            btnExit.setBackground(exitBg);
            LinearLayout.LayoutParams eLp = new LinearLayout.LayoutParams(0, (int)(42 * d), 1f);
            eLp.setMarginStart((int)(8 * d));
            btnExit.setLayoutParams(eLp);
            btnExit.setOnClickListener(v -> {
                dialog.dismiss();
                finishAffinity();
            });

            btnRow.addView(btnCancel);
            btnRow.addView(btnExit);
            box.addView(btnRow);

            dialog.setContentView(box);
            dialog.show();
        } catch (Exception e) {
            new AlertDialog.Builder(this)
                .setTitle("Exit")
                .setMessage("Do you want to exit SR Voice Chat?")
                .setNegativeButton("Cancel", (d, w) -> d.dismiss())
                .setPositiveButton("Exit", (d, w) -> finishAffinity())
                .show();
        }
    }

    private void highlightTab(Button activeBtn) {
        Button[] all = new Button[]{btnHomeTab, btnMomentTab, btnInboxTab, btnMeTab};
        String[] kinds = new String[]{"home", "moment", "inbox", "me"};
        String[] labels = new String[]{"Home", "Moment", "Inbox", "Me"};
        float d = getResources().getDisplayMetrics().density;
        int iconPad = (int) (3 * d);

        for (int i = 0; i < all.length; i++) {
            Button b = all[i];
            if (b == null) continue;
            boolean isActive = (b == activeBtn);
            int color = isActive ? GOLD_ACCENT : TEXT_MUTED;
            b.setText(labels[i]);
            b.setTextColor(color);
            b.setTypeface(null, isActive ? Typeface.BOLD : Typeface.NORMAL);
            b.setCompoundDrawablesWithIntrinsicBounds(null, createCustomIconDrawable(kinds[i], color), null, null);
            b.setCompoundDrawablePadding(iconPad);
            b.setPadding(
                (int) (2 * d),
                (int) (5 * d),
                (int) (2 * d),
                (int) (4 * d)
            );
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences("SR_USER", MODE_PRIVATE);
        try {
            FirebaseDatabase.getInstance().setPersistenceEnabled(true);
        } catch (Exception ignored) {}
        setContentView(R.layout.activity_home);

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                showExitConfirmPopup();
            }
        });

        try {
            activeRoomsRef = FirebaseDatabase.getInstance().getReference("active_rooms");
            roomsRef = FirebaseDatabase.getInstance().getReference("rooms");
            activeRoomsRef.keepSynced(true);
            roomsRef.keepSynced(true);
        } catch (Exception ignored) {}

        btnSearchRoom = findViewById(R.id.btnSearchRoom);
        btnCreateRoomTop = findViewById(R.id.btnCreateRoomTop);
        btnHomeTab = findViewById(R.id.btnHomeTab);
        btnMomentTab = findViewById(R.id.btnMomentTab);
        btnInboxTab = findViewById(R.id.btnInboxTab);
        btnMeTab = findViewById(R.id.btnMeTab);
        roomGridView = findViewById(R.id.roomGridView);

        applyPremiumTopAndBottomStyling();
        setupBannerAndShortcuts();

        roomModelList = new ArrayList<>();
        roomGridAdapter = new RoomGridAdapter(this, roomModelList);
        if (roomGridView != null) {
            roomGridView.setAdapter(roomGridAdapter);
        }

        setupPullToRefresh();

        try {
            IntentFilter filter = new IntentFilter("com.sr.voicechat.PROFILE_UPDATED");
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                registerReceiver(profileReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
            } else {
                registerReceiver(profileReceiver, filter);
            }
        } catch (Exception ignored) {}

        loadRoomsCache();
        loadActiveRooms();

        View.OnClickListener createRoomListener = v -> checkAndCreateRoom();
        if (btnCreateRoomTop != null) btnCreateRoomTop.setOnClickListener(createRoomListener);
        if (btnSearchRoom != null) btnSearchRoom.setOnClickListener(v -> showSearchRoomDialog());

        if (roomGridView != null) {
            roomGridView.setOnItemClickListener((parent, view, position, id) -> {
                if (position >= 0 && position < roomModelList.size()) {
                    RoomModel selectedRoom = roomModelList.get(position);
                    if (selectedRoom != null) {
                        openVoiceRoomPermanent(selectedRoom.getRoomOwnerId());
                    }
                }
            });
        }

        if (btnHomeTab != null) {
            btnHomeTab.setOnClickListener(v -> {
                highlightTab(btnHomeTab);
                doManualRefresh();
                Toast.makeText(this, "Home", Toast.LENGTH_SHORT).show();
            });
        }
        if (btnMomentTab != null) {
            btnMomentTab.setOnClickListener(v -> {
                highlightTab(btnMomentTab);
                Toast.makeText(this, "SR Moments Coming Soon!", Toast.LENGTH_SHORT).show();
            });
        }
        if (btnInboxTab != null) {
            btnInboxTab.setOnClickListener(v -> {
                highlightTab(btnInboxTab);
                try {
                    Intent intent = new Intent(HomeActivity.this, InboxActivity.class);
                    startActivity(intent);
                } catch (Exception e) {
                    Toast.makeText(this, "Inbox - Coming Soon", Toast.LENGTH_SHORT).show();
                }
            });
        }
        if (btnMeTab != null) {
            btnMeTab.setOnClickListener(v -> {
                highlightTab(btnMeTab);
                try {
                    Intent intent = new Intent(HomeActivity.this, MeActivity.class);
                    startActivity(intent);
                } catch (Exception e) {
                    Toast.makeText(this, "Me - Coming Soon", Toast.LENGTH_SHORT).show();
                }
            });
        }
    }

    // ===== CACHE - Fail holeo Room dekhabe =====
    private void saveRoomsCache() {
        try {
            JSONArray arr = new JSONArray();
            for (RoomModel r : roomModelList) {
                if (r == null) continue;
                JSONObject o = new JSONObject();
                o.put("ownerId", r.getRoomOwnerId() != null ? r.getRoomOwnerId() : "");
                o.put("name", r.getRoomName() != null ? r.getRoomName() : "Voice Room");
                o.put("bio", r.getRoomBio() != null ? r.getRoomBio() : "");
                o.put("img", r.getRoomImage() != null ? r.getRoomImage() : "");
                arr.put(o);
            }
            prefs.edit().putString(CACHE_KEY, arr.toString()).putLong("CACHED_ROOMS_TIME", System.currentTimeMillis()).apply();
        } catch (Exception ignored) {}
    }

    private void loadRoomsCache() {
        try {
            String json = prefs.getString(CACHE_KEY, "");
            if (json == null || json.isEmpty()) return;
            JSONArray arr = new JSONArray(json);
            if (arr.length() == 0) return;
            roomModelList.clear();
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                String oid = o.optString("ownerId", "");
                if (!oid.isEmpty()) {
                    RoomModel rm = new RoomModel(oid, o.optString("name", "Voice Room"), o.optString("bio", ""), o.optString("img", ""));
                    roomModelList.add(rm);
                }
            }
            if (roomGridAdapter != null) roomGridAdapter.notifyDataSetChanged();
            for (RoomModel rm : roomModelList) {
                syncMetaToList(rm);
            }
        } catch (Exception ignored) {}
    }

    // ===== RETRY - 1 bar fail hole har manbe na =====
    private void scheduleRetry() {
        if (isRetrying) return;
        isRetrying = true;
        retryCount++;
        long delay = 3000;
        if (retryCount == 2) delay = 6000;
        else if (retryCount >= 3) delay = 10000;
        retryHandler.postDelayed(() -> {
            isRetrying = false;
            if (retryCount > 5) {
                retryCount = 0;
                return;
            }
            activeRoomsListener = null;
            loadActiveRooms();
        }, delay);
    }

    private void setupPullToRefresh() {
        try {
            View content = findViewById(R.id.homeContentContainer);
            if (content == null || content.getParent() == null) return;
            ViewGroup parent = (ViewGroup) content.getParent();
            int idx = parent.indexOfChild(content);
            if (content instanceof SwipeRefreshLayout) {
                swipeRefresh = (SwipeRefreshLayout) content;
                return;
            }
            ViewGroup.LayoutParams oldLp = content.getLayoutParams();
            parent.removeViewAt(idx);

            swipeRefresh = new SwipeRefreshLayout(this);
            swipeRefresh.setLayoutParams(oldLp);
            swipeRefresh.setColorSchemeColors(GOLD_ACCENT, Color.WHITE, GOLD_SOFT);
            swipeRefresh.setProgressBackgroundColorSchemeColor(MATTE_ELEVATED);
            swipeRefresh.addView(content, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            parent.addView(swipeRefresh, idx);
            swipeRefresh.setOnRefreshListener(this::doManualRefresh);
        } catch (Exception ignored) {}
    }

    private void doManualRefresh() {
        if (activeRoomsRef == null) {
            stopRefresh();
            if (roomModelList.isEmpty()) loadRoomsCache();
            return;
        }
        if (swipeRefresh != null && !swipeRefresh.isRefreshing()) swipeRefresh.setRefreshing(true);
        isRefreshingManual = true;
        activeRoomsRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                retryCount = 0;
                applyRoomsSnapshot(snapshot);
                stopRefresh();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                stopRefresh();
                if (roomModelList.isEmpty()) loadRoomsCache();
                Toast.makeText(HomeActivity.this, "Retrying... Check internet / Rules", Toast.LENGTH_SHORT).show();
                scheduleRetry();
            }
        });
        if (roomGridView != null) roomGridView.postDelayed(this::stopRefresh, 3000);
    }

    private void stopRefresh() {
        isRefreshingManual = false;
        if (swipeRefresh != null && swipeRefresh.isRefreshing()) swipeRefresh.setRefreshing(false);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        try {
            bannerHandler.removeCallbacks(bannerRunnable);
        } catch (Exception ignored) {}
        try {
            retryHandler.removeCallbacksAndMessages(null);
        } catch (Exception ignored) {}
        try {
            unregisterReceiver(profileReceiver);
        } catch (Exception ignored) {}
        try {
            if (activeRoomsRef != null && activeRoomsListener != null) activeRoomsRef.removeEventListener(activeRoomsListener);
        } catch (Exception ignored) {}
    }

    @Override
    protected void onPause() {
        super.onPause();
        bannerHandler.removeCallbacks(bannerRunnable);
    }

    @Override
    protected void onResume() {
        super.onResume();
        highlightTab(btnHomeTab);
        bannerHandler.removeCallbacks(bannerRunnable);
        bannerHandler.postDelayed(bannerRunnable, 4000L);
        if (activeRoomsListener == null) loadActiveRooms();
        else doManualRefresh();
    }

    private void checkAndCreateRoom() {
        String myId = getMyId();
        if (myId.isEmpty()) {
            Toast.makeText(this, "Profile পাওয়া যায় নাই, আবার Login করো", Toast.LENGTH_LONG).show();
            try {
                Intent i = new Intent(this, EditProfileActivity.class);
                startActivity(i);
            } catch (Exception ignored) {}
            return;
        }
        if (activeRoomsRef == null || roomsRef == null) {
            showCreateRoomDialog();
            return;
        }
        activeRoomsRef.child(myId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot activeSnap) {
                if (activeSnap.exists()) {
                    openVoiceRoomPermanent(myId);
                    return;
                }
                roomsRef.child("room_" + myId).child("meta").addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot metaSnap) {
                        if (metaSnap.exists()) {
                            Map<String, Object> active = new HashMap<>();
                            String n = metaSnap.child("roomName").getValue(String.class);
                            if (n == null || n.isEmpty()) n = metaSnap.child("title").getValue(String.class);
                            String b = metaSnap.child("roomBio").getValue(String.class);
                            if (b == null || b.isEmpty()) b = metaSnap.child("announcement").getValue(String.class);
                            String p = extractRoomPhoto(metaSnap);
                            active.put("roomOwnerId", myId);
                            active.put("roomId", myId);
                            active.put("ownerId", myId);
                            if (n != null) active.put("roomName", n);
                            if (b != null) {
                                active.put("roomBio", b);
                                active.put("announcement", b);
                            }
                            if (!p.isEmpty()) {
                                active.put("roomPhoto", p);
                                active.put("roomOwnerImage", p);
                                active.put("photo", p);
                                active.put("photoUrl", p);
                            }
                            String th = metaSnap.child("theme").getValue(String.class);
                            String lb = metaSnap.child("roomLabel").getValue(String.class);
                            if (th != null) active.put("theme", th);
                            if (lb != null) active.put("roomLabel", lb);
                            active.put("lastActive", System.currentTimeMillis());
                            active.put("isOnline", true);
                            activeRoomsRef.child(myId).updateChildren(active).addOnCompleteListener(t -> {
                                if (!t.isSuccessful()) {
                                    Toast.makeText(HomeActivity.this, "Room open failed: " + (t.getException() != null ? t.getException().getMessage() : ""), Toast.LENGTH_LONG).show();
                                    return;
                                }
                                openVoiceRoomPermanent(myId);
                            });
                        } else {
                            showCreateRoomDialog();
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError e) {
                        showCreateRoomDialog();
                    }
                });
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                showCreateRoomDialog();
            }
        });
    }

    private void showCreateRoomDialog() {
        pickedCreatePhotoBase64 = null;
        dialogCreatePhoto = null;
        AlertDialog.Builder builder = new AlertDialog.Builder(HomeActivity.this);
        builder.setTitle("🎙️ Create Your Voice Room");
        LinearLayout layout = new LinearLayout(HomeActivity.this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(50, 20, 50, 20);
        layout.setGravity(Gravity.CENTER_HORIZONTAL);

        dialogCreatePhoto = new ImageView(HomeActivity.this);
        LinearLayout.LayoutParams imgLp = new LinearLayout.LayoutParams(220, 220);
        imgLp.gravity = Gravity.CENTER_HORIZONTAL;
        imgLp.bottomMargin = 20;
        dialogCreatePhoto.setLayoutParams(imgLp);
        String myPhotoForCreate = prefs.getString("USER_PHOTO", "");
        if (myPhotoForCreate.isEmpty()) myPhotoForCreate = prefs.getString("PROFILE_PHOTO", "");
        if (myPhotoForCreate.isEmpty()) myPhotoForCreate = prefs.getString("USER_IMAGE", "");
        if (myPhotoForCreate != null && !myPhotoForCreate.isEmpty() && !myPhotoForCreate.equals("null")) {
            try {
                if (myPhotoForCreate.startsWith("http")) Glide.with(this).load(myPhotoForCreate).circleCrop().into(dialogCreatePhoto);
                else {
                    byte[] b = Base64.decode(myPhotoForCreate, Base64.DEFAULT);
                    Glide.with(this).load(b).circleCrop().into(dialogCreatePhoto);
                }
            } catch (Exception e) {
                dialogCreatePhoto.setImageResource(R.mipmap.ic_launcher);
            }
        } else dialogCreatePhoto.setImageResource(R.mipmap.ic_launcher);
        dialogCreatePhoto.setOnClickListener(v -> pickCreatePhoto.launch("image/*"));
        layout.addView(dialogCreatePhoto);

        TextView tvTapPhoto = new TextView(HomeActivity.this);
        tvTapPhoto.setText("👆 Tap Photo to Change Header Photo");
        tvTapPhoto.setGravity(Gravity.CENTER);
        tvTapPhoto.setTextSize(13);
        tvTapPhoto.setPadding(0, 0, 0, 20);
        tvTapPhoto.setOnClickListener(v -> pickCreatePhoto.launch("image/*"));
        layout.addView(tvTapPhoto);

        final EditText inputRoomName = new EditText(HomeActivity.this);
        inputRoomName.setHint("Enter Room Name (e.g. My Chat Room)...");
        inputRoomName.setText(prefs.getString("USER_NAME", "User") + "'s Room");
        layout.addView(inputRoomName);

        final EditText inputRoomBio = new EditText(HomeActivity.this);
        inputRoomBio.setHint("Enter Room Notice / Bio...");
        inputRoomBio.setText("Welcome to my voice chat room!");
        layout.addView(inputRoomBio);

        builder.setView(layout);
        builder.setPositiveButton("CONFIRM", (dialog, which) -> {
            String roomName = inputRoomName.getText().toString().trim();
            String roomBio = inputRoomBio.getText().toString().trim();
            String myId = getMyId();
            if (myId.isEmpty()) {
                Toast.makeText(this, "ID পাওয়া যায় নাই, আবার Login করো", Toast.LENGTH_LONG).show();
                return;
            }
            if (roomName.isEmpty()) roomName = prefs.getString("USER_NAME", "User") + "'s Room";
            if (roomBio.isEmpty()) roomBio = "Welcome to my voice chat room!";
            String userImage = prefs.getString("USER_PHOTO", "");
            if (userImage.isEmpty()) userImage = prefs.getString("PROFILE_PHOTO", "");
            if (userImage.isEmpty()) userImage = prefs.getString("USER_IMAGE", "");
            if (userImage.isEmpty()) userImage = prefs.getString("USER_PROFILE_IMAGE", "");
            String finalPhoto = userImage;
            if (pickedCreatePhotoBase64 != null && !pickedCreatePhotoBase64.isEmpty()) finalPhoto = pickedCreatePhotoBase64;
            String finalRoomName = roomName;
            String finalRoomBio = roomBio;
            String finalUserImage = finalPhoto;
            if (activeRoomsRef == null || roomsRef == null) return;
            activeRoomsRef.child(myId).addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot actSnap) {
                    if (actSnap.exists()) {
                        openVoiceRoomPermanent(myId);
                        return;
                    }
                    Map<String, Object> meta = new HashMap<>();
                    meta.put("roomName", finalRoomName);
                    meta.put("title", finalRoomName);
                    meta.put("roomBio", finalRoomBio);
                    meta.put("announcement", finalRoomBio);
                    meta.put("roomOwnerImage", finalUserImage);
                    meta.put("roomPhoto", finalUserImage);
                    meta.put("photo", finalUserImage);
                    meta.put("photoUrl", finalUserImage);
                    meta.put("roomOwnerId", myId);
                    meta.put("roomId", myId);
                    meta.put("ownerId", myId);
                    meta.put("theme", "Default");
                    meta.put("roomLabel", "Friends");
                    meta.put("createdAt", System.currentTimeMillis());

                    Map<String, Object> active = new HashMap<>();
                    active.put("roomOwnerId", myId);
                    active.put("roomId", myId);
                    active.put("ownerId", myId);
                    active.put("roomName", finalRoomName);
                    active.put("title", finalRoomName);
                    active.put("roomBio", finalRoomBio);
                    active.put("announcement", finalRoomBio);
                    active.put("roomOwnerImage", finalUserImage);
                    active.put("roomPhoto", finalUserImage);
                    active.put("photo", finalUserImage);
                    active.put("photoUrl", finalUserImage);
                    active.put("theme", "Default");
                    active.put("roomLabel", "Friends");
                    active.put("lastActive", System.currentTimeMillis());
                    active.put("isOnline", true);
                    active.put("memberCount", 1);

                    roomsRef.child("room_" + myId).child("meta").setValue(meta).addOnCompleteListener(t1 -> {
                        if (!t1.isSuccessful()) {
                            Toast.makeText(HomeActivity.this, "Room save failed: " + (t1.getException() != null ? t1.getException().getMessage() : "Permission denied"), Toast.LENGTH_LONG).show();
                            return;
                        }
                        activeRoomsRef.child(myId).setValue(active).addOnCompleteListener(t2 -> {
                            if (!t2.isSuccessful()) {
                                Toast.makeText(HomeActivity.this, "Active room failed: " + (t2.getException() != null ? t2.getException().getMessage() : "Permission denied"), Toast.LENGTH_LONG).show();
                                return;
                            }
                            prefs.edit().putString("HEADER_" + myId + "_NAME", finalRoomName)
                                .putString("HEADER_" + myId + "_PHOTO", finalUserImage)
                                .putString("HEADER_" + myId + "_ANN", finalRoomBio)
                                .putString("HEADER_" + myId + "_THEME", "Default")
                                .putString("HEADER_" + myId + "_LABEL", "Friends").apply();
                            Toast.makeText(HomeActivity.this, "Room Created Successfully!", Toast.LENGTH_SHORT).show();
                            openVoiceRoomPermanent(myId);
                        });
                    });
                }

                @Override
                public void onCancelled(@NonNull DatabaseError e) {
                    Toast.makeText(HomeActivity.this, "Check failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                }
            });
        });
        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.cancel());
        builder.show();
    }

    private void loadActiveRooms() {
        if (activeRoomsRef == null) return;
        if (activeRoomsListener != null) return;
        activeRoomsListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                retryCount = 0;
                applyRoomsSnapshot(snapshot);
                stopRefresh();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                stopRefresh();
                activeRoomsListener = null;
                if (roomModelList.isEmpty()) loadRoomsCache();
                scheduleRetry();
            }
        };
        activeRoomsRef.addValueEventListener(activeRoomsListener);
    }

    private void applyRoomsSnapshot(DataSnapshot snapshot) {
        roomModelList.clear();
        if (snapshot != null) {
            for (DataSnapshot child : snapshot.getChildren()) {
                String ownerId = child.child("roomOwnerId").getValue(String.class);
                if (ownerId == null || ownerId.isEmpty()) ownerId = child.child("ownerId").getValue(String.class);
                if (ownerId == null || ownerId.isEmpty()) ownerId = child.getKey();
                String roomName = child.child("roomName").getValue(String.class);
                if (roomName == null || roomName.isEmpty()) roomName = child.child("title").getValue(String.class);
                String roomBio = child.child("roomBio").getValue(String.class);
                if (roomBio == null || roomBio.isEmpty()) roomBio = child.child("announcement").getValue(String.class);
                String roomImage = extractRoomPhoto(child);
                if (roomName == null || roomName.isEmpty()) roomName = "Voice Room";
                if (ownerId != null && !ownerId.isEmpty()) {
                    RoomModel rm = new RoomModel(ownerId, roomName, roomBio, roomImage);
                    roomModelList.add(rm);
                    syncMetaToList(rm);
                }
            }
        }
        if (roomGridAdapter != null) roomGridAdapter.notifyDataSetChanged();
        if (!roomModelList.isEmpty()) saveRoomsCache();
    }

    private void syncMetaToList(RoomModel rm) {
        if (rm == null || roomsRef == null) return;
        String ownerId = rm.getRoomOwnerId();
        if (ownerId == null || ownerId.isEmpty()) return;
        if (syncingIds.contains(ownerId)) return;
        syncingIds.add(ownerId);
        roomsRef.child("room_" + ownerId).child("meta").addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snap) {
                syncingIds.remove(ownerId);
                if (!snap.exists()) return;
                String mName = snap.child("roomName").getValue(String.class);
                if (mName == null || mName.isEmpty()) mName = snap.child("title").getValue(String.class);
                String mBio = snap.child("roomBio").getValue(String.class);
                if (mBio == null || mBio.isEmpty()) mBio = snap.child("announcement").getValue(String.class);
                String mPhoto = extractRoomPhoto(snap);
                boolean changed = false;
                if (mName != null && !mName.isEmpty() && !mName.equals(rm.getRoomName())) {
                    rm.setRoomName(mName);
                    changed = true;
                }
                if (mBio != null && !mBio.isEmpty()) {
                    rm.setRoomBio(mBio);
                    changed = true;
                }
                if (!mPhoto.isEmpty() && !mPhoto.equals(rm.getRoomImage())) {
                    rm.setRoomImage(mPhoto);
                    changed = true;
                }
                if (changed && roomGridAdapter != null) {
                    roomGridAdapter.notifyDataSetChanged();
                    saveRoomsCache();
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError e) {
                syncingIds.remove(ownerId);
            }
        });
    }

    private void showSearchRoomDialog() {
        if (activeRoomsRef == null || roomsRef == null) return;
        AlertDialog.Builder builder = new AlertDialog.Builder(HomeActivity.this);
        builder.setTitle("🔍 Search Room by ID");
        final EditText input = new EditText(HomeActivity.this);
        input.setHint("Enter 9-Digit Owner ID...");
        builder.setView(input);
        builder.setPositiveButton("Search", (dialog, which) -> {
            String searchId = input.getText().toString().trim();
            if (!searchId.isEmpty()) {
                activeRoomsRef.child(searchId).addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        if (snapshot.exists()) {
                            String rName = snapshot.child("roomName").getValue(String.class);
                            if (rName == null || rName.isEmpty()) rName = snapshot.child("title").getValue(String.class);
                            String rBio = snapshot.child("roomBio").getValue(String.class);
                            if (rBio == null || rBio.isEmpty()) rBio = snapshot.child("announcement").getValue(String.class);
                            AlertDialog.Builder roomPopup = new AlertDialog.Builder(HomeActivity.this);
                            roomPopup.setTitle("🌟 Room Found!");
                            roomPopup.setMessage("Room Name: " + rName + "\nBio: " + rBio + "\nOwner ID: " + searchId);
                            roomPopup.setPositiveButton("Enter Room", (d, w) -> openVoiceRoomPermanent(searchId));
                            roomPopup.setNegativeButton("Cancel", (d, w) -> d.dismiss());
                            roomPopup.show();
                        } else {
                            roomsRef.child("room_" + searchId).child("meta").addListenerForSingleValueEvent(new ValueEventListener() {
                                @Override
                                public void onDataChange(@NonNull DataSnapshot ms) {
                                    if (ms.exists()) {
                                        String rName2 = ms.child("roomName").getValue(String.class);
                                        if (rName2 == null || rName2.isEmpty()) rName2 = ms.child("title").getValue(String.class);
                                        String rBio2 = ms.child("roomBio").getValue(String.class);
                                        if (rBio2 == null || rBio2.isEmpty()) rBio2 = ms.child("announcement").getValue(String.class);
                                        AlertDialog.Builder roomPopup = new AlertDialog.Builder(HomeActivity.this);
                                        roomPopup.setTitle("🌟 Room Found!");
                                        roomPopup.setMessage("Room Name: " + rName2 + "\nBio: " + rBio2 + "\nOwner ID: " + searchId);
                                        roomPopup.setPositiveButton("Enter Room", (d, w) -> openVoiceRoomPermanent(searchId));
                                        roomPopup.setNegativeButton("Cancel", (d, w) -> d.dismiss());
                                        roomPopup.show();
                                    } else Toast.makeText(HomeActivity.this, "Room not found or offline!", Toast.LENGTH_SHORT).show();
                                }

                                @Override
                                public void onCancelled(@NonNull DatabaseError e) {}
                            });
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {}
                });
            }
        });
        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.cancel());
        builder.show();
    }
}
