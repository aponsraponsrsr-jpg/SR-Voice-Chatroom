package com.sr.voicechat;

import android.app.Dialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Base64;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.ChildEventListener;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.MutableData;
import com.google.firebase.database.Query;
import com.google.firebase.database.Transaction;
import com.google.firebase.database.ValueEventListener;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class VoiceRoomActivity extends AppCompatActivity {

    private String roomId, roomOwnerId, myId, myName, myGender, myCountry, myPhoto, myLevel = "1";
    private boolean amIOwner, amIAdmin, isExiting, entryShowing;
    private TextView tvRoomName, roomTitleText, roomInfoText, textRankingTotalCoins, txtEntryName, txtEntryVipName;
    private ImageView roomHeaderProfileImg, roomHeaderHeadwearImg, imgRoomBackground, imgEntryVip;
    private Button btnRoomSet, btnRoomEdit;
    private View layoutOwnerTools, layoutEntryEffect, layoutRankingBanner, seatRow3, chatPopupBar, bottomBarContainer;
    private RecyclerView rvOnline;
    private LinearLayout chatListContainer;
    private DatabaseReference activeRoomRef, roomMetaRef, myWalletRefUid, myWalletRefProfile;
    private SharedPreferences prefs;
    private ImageView dialogRoomPhoto;
    private Uri pickedRoomPhotoUri;
    private String pickedRoomPhotoBase64, selectedTheme = "Default", selectedLabel = "Friends", currentRoomPhotoUrl = "", currentAnnouncement = "", rankingTab = "daily", selectedGiftName = "Rose", selectedGiftTargetId = "", selectedGiftTargetName = "";
    private int selectedGiftPrice = 10, selectedGiftCount = 1, seatCount = 10;
    private long myWalletBalance, myWalletUidNode, myWalletProfileNode, roomTotalCoins, joinTime, chatSessionStartTime;
    private String myFirebaseUid = "";
    private ValueEventListener rankingTotalListener, myWalletListenerUid, myWalletListenerProfile, roomMetaListener, activeRoomMetaListener, seatsListener, onlineCountListener;
    private ChildEventListener chatListener, giftEffectListener, entryListener;
    private Query chatQuery, giftEffectQuery;
    private TextView currentGiftBalanceView;

    private boolean isRoomLocked = false;
    private String roomPassword = "";
    private boolean noiseReductionOn = true;
    private boolean effectSwitchOn = true;
    private String activeChatFilter = "All";
    private TextView filterAll, filterChat, filterGift, filterNotice;
    private ScrollView chatScrollView;
    private final List<String> kickOutRecords = new ArrayList<>();
    private final Set<String> renderedChatKeys = new HashSet<>();

    private static class StoredChatItem {
        final String key;
        final String category;
        final String name;
        final String photo;
        final String country;
        final String level;
        final String msg;

        StoredChatItem(String key, String category, String name, String photo, String country, String level, String msg) {
            this.key = key;
            this.category = category;
            this.name = name;
            this.photo = photo;
            this.country = country;
            this.level = level;
            this.msg = msg;
        }
    }

    private static class GiftTargetEntry {
        final String id;
        final String name;
        final String photo;

        GiftTargetEntry(String id, String name, String photo) {
            this.id = id;
            this.name = name;
            this.photo = photo;
        }
    }

    private final List<StoredChatItem> storedChatItems = new ArrayList<>();

    private static final int MAX_SEATS = 15;
    private View[] seatViews = new View[MAX_SEATS];
    private ImageView[] seatImgViews = new ImageView[MAX_SEATS];
    private TextView[] seatLetterViews = new TextView[MAX_SEATS], seatNameViews = new TextView[MAX_SEATS], seatCoinViews = new TextView[MAX_SEATS], seatMicViews = new TextView[MAX_SEATS];
    private Map<String, String> seatUserId = new HashMap<>(), seatUserName = new HashMap<>(), seatUserPhoto = new HashMap<>();
    private Map<String, Boolean> seatMuted = new HashMap<>(), seatLocked = new HashMap<>();
    private Map<String, Long> seatShowCoins = new HashMap<>();
    private Map<String, Integer> seatVipCache = new HashMap<>();
    private List<GiftTargetEntry> giftTargets = new ArrayList<>();
    private Set<String> seenGiftEffectIds = new HashSet<>();

    private GradientDrawable pillDrawable(int fillColor, float radiusDp) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(fillColor);
        gd.setCornerRadius(dp(radiusDp));
        return gd;
    }

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }

    private String monthKey() {
        try {
            return new SimpleDateFormat("yyyy-MM", Locale.US).format(new Date());
        } catch (Exception e) {
            return "2026-01";
        }
    }

    private int calcLevel(long s) {
        if (s >= 500000000L) return 30;
        if (s >= 200000000L) return 25;
        if (s >= 100000000L) return 22;
        if (s >= 50000000L) return 20;
        if (s >= 30000000L) return 18;
        if (s >= 20000000L) return 16;
        if (s >= 10000000L) return 14;
        if (s >= 5000000L) return 12;
        if (s >= 3000000L) return 10;
        if (s >= 1000000L) return 8;
        if (s >= 500000L) return 6;
        if (s >= 100000L) return 4;
        if (s >= 10000L) return 2;
        return 1;
    }

    private String fmt(long v) {
        if (v >= 1000000000L) return String.format(Locale.US, "%.2fB", v / 1000000000.0);
        if (v >= 1000000L) return String.format(Locale.US, "%.2fM", v / 1000000.0);
        if (v >= 1000L) return String.format(Locale.US, "%.1fK", v / 1000.0);
        return String.valueOf(v);
    }

    private long getLong(DataSnapshot s, String k) {
        try {
            Object v = s.child(k).getValue();
            if (v == null) return 0;
            if (v instanceof Number) return ((Number) v).longValue();
            return Long.parseLong(String.valueOf(v).replace(",", "").trim());
        } catch (Exception e) {
            return 0;
        }
    }

    private String giftEmoji(String n) {
        if (n == null) return "🎁";
        switch (n) {
            case "Rose": return "🌹";
            case "Heart": return "❤️";
            case "Cake": return "🎂";
            case "Diamond": return "💎";
            case "Car": return "🚗";
            case "Crown": return "👑";
            case "Plane": return "✈️";
            case "Castle": return "🏰";
            default: return "🎁";
        }
    }

    private String flag(String c) {
        if (c == null) return "🌍";
        String l = c.toLowerCase(Locale.ROOT);
        if (l.contains("bangladesh")) return "🇧🇩";
        if (l.contains("india")) return "🇮🇳";
        if (l.contains("pakistan")) return "🇵🇰";
        if (l.contains("nepal")) return "🇳🇵";
        if (l.contains("saudi")) return "🇸🇦";
        if (l.contains("uae") || l.contains("emirates")) return "🇦🇪";
        if (l.contains("qatar")) return "🇶🇦";
        if (l.contains("usa") || l.contains("america")) return "🇺🇸";
        if (l.contains("uk") || l.contains("england")) return "🇬🇧";
        if (l.contains("turkey")) return "🇹🇷";
        if (l.contains("malaysia")) return "🇲🇾";
        if (l.contains("indonesia")) return "🇮🇩";
        if (l.contains("philippines")) return "🇵🇭";
        return "🌍";
    }

    private String vipName(int l) {
        String[] n = {"", "Black Tiger", "White Tiger", "Eagle Fire", "Phoenix Fire Bird", "Dragon", "Golden Dragon King", "Emperor Dragon", "Purple Dragon"};
        return (l >= 1 && l <= 8) ? n[l] : "VIP";
    }

    private String vipEmoji(int l) {
        String[] e = {"", "🐅", "🐯", "🦅", "🔥", "🐉", "👑", "🐲", "💜"};
        return (l >= 1 && l <= 8) ? e[l] : "⭐";
    }

    private int vipDrawable(int v) {
        String[] n = {"", "vip_entry_black_tiger", "vip_entry_white_tiger", "vip_entry_eagle", "vip_entry_phoenix", "vip_entry_dragon", "vip_entry_golden_dragon", "vip_entry_emperor", "vip_entry_purple_dragon"};
        if (v < 1 || v > 8) return 0;
        return getResources().getIdentifier(n[v], "drawable", getPackageName());
    }

    private void fetchVip(String tid, java.util.function.Consumer<Integer> cb) {
        FirebaseDatabase.getInstance().getReference("vip_assignments").child(tid).addListenerForSingleValueEvent(new ValueEventListener() {
            public void onDataChange(@NonNull DataSnapshot sn) {
                if (sn.exists() && sn.child("vipLevel").getValue() != null) {
                    try {
                        int v = Integer.parseInt(String.valueOf(sn.child("vipLevel").getValue()));
                        long exp = 0;
                        try {
                            exp = Long.parseLong(String.valueOf(sn.child("expireAt").getValue()));
                        } catch (Exception ignored) {}
                        if (exp == 0) {
                            try {
                                exp = Long.parseLong(String.valueOf(sn.child("expireTs").getValue()));
                            } catch (Exception ignored) {}
                        }
                        if (exp > 0 && System.currentTimeMillis() > exp) v = 0;
                        cb.accept(v);
                        return;
                    } catch (Exception ignored) {}
                }
                FirebaseDatabase.getInstance().getReference("users").child(tid).child("vipLevel").addListenerForSingleValueEvent(new ValueEventListener() {
                    public void onDataChange(@NonNull DataSnapshot s2) {
                        int v = 0;
                        try {
                            if (s2.exists() && s2.getValue() != null) v = Integer.parseInt(String.valueOf(s2.getValue()));
                        } catch (Exception ignored) {}
                        cb.accept(v);
                    }

                    public void onCancelled(@NonNull DatabaseError e) {
                        cb.accept(0);
                    }
                });
            }

            public void onCancelled(@NonNull DatabaseError e) {
                cb.accept(0);
            }
        });
    }

    private void resolveKey(String pid, java.util.function.Consumer<String> cb) {
        if (pid == null || pid.trim().isEmpty()) {
            cb.accept("");
            return;
        }
        String p = pid.trim();
        FirebaseDatabase.getInstance().getReference("users").child(p).addListenerForSingleValueEvent(new ValueEventListener() {
            public void onDataChange(@NonNull DataSnapshot s) {
                if (s.exists()) {
                    cb.accept(p);
                    return;
                }
                queryKey(p, "profileId", cb);
            }

            public void onCancelled(@NonNull DatabaseError e) {
                queryKey(p, "profileId", cb);
            }
        });
    }

    private void queryKey(String pid, String f, java.util.function.Consumer<String> cb) {
        FirebaseDatabase.getInstance().getReference("users").orderByChild(f).equalTo(pid).addListenerForSingleValueEvent(new ValueEventListener() {
            public void onDataChange(@NonNull DataSnapshot s) {
                if (s.exists()) {
                    for (DataSnapshot c : s.getChildren()) {
                        cb.accept(c.getKey());
                        return;
                    }
                }
                if ("profileId".equals(f)) queryKey(pid, "displayId", cb);
                else if ("displayId".equals(f)) queryKey(pid, "shortId", cb);
                else if ("shortId".equals(f)) queryKey(pid, "my9DigitId", cb);
                else if ("my9DigitId".equals(f)) queryKey(pid, "MY_9_DIGIT_ID", cb);
                else if ("MY_9_DIGIT_ID".equals(f)) queryKey(pid, "PROFILE_ID", cb);
                else if ("PROFILE_ID".equals(f)) queryKey(pid, "id", cb);
                else cb.accept(pid);
            }

            public void onCancelled(@NonNull DatabaseError e) {
                cb.accept(pid);
            }
        });
    }

    private long readWallet(DataSnapshot s) {
        long m = 0;
        m = Math.max(m, getLong(s, "coins"));
        m = Math.max(m, getLong(s, "coinBalance"));
        m = Math.max(m, getLong(s, "walletCoins"));
        m = Math.max(m, getLong(s, "sendingCoins"));
        m = Math.max(m, getLong(s, "totalCoins"));
        return m;
    }

    private void refreshWallet() {
        myWalletBalance = Math.max(myWalletUidNode, myWalletProfileNode);
        if (currentGiftBalanceView != null) currentGiftBalanceView.setText("💰 " + myWalletBalance + " Coins");
    }

    private void startWallet() {
        try {
            FirebaseUser fu = FirebaseAuth.getInstance().getCurrentUser();
            if (fu != null) myFirebaseUid = fu.getUid();
        } catch (Exception ignored) {}
        if ((myFirebaseUid == null || myFirebaseUid.isEmpty()) && prefs != null) myFirebaseUid = prefs.getString("FIREBASE_UID", "");
        if (myFirebaseUid == null) myFirebaseUid = "";
        String pid = myId == null ? "" : myId.trim();
        if (!myFirebaseUid.isEmpty()) myWalletRefUid = FirebaseDatabase.getInstance().getReference("users").child(myFirebaseUid);
        if (!pid.isEmpty() && !pid.equals(myFirebaseUid)) myWalletRefProfile = FirebaseDatabase.getInstance().getReference("users").child(pid);
        if (myWalletRefUid == null && myWalletRefProfile != null) {
            myWalletRefUid = myWalletRefProfile;
            myWalletRefProfile = null;
        }
        if (myWalletRefUid != null) {
            myWalletListenerUid = new ValueEventListener() {
                public void onDataChange(@NonNull DataSnapshot s) {
                    myWalletUidNode = readWallet(s);
                    refreshWallet();
                }

                public void onCancelled(@NonNull DatabaseError e) {}
            };
            myWalletRefUid.addValueEventListener(myWalletListenerUid);
        }
        if (myWalletRefProfile != null) {
            myWalletListenerProfile = new ValueEventListener() {
                public void onDataChange(@NonNull DataSnapshot s) {
                    myWalletProfileNode = readWallet(s);
                    refreshWallet();
                }

                public void onCancelled(@NonNull DatabaseError e) {}
            };
            myWalletRefProfile.addValueEventListener(myWalletListenerProfile);
        }
    }

    private String getMyPhoto() {
        if (prefs == null) return "";
        String[] ks = {"USER_PHOTO", "PROFILE_PHOTO", "USER_PHOTO_URL", "PHOTO_URL", "photo", "profile_photo", "USER_IMAGE", "PROFILE_IMAGE", "userPhoto", "imageUrl", "avatar", "profileImage"};
        for (String k : ks) {
            String v = prefs.getString(k, "");
            if (v != null && !v.trim().isEmpty() && !v.equals("null")) return v.trim();
        }
        if (myPhoto != null && !myPhoto.trim().isEmpty()) return myPhoto.trim();
        return "";
    }

    private String getHeadwear() {
        if (prefs == null) return "";
        String[] ks = {"HEADWEAR_IMAGE", "headwearImage", "HEADWEAR_URL", "headwearUrl", "HEADWEAR", "headwear"};
        for (String k : ks) {
            String v = prefs.getString(k, "");
            if (v != null && !v.trim().isEmpty() && !v.equals("null")) return v.trim();
        }
        return "";
    }

    private void loadPhoto(ImageView iv, String url) {
        if (iv == null) return;
        if (url == null || url.trim().isEmpty() || url.equals("null")) {
            iv.setImageDrawable(null);
            return;
        }
        try {
            if (url.trim().startsWith("http")) Glide.with(this).load(url).circleCrop().into(iv);
            else if (url.trim().startsWith("content://") || url.trim().startsWith("file://")) Glide.with(this).load(Uri.parse(url.trim())).circleCrop().into(iv);
            else {
                byte[] b = Base64.decode(url.trim(), Base64.DEFAULT);
                Glide.with(this).load(b).circleCrop().into(iv);
            }
        } catch (Exception ignored) {}
    }

    private void loadHeadwear(ImageView iv, String url) {
        if (iv == null) return;
        if (url == null || url.trim().isEmpty() || url.equals("null")) {
            iv.setVisibility(View.GONE);
            return;
        }
        iv.setVisibility(View.VISIBLE);
        try {
            if (url.trim().startsWith("http") || url.trim().startsWith("content://") || url.trim().startsWith("file://")) Glide.with(this).load(url.trim()).into(iv);
            else {
                byte[] b = Base64.decode(url.trim(), Base64.DEFAULT);
                Bitmap bmp = BitmapFactory.decodeByteArray(b, 0, b.length);
                if (bmp != null) iv.setImageBitmap(bmp);
                else iv.setVisibility(View.GONE);
            }
        } catch (Exception e) {
            iv.setVisibility(View.GONE);
        }
    }

    private void loadSeatPhoto(ImageView iv, TextView lt, String photo, String name) {
        if (iv == null || lt == null) return;
        if (photo != null && !photo.trim().isEmpty() && !photo.equals("null")) {
            lt.setVisibility(View.GONE);
            iv.setVisibility(View.VISIBLE);
            try {
                if (photo.trim().startsWith("http")) Glide.with(this).load(photo.trim()).circleCrop().into(iv);
                else if (photo.trim().startsWith("content://") || photo.trim().startsWith("file://")) Glide.with(this).load(Uri.parse(photo.trim())).circleCrop().into(iv);
                else {
                    byte[] b = Base64.decode(photo.trim(), Base64.DEFAULT);
                    Glide.with(this).load(b).circleCrop().into(iv);
                }
            } catch (Exception e) {
                iv.setVisibility(View.GONE);
                lt.setVisibility(View.VISIBLE);
                lt.setText(name.isEmpty() ? "U" : name.substring(0, 1).toUpperCase(Locale.ROOT));
            }
        } else {
            iv.setVisibility(View.GONE);
            iv.setImageDrawable(null);
            lt.setVisibility(View.VISIBLE);
            lt.setText(name.isEmpty() ? "U" : name.substring(0, 1).toUpperCase(Locale.ROOT));
        }
    }

    private void loadRoomPhoto(ImageView iv) {
        if (iv == null) return;
        String url = currentRoomPhotoUrl;
        if (url == null || url.trim().isEmpty() || url.equals("null") || url.trim().startsWith("content://") || url.trim().startsWith("file://")) {
            try {
                iv.setImageResource(R.mipmap.ic_launcher);
            } catch (Exception e) {
                iv.setImageDrawable(null);
            }
            return;
        }
        loadPhoto(iv, url);
    }

    private ActivityResultLauncher<String> pickRoomPhoto = registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
        if (uri != null) {
            pickedRoomPhotoUri = uri;
            try {
                InputStream is = getContentResolver().openInputStream(uri);
                Bitmap bmp = BitmapFactory.decodeStream(is);
                if (is != null) is.close();
                if (bmp != null) {
                    ByteArrayOutputStream baos = new ByteArrayOutputStream();
                    Bitmap sc = Bitmap.createScaledBitmap(bmp, 400, 400, true);
                    sc.compress(Bitmap.CompressFormat.JPEG, 70, baos);
                    pickedRoomPhotoBase64 = Base64.encodeToString(baos.toByteArray(), Base64.DEFAULT);
                }
            } catch (Exception e) {
                pickedRoomPhotoBase64 = null;
            }
            if (dialogRoomPhoto != null) Glide.with(this).load(uri).circleCrop().into(dialogRoomPhoto);
        }
    });

    private String themeUrl(String th) {
        if ("Desert Sunset".equals(th)) return "https://images.pexels.com/photos/1680140/pexels-photo-1680140.jpeg?auto=compress&cs=tinysrgb&w=1080";
        if ("Mosque Night".equals(th)) return "https://images.pexels.com/photos/1537086/pexels-photo-1537086.jpeg?auto=compress&cs=tinysrgb&w=1080";
        if ("Sea Couple".equals(th)) return "https://images.pexels.com/photos/1549326/pexels-photo-1549326.jpeg?auto=compress&cs=tinysrgb&w=1080";
        return "";
    }

    private void applyTheme(String th) {
        selectedTheme = th;
        if (imgRoomBackground == null) return;
        String url = themeUrl(th);
        if (url.isEmpty()) {
            imgRoomBackground.setImageDrawable(null);
            if ("Premium Gold".equals(th)) imgRoomBackground.setBackgroundColor(0xFF1A0B2E);
            else if ("Royal Purple".equals(th)) imgRoomBackground.setBackgroundColor(0xFF2A0A4A);
            else if ("Ocean Blue".equals(th)) imgRoomBackground.setBackgroundColor(0xFF0A1A3A);
            else imgRoomBackground.setBackgroundColor(0xFF1B1035);
            return;
        }
        try {
            Glide.with(this).load(url).centerCrop().into(imgRoomBackground);
        } catch (Exception ignored) {}
    }

    private void stylePremiumChrome() {
        View openChat = findViewById(R.id.btnOpenChat);
        if (openChat != null) openChat.setBackground(pillDrawable(0x4D000000, 20f));

        View giftBox = findViewById(R.id.btnGiftBox);
        if (giftBox != null) giftBox.setBackground(pillDrawable(0x66FFD700, 20f));

        View gameBtn = findViewById(R.id.btnGame);
        if (gameBtn != null) gameBtn.setBackground(pillDrawable(0x774A1E7A, 20f));

        View roomTools = findViewById(R.id.btnRoomTools);
        if (roomTools != null) roomTools.setBackground(pillDrawable(0x77000000, 20f));

        View micToggle = findViewById(R.id.btnMicToggle);
        if (micToggle != null) micToggle.setBackground(pillDrawable(0x66FFD700, 20f));

        EditText inputInline = findViewById(R.id.inputChatMessage);
        if (inputInline != null) inputInline.setBackground(pillDrawable(0x38FFFFFF, 20f));

        TextView sendInline = findViewById(R.id.btnChatOption);
        if (sendInline != null) sendInline.setBackground(pillDrawable(0xFFFFD700, 19f));

        View onlinePill = findViewById(R.id.layoutOnlinePill);
        if (onlinePill != null) onlinePill.setBackground(pillDrawable(0x88000000, 14f));
    }

    @Override
    protected void onCreate(Bundle s) {
        super.onCreate(s);
        setContentView(R.layout.activity_voice_room);
        joinTime = System.currentTimeMillis();
        chatSessionStartTime = joinTime;
        prefs = getSharedPreferences("SR_USER", MODE_PRIVATE);
        myId = prefs.getString("PROFILE_ID", "");
        if (myId.isEmpty()) myId = prefs.getString("MY_9_DIGIT_ID", "");
        if (myId.isEmpty()) myId = prefs.getString("MY_ID", "");
        if (myId.isEmpty()) {
            try {
                FirebaseUser fu = FirebaseAuth.getInstance().getCurrentUser();
                if (fu != null && fu.getUid() != null) myId = fu.getUid();
            } catch (Exception ignored) {}
        }
        myName = prefs.getString("USER_NAME", "User");
        if (myName == null || myName.trim().isEmpty()) myName = "User";
        myGender = prefs.getString("USER_GENDER", "");
        myCountry = prefs.getString("USER_COUNTRY", "Bangladesh");
        myPhoto = getMyPhoto();
        myLevel = prefs.getString("USER_LEVEL", "1");
        if (myLevel == null || myLevel.equals("0") || myLevel.trim().isEmpty()) myLevel = "1";

        if (myId == null || myId.isEmpty()) {
            Toast.makeText(this, "ID not found, Login again", Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        String ir = getIntent().getStringExtra("ROOM_ID");
        String io = getIntent().getStringExtra("ROOM_OWNER_ID");
        roomId = (ir != null && !ir.trim().isEmpty()) ? ir.trim() : myId.trim();
        roomOwnerId = (io != null && !io.trim().isEmpty()) ? io.trim() : roomId;

        FirebaseDatabase db = FirebaseDatabase.getInstance();
        activeRoomRef = db.getReference("active_rooms").child(roomOwnerId);
        roomMetaRef = db.getReference("rooms").child("room_" + roomOwnerId).child("meta");

        tvRoomName = findViewById(R.id.tvRoomName);
        btnRoomSet = findViewById(R.id.btnRoomSet);
        btnRoomEdit = findViewById(R.id.btnRoomEdit);
        layoutOwnerTools = findViewById(R.id.layoutOwnerTools);
        rvOnline = findViewById(R.id.rvOnline);
        roomTitleText = findViewById(R.id.roomTitleText);
        roomInfoText = findViewById(R.id.roomInfoText);
        roomHeaderProfileImg = findViewById(R.id.roomHeaderProfileImg);
        roomHeaderHeadwearImg = findViewById(R.id.roomHeaderHeadwearImg);
        chatListContainer = findViewById(R.id.chatListContainer);
        chatScrollView = findViewById(R.id.chatScrollView);
        imgRoomBackground = findViewById(R.id.imgRoomBackground);
        layoutEntryEffect = findViewById(R.id.layoutEntryEffect);
        imgEntryVip = findViewById(R.id.imgEntryVip);
        txtEntryName = findViewById(R.id.txtEntryName);
        txtEntryVipName = findViewById(R.id.txtEntryVipName);
        layoutRankingBanner = findViewById(R.id.layoutRankingBanner);
        textRankingTotalCoins = findViewById(R.id.textRankingTotalCoins);
        seatRow3 = findViewById(R.id.seatRow3);
        chatPopupBar = findViewById(R.id.chatPopupBar);
        bottomBarContainer = findViewById(R.id.bottomBarContainer);

        stylePremiumChrome();
        setupChatFilterTabs();
        restoreCache();

        if (rvOnline != null) rvOnline.setLayoutManager(new LinearLayoutManager(this));
        if (roomHeaderProfileImg != null) loadRoomPhoto(roomHeaderProfileImg);
        if (roomHeaderHeadwearImg != null) loadHeadwear(roomHeaderHeadwearImg, getHeadwear());

        TextView tvId = findViewById(R.id.tvRoomId);
        if (tvId != null) tvId.setText("Room ID: " + roomId);
        if (roomInfoText != null) roomInfoText.setText("ID: " + roomOwnerId);
        TextView tvMy = findViewById(R.id.tvMyIdInRoom);
        if (tvMy != null) tvMy.setText("My ID: " + myId + " | " + myName);
        if (layoutOwnerTools != null) layoutOwnerTools.setVisibility(View.GONE);

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            public void handleOnBackPressed() {
                if (chatPopupBar != null && chatPopupBar.getVisibility() == View.VISIBLE) {
                    hideChatPopup();
                } else {
                    showPowerMenu();
                }
            }
        });

        startWallet();
        checkRole();
        loadRoomInfo();
        syncPhoto();
        markOnline();
        setupSeats();
        showVipEntry(myId, myName);
        listenEntry();

        if (roomHeaderProfileImg != null) roomHeaderProfileImg.setOnClickListener(v -> openHeaderPopup());
        if (roomTitleText != null) roomTitleText.setOnClickListener(v -> openHeaderPopup());
        if (roomInfoText != null) roomInfoText.setOnClickListener(v -> openHeaderPopup());

        setupRankingBanner();
        listenRankingTotal();

        View oc = findViewById(R.id.btnOpenChat);
        if (oc != null) oc.setOnClickListener(v -> showChatPopupInstant());

        View ol = findViewById(R.id.btnOnlineList);
        View tc = findViewById(R.id.textOnlineCount);
        View op = findViewById(R.id.layoutOnlinePill);
        View.OnClickListener openOnlineClick = v -> openOnlineList();
        if (ol != null) ol.setOnClickListener(openOnlineClick);
        if (tc != null) tc.setOnClickListener(openOnlineClick);
        if (op != null) op.setOnClickListener(openOnlineClick);

        View rt = findViewById(R.id.btnRoomTools);
        if (rt != null) rt.setOnClickListener(v -> showBasicToolsBottomSheet());
        View gm = findViewById(R.id.btnGame);
        if (gm != null) gm.setOnClickListener(v -> openGameList());
        if (btnRoomSet != null) btnRoomSet.setOnClickListener(v -> openRoomSet());

        ImageButton pw = findViewById(R.id.btnPower);
        if (pw != null) pw.setOnClickListener(v -> showPowerMenu());
        View gb = findViewById(R.id.btnGiftBox);
        if (gb != null) gb.setOnClickListener(v -> openGiftDialog(myId, myName));
        View mt = findViewById(R.id.btnMicToggle);
        if (mt != null) mt.setOnClickListener(v -> toggleMyMicState());

        TextView sendInline = findViewById(R.id.btnChatOption);
        EditText inputInline = findViewById(R.id.inputChatMessage);
        if (sendInline != null && inputInline != null) {
            Runnable triggerSend = () -> {
                String msg = inputInline.getText().toString().trim();
                if (!msg.isEmpty()) {
                    sendRoomChatMessage(msg);
                    inputInline.setText("");
                    hideChatPopup();
                }
            };
            sendInline.setOnClickListener(v -> triggerSend.run());
            inputInline.setOnEditorActionListener((v, actionId, event) -> {
                if (actionId == EditorInfo.IME_ACTION_SEND || actionId == EditorInfo.IME_ACTION_DONE) {
                    triggerSend.run();
                    return true;
                }
                return false;
            });
        }

        seedInitialWelcomeItem();
        listenChat();
        listenGiftEffects();
        listenOnlineCount();
    }

    private void showChatPopupInstant() {
        if (chatPopupBar == null) {
            openChatInput();
            return;
        }
        chatPopupBar.setVisibility(View.VISIBLE);
        if (bottomBarContainer != null) bottomBarContainer.setVisibility(View.GONE);
        if (chatScrollView != null) {
            chatScrollView.post(() -> chatScrollView.fullScroll(View.FOCUS_DOWN));
        }
        EditText inputInline = findViewById(R.id.inputChatMessage);
        if (inputInline != null) {
            inputInline.requestFocus();
            inputInline.post(() -> {
                try {
                    InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
                    if (imm != null) imm.showSoftInput(inputInline, InputMethodManager.SHOW_IMPLICIT);
                } catch (Exception ignored) {}
            });
        }
    }

    private void hideChatPopup() {
        EditText inputInline = findViewById(R.id.inputChatMessage);
        if (inputInline != null) {
            try {
                InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
                if (imm != null) imm.hideSoftInputFromWindow(inputInline.getWindowToken(), 0);
            } catch (Exception ignored) {}
        }
        if (chatPopupBar != null) chatPopupBar.setVisibility(View.GONE);
        if (bottomBarContainer != null) bottomBarContainer.setVisibility(View.VISIBLE);
    }

    private void toggleMyMicState() {
        int s = mySeat();
        if (s != -1) {
            toggleMute(s);
        } else {
            int emptySeat = findFirstEmptySeat();
            if (emptySeat != -1) {
                takeSeat(emptySeat);
            } else {
                Toast.makeText(this, "All seats are full", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private int findFirstEmptySeat() {
        boolean admin = amIOwner || amIAdmin;
        for (int i = 0; i < seatCount; i++) {
            String key = "seat_" + i;
            String uid = seatUserId.get(key);
            boolean locked = Boolean.TRUE.equals(seatLocked.get(key));
            if ((uid == null || uid.isEmpty()) && (!locked || admin)) {
                return i;
            }
        }
        return -1;
    }

    private void syncMicButtonVisual() {
        TextView mt = findViewById(R.id.btnMicToggle);
        if (mt == null) return;
        int s = mySeat();
        if (s == -1) {
            mt.setText("🎤");
            mt.setBackground(pillDrawable(0x66FFD700, 20f));
        } else {
            boolean muted = Boolean.TRUE.equals(seatMuted.get("seat_" + s));
            mt.setText(muted ? "🔇" : "🎤");
            mt.setBackground(pillDrawable(muted ? 0x88FF5252 : 0x9900E676, 20f));
        }
    }

    private void setupChatFilterTabs() {
        filterAll = findViewById(R.id.filterAll);
        filterChat = findViewById(R.id.filterChat);
        filterGift = findViewById(R.id.filterGift);
        filterNotice = findViewById(R.id.filterNotice);

        if (filterAll != null) filterAll.setOnClickListener(v -> applyChatFilter("All"));
        if (filterChat != null) filterChat.setOnClickListener(v -> applyChatFilter("Chat"));
        if (filterGift != null) filterGift.setOnClickListener(v -> applyChatFilter("Gift"));
        if (filterNotice != null) filterNotice.setOnClickListener(v -> applyChatFilter("Notice"));
        refreshFilterTabUI();
    }

    private void applyChatFilter(String filter) {
        activeChatFilter = filter;
        refreshFilterTabUI();
        rebuildFilteredChatList();
    }

    private void refreshFilterTabUI() {
        TextView[] tabs = {filterAll, filterChat, filterGift, filterNotice};
        String[] keys = {"All", "Chat", "Gift", "Notice"};
        for (int i = 0; i < tabs.length; i++) {
            if (tabs[i] == null) continue;
            boolean sel = activeChatFilter.equals(keys[i]);
            tabs[i].setBackground(pillDrawable(sel ? 0x99FF4081 : 0x44000000, 14f));
            tabs[i].setTextColor(sel ? 0xFFFFFFFF : 0xFFE0E0E0);
        }
    }

    private void seedInitialWelcomeItem() {
        storedChatItems.clear();
        renderedChatKeys.clear();
        if (!TextUtils.isEmpty(currentAnnouncement)) {
            String annKey = "room_ann_" + roomOwnerId + "_" + currentAnnouncement.hashCode();
            renderedChatKeys.add(annKey);
            storedChatItems.add(new StoredChatItem(annKey, "Notice", "Room Notice", "", "", "1", currentAnnouncement));
        }
        rebuildFilteredChatList();
    }

    private void syncAnnouncementNotice(String announcement) {
        String clean = announcement == null ? "" : announcement.trim();
        currentAnnouncement = clean;
        TextView notice = findViewById(R.id.roomNoticeBarText);
        if (notice != null) {
            if (!clean.isEmpty()) {
                notice.setVisibility(View.VISIBLE);
                notice.setText(clean);
                notice.setBackgroundColor(0x00000000);
                notice.setShadowLayer(8, 0, 2, 0xFF000000);
            } else {
                notice.setVisibility(View.GONE);
                notice.setText("");
            }
        }
    }

    private void recordAndRenderChatItem(String key, String category, String name, String photo, String co, String lv, String msg) {
        if (msg == null || msg.trim().isEmpty()) return;
        String safeKey = (key == null || key.trim().isEmpty()) ? ("msg_" + System.currentTimeMillis() + "_" + storedChatItems.size()) : key.trim();
        if (renderedChatKeys.contains(safeKey)) return;
        renderedChatKeys.add(safeKey);

        storedChatItems.add(new StoredChatItem(safeKey, category, name, photo, co, lv, msg));
        if (storedChatItems.size() > 120) {
            StoredChatItem removed = storedChatItems.remove(0);
            if (!removed.key.isEmpty()) renderedChatKeys.remove(removed.key);
        }
        if ("All".equals(activeChatFilter) || activeChatFilter.equalsIgnoreCase(category)) {
            addChatRowToContainer(category, name, photo, co, lv, msg);
        }
    }

    private void rebuildFilteredChatList() {
        if (chatListContainer == null) return;
        chatListContainer.removeAllViews();
        for (StoredChatItem item : storedChatItems) {
            if ("All".equals(activeChatFilter) || activeChatFilter.equalsIgnoreCase(item.category)) {
                addChatRowToContainer(item.category, item.name, item.photo, item.country, item.level, item.msg);
            }
        }
        if (chatScrollView != null) {
            chatScrollView.post(() -> chatScrollView.fullScroll(View.FOCUS_DOWN));
        }
    }

    private void addChatRowToContainer(String category, String n, String ph, String co, String lv, String msg) {
        if (chatListContainer == null) return;
        chatListContainer.setVisibility(View.VISIBLE);
        if (chatScrollView != null) chatScrollView.setVisibility(View.VISIBLE);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding((int) dp(8), (int) dp(6), (int) dp(12), (int) dp(6));

        int bgCol = "Gift".equals(category) ? 0xCC880E4F : ("Notice".equals(category) ? 0xBB311B92 : 0xAA161722);
        row.setBackground(pillDrawable(bgCol, 20f));

        LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        rLp.bottomMargin = (int) dp(6);
        row.setLayoutParams(rLp);

        if (!"Notice".equals(category)) {
            ImageView iv = new ImageView(this);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams((int) dp(30), (int) dp(30));
            lp.setMargins(0, 0, (int) dp(8), 0);
            iv.setLayoutParams(lp);
            loadPhoto(iv, ph == null ? "" : ph);
            row.addView(iv);
        }

        LinearLayout txt = new LinearLayout(this);
        txt.setOrientation(LinearLayout.VERTICAL);

        if (!"Notice".equals(category)) {
            LinearLayout metaRow = new LinearLayout(this);
            metaRow.setOrientation(LinearLayout.HORIZONTAL);
            metaRow.setGravity(Gravity.CENTER_VERTICAL);

            TextView lvBadge = new TextView(this);
            lvBadge.setText("Lv." + (lv == null || lv.isEmpty() ? "1" : lv));
            lvBadge.setTextColor(0xFF1A1200);
            lvBadge.setTextSize(9.5f);
            lvBadge.setTypeface(null, Typeface.BOLD);
            lvBadge.setPadding((int) dp(6), (int) dp(1), (int) dp(6), (int) dp(1));
            lvBadge.setBackground(pillDrawable(0xFFFFD700, 10f));
            metaRow.addView(lvBadge);

            TextView h = new TextView(this);
            h.setText("  " + (n == null || n.isEmpty() ? "User" : n) + (co != null && !co.isEmpty() ? "  " + flag(co) : ""));
            h.setTextColor(0xFFFFD700);
            h.setTextSize(11.5f);
            h.setTypeface(null, Typeface.BOLD);
            h.setShadowLayer(6, 0, 1, 0xFF000000);
            metaRow.addView(h);

            txt.addView(metaRow);
        }

        TextView m = new TextView(this);
        m.setText(msg);
        m.setTextColor("Notice".equals(category) ? 0xFFFFE082 : 0xFFFFFFFF);
        m.setTextSize(13.5f);
        m.setPadding(0, (int) dp(2), 0, 0);
        m.setShadowLayer(6, 0, 1, 0xFF000000);
        txt.addView(m);

        row.addView(txt);
        chatListContainer.addView(row);

        if (chatListContainer.getChildCount() > 80) {
            chatListContainer.removeViewAt(0);
        }
        if (chatScrollView != null) {
            chatScrollView.post(() -> chatScrollView.fullScroll(View.FOCUS_DOWN));
        }
    }

    private void sendRoomChatMessage(String msg) {
        if (msg == null || msg.trim().isEmpty() || activeRoomRef == null) return;
        String cleanMsg = msg.trim();
        String curPhoto = getMyPhoto();
        long now = System.currentTimeMillis();
        DatabaseReference newRef = activeRoomRef.child("chats").push();
        String pushKey = newRef.getKey() != null ? newRef.getKey() : ("local_" + now);

        recordAndRenderChatItem(pushKey, "Chat", myName, curPhoto, myCountry, myLevel, cleanMsg);

        Map<String, Object> m = new HashMap<>();
        m.put("roomId", roomId);
        m.put("roomOwnerId", roomOwnerId);
        m.put("senderId", myId);
        m.put("senderName", myName);
        m.put("senderPhoto", curPhoto);
        m.put("senderCountry", myCountry);
        m.put("senderLevel", myLevel);
        m.put("category", "Chat");
        m.put("msg", cleanMsg);
        m.put("time", now);
        newRef.setValue(m).addOnFailureListener(e -> {
            Toast.makeText(VoiceRoomActivity.this, "Sync error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        });
    }

    private void listenChat() {
        if (chatListener != null && chatQuery != null) {
            try {
                chatQuery.removeEventListener(chatListener);
            } catch (Exception ignored) {}
        }
        // Only show real-time messages from the current room session (no old historical messages)
        chatQuery = activeRoomRef.child("chats").orderByChild("time").startAt(chatSessionStartTime);
        chatListener = new ChildEventListener() {
            public void onChildAdded(@NonNull DataSnapshot sn, String p) {
                if (!sn.exists()) return;
                String key = sn.getKey();
                if (key != null && renderedChatKeys.contains(key)) return;

                Object rawTime = sn.child("time").getValue();
                long t = 0L;
                if (rawTime instanceof Number) t = ((Number) rawTime).longValue();
                else if (rawTime != null) {
                    try {
                        t = Long.parseLong(String.valueOf(rawTime));
                    } catch (Exception ignored) {}
                }
                if (t > 0 && t < chatSessionStartTime) return;

                String n = sn.child("senderName").getValue(String.class);
                String ph = sn.child("senderPhoto").getValue(String.class);
                String co = sn.child("senderCountry").getValue(String.class);
                Object rawLv = sn.child("senderLevel").getValue();
                String lv = rawLv == null ? "1" : String.valueOf(rawLv);
                String msg = sn.child("msg").getValue(String.class);
                String cat = sn.child("category").getValue(String.class);
                if (n == null || n.trim().isEmpty()) n = "User";
                if (msg == null) msg = "";
                if (co == null) co = "";
                if (lv.trim().isEmpty()) lv = "1";
                if (TextUtils.isEmpty(cat)) {
                    cat = (msg.startsWith("🎁") || sn.child("giftName").getValue() != null) ? "Gift" : "Chat";
                }
                if (msg.trim().isEmpty()) return;

                recordAndRenderChatItem(key, cat, n, ph, co, lv, msg);
            }

            public void onChildChanged(@NonNull DataSnapshot s, String p) {}

            public void onChildRemoved(@NonNull DataSnapshot s) {
                String key = s.getKey();
                if (key != null && renderedChatKeys.contains(key)) {
                    renderedChatKeys.remove(key);
                    for (int i = storedChatItems.size() - 1; i >= 0; i--) {
                        if (key.equals(storedChatItems.get(i).key)) {
                            storedChatItems.remove(i);
                            break;
                        }
                    }
                    rebuildFilteredChatList();
                }
            }

            public void onChildMoved(@NonNull DataSnapshot s, String p) {}
            public void onCancelled(@NonNull DatabaseError e) {}
        };
        chatQuery.addChildEventListener(chatListener);
    }

    private void resetLocalSessionChatOnExit() {
        storedChatItems.clear();
        renderedChatKeys.clear();
        if (chatListContainer != null) {
            chatListContainer.removeAllViews();
        }
    }

    private void setupRankingBanner() {
        if (textRankingTotalCoins != null) textRankingTotalCoins.setText("0 >");
        View oc = findViewById(R.id.textRoomCoins);
        if (oc != null) oc.setVisibility(View.GONE);
        if (layoutRankingBanner != null) layoutRankingBanner.setOnClickListener(v -> openRanking());
        View cup = findViewById(R.id.btnInRoomRanking);
        if (cup != null) cup.setOnClickListener(v -> openRanking());
    }

    private void listenRankingTotal() {
        if (rankingTotalListener != null && activeRoomRef != null) {
            try {
                activeRoomRef.child("ranking").child("daily").removeEventListener(rankingTotalListener);
            } catch (Exception ignored) {}
        }
        rankingTotalListener = new ValueEventListener() {
            public void onDataChange(@NonNull DataSnapshot sn) {
                long t = 0;
                for (DataSnapshot c : sn.getChildren()) {
                    try {
                        Object o = c.child("coins").getValue();
                        if (o != null) t += Long.parseLong(String.valueOf(o));
                    } catch (Exception ignored) {}
                }
                roomTotalCoins = t;
                if (textRankingTotalCoins != null) textRankingTotalCoins.setText(fmt(roomTotalCoins) + " >");
            }

            public void onCancelled(@NonNull DatabaseError e) {}
        };
        activeRoomRef.child("ranking").child("daily").addValueEventListener(rankingTotalListener);
    }

    private void openRanking() {
        BottomSheetDialog d = new BottomSheetDialog(this);
        LinearLayout lay = new LinearLayout(this);
        lay.setOrientation(LinearLayout.VERTICAL);
        lay.setPadding(30, 30, 30, 30);
        TextView title = new TextView(this);
        title.setText("🏆 Ranking - Premium • Total: " + fmt(roomTotalCoins));
        title.setTextColor(0xFFFFFFFF);
        title.setTextSize(17);
        title.setTypeface(null, Typeface.BOLD);
        lay.addView(title);
        LinearLayout tabs = new LinearLayout(this);
        tabs.setOrientation(LinearLayout.HORIZONTAL);
        Button bD = new Button(this);
        bD.setText("Daily");
        Button bW = new Button(this);
        bW.setText("Weekly");
        Button bM = new Button(this);
        bM.setText("Monthly");
        tabs.addView(bD);
        tabs.addView(bW);
        tabs.addView(bM);
        lay.addView(tabs);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        lay.addView(list);
        Runnable load = () -> {
            activeRoomRef.child("ranking").child(rankingTab).addListenerForSingleValueEvent(new ValueEventListener() {
                public void onDataChange(@NonNull DataSnapshot sn) {
                    list.removeAllViews();
                    List<DataSnapshot> arr = new ArrayList<>();
                    for (DataSnapshot c : sn.getChildren()) if (getLong(c, "coins") > 0) arr.add(c);
                    arr.sort((a, b) -> Long.compare(getLong(b, "coins"), getLong(a, "coins")));
                    for (int i = 0; i < Math.min(50, arr.size()); i++) {
                        DataSnapshot c = arr.get(i);
                        String n = c.child("name").getValue(String.class);
                        long co = getLong(c, "coins");
                        String ph = c.child("photo").getValue(String.class);
                        String uid = c.getKey() == null ? "" : c.getKey();
                        TextView row = new TextView(VoiceRoomActivity.this);
                        row.setText((i + 1) + ". " + (n == null ? "User" : n) + " - " + fmt(co) + " 🪙");
                        row.setTextColor(0xFFFFFFFF);
                        row.setTextSize(15);
                        row.setPadding(10, 14, 10, 14);
                        row.setOnClickListener(x -> openMiniProfile(uid, n == null ? "User" : n, ph == null ? "" : ph));
                        list.addView(row);
                    }
                    if (arr.isEmpty()) {
                        TextView e = new TextView(VoiceRoomActivity.this);
                        e.setText("No Ranking Yet - Send Gift to be No.1 🏆");
                        e.setTextColor(0xFFFFFFFF);
                        e.setGravity(Gravity.CENTER);
                        e.setPadding(20, 30, 20, 30);
                        list.addView(e);
                    }
                }

                public void onCancelled(@NonNull DatabaseError e) {}
            });
        };
        bD.setOnClickListener(x -> {
            rankingTab = "daily";
            load.run();
        });
        bW.setOnClickListener(x -> {
            rankingTab = "weekly";
            load.run();
        });
        bM.setOnClickListener(x -> {
            rankingTab = "monthly";
            load.run();
        });
        load.run();
        d.setContentView(lay);
        d.show();
    }

    private void applySeatCount() {
        if (seatRow3 != null) seatRow3.setVisibility(seatCount >= 15 ? View.VISIBLE : View.GONE);
        for (int i = 0; i < MAX_SEATS; i++) if (seatViews[i] != null) seatViews[i].setVisibility(i < seatCount ? View.VISIBLE : View.GONE);
    }

    private void setupSeats() {
        for (int i = 0; i < MAX_SEATS; i++) {
            seatViews[i] = findViewById(getResources().getIdentifier("seat_" + i, "id", getPackageName()));
            seatImgViews[i] = findViewById(getResources().getIdentifier("seatImg_" + i, "id", getPackageName()));
            seatLetterViews[i] = findViewById(getResources().getIdentifier("seatLetter_" + i, "id", getPackageName()));
            seatNameViews[i] = findViewById(getResources().getIdentifier("seatName_" + i, "id", getPackageName()));
            seatCoinViews[i] = findViewById(getResources().getIdentifier("seatCoin_" + i, "id", getPackageName()));
            seatMicViews[i] = findViewById(getResources().getIdentifier("seatMic_" + i, "id", getPackageName()));
            if (seatNameViews[i] == null && seatViews[i] instanceof LinearLayout) {
                LinearLayout ll = (LinearLayout) seatViews[i];
                if (ll.getChildCount() >= 2 && ll.getChildAt(1) instanceof TextView) seatNameViews[i] = (TextView) ll.getChildAt(1);
            }
            final int idx = i;
            if (seatViews[i] != null) seatViews[i].setOnClickListener(v -> onSeatClicked(idx));
        }
        applySeatCount();
        listenSeats();
    }

    private void listenSeats() {
        if (seatsListener != null && activeRoomRef != null) {
            try {
                activeRoomRef.child("seats").removeEventListener(seatsListener);
            } catch (Exception ignored) {}
        }
        seatsListener = new ValueEventListener() {
            public void onDataChange(@NonNull DataSnapshot snap) {
                seatUserId.clear();
                seatUserName.clear();
                seatUserPhoto.clear();
                seatMuted.clear();
                seatLocked.clear();
                seatShowCoins.clear();
                for (DataSnapshot c : snap.getChildren()) {
                    String key = c.getKey();
                    if (key == null) continue;
                    Object rawUid = c.child("userId").getValue();
                    String uid = rawUid == null ? "" : String.valueOf(rawUid).trim();
                    if (uid.isEmpty()) {
                        if (Boolean.TRUE.equals(c.child("locked").getValue(Boolean.class))) seatLocked.put(key, true);
                        continue;
                    }
                    Object rawName = c.child("name").getValue();
                    String sName = (rawName == null || String.valueOf(rawName).trim().isEmpty()) ? "User" : String.valueOf(rawName).trim();
                    Object rawPhoto = c.child("photo").getValue();
                    String sPhoto = rawPhoto == null ? "" : String.valueOf(rawPhoto).trim();

                    seatUserId.put(key, uid);
                    seatUserName.put(key, sName);
                    seatUserPhoto.put(key, sPhoto);
                    seatMuted.put(key, Boolean.TRUE.equals(c.child("muted").getValue(Boolean.class)));
                    seatLocked.put(key, Boolean.TRUE.equals(c.child("locked").getValue(Boolean.class)));
                    long sh = 0;
                    try {
                        if (c.child("liveShowCoins").getValue() != null) sh = Long.parseLong(String.valueOf(c.child("liveShowCoins").getValue()));
                    } catch (Exception ignored) {}
                    seatShowCoins.put(key, sh);
                }
                updateSeatsUI();
                syncMicButtonVisual();
            }

            public void onCancelled(@NonNull DatabaseError e) {}
        };
        activeRoomRef.child("seats").addValueEventListener(seatsListener);
    }

    private void updateSeatsUI() {
        for (int i = 0; i < MAX_SEATS; i++) {
            String key = "seat_" + i;
            ImageView img = seatImgViews[i];
            TextView lt = seatLetterViews[i], nm = seatNameViews[i], co = seatCoinViews[i], mic = seatMicViews[i];
            if (lt == null) continue;
            String uid = seatUserId.get(key);
            if (uid == null || uid.isEmpty()) {
                boolean locked = Boolean.TRUE.equals(seatLocked.get(key));
                if (img != null) {
                    img.setVisibility(View.GONE);
                    img.setImageDrawable(null);
                }
                lt.setVisibility(View.VISIBLE);
                lt.setText(locked ? "🔒" : "+");
                lt.setTextColor(0xBFFFFFFF);
                if (nm != null) {
                    nm.setText(String.valueOf(i + 1));
                    nm.setTextColor(0xFFFFFFFF);
                }
                if (co != null) co.setVisibility(View.GONE);
                if (mic != null) mic.setVisibility(View.GONE);
            } else {
                String name = seatUserName.get(key);
                if (name == null) name = "User";
                boolean muted = Boolean.TRUE.equals(seatMuted.get(key));
                String photo = seatUserPhoto.get(key);
                if (photo == null) photo = "";
                loadSeatPhoto(img, lt, photo, name);
                long sh = seatShowCoins.get(key) == null ? 0 : seatShowCoins.get(key);
                if (co != null) {
                    co.setVisibility(View.VISIBLE);
                    co.setText("🪙 " + fmt(sh));
                    co.setTextColor(sh > 0 ? 0xFFFFD700 : 0xFFFFFFFF);
                }
                if (mic != null) {
                    mic.setVisibility(View.VISIBLE);
                    mic.setText(muted ? "🔇" : "🎤");
                }
                Integer cv = seatVipCache.get(uid);
                if (cv != null && cv > 0) {
                    if (nm != null) nm.setText(vipEmoji(cv) + " " + name + (muted ? " 🔇" : ""));
                } else {
                    if (nm != null) nm.setText(name + (muted ? " 🔇" : ""));
                    final String fu = uid;
                    final int fi = i;
                    final String fn = name;
                    final boolean fm = muted;
                    fetchVip(fu, vip -> {
                        seatVipCache.put(fu, vip);
                        if (vip > 0 && seatNameViews[fi] != null) seatNameViews[fi].setText(vipEmoji(vip) + " " + fn + (fm ? " 🔇" : ""));
                    });
                }
            }
        }
    }

    private int mySeat() {
        for (int i = 0; i < MAX_SEATS; i++) if (myId.equals(seatUserId.get("seat_" + i))) return i;
        return -1;
    }

    private void showSeatActionSheet(String title, List<String> labels, List<Runnable> actions) {
        BottomSheetDialog sheet = new BottomSheetDialog(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding((int) dp(16), (int) dp(16), (int) dp(16), (int) dp(24));
        GradientDrawable bg = new GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{0xFF23252C, 0xFF141519}
        );
        bg.setCornerRadii(new float[]{dp(24), dp(24), dp(24), dp(24), 0, 0, 0, 0});
        root.setBackground(bg);

        if (!TextUtils.isEmpty(title)) {
            TextView tvTitle = new TextView(this);
            tvTitle.setText(title);
            tvTitle.setTextColor(0xFFFFD700);
            tvTitle.setTextSize(14f);
            tvTitle.setTypeface(null, Typeface.BOLD);
            tvTitle.setGravity(Gravity.CENTER);
            tvTitle.setPadding(0, 0, 0, (int) dp(12));
            root.addView(tvTitle);
        }

        for (int i = 0; i < labels.size(); i++) {
            final int idx = i;
            TextView item = new TextView(this);
            item.setText(labels.get(i));
            item.setTextColor(0xFFFFFFFF);
            item.setTextSize(15f);
            item.setGravity(Gravity.CENTER);
            item.setPadding((int) dp(12), (int) dp(13), (int) dp(12), (int) dp(13));
            item.setBackground(pillDrawable(0x18FFFFFF, 14f));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            );
            lp.bottomMargin = (int) dp(8);
            item.setLayoutParams(lp);
            item.setOnClickListener(v -> {
                sheet.dismiss();
                actions.get(idx).run();
            });
            root.addView(item);
        }

        TextView cancelBtn = new TextView(this);
        cancelBtn.setText("Cancel");
        cancelBtn.setTextColor(0xFFFF6E6E);
        cancelBtn.setTextSize(15f);
        cancelBtn.setTypeface(null, Typeface.BOLD);
        cancelBtn.setGravity(Gravity.CENTER);
        cancelBtn.setPadding((int) dp(12), (int) dp(12), (int) dp(12), (int) dp(12));
        cancelBtn.setBackground(pillDrawable(0x22FF5252, 14f));
        cancelBtn.setOnClickListener(v -> sheet.dismiss());
        root.addView(cancelBtn);

        sheet.setContentView(root);
        sheet.show();
    }

    private void showSeatDetailsDialog(int idx, String uid, String name) {
        boolean muted = Boolean.TRUE.equals(seatMuted.get("seat_" + idx));
        boolean locked = Boolean.TRUE.equals(seatLocked.get("seat_" + idx));
        long coins = seatShowCoins.get("seat_" + idx) == null ? 0L : seatShowCoins.get("seat_" + idx);
        String msg = "Seat No: " + (idx + 1)
            + "\nUser: " + (name == null || name.isEmpty() ? "Empty" : name)
            + "\nID: " + (uid == null || uid.isEmpty() ? "-" : uid)
            + "\nMic: " + (muted ? "Muted" : "Active")
            + "\nSeat Status: " + (locked ? "Locked" : "Unlocked")
            + "\nCharm Coins: " + fmt(coins);
        new AlertDialog.Builder(this)
            .setTitle("Seat Details")
            .setMessage(msg)
            .setPositiveButton("OK", null)
            .show();
    }

    private void onSeatClicked(int idx) {
        String key = "seat_" + idx;
        String occ = seatUserId.get(key);
        boolean empty = occ == null || occ.isEmpty();
        boolean locked = Boolean.TRUE.equals(seatLocked.get(key));
        boolean mine = myId.equals(occ);
        boolean privileged = amIOwner || amIAdmin;
        int currentMySeat = mySeat();

        if (empty) {
            if (locked && !privileged) {
                Toast.makeText(this, "This seat is Locked", Toast.LENGTH_SHORT).show();
                return;
            }
            List<String> opts = new ArrayList<>();
            List<Runnable> acts = new ArrayList<>();

            opts.add("On Mic");
            acts.add(() -> {
                if (currentMySeat != -1 && currentMySeat != idx) {
                    changeSeat(currentMySeat, idx);
                } else {
                    takeSeat(idx);
                }
            });

            if (privileged) {
                opts.add("Invite");
                acts.add(() -> inviteToSeat(idx));
                opts.add("Mute");
                acts.add(() -> toggleLock(idx));
                opts.add(locked ? "Unlock" : "Lock");
                acts.add(() -> toggleLock(idx));
            } else if (currentMySeat != -1) {
                opts.add("Leave the Mic");
                acts.add(() -> leaveSeat(currentMySeat));
            }

            showSeatActionSheet("Seat " + (idx + 1), opts, acts);
            return;
        }

        if (mine) {
            boolean mu = Boolean.TRUE.equals(seatMuted.get(key));
            List<String> opts = new ArrayList<>();
            List<Runnable> acts = new ArrayList<>();
            opts.add("Details");
            acts.add(() -> showSeatDetailsDialog(idx, myId, seatUserName.get(key)));
            opts.add("Leave the Mic");
            acts.add(() -> leaveSeat(idx));
            opts.add(mu ? "Unmute" : "Mute");
            acts.add(() -> toggleMute(idx));
            opts.add("Profile");
            acts.add(() -> openMiniProfile(
                myId,
                seatUserName.get(key) == null ? "User" : seatUserName.get(key),
                seatUserPhoto.get(key) == null ? "" : seatUserPhoto.get(key)
            ));
            showSeatActionSheet("Seat " + (idx + 1) + " - You", opts, acts);
            return;
        }

        final String fo = occ;
        final String fn = seatUserName.get(key) == null ? "User" : seatUserName.get(key);
        final String fp = seatUserPhoto.get(key) == null ? "" : seatUserPhoto.get(key);
        boolean mu = Boolean.TRUE.equals(seatMuted.get(key));
        List<String> opts = new ArrayList<>();
        List<Runnable> acts = new ArrayList<>();
        if (privileged) {
            opts.add("Details");
            acts.add(() -> showSeatDetailsDialog(idx, fo, fn));
            opts.add("Profile");
            acts.add(() -> openMiniProfile(fo, fn, fp));
            opts.add(mu ? "Unmute" : "Mute");
            acts.add(() -> toggleMute(idx));
            opts.add("Kick");
            acts.add(() -> kickSeat(idx));
            opts.add(locked ? "Unlock" : "Lock");
            acts.add(() -> toggleLock(idx));
        } else {
            opts.add("Profile");
            acts.add(() -> openMiniProfile(fo, fn, fp));
            opts.add("🎁 Send Gift");
            acts.add(() -> openGiftDialog(fo, fn));
        }
        showSeatActionSheet("Seat " + (idx + 1) + " - " + fn, opts, acts);
    }

    private void takeSeat(int idx) {
        String key = "seat_" + idx;
        if (Boolean.TRUE.equals(seatLocked.get(key)) && !amIOwner && !amIAdmin) {
            Toast.makeText(this, "This seat is Locked", Toast.LENGTH_SHORT).show();
            return;
        }
        int existingSeat = mySeat();
        if (existingSeat != -1 && existingSeat != idx) {
            changeSeat(existingSeat, idx);
            return;
        }
        String ph = getMyPhoto();
        String activeName = (myName == null || myName.trim().isEmpty()) ? "User" : myName.trim();

        seatUserId.put(key, myId);
        seatUserName.put(key, activeName);
        seatUserPhoto.put(key, ph);
        seatMuted.put(key, false);
        updateSeatsUI();
        syncMicButtonVisual();

        Map<String, Object> m = new HashMap<>();
        m.put("userId", myId);
        m.put("name", activeName);
        m.put("photo", ph);
        m.put("muted", false);
        m.put("locked", Boolean.TRUE.equals(seatLocked.get(key)));
        m.put("liveShowCoins", 0);
        m.put("joinedAt", System.currentTimeMillis());

        DatabaseReference sRef = activeRoomRef.child("seats").child(key);
        sRef.setValue(m).addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                sRef.onDisconnect().removeValue();
                Toast.makeText(VoiceRoomActivity.this, "Seat " + (idx + 1) + " - Mic ON", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(VoiceRoomActivity.this, "Seat update failed", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void changeSeat(int oldIdx, int newIdx) {
        if (oldIdx == newIdx) return;
        String ok = "seat_" + oldIdx;
        String nk = "seat_" + newIdx;
        if (Boolean.TRUE.equals(seatLocked.get(nk)) && !amIOwner && !amIAdmin) {
            Toast.makeText(this, "This seat is Locked", Toast.LENGTH_SHORT).show();
            return;
        }
        String ph = getMyPhoto();
        String activeName = (myName == null || myName.trim().isEmpty()) ? "User" : myName.trim();

        seatUserId.remove(ok);
        seatUserName.remove(ok);
        seatUserPhoto.remove(ok);
        seatMuted.remove(ok);

        seatUserId.put(nk, myId);
        seatUserName.put(nk, activeName);
        seatUserPhoto.put(nk, ph);
        seatMuted.put(nk, false);
        updateSeatsUI();
        syncMicButtonVisual();

        Map<String, Object> up = new HashMap<>();
        up.put(ok, null);

        Map<String, Object> m = new HashMap<>();
        m.put("userId", myId);
        m.put("name", activeName);
        m.put("photo", ph);
        m.put("muted", false);
        m.put("locked", Boolean.TRUE.equals(seatLocked.get(nk)));
        m.put("liveShowCoins", 0);
        m.put("joinedAt", System.currentTimeMillis());
        up.put(nk, m);

        activeRoomRef.child("seats").child(ok).onDisconnect().cancel();
        activeRoomRef.child("seats").updateChildren(up).addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                activeRoomRef.child("seats").child(nk).onDisconnect().removeValue();
                Toast.makeText(VoiceRoomActivity.this, "Moved Seat " + (oldIdx + 1) + " → " + (newIdx + 1), Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(VoiceRoomActivity.this, "Seat change failed", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void leaveSeat(int i) {
        String key = "seat_" + i;
        seatUserId.remove(key);
        seatUserName.remove(key);
        seatUserPhoto.remove(key);
        seatMuted.remove(key);
        updateSeatsUI();
        syncMicButtonVisual();
        DatabaseReference sRef = activeRoomRef.child("seats").child(key);
        sRef.onDisconnect().cancel();
        sRef.removeValue();
        Toast.makeText(this, "Left Seat " + (i + 1), Toast.LENGTH_SHORT).show();
    }

    private void kickSeat(int i) {
        String kickedName = seatUserName.get("seat_" + i);
        String kickedId = seatUserId.get("seat_" + i);
        if (kickedName != null && !kickedName.isEmpty()) {
            kickOutRecords.add("Seat " + (i + 1) + ": " + kickedName + " (" + (kickedId == null ? "" : kickedId) + ")");
        }
        activeRoomRef.child("seats").child("seat_" + i).removeValue();
        Toast.makeText(this, "Kicked from Seat", Toast.LENGTH_SHORT).show();
    }

    private void toggleMute(int i) {
        String k = "seat_" + i;
        boolean cur = Boolean.TRUE.equals(seatMuted.get(k));
        boolean nextMuted = !cur;
        seatMuted.put(k, nextMuted);
        updateSeatsUI();
        syncMicButtonVisual();
        activeRoomRef.child("seats").child(k).child("muted").setValue(nextMuted);
        Toast.makeText(this, nextMuted ? "Muted" : "Mic Unmuted", Toast.LENGTH_SHORT).show();
    }

    private void toggleLock(int i) {
        if (!amIOwner && !amIAdmin) {
            Toast.makeText(this, "Only Owner / Admin can lock seats", Toast.LENGTH_SHORT).show();
            return;
        }
        String k = "seat_" + i;
        boolean cur = Boolean.TRUE.equals(seatLocked.get(k));
        if (seatUserId.get(k) == null) {
            if (!cur) {
                Map<String, Object> m = new HashMap<>();
                m.put("userId", "");
                m.put("name", "");
                m.put("photo", "");
                m.put("muted", false);
                m.put("locked", true);
                activeRoomRef.child("seats").child(k).setValue(m);
            } else activeRoomRef.child("seats").child(k).removeValue();
        } else activeRoomRef.child("seats").child(k).child("locked").setValue(!cur);
        Toast.makeText(this, !cur ? "Seat Locked" : "Seat Unlocked", Toast.LENGTH_SHORT).show();
    }

    private void inviteToSeat(int idx) {
        if (!amIOwner && !amIAdmin) {
            Toast.makeText(this, "Only Owner / Admin can invite", Toast.LENGTH_SHORT).show();
            return;
        }
        BottomSheetDialog d = new BottomSheetDialog(this);
        LinearLayout lay = new LinearLayout(this);
        lay.setOrientation(LinearLayout.VERTICAL);
        lay.setPadding(30, 30, 30, 30);
        TextView t = new TextView(this);
        t.setText("Invite to Seat " + (idx + 1));
        t.setTextColor(0xFFFFFFFF);
        t.setTextSize(17);
        lay.addView(t);
        activeRoomRef.child("online_users").addListenerForSingleValueEvent(new ValueEventListener() {
            public void onDataChange(@NonNull DataSnapshot sn) {
                for (DataSnapshot c : sn.getChildren()) {
                    if (c.getKey() == null || c.getKey().equals(myId)) continue;
                    String n = c.child("name").getValue(String.class);
                    if (n == null) n = "User";
                    String ph = c.child("photo").getValue(String.class);
                    Button b = new Button(VoiceRoomActivity.this);
                    b.setText(n + " - ID: " + c.getKey());
                    final String fid = c.getKey(), fn = n, fph = ph == null ? "" : ph;
                    b.setOnClickListener(x -> {
                        Map<String, Object> m = new HashMap<>();
                        m.put("userId", fid);
                        m.put("name", fn);
                        m.put("photo", fph);
                        m.put("muted", false);
                        m.put("locked", false);
                        m.put("liveShowCoins", 0);
                        activeRoomRef.child("seats").child("seat_" + idx).setValue(m);
                        Toast.makeText(VoiceRoomActivity.this, fn + " invited", Toast.LENGTH_SHORT).show();
                        d.dismiss();
                    });
                    lay.addView(b);
                }
            }

            public void onCancelled(@NonNull DatabaseError e) {}
        });
        d.setContentView(lay);
        d.show();
    }

    private void loadGiftTargets(String pre) {
        giftTargets.clear();
        giftTargets.add(new GiftTargetEntry("ALL_MIC", "All Mic", ""));
        giftTargets.add(new GiftTargetEntry("ALL_ROOM", "All Room", ""));
        giftTargets.add(new GiftTargetEntry(myId, myName + " (You)", getMyPhoto()));
        selectedGiftTargetId = pre == null || pre.isEmpty() ? myId : pre;
        activeRoomRef.child("online_users").addListenerForSingleValueEvent(new ValueEventListener() {
            public void onDataChange(@NonNull DataSnapshot sn) {
                Set<String> seen = new HashSet<>();
                seen.add("ALL_MIC");
                seen.add("ALL_ROOM");
                seen.add(myId);
                for (DataSnapshot c : sn.getChildren()) {
                    if (c.getKey() == null || seen.contains(c.getKey())) continue;
                    seen.add(c.getKey());
                    String nm = c.child("name").getValue(String.class);
                    if (nm == null) nm = "User";
                    String ph = c.child("photo").getValue(String.class);
                    if (ph == null || ph.isEmpty()) ph = c.child("photoUrl").getValue(String.class);
                    giftTargets.add(new GiftTargetEntry(c.getKey(), nm, ph == null ? "" : ph));
                }
                for (GiftTargetEntry entry : giftTargets) {
                    if (entry.id.equals(selectedGiftTargetId)) selectedGiftTargetName = entry.name;
                }
            }

            public void onCancelled(@NonNull DatabaseError e) {}
        });
    }

    private void openGiftDialog(String tid, String tname) {
        BottomSheetDialog d = new BottomSheetDialog(this);
        LinearLayout lay = new LinearLayout(this);
        lay.setOrientation(LinearLayout.VERTICAL);
        lay.setPadding(30, 30, 30, 30);
        TextView bal = new TextView(this);
        bal.setText("💰 " + myWalletBalance + " Coins");
        bal.setTextColor(0xFFFFFFFF);
        bal.setTextSize(16);
        bal.setTypeface(null, Typeface.BOLD);
        currentGiftBalanceView = bal;
        lay.addView(bal);
        TextView tgt = new TextView(this);
        tgt.setText("To : " + (tname == null ? "" : tname));
        tgt.setTextColor(0xFFFFD700);
        tgt.setPadding(0, 16, 0, 16);
        lay.addView(tgt);
        selectedGiftCount = 1;
        selectedGiftName = "Rose";
        selectedGiftPrice = 10;
        loadGiftTargets(tid);
        String[] gn = {"Rose", "Heart", "Cake", "Diamond", "Car", "Crown", "Plane", "Castle"};
        String[] ge = {"🌹", "❤️", "🎂", "💎", "🚗", "👑", "✈️", "🏰"};
        int[] gp = {10, 50, 200, 100, 500, 1000, 2000, 5000};
        for (int i = 0; i < gn.length; i++) {
            final int idx = i;
            Button bb = new Button(this);
            bb.setText(ge[i] + " " + gn[i] + " - " + gp[i] + " Coins");
            bb.setOnClickListener(v -> {
                selectedGiftName = gn[idx];
                selectedGiftPrice = gp[idx];
                sendGiftNow(d, bal);
            });
            lay.addView(bb);
        }
        Button q = new Button(this);
        q.setText("Quantity : x" + selectedGiftCount);
        q.setOnClickListener(v -> {
            String[] o = {"x1", "x5", "x10"};
            new AlertDialog.Builder(this).setTitle("Quantity").setItems(o, (dd, w) -> {
                selectedGiftCount = w == 0 ? 1 : (w == 1 ? 5 : 10);
                q.setText("Quantity : x" + selectedGiftCount);
            }).show();
        });
        lay.addView(q);
        d.setOnDismissListener(dlg -> currentGiftBalanceView = null);
        d.setContentView(lay);
        d.show();
    }

    private void sendGiftNow(BottomSheetDialog d, TextView tvBal) {
        if (selectedGiftTargetId == null || selectedGiftTargetId.isEmpty()) {
            Toast.makeText(this, "Select a target", Toast.LENGTH_SHORT).show();
            return;
        }
        if ("ALL_MIC".equals(selectedGiftTargetId)) {
            List<GiftTargetEntry> tg = new ArrayList<>();
            for (int i = 0; i < MAX_SEATS; i++) {
                String uid = seatUserId.get("seat_" + i);
                if (uid != null && !uid.isEmpty()) {
                    String nm = seatUserName.get("seat_" + i);
                    String ph = seatUserPhoto.get("seat_" + i);
                    tg.add(new GiftTargetEntry(uid, nm == null ? "User" : nm, ph == null ? "" : ph));
                }
            }
            if (tg.isEmpty()) {
                Toast.makeText(this, "No one on Mic", Toast.LENGTH_SHORT).show();
                return;
            }
            doSend(tg, d, tvBal);
        } else if ("ALL_ROOM".equals(selectedGiftTargetId)) {
            activeRoomRef.child("online_users").addListenerForSingleValueEvent(new ValueEventListener() {
                public void onDataChange(@NonNull DataSnapshot sn) {
                    List<GiftTargetEntry> tg = new ArrayList<>();
                    for (DataSnapshot c : sn.getChildren()) {
                        String nm = c.child("name").getValue(String.class);
                        if (nm == null) nm = "User";
                        String ph = c.child("photo").getValue(String.class);
                        if (ph == null || ph.isEmpty()) ph = c.child("photoUrl").getValue(String.class);
                        tg.add(new GiftTargetEntry(c.getKey(), nm, ph == null ? "" : ph));
                    }
                    if (tg.isEmpty()) {
                        Toast.makeText(VoiceRoomActivity.this, "No one in Room", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    doSend(tg, d, tvBal);
                }

                public void onCancelled(@NonNull DatabaseError e) {}
            });
        } else {
            String tName = (selectedGiftTargetName == null || selectedGiftTargetName.isEmpty()) ? selectedGiftTargetId : selectedGiftTargetName;
            String tp = "";
            for (GiftTargetEntry gt : giftTargets) {
                if (gt.id.equals(selectedGiftTargetId)) tp = gt.photo == null ? "" : gt.photo;
            }
            List<GiftTargetEntry> tg = new ArrayList<>();
            tg.add(new GiftTargetEntry(selectedGiftTargetId, tName, tp));
            doSend(tg, d, tvBal);
        }
    }

    private void doSend(List<GiftTargetEntry> targets, BottomSheetDialog d, TextView tvBal) {
        long total = (long) selectedGiftPrice * selectedGiftCount * targets.size();
        long per = (long) selectedGiftPrice * selectedGiftCount;
        resolveKey(myId, senderKey -> {
            if (senderKey == null || senderKey.isEmpty()) {
                Toast.makeText(this, "Wallet not found", Toast.LENGTH_SHORT).show();
                return;
            }
            DatabaseReference sr = FirebaseDatabase.getInstance().getReference("users").child(senderKey);
            sr.addListenerForSingleValueEvent(new ValueEventListener() {
                public void onDataChange(@NonNull DataSnapshot ss) {
                    long real = readWallet(ss);
                    if (real < total) {
                        Toast.makeText(VoiceRoomActivity.this, "Not enough Coins! Need " + total + " - You have " + real, Toast.LENGTH_LONG).show();
                        return;
                    }
                    boolean hasSelf = false;
                    for (GiftTargetEntry tt : targets) if (myId.equals(tt.id)) hasSelf = true;
                    long selfEx = hasSelf ? (per * 30) / 100 : 0;
                    long fin = real - total + selfEx;
                    long curSend = getLong(ss, "sending");
                    long curTotSend = getLong(ss, "totalSending");
                    if (curTotSend == 0) curTotSend = curSend;
                    int wealth = calcLevel(curTotSend + total);
                    Map<String, Object> su = new HashMap<>();
                    su.put("coins", fin);
                    su.put("coinBalance", fin);
                    su.put("walletCoins", fin);
                    su.put("sendingCoins", fin);
                    su.put("sending", curSend + total);
                    su.put("totalSending", curTotSend + total);
                    su.put("wealthLevel", wealth);
                    su.put("level", String.valueOf(wealth));
                    if (hasSelf) {
                        su.put("receiving", getLong(ss, "receiving") + per);
                        su.put("totalReceiving", getLong(ss, "totalReceiving") + per);
                        su.put("charmLevel", calcLevel(getLong(ss, "totalReceiving") + per));
                        recordMonthly(senderKey, per);
                        updateSeatCoins(myId, per);
                    }
                    sr.updateChildren(su);
                    myWalletBalance = fin;
                    myLevel = String.valueOf(wealth);
                    if (tvBal != null) tvBal.setText("💰 " + fin + " Coins");
                    for (GiftTargetEntry t : targets) {
                        postOneGift(t, per);
                    }
                    Toast.makeText(VoiceRoomActivity.this, "Gift " + selectedGiftName + " x" + selectedGiftCount + " sent 🎁", Toast.LENGTH_SHORT).show();
                    if (d != null) d.dismiss();
                }

                public void onCancelled(@NonNull DatabaseError e) {
                    Toast.makeText(VoiceRoomActivity.this, "Wallet error", Toast.LENGTH_SHORT).show();
                }
            });
        });
    }

    private void postOneGift(GiftTargetEntry t, long per) {
        String tid = t.id;
        String tname = t.name;
        String tphoto = t.photo == null ? "" : t.photo;
        if (tphoto.isEmpty() && myId.equals(tid)) tphoto = getMyPhoto();
        Map<String, Object> gm = new HashMap<>();
        gm.put("roomId", roomId);
        gm.put("roomOwnerId", roomOwnerId);
        gm.put("senderId", myId);
        gm.put("senderName", myName);
        gm.put("senderPhoto", getMyPhoto());
        gm.put("senderCountry", myCountry);
        gm.put("senderLevel", myLevel);
        gm.put("category", "Gift");
        gm.put("msg", "🎁 " + myName + " sent " + selectedGiftCount + "x " + selectedGiftName + " to " + tname);
        gm.put("time", System.currentTimeMillis());
        gm.put("giftName", selectedGiftName);
        gm.put("giftCount", selectedGiftCount);
        gm.put("giftPrice", selectedGiftPrice);
        gm.put("targetId", tid);
        gm.put("targetName", tname);
        activeRoomRef.child("chats").push().setValue(gm);

        Map<String, Object> eff = new HashMap<>();
        eff.put("senderId", myId);
        eff.put("senderName", myName);
        eff.put("senderPhoto", getMyPhoto());
        eff.put("targetId", tid);
        eff.put("targetName", tname);
        eff.put("targetPhoto", tphoto);
        eff.put("giftName", selectedGiftName);
        eff.put("giftCount", selectedGiftCount);
        eff.put("giftPrice", selectedGiftPrice);
        eff.put("time", System.currentTimeMillis());
        activeRoomRef.child("gift_effects").push().setValue(eff);

        addRanking("daily", tid, tname, tphoto, per);
        addRanking("weekly", tid, tname, tphoto, per);
        addRanking("monthly", tid, tname, tphoto, per);
        if (myId.equals(tid)) return;
        updateSeatCoins(tid, per);
        giveCoinsTo(tid, per);
    }

    private void addRanking(String tab, String tid, String tname, String tphoto, long per) {
        activeRoomRef.child("ranking").child(tab).child(tid).get().addOnSuccessListener(rs -> {
            long prev = getLong(rs, "coins");
            Map<String, Object> ru = new HashMap<>();
            ru.put("coins", prev + per);
            ru.put("name", tname);
            ru.put("photo", tphoto);
            activeRoomRef.child("ranking").child(tab).child(tid).updateChildren(ru);
        });
    }

    private void giveCoinsTo(String tid, long per) {
        resolveKey(tid, rk -> {
            if (rk == null || rk.isEmpty()) return;
            recordMonthly(rk, per);
            FirebaseDatabase.getInstance().getReference("users").child(rk).get().addOnSuccessListener(rs -> {
                long rw = readWallet(rs);
                long ex = (per * 30) / 100;
                long nrw = rw + ex;
                long cr = getLong(rs, "receiving");
                long ctr = getLong(rs, "totalReceiving");
                long ntr = ctr + per;
                if (ntr == per && ctr == 0) ntr = cr + per;
                Map<String, Object> ru = new HashMap<>();
                ru.put("coins", nrw);
                ru.put("coinBalance", nrw);
                ru.put("walletCoins", nrw);
                ru.put("sendingCoins", nrw);
                ru.put("receiving", cr + per);
                ru.put("totalReceiving", ntr);
                ru.put("targetCoins", getLong(rs, "targetCoins") + per);
                ru.put("totalTargetCoins", getLong(rs, "totalTargetCoins") + per);
                ru.put("charmLevel", calcLevel(ntr));
                FirebaseDatabase.getInstance().getReference("users").child(rk).updateChildren(ru);
            });
        });
    }

    private void recordMonthly(String uid, long coins) {
        if (uid == null || uid.isEmpty() || coins <= 0) return;
        try {
            DatabaseReference r = FirebaseDatabase.getInstance().getReference("users").child(uid).child("monthly").child(monthKey()).child("receivedCoins");
            r.runTransaction(new Transaction.Handler() {
                @NonNull
                public Transaction.Result doTransaction(@NonNull MutableData cur) {
                    long old = 0;
                    try {
                        if (cur.getValue() != null) old = Long.parseLong(String.valueOf(cur.getValue()));
                    } catch (Exception ignored) {}
                    cur.setValue(old + coins);
                    return Transaction.success(cur);
                }

                public void onComplete(DatabaseError e, boolean c, DataSnapshot s) {}
            });
        } catch (Exception ignored) {}
    }

    private void updateSeatCoins(String pid, long coins) {
        if (pid == null || pid.isEmpty() || coins <= 0 || activeRoomRef == null) return;
        try {
            int idx = -1;
            for (int i = 0; i < MAX_SEATS; i++) if (pid.equals(seatUserId.get("seat_" + i))) {
                idx = i;
                break;
            }
            if (idx == -1) return;
            activeRoomRef.child("seats").child("seat_" + idx).child("liveShowCoins").runTransaction(new Transaction.Handler() {
                @NonNull
                public Transaction.Result doTransaction(@NonNull MutableData cur) {
                    long old = 0;
                    try {
                        if (cur.getValue() != null) old = Long.parseLong(String.valueOf(cur.getValue()));
                    } catch (Exception ignored) {}
                    cur.setValue(old + coins);
                    return Transaction.success(cur);
                }

                public void onComplete(DatabaseError e, boolean c, DataSnapshot s) {}
            });
        } catch (Exception ignored) {}
    }

    private void listenGiftEffects() {
        if (giftEffectListener != null && giftEffectQuery != null) {
            try {
                giftEffectQuery.removeEventListener(giftEffectListener);
            } catch (Exception ignored) {}
        }
        giftEffectQuery = activeRoomRef.child("gift_effects").orderByChild("time").startAt(chatSessionStartTime);
        giftEffectListener = new ChildEventListener() {
            public void onChildAdded(@NonNull DataSnapshot sn, String p) {
                if (!sn.exists()) return;
                String key = sn.getKey();
                if (key != null && seenGiftEffectIds.contains(key)) return;
                if (key != null) seenGiftEffectIds.add(key);
                Long t = sn.child("time").getValue(Long.class);
                if (t != null && t < chatSessionStartTime - 2000) return;
                int cnt = 1;
                Object cVal = sn.child("giftCount").getValue();
                if (cVal instanceof Number) cnt = ((Number) cVal).intValue();
                else if (cVal != null) {
                    try {
                        cnt = Integer.parseInt(String.valueOf(cVal));
                    } catch (Exception ignored) {}
                }
                showGiftAnim(
                    sn.child("senderName").getValue(String.class) == null ? "User" : sn.child("senderName").getValue(String.class),
                    sn.child("targetName").getValue(String.class) == null ? "User" : sn.child("targetName").getValue(String.class),
                    sn.child("targetId").getValue(String.class) == null ? "" : sn.child("targetId").getValue(String.class),
                    sn.child("giftName").getValue(String.class) == null ? "Rose" : sn.child("giftName").getValue(String.class),
                    cnt
                );
            }

            public void onChildChanged(@NonNull DataSnapshot s, String p) {}
            public void onChildRemoved(@NonNull DataSnapshot s) {}
            public void onChildMoved(@NonNull DataSnapshot s, String p) {}
            public void onCancelled(@NonNull DatabaseError e) {}
        };
        giftEffectQuery.addChildEventListener(giftEffectListener);
    }

    private void showGiftAnim(String sN, String rN, String rId, String gN, int cnt) {
        try {
            FrameLayout decor = (FrameLayout) getWindow().getDecorView();
            FrameLayout overlay = new FrameLayout(this);
            overlay.setLayoutParams(new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
            overlay.setClickable(false);
            decor.addView(overlay);
            int ti = -1;
            for (int i = 0; i < MAX_SEATS; i++) if (rId != null && rId.equals(seatUserId.get("seat_" + i))) {
                ti = i;
                break;
            }
            View tv = ti != -1 ? seatViews[ti] : null;
            LinearLayout box = new LinearLayout(this);
            box.setOrientation(LinearLayout.VERTICAL);
            box.setGravity(Gravity.CENTER);
            box.setPadding(40, 30, 40, 30);
            GradientDrawable bg = new GradientDrawable();
            bg.setColors(new int[]{0xFF7B1FA2, 0xFFFF4081, 0xFFFFD700});
            bg.setOrientation(GradientDrawable.Orientation.TL_BR);
            bg.setCornerRadius(40);
            box.setBackground(bg);
            TextView big = new TextView(this);
            big.setText(giftEmoji(gN));
            big.setTextSize(110);
            big.setGravity(Gravity.CENTER);
            box.addView(big);
            TextView t1 = new TextView(this);
            t1.setText(sN + "  ➡️  " + rN);
            t1.setTextColor(0xFFFFFFFF);
            t1.setTextSize(17);
            t1.setTypeface(null, Typeface.BOLD);
            t1.setGravity(Gravity.CENTER);
            box.addView(t1);
            TextView t2 = new TextView(this);
            t2.setText(cnt + "x " + gN + "  •  ID: " + rId);
            t2.setTextColor(0xFFFFD700);
            t2.setTextSize(18);
            t2.setTypeface(null, Typeface.BOLD);
            t2.setGravity(Gravity.CENTER);
            box.addView(t2);
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT);
            lp.gravity = Gravity.CENTER;
            overlay.addView(box, lp);
            box.post(() -> {
                int sw = decor.getWidth(), sh = decor.getHeight(), bw = box.getWidth(), bh = box.getHeight();
                float sx = -bw, sy = sh * 0.35f, ex, ey;
                if (tv != null) {
                    int[] loc = new int[2];
                    tv.getLocationOnScreen(loc);
                    ex = loc[0] + tv.getWidth() / 2f - bw / 2f;
                    ey = loc[1] + tv.getHeight() / 2f - bh / 2f - 100;
                } else {
                    ex = sw - bw - 40;
                    ey = sh * 0.22f;
                }
                box.setX(sx);
                box.setY(sy);
                box.setScaleX(0.5f);
                box.setScaleY(0.5f);
                box.setAlpha(0f);
                box.animate().alpha(1f).scaleX(1.2f).scaleY(1.2f).x(sw / 2f - bw / 2f).y(sh / 2f - bh / 2f).setDuration(600)
                    .withEndAction(() -> box.animate().scaleX(1f).scaleY(1f).x(ex).y(ey).setDuration(900)
                        .withEndAction(() -> box.animate().scaleX(1.5f).scaleY(1.5f).alpha(0f).setDuration(500)
                            .withEndAction(() -> {
                                try {
                                    decor.removeView(overlay);
                                } catch (Exception ignored) {}
                            }).start()).start()).start();
            });
        } catch (Exception ignored) {}
    }

    private void listenEntry() {
        if (entryListener != null && activeRoomRef != null) {
            try {
                activeRoomRef.child("online_users").removeEventListener(entryListener);
            } catch (Exception ignored) {}
        }
        entryListener = new ChildEventListener() {
            public void onChildAdded(@NonNull DataSnapshot sn, String p) {
                if (sn.getKey() == null || sn.getKey().equals(myId)) return;
                String n = sn.child("name").getValue(String.class);
                if (n == null || n.trim().isEmpty()) n = "User";
                showVipEntry(sn.getKey(), n);
                String entryKey = "entry_" + sn.getKey() + "_" + System.currentTimeMillis();
                recordAndRenderChatItem(entryKey, "Notice", "System", "", "", "1", n + " entered the room");
            }

            public void onChildChanged(@NonNull DataSnapshot s, String p) {}
            public void onChildRemoved(@NonNull DataSnapshot s) {}
            public void onChildMoved(@NonNull DataSnapshot s, String p) {}
            public void onCancelled(@NonNull DatabaseError e) {}
        };
        activeRoomRef.child("online_users").addChildEventListener(entryListener);
    }

    private void showVipEntry(String uid, String name) {
        fetchVip(uid, vip -> {
            try {
                if (layoutEntryEffect != null && vip >= 1 && vip <= 8) {
                    if (entryShowing) return;
                    entryShowing = true;
                    if (txtEntryName != null) txtEntryName.setText(vipEmoji(vip) + "  " + name);
                    if (txtEntryVipName != null) txtEntryVipName.setText("VIP " + vip + " • " + vipName(vip));
                    if (imgEntryVip != null) {
                        int dr = vipDrawable(vip);
                        if (dr != 0) imgEntryVip.setImageResource(dr);
                        else imgEntryVip.setImageDrawable(null);
                    }
                    layoutEntryEffect.setVisibility(View.VISIBLE);
                    layoutEntryEffect.setAlpha(0f);
                    layoutEntryEffect.setScaleX(0.8f);
                    layoutEntryEffect.setScaleY(0.8f);
                    layoutEntryEffect.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(400).start();
                    layoutEntryEffect.postDelayed(() -> {
                        try {
                            layoutEntryEffect.animate().alpha(0f).setDuration(400).withEndAction(() -> {
                                layoutEntryEffect.setVisibility(View.GONE);
                                entryShowing = false;
                            }).start();
                        } catch (Exception ignored) {
                            entryShowing = false;
                        }
                    }, 3200);
                    layoutEntryEffect.setOnClickListener(v -> {
                        layoutEntryEffect.setVisibility(View.GONE);
                        entryShowing = false;
                    });
                }
            } catch (Exception ignored) {}
        });
    }

    private void markOnline() {
        String ph = getMyPhoto();
        myPhoto = ph;
        Map<String, Object> m = new HashMap<>();
        m.put("name", myName);
        m.put("photo", ph);
        m.put("photoUrl", ph);
        m.put("country", myCountry);
        m.put("gender", myGender == null ? "" : myGender);
        m.put("level", myLevel);
        m.put("id", myId);
        m.put("roomId", roomId);
        m.put("roomOwnerId", roomOwnerId);
        DatabaseReference userOnlineRef = activeRoomRef.child("online_users").child(myId);
        userOnlineRef.setValue(m);
        userOnlineRef.onDisconnect().removeValue();
    }

    @Override
    protected void onResume() {
        super.onResume();
        try {
            if (activeRoomRef != null && myId != null && !myId.isEmpty()) {
                Map<String, Object> u = new HashMap<>();
                u.put("name", myName);
                u.put("photo", getMyPhoto());
                u.put("level", myLevel);
                u.put("id", myId);
                u.put("roomId", roomId);
                u.put("roomOwnerId", roomOwnerId);
                DatabaseReference userOnlineRef = activeRoomRef.child("online_users").child(myId);
                userOnlineRef.updateChildren(u);
                userOnlineRef.onDisconnect().removeValue();
            }
        } catch (Exception ignored) {}
    }

    private void listenOnlineCount() {
        if (onlineCountListener != null && activeRoomRef != null) {
            try {
                activeRoomRef.child("online_users").removeEventListener(onlineCountListener);
            } catch (Exception ignored) {}
        }
        onlineCountListener = new ValueEventListener() {
            public void onDataChange(@NonNull DataSnapshot sn) {
                TextView tv = findViewById(R.id.textOnlineCount);
                long cnt = Math.max(1L, sn.getChildrenCount());
                if (tv != null) tv.setText(String.valueOf(cnt));
            }

            public void onCancelled(@NonNull DatabaseError e) {}
        };
        activeRoomRef.child("online_users").addValueEventListener(onlineCountListener);
    }

    private void openChatInput() {
        BottomSheetDialog d = new BottomSheetDialog(this);
        LinearLayout lay = new LinearLayout(this);
        lay.setOrientation(LinearLayout.VERTICAL);
        lay.setPadding(24, 24, 24, 28);
        lay.setBackground(pillDrawable(0xFF18191E, 24f));

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        EditText et = new EditText(this);
        et.setLayoutParams(new LinearLayout.LayoutParams(0, (int) dp(42), 1f));
        et.setHint("Type your words here...");
        et.setTextColor(0xFFFFFFFF);
        et.setHintTextColor(0xFFAAAAAA);
        et.setPadding((int) dp(14), 0, (int) dp(14), 0);
        et.setBackground(pillDrawable(0x24FFFFFF, 21f));
        row.addView(et);

        TextView send = new TextView(this);
        LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams((int) dp(40), (int) dp(40));
        sLp.leftMargin = (int) dp(8);
        send.setLayoutParams(sLp);
        send.setText("↑");
        send.setTextColor(0xFF111111);
        send.setTextSize(18f);
        send.setTypeface(null, Typeface.BOLD);
        send.setGravity(Gravity.CENTER);
        send.setBackground(pillDrawable(0xFFFFD700, 20f));
        send.setOnClickListener(x -> {
            String msg = et.getText().toString().trim();
            if (msg.isEmpty()) return;
            sendRoomChatMessage(msg);
            d.dismiss();
        });
        row.addView(send);

        lay.addView(row);
        d.setContentView(lay);
        d.show();
    }

    private void openOnlineList() {
        BottomSheetDialog d = new BottomSheetDialog(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding((int) dp(18), (int) dp(16), (int) dp(18), (int) dp(24));
        GradientDrawable bg = new GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{0xFF23252C, 0xFF141519}
        );
        bg.setCornerRadii(new float[]{dp(28), dp(28), dp(28), dp(28), 0, 0, 0, 0});
        root.setBackground(bg);

        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);

        TextView t = new TextView(this);
        t.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        t.setText("Online list");
        t.setTextColor(0xFFFFFFFF);
        t.setTextSize(17f);
        t.setTypeface(null, Typeface.BOLD);
        t.setGravity(Gravity.CENTER);
        topBar.addView(t);

        TextView closeBtn = new TextView(this);
        closeBtn.setText("✕");
        closeBtn.setTextColor(0xFFD0D3D8);
        closeBtn.setTextSize(18f);
        closeBtn.setPadding((int) dp(10), (int) dp(4), (int) dp(6), (int) dp(4));
        closeBtn.setOnClickListener(v -> d.dismiss());
        topBar.addView(closeBtn);
        root.addView(topBar);

        ScrollView sv = new ScrollView(this);
        LinearLayout.LayoutParams svLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, (int) dp(340)
        );
        svLp.topMargin = (int) dp(12);
        sv.setLayoutParams(svLp);

        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        sv.addView(list);
        root.addView(sv);

        d.setContentView(root);
        d.show();

        activeRoomRef.child("online_users").addListenerForSingleValueEvent(new ValueEventListener() {
            public void onDataChange(@NonNull DataSnapshot sn) {
                list.removeAllViews();
                List<DataSnapshot> items = new ArrayList<>();
                boolean hasMe = false;
                for (DataSnapshot c : sn.getChildren()) {
                    if (c.getKey() == null) continue;
                    items.add(c);
                    if (c.getKey().equals(myId)) hasMe = true;
                }

                if (!hasMe && myId != null && !myId.isEmpty()) {
                    addOnlineRowCard(list, 1, myId, myName, getMyPhoto(), myCountry, myLevel, d);
                }

                int startIdx = (!hasMe && myId != null && !myId.isEmpty()) ? 2 : 1;
                for (int i = 0; i < items.size(); i++) {
                    DataSnapshot c = items.get(i);
                    String uid = c.getKey();
                    Object rawName = c.child("name").getValue();
                    String n = (rawName == null || String.valueOf(rawName).trim().isEmpty()) ? "User" : String.valueOf(rawName).trim();
                    String co = c.child("country").getValue(String.class);
                    String lv = c.child("level").getValue() == null ? "1" : String.valueOf(c.child("level").getValue());
                    String ph = c.child("photo").getValue(String.class);
                    if (ph == null || ph.isEmpty()) ph = c.child("photoUrl").getValue(String.class);
                    addOnlineRowCard(list, startIdx + i, uid, n, ph == null ? "" : ph, co == null ? "" : co, lv, d);
                }
            }

            public void onCancelled(@NonNull DatabaseError e) {}
        });
    }

    private void addOnlineRowCard(LinearLayout parent, int serial, String uid, String name, String photo, String country, String level, BottomSheetDialog parentSheet) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding((int) dp(10), (int) dp(8), (int) dp(10), (int) dp(8));
        row.setBackground(pillDrawable(0x18FFFFFF, 16f));

        LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        rLp.bottomMargin = (int) dp(8);
        row.setLayoutParams(rLp);

        TextView idxTv = new TextView(this);
        idxTv.setText(serial + ".");
        idxTv.setTextColor(0xFFFFD700);
        idxTv.setTextSize(13f);
        idxTv.setTypeface(null, Typeface.BOLD);
        idxTv.setPadding(0, 0, (int) dp(8), 0);
        row.addView(idxTv);

        ImageView iv = new ImageView(this);
        LinearLayout.LayoutParams iLp = new LinearLayout.LayoutParams((int) dp(44), (int) dp(44));
        iLp.rightMargin = (int) dp(10);
        iv.setLayoutParams(iLp);
        loadPhoto(iv, photo);
        row.addView(iv);

        LinearLayout info = new LinearLayout(this);
        info.setOrientation(LinearLayout.VERTICAL);
        info.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView nmTv = new TextView(this);
        nmTv.setText(name + (country.isEmpty() ? "" : "  " + flag(country)));
        nmTv.setTextColor(0xFFFFFFFF);
        nmTv.setTextSize(14f);
        nmTv.setTypeface(null, Typeface.BOLD);
        nmTv.setMaxLines(1);
        info.addView(nmTv);

        TextView subTv = new TextView(this);
        subTv.setText("ID: " + uid + "  •  Lv." + level);
        subTv.setTextColor(0xFFB8BCC8);
        subTv.setTextSize(11.5f);
        subTv.setPadding(0, (int) dp(2), 0, 0);
        info.addView(subTv);

        row.addView(info);
        row.setOnClickListener(v -> {
            parentSheet.dismiss();
            openMiniProfile(uid, name, photo);
        });
        parent.addView(row);
    }

    private void openMiniProfile(String tid, String tname, String tphoto) {
        BottomSheetDialog d = new BottomSheetDialog(this);
        LinearLayout lay = new LinearLayout(this);
        lay.setOrientation(LinearLayout.VERTICAL);
        lay.setPadding(40, 40, 40, 40);
        lay.setGravity(Gravity.CENTER);
        ImageView iv = new ImageView(this);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(180, 180);
        lp.gravity = Gravity.CENTER;
        iv.setLayoutParams(lp);
        loadPhoto(iv, tphoto == null ? "" : tphoto);
        lay.addView(iv);
        TextView nm = new TextView(this);
        nm.setText(tname == null ? "User" : tname);
        nm.setTextColor(0xFFFFFFFF);
        nm.setTextSize(20);
        nm.setTypeface(null, Typeface.BOLD);
        nm.setGravity(Gravity.CENTER);
        lay.addView(nm);
        TextView id = new TextView(this);
        id.setText("ID: " + tid + "  📋");
        id.setTextColor(0xFFFFD700);
        id.setGravity(Gravity.CENTER);
        id.setOnClickListener(x -> {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("ID", tid));
            Toast.makeText(this, "ID Copied", Toast.LENGTH_SHORT).show();
        });
        lay.addView(id);
        TextView vipT = new TextView(this);
        vipT.setTextColor(0xFFFFD700);
        vipT.setGravity(Gravity.CENTER);
        lay.addView(vipT);
        fetchVip(tid, vip -> {
            if (vip >= 1 && vip <= 8) vipT.setText(vipEmoji(vip) + " VIP " + vip + " • " + vipName(vip));
            else vipT.setText("");
        });
        Button gift = new Button(this);
        gift.setText("🎁 Send Gift");
        gift.setOnClickListener(x -> {
            d.dismiss();
            openGiftDialog(tid, tname);
        });
        lay.addView(gift);
        Button add = new Button(this);
        add.setText("Add Friend");
        add.setOnClickListener(x -> {
            if (tid.equals(myId)) {
                Toast.makeText(this, "This is you", Toast.LENGTH_SHORT).show();
                return;
            }
            resolveKey(tid, tk -> {
                resolveKey(myId, mk -> {
                    if (tk.isEmpty() || mk.isEmpty()) return;
                    Map<String, Object> fr = new HashMap<>();
                    fr.put("fromId", myId);
                    fr.put("fromKey", mk);
                    fr.put("fromName", myName);
                    fr.put("fromPhoto", getMyPhoto());
                    fr.put("status", "pending");
                    fr.put("time", System.currentTimeMillis());
                    FirebaseDatabase.getInstance().getReference("users").child(tk).child("friendRequests").child(mk).setValue(fr);
                    FirebaseDatabase.getInstance().getReference("users").child(mk).child("sentFriendRequests").child(tk).setValue(fr);
                    Toast.makeText(this, "Friend Request Sent", Toast.LENGTH_SHORT).show();
                });
            });
        });
        lay.addView(add);
        Button follow = new Button(this);
        follow.setText("Follow ❤️");
        follow.setOnClickListener(x -> {
            if (tid.equals(myId)) {
                Toast.makeText(this, "This is you", Toast.LENGTH_SHORT).show();
                return;
            }
            resolveKey(tid, tk -> {
                resolveKey(myId, mk -> {
                    if (tk.isEmpty() || mk.isEmpty()) return;
                    FirebaseDatabase.getInstance().getReference("users").child(mk).child("following").child(tk).setValue(true);
                    FirebaseDatabase.getInstance().getReference("users").child(tk).child("followers").child(mk).setValue(true);
                    Toast.makeText(this, "Followed " + tname + " ❤️", Toast.LENGTH_SHORT).show();
                });
            });
        });
        lay.addView(follow);
        d.setContentView(lay);
        d.show();
    }

    private void openHeaderPopup() {
        BottomSheetDialog d = new BottomSheetDialog(this);
        LinearLayout lay = new LinearLayout(this);
        lay.setOrientation(LinearLayout.VERTICAL);
        lay.setPadding(40, 40, 40, 40);
        ImageView iv = new ImageView(this);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(200, 200);
        lp.gravity = Gravity.CENTER;
        iv.setLayoutParams(lp);
        loadRoomPhoto(iv);
        lay.addView(iv);
        TextView n = new TextView(this);
        n.setText(roomTitleText != null ? roomTitleText.getText().toString() : "Room");
        n.setTextColor(0xFFFFFFFF);
        n.setTextSize(20);
        n.setTypeface(null, Typeface.BOLD);
        n.setGravity(Gravity.CENTER);
        lay.addView(n);
        TextView id = new TextView(this);
        id.setText("ID: " + roomOwnerId + " 📋");
        id.setTextColor(0xFFFFD700);
        id.setGravity(Gravity.CENTER);
        id.setOnClickListener(x -> {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("Room ID", roomOwnerId));
            Toast.makeText(this, "ID Copied", Toast.LENGTH_SHORT).show();
        });
        lay.addView(id);
        TextView ann = new TextView(this);
        ann.setText(currentAnnouncement.isEmpty() ? "" : currentAnnouncement);
        ann.setTextColor(0xFFAAAAAA);
        ann.setGravity(Gravity.CENTER);
        if (!currentAnnouncement.isEmpty()) lay.addView(ann);
        Button rw = new Button(this);
        rw.setText("🏆 Reward Event");
        rw.setOnClickListener(x -> openReward());
        lay.addView(rw);
        Button mem = new Button(this);
        mem.setText("Members");
        mem.setOnClickListener(x -> {
            d.dismiss();
            openOnlineList();
        });
        lay.addView(mem);
        d.setContentView(lay);
        d.show();
    }

    private void openReward() {
        new AlertDialog.Builder(this).setTitle("Reward Event").setMessage("🏆 Room Reward Event\n\nWeekly Contribution\nEvery Monday 00:00 (GMT+3)\nClaim directly to Wallet\n\n3.0M Sending = 150K Reward\n6.0M Sending = 300K Reward\n10.0M Sending = 500K Reward\n14.0M Sending = 700K Reward\n20.0M Sending = 1.0M Reward\n30.0M Sending = 2.0M Reward\n50.0M Sending = 4.0M Reward\n100.0M Sending = 9.0M Reward\n200.0M Sending = 19.0M Reward\n500.0M Sending = 49.0M Reward\n\nRule: 3M - 20M = 5%, After 20M = 10%").setPositiveButton("OK", null).show();
    }

    private void showPowerMenu() {
        new AlertDialog.Builder(this).setTitle("Room Options").setItems(new String[]{"Minimize", "Exit Room"}, (dialog, w) -> {
            if (w == 0) {
                isExiting = false;
                finish();
            } else {
                isExiting = true;
                resetLocalSessionChatOnExit();
                finish();
            }
        }).setNegativeButton("Cancel", null).show();
    }

    private void checkRole() {
        amIOwner = myId.equals(roomOwnerId);
        activeRoomRef.child("admins").child(myId).addListenerForSingleValueEvent(new ValueEventListener() {
            public void onDataChange(@NonNull DataSnapshot sn) {
                amIAdmin = sn.exists() && Boolean.TRUE.equals(sn.getValue(Boolean.class));
                updateOwnerUI();
            }

            public void onCancelled(@NonNull DatabaseError e) {
                updateOwnerUI();
            }
        });
        updateOwnerUI();
    }

    private void updateOwnerUI() {
        if (layoutOwnerTools != null) layoutOwnerTools.setVisibility(View.GONE);
        if (btnRoomSet != null) btnRoomSet.setVisibility(amIOwner || amIAdmin ? View.VISIBLE : View.GONE);
        if (btnRoomEdit != null) {
            btnRoomEdit.setVisibility(amIOwner ? View.VISIBLE : View.GONE);
            btnRoomEdit.setOnClickListener(v -> openRoomSet());
        }
    }

    private void applyHeader(DataSnapshot sn) {
        if (!sn.exists()) return;
        try {
            String n = null;
            if (sn.child("roomName").getValue() != null) n = String.valueOf(sn.child("roomName").getValue()).trim();
            if (n == null || n.isEmpty()) {
                if (sn.child("name").getValue() != null) n = String.valueOf(sn.child("name").getValue()).trim();
            }
            String ph = null;
            if (sn.child("roomPhoto").getValue() != null) ph = String.valueOf(sn.child("roomPhoto").getValue()).trim();
            if ((ph == null || ph.isEmpty()) && sn.child("roomOwnerImage").getValue() != null) ph = String.valueOf(sn.child("roomOwnerImage").getValue()).trim();
            String an = null;
            if (sn.child("announcement").getValue() != null) an = String.valueOf(sn.child("announcement").getValue()).trim();
            if ((an == null || an.isEmpty()) && sn.child("roomBio").getValue() != null) an = String.valueOf(sn.child("roomBio").getValue()).trim();
            String th = null;
            if (sn.child("theme").getValue() != null) th = String.valueOf(sn.child("theme").getValue()).trim();
            String lb = null;
            if (sn.child("roomLabel").getValue() != null) lb = String.valueOf(sn.child("roomLabel").getValue()).trim();
            Boolean lk = sn.child("locked").getValue(Boolean.class);
            String pw = sn.child("password").getValue(String.class);

            if (lk != null) isRoomLocked = lk;
            if (pw != null) roomPassword = pw;
            if (n != null && !n.isEmpty()) {
                if (tvRoomName != null) tvRoomName.setText(n);
                if (roomTitleText != null) roomTitleText.setText(n);
            }
            if (ph != null && !ph.isEmpty() && !ph.equals("null") && !ph.startsWith("content://")) {
                currentRoomPhotoUrl = ph;
                if (roomHeaderProfileImg != null) loadRoomPhoto(roomHeaderProfileImg);
            }
            if (an != null) {
                syncAnnouncementNotice(an);
            }
            if (th != null && !th.isEmpty()) applyTheme(th);
            if (lb != null && !lb.isEmpty()) selectedLabel = lb;
            String finalName = (roomTitleText != null && roomTitleText.getText() != null)
                ? roomTitleText.getText().toString()
                : (n == null ? "" : n);
            saveCache(finalName, currentRoomPhotoUrl, currentAnnouncement, selectedTheme, selectedLabel);
        } catch (Exception ignored) {}
    }

    private void loadRoomInfo() {
        if (roomMetaListener != null && roomMetaRef != null) {
            try {
                roomMetaRef.removeEventListener(roomMetaListener);
            } catch (Exception ignored) {}
        }
        if (activeRoomMetaListener != null && activeRoomRef != null) {
            try {
                activeRoomRef.removeEventListener(activeRoomMetaListener);
            } catch (Exception ignored) {}
        }

        roomMetaListener = new ValueEventListener() {
            public void onDataChange(@NonNull DataSnapshot sn) {
                if (sn.exists()) applyHeader(sn);
            }

            public void onCancelled(@NonNull DatabaseError e) {}
        };
        roomMetaRef.addValueEventListener(roomMetaListener);

        activeRoomMetaListener = new ValueEventListener() {
            public void onDataChange(@NonNull DataSnapshot a) {
                if (a.exists()) applyHeader(a);
            }

            public void onCancelled(@NonNull DatabaseError e) {}
        };
        activeRoomRef.addValueEventListener(activeRoomMetaListener);
    }

    private void syncPhoto() {
        resolveKey(myId, key -> {
            if (key == null || key.isEmpty()) return;
            FirebaseDatabase.getInstance().getReference("users").child(key).addListenerForSingleValueEvent(new ValueEventListener() {
                public void onDataChange(@NonNull DataSnapshot ds) {
                    String p = null;
                    if (ds.child("photoUrl").getValue() != null) p = String.valueOf(ds.child("photoUrl").getValue());
                    if ((p == null || p.isEmpty()) && ds.child("photo").getValue() != null) p = String.valueOf(ds.child("photo").getValue());
                    if ((p == null || p.isEmpty()) && ds.child("photoBase64").getValue() != null) p = String.valueOf(ds.child("photoBase64").getValue());
                    if (p != null && !p.isEmpty() && !p.equals("null")) {
                        myPhoto = p;
                        prefs.edit().putString("USER_PHOTO", p).putString("PROFILE_PHOTO", p).apply();
                        Map<String, Object> u = new HashMap<>();
                        u.put("photo", p);
                        u.put("photoUrl", p);
                        activeRoomRef.child("online_users").child(myId).updateChildren(u);
                    }
                    String hw = null;
                    if (ds.child("headwearImage").getValue() != null) hw = String.valueOf(ds.child("headwearImage").getValue());
                    if ((hw == null || hw.isEmpty()) && ds.child("headwearUrl").getValue() != null) hw = String.valueOf(ds.child("headwearUrl").getValue());
                    if (hw != null && !hw.isEmpty()) {
                        prefs.edit().putString("HEADWEAR_IMAGE", hw).apply();
                        if (roomHeaderHeadwearImg != null) loadHeadwear(roomHeaderHeadwearImg, hw);
                    }
                }

                public void onCancelled(@NonNull DatabaseError e) {}
            });
        });
    }

    private void restoreCache() {
        try {
            if (prefs == null || roomOwnerId == null) return;
            String k = "HEADER_" + roomOwnerId;
            String n = prefs.getString(k + "_NAME", "");
            String ph = prefs.getString(k + "_PHOTO", "");
            String an = prefs.getString(k + "_ANN", "");
            String th = prefs.getString(k + "_THEME", "");
            String lb = prefs.getString(k + "_LABEL", "");
            if (n != null && !n.isEmpty()) {
                if (tvRoomName != null) tvRoomName.setText(n);
                if (roomTitleText != null) roomTitleText.setText(n);
            }
            if (ph != null && !ph.isEmpty() && !ph.equals("null") && !ph.startsWith("content://")) currentRoomPhotoUrl = ph;
            if (lb != null && !lb.isEmpty()) selectedLabel = lb;
            if (th != null && !th.isEmpty()) selectedTheme = th;
            if (roomHeaderProfileImg != null) loadRoomPhoto(roomHeaderProfileImg);
            if (!selectedTheme.isEmpty()) applyTheme(selectedTheme);
            if (an != null && !an.trim().isEmpty()) {
                syncAnnouncementNotice(an.trim());
            }
        } catch (Exception ignored) {}
    }

    private void saveCache(String n, String ph, String an, String th, String lb) {
        try {
            if (prefs == null || roomOwnerId == null) return;
            String k = "HEADER_" + roomOwnerId;
            prefs.edit()
                .putString(k + "_NAME", n == null ? "" : n)
                .putString(k + "_PHOTO", ph == null ? "" : ph)
                .putString(k + "_ANN", an == null ? "" : an)
                .putString(k + "_THEME", th == null ? "" : th)
                .putString(k + "_LABEL", lb == null ? "" : lb)
                .apply();
        } catch (Exception ignored) {}
    }

    private void showBasicToolsBottomSheet() {
        BottomSheetDialog sheet = new BottomSheetDialog(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(24, 24, 24, 34);
        GradientDrawable bg = new GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{0xFF23252A, 0xFF151619}
        );
        bg.setCornerRadii(new float[]{36f, 36f, 36f, 36f, 0, 0, 0, 0});
        root.setBackground(bg);

        TextView tBasic = new TextView(this);
        tBasic.setText("Basic Tools");
        tBasic.setTextColor(0xFFFFFFFF);
        tBasic.setTextSize(15f);
        tBasic.setTypeface(null, Typeface.BOLD);
        tBasic.setPadding(6, 0, 6, 14);
        root.addView(tBasic);

        String[][] basicItems = {
            {isRoomLocked ? "Lock off" : "Lock on", "🔒"},
            {"Room set", "⚙️"},
            {"Room Edit", "✏️"},
            {"Clear charm", "🧹"},
            {"Clear chat", "🧽"},
            {"Change mic", "🎙️"},
            {"Mic Theme", "🛋️"},
            {"Dress", "👗"},
            {"Voice User", "👥"},
            {"Kick out record", "📋"},
            {noiseReductionOn ? "AI Noise (ON)" : "AI Noise (OFF)", "🎧"},
            {effectSwitchOn ? "Effect (ON)" : "Effect (OFF)", "✨"}
        };
        root.addView(buildToolsGrid(basicItems, label -> {
            sheet.dismiss();
            handleBasicToolClick(label);
        }));

        TextView tOther = new TextView(this);
        tOther.setText("Other Tools");
        tOther.setTextColor(0xFFFFFFFF);
        tOther.setTextSize(15f);
        tOther.setTypeface(null, Typeface.BOLD);
        tOther.setPadding(6, 18, 6, 14);
        root.addView(tOther);

        String[][] otherItems = {
            {"YouTube Co-watching", "▶️"},
            {"Room PK", "🏠"},
            {"Broadcast", "📣"}
        };
        root.addView(buildToolsGrid(otherItems, label -> {
            sheet.dismiss();
            handleOtherToolClick(label);
        }));

        sheet.setContentView(root);
        sheet.show();
    }

    private interface OnToolSelected {
        void onSelect(String label);
    }

    private LinearLayout buildToolsGrid(String[][] items, OnToolSelected cb) {
        LinearLayout grid = new LinearLayout(this);
        grid.setOrientation(LinearLayout.VERTICAL);
        int cols = 4;
        for (int i = 0; i < items.length; i += cols) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            );
            rLp.bottomMargin = 16;
            row.setLayoutParams(rLp);

            for (int c = 0; c < cols; c++) {
                int idx = i + c;
                LinearLayout cell = new LinearLayout(this);
                cell.setOrientation(LinearLayout.VERTICAL);
                cell.setGravity(Gravity.CENTER);
                cell.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                if (idx < items.length) {
                    final String lbl = items[idx][0];
                    final String emo = items[idx][1];

                    TextView ic = new TextView(this);
                    ic.setText(emo);
                    ic.setTextSize(22f);
                    ic.setGravity(Gravity.CENTER);
                    cell.addView(ic);

                    TextView tv = new TextView(this);
                    tv.setText(lbl);
                    tv.setTextColor(0xFFD0D3D8);
                    tv.setTextSize(10.5f);
                    tv.setGravity(Gravity.CENTER);
                    tv.setMaxLines(2);
                    tv.setPadding(2, 5, 2, 0);
                    cell.addView(tv);

                    cell.setOnClickListener(v -> cb.onSelect(lbl));
                }
                row.addView(cell);
            }
            grid.addView(row);
        }
        return grid;
    }

    private void handleBasicToolClick(String label) {
        if ("Lock on".equals(label) || "Lock off".equals(label)) {
            if (isRoomLocked) showLockedRoomOptionsDialog();
            else showSetRoomPasswordDialog();
        } else if ("Room set".equals(label) || "Room Edit".equals(label)) {
            openRoomSet();
        } else if ("Clear charm".equals(label)) {
            clearRoomCharm();
        } else if ("Clear chat".equals(label)) {
            clearChat();
        } else if ("Change mic".equals(label)) {
            openSeatCount();
        } else if ("Mic Theme".equals(label) || "Room Theme".equals(label)) {
            openThemePicker();
        } else if ("Dress".equals(label)) {
            openDressDialog();
        } else if ("Voice User".equals(label)) {
            openOnlineList();
        } else if ("Kick out record".equals(label)) {
            openKickRecordDialog();
        } else if (label.startsWith("AI Noise")) {
            noiseReductionOn = !noiseReductionOn;
            if (activeRoomRef != null) activeRoomRef.child("aiNoise").setValue(noiseReductionOn);
            Toast.makeText(this, noiseReductionOn ? "AI Noise Reduction ON" : "AI Noise Reduction OFF", Toast.LENGTH_SHORT).show();
        } else if (label.startsWith("Effect")) {
            effectSwitchOn = !effectSwitchOn;
            if (activeRoomRef != null) activeRoomRef.child("effectSwitch").setValue(effectSwitchOn);
            Toast.makeText(this, effectSwitchOn ? "Effect Switch ON" : "Effect Switch OFF", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, label + " active", Toast.LENGTH_SHORT).show();
        }
    }

    private void clearRoomCharm() {
        if (!amIOwner && !amIAdmin) {
            Toast.makeText(this, "Only Owner / Admin", Toast.LENGTH_SHORT).show();
            return;
        }
        for (int i = 0; i < MAX_SEATS; i++) {
            activeRoomRef.child("seats").child("seat_" + i).child("liveShowCoins").setValue(0);
        }
        activeRoomRef.child("ranking").child("daily").removeValue();
        roomTotalCoins = 0;
        if (textRankingTotalCoins != null) textRankingTotalCoins.setText("0 >");
        Toast.makeText(this, "Charm cleared", Toast.LENGTH_SHORT).show();
    }

    private void openDressDialog() {
        BottomSheetDialog d = new BottomSheetDialog(this);
        LinearLayout lay = new LinearLayout(this);
        lay.setOrientation(LinearLayout.VERTICAL);
        lay.setPadding(30, 30, 30, 30);
        TextView t = new TextView(this);
        t.setText("👗 Dress & Frame");
        t.setTextColor(0xFFFFFFFF);
        t.setTextSize(17f);
        t.setTypeface(null, Typeface.BOLD);
        lay.addView(t);
        String[] styles = {"Royal Gold", "Pink Velvet", "Cyber Neon", "Classic Clean"};
        for (String st : styles) {
            Button b = new Button(this);
            b.setText(st);
            b.setOnClickListener(v -> {
                prefs.edit().putString("USER_DRESS_STYLE", st).apply();
                Toast.makeText(this, "Dress applied: " + st, Toast.LENGTH_SHORT).show();
                d.dismiss();
            });
            lay.addView(b);
        }
        d.setContentView(lay);
        d.show();
    }

    private void openKickRecordDialog() {
        StringBuilder sb = new StringBuilder();
        if (kickOutRecords.isEmpty()) {
            sb.append("No kick out records yet.");
        } else {
            for (int i = 0; i < kickOutRecords.size(); i++) {
                sb.append(i + 1).append(". ").append(kickOutRecords.get(i)).append("\n");
            }
        }
        new AlertDialog.Builder(this)
            .setTitle("Kick Out Record")
            .setMessage(sb.toString())
            .setPositiveButton("OK", null)
            .show();
    }

    private void handleOtherToolClick(String label) {
        if ("YouTube Co-watching".equals(label)) {
            recordAndRenderChatItem("yt_" + System.currentTimeMillis(), "Notice", "System", "", "", "1", "▶️ YouTube Co-watching started");
            Toast.makeText(this, "YouTube Co-watching active", Toast.LENGTH_SHORT).show();
        } else if ("Room PK".equals(label)) {
            recordAndRenderChatItem("pk_" + System.currentTimeMillis(), "Notice", "System", "", "", "1", "🏠 Room PK mode activated");
            Toast.makeText(this, "Room PK active", Toast.LENGTH_SHORT).show();
        } else if ("Broadcast".equals(label)) {
            showChatPopupInstant();
        }
    }

    private void showLockedRoomOptionsDialog() {
        BottomSheetDialog d = new BottomSheetDialog(this);
        LinearLayout lay = new LinearLayout(this);
        lay.setOrientation(LinearLayout.VERTICAL);
        lay.setPadding(28, 28, 28, 28);

        Button btnChange = new Button(this);
        btnChange.setText("Change password");
        btnChange.setOnClickListener(v -> {
            d.dismiss();
            showSetRoomPasswordDialog();
        });
        lay.addView(btnChange);

        Button btnUnlock = new Button(this);
        btnUnlock.setText("Unlock room");
        btnUnlock.setOnClickListener(v -> {
            isRoomLocked = false;
            roomPassword = "";
            persistRoomLockState();
            d.dismiss();
            Toast.makeText(this, "success", Toast.LENGTH_SHORT).show();
        });
        lay.addView(btnUnlock);

        d.setContentView(lay);
        d.show();
    }

    private void showSetRoomPasswordDialog() {
        Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(40, 36, 40, 36);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xFFFFFFFF);
        bg.setCornerRadius(36f);
        box.setBackground(bg);

        TextView title = new TextView(this);
        title.setText("Set room password");
        title.setTextColor(0xFF1A1A1A);
        title.setTextSize(17f);
        title.setTypeface(null, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        box.addView(title);

        EditText et = new EditText(this);
        et.setHint("Please enter a 1~6 password");
        et.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        et.setMaxLines(1);
        LinearLayout.LayoutParams etLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        etLp.topMargin = 20;
        etLp.bottomMargin = 24;
        et.setLayoutParams(etLp);
        box.addView(et);

        Button btnConfirm = new Button(this);
        btnConfirm.setText("Confirm");
        btnConfirm.setAllCaps(false);
        btnConfirm.setTextColor(0xFFFFFFFF);
        btnConfirm.setTypeface(null, Typeface.BOLD);
        GradientDrawable cBg = new GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            new int[]{0xFFFFD54F, 0xFFFFB300}
        );
        cBg.setCornerRadius(40f);
        btnConfirm.setBackground(cBg);
        btnConfirm.setOnClickListener(v -> {
            String pwd = et.getText().toString().trim();
            if (pwd.isEmpty() || pwd.length() > 6) {
                Toast.makeText(this, "Enter 1~6 digits", Toast.LENGTH_SHORT).show();
                return;
            }
            roomPassword = pwd;
            isRoomLocked = true;
            persistRoomLockState();
            dialog.dismiss();
            Toast.makeText(this, "Operation successful", Toast.LENGTH_SHORT).show();
        });
        box.addView(btnConfirm);

        dialog.setContentView(box);
        dialog.show();
    }

    private void persistRoomLockState() {
        Map<String, Object> m = new HashMap<>();
        m.put("locked", isRoomLocked);
        m.put("password", roomPassword);
        if (roomMetaRef != null) roomMetaRef.updateChildren(m);
        if (activeRoomRef != null) activeRoomRef.updateChildren(m);
    }

    private void openSeatCount() {
        if (!amIOwner && !amIAdmin) {
            Toast.makeText(this, "Only Owner / Admin", Toast.LENGTH_SHORT).show();
            return;
        }
        new AlertDialog.Builder(this).setTitle("Seat Count - Premium").setItems(new String[]{"10 Seats - Classic", "15 Seats - Premium"}, (d, w) -> {
            seatCount = w == 0 ? 10 : 15;
            applySeatCount();
            if (activeRoomRef != null) activeRoomRef.child("seatCount").setValue(seatCount);
            Toast.makeText(this, seatCount + " Seats", Toast.LENGTH_SHORT).show();
        }).setNegativeButton("Cancel", null).show();
    }

    private void openThemePicker() {
        String[] th = {"Default", "Premium Gold", "Royal Purple", "Ocean Blue", "Desert Sunset", "Mosque Night", "Sea Couple"};
        new AlertDialog.Builder(this).setTitle("Room Theme - Premium").setItems(th, (d, w) -> {
            selectedTheme = th[w];
            applyTheme(selectedTheme);
            if (roomMetaRef != null) roomMetaRef.child("theme").setValue(selectedTheme);
            if (activeRoomRef != null) activeRoomRef.child("theme").setValue(selectedTheme);
            saveCache(
                roomTitleText != null ? roomTitleText.getText().toString() : "",
                currentRoomPhotoUrl,
                currentAnnouncement,
                selectedTheme,
                selectedLabel
            );
        }).setNegativeButton("Cancel", null).show();
    }

    private void clearChat() {
        storedChatItems.clear();
        renderedChatKeys.clear();
        if (chatListContainer != null) chatListContainer.removeAllViews();
        activeRoomRef.child("chats").removeValue();
        Toast.makeText(this, "Chat Cleaned", Toast.LENGTH_SHORT).show();
    }

    private void openRoomSet() {
        if (!amIOwner && !amIAdmin) {
            Toast.makeText(this, "Only Owner / Admin", Toast.LENGTH_SHORT).show();
            return;
        }
        pickedRoomPhotoUri = null;
        pickedRoomPhotoBase64 = null;
        LinearLayout lay = new LinearLayout(this);
        lay.setOrientation(LinearLayout.VERTICAL);
        lay.setPadding(40, 30, 40, 30);

        dialogRoomPhoto = new ImageView(this);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(180, 180);
        lp.gravity = Gravity.CENTER;
        dialogRoomPhoto.setLayoutParams(lp);
        loadRoomPhoto(dialogRoomPhoto);
        dialogRoomPhoto.setOnClickListener(v -> pickRoomPhoto.launch("image/*"));
        lay.addView(dialogRoomPhoto);

        TextView hint = new TextView(this);
        hint.setText("Tap photo to change");
        hint.setGravity(Gravity.CENTER);
        lay.addView(hint);

        EditText etName = new EditText(this);
        etName.setHint("Room Name");
        if (roomTitleText != null) etName.setText(roomTitleText.getText().toString());
        lay.addView(etName);

        EditText etAnn = new EditText(this);
        etAnn.setHint("Room announcement");
        etAnn.setText(currentAnnouncement);
        lay.addView(etAnn);

        TextView tvTh = new TextView(this);
        tvTh.setText("Room theme: " + selectedTheme);
        tvTh.setPadding(0, 12, 0, 6);
        lay.addView(tvTh);

        Button thBtn = new Button(this);
        thBtn.setText("Choose Theme");
        thBtn.setOnClickListener(v -> openThemePicker());
        lay.addView(thBtn);

        String[] labels = {"Friends", "Game", "Music", "Chat"};
        for (String ln : labels) {
            Button b = new Button(this);
            b.setText(ln + (ln.equals(selectedLabel) ? " ✓" : ""));
            b.setOnClickListener(v -> {
                selectedLabel = ln;
                Toast.makeText(this, "Label: " + ln, Toast.LENGTH_SHORT).show();
            });
            lay.addView(b);
        }

        new AlertDialog.Builder(this).setTitle("Room set").setView(lay).setPositiveButton("Save", (d, w) -> {
            String nn = etName.getText().toString().trim();
            String na = etAnn.getText().toString().trim();
            if (nn.isEmpty()) {
                Toast.makeText(this, "Enter Room Name", Toast.LENGTH_SHORT).show();
                return;
            }
            String fp = currentRoomPhotoUrl;
            if (pickedRoomPhotoBase64 != null && !pickedRoomPhotoBase64.isEmpty()) fp = pickedRoomPhotoBase64;
            if (fp == null) fp = "";

            currentRoomPhotoUrl = fp;
            if (tvRoomName != null) tvRoomName.setText(nn);
            if (roomTitleText != null) roomTitleText.setText(nn);
            if (roomHeaderProfileImg != null) loadRoomPhoto(roomHeaderProfileImg);
            syncAnnouncementNotice(na);
            saveCache(nn, fp, na, selectedTheme, selectedLabel);

            Map<String, Object> map = new HashMap<>();
            map.put("roomName", nn);
            map.put("name", nn);
            map.put("announcement", na);
            map.put("theme", selectedTheme);
            map.put("roomLabel", selectedLabel);
            map.put("roomPhoto", fp);
            map.put("roomBio", na);
            map.put("roomOwnerImage", fp);
            map.put("roomId", roomOwnerId);
            map.put("ownerId", roomOwnerId);
            map.put("roomOwnerId", roomOwnerId);
            map.put("updatedAt", System.currentTimeMillis());
            roomMetaRef.updateChildren(map);

            Map<String, Object> am = new HashMap<>();
            am.put("roomName", nn);
            am.put("name", nn);
            am.put("roomPhoto", fp);
            am.put("announcement", na);
            am.put("roomBio", na);
            am.put("theme", selectedTheme);
            am.put("roomLabel", selectedLabel);
            am.put("roomOwnerImage", fp);
            am.put("updatedAt", System.currentTimeMillis());
            activeRoomRef.updateChildren(am);

            Toast.makeText(this, "Room Saved - Real-Time Synced", Toast.LENGTH_SHORT).show();
        }).setNegativeButton("Cancel", null).show();
    }

    private void openGameList() {
        BottomSheetDialog d = new BottomSheetDialog(this);
        LinearLayout lay = new LinearLayout(this);
        lay.setOrientation(LinearLayout.VERTICAL);
        lay.setPadding(40, 40, 40, 40);
        TextView t = new TextView(this);
        t.setText("🎮 Game Center - Premium");
        t.setTextSize(20);
        t.setTextColor(0xFFFFFFFF);
        t.setTypeface(null, Typeface.BOLD);
        t.setGravity(Gravity.CENTER);
        lay.addView(t);
        Button lion = new Button(this);
        lion.setText("🦁 Greedy Lion • LIVE");
        lion.setOnClickListener(v -> {
            d.dismiss();
            Toast.makeText(this, "Greedy Lion - Coming Soon Premium", Toast.LENGTH_SHORT).show();
        });
        lay.addView(lion);
        Button luck = new Button(this);
        luck.setText("🎰 LUCK 77 • LIVE");
        luck.setOnClickListener(v -> {
            d.dismiss();
            openLuckBox();
        });
        lay.addView(luck);
        Button close = new Button(this);
        close.setText("Close");
        close.setOnClickListener(v -> d.dismiss());
        lay.addView(close);
        d.setContentView(lay);
        d.show();
    }

    private void openLuckBox() {
        try {
            FrameLayout decor = (FrameLayout) getWindow().getDecorView();
            FrameLayout ov = new FrameLayout(this);
            ov.setLayoutParams(new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
            decor.addView(ov);
            LinearLayout box = new LinearLayout(this);
            box.setOrientation(LinearLayout.VERTICAL);
            box.setGravity(Gravity.CENTER);
            box.setPadding(60, 40, 60, 40);
            GradientDrawable bg = new GradientDrawable();
            bg.setColors(new int[]{0xFF7B1FA2, 0xFFFFD700});
            bg.setOrientation(GradientDrawable.Orientation.TL_BR);
            bg.setCornerRadius(40);
            box.setBackground(bg);
            TextView tt = new TextView(this);
            tt.setText("🎁\nLucky Box");
            tt.setTextSize(40);
            tt.setTextColor(0xFFFFFFFF);
            tt.setGravity(Gravity.CENTER);
            box.addView(tt);
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT);
            lp.gravity = Gravity.CENTER;
            ov.addView(box, lp);
            box.setOnClickListener(v -> {
                try {
                    decor.removeView(ov);
                } catch (Exception ignored) {}
                Toast.makeText(this, "You got 100 Coins Bonus!", Toast.LENGTH_SHORT).show();
            });
        } catch (Exception ignored) {}
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        try {
            if (chatListener != null && chatQuery != null) chatQuery.removeEventListener(chatListener);
        } catch (Exception ignored) {}
        try {
            if (giftEffectListener != null && giftEffectQuery != null) giftEffectQuery.removeEventListener(giftEffectListener);
        } catch (Exception ignored) {}
        try {
            if (entryListener != null && activeRoomRef != null) activeRoomRef.child("online_users").removeEventListener(entryListener);
        } catch (Exception ignored) {}
        try {
            if (seatsListener != null && activeRoomRef != null) activeRoomRef.child("seats").removeEventListener(seatsListener);
        } catch (Exception ignored) {}
        try {
            if (onlineCountListener != null && activeRoomRef != null) activeRoomRef.child("online_users").removeEventListener(onlineCountListener);
        } catch (Exception ignored) {}
        try {
            if (rankingTotalListener != null && activeRoomRef != null) activeRoomRef.child("ranking").child("daily").removeEventListener(rankingTotalListener);
        } catch (Exception ignored) {}
        try {
            if (roomMetaListener != null && roomMetaRef != null) roomMetaRef.removeEventListener(roomMetaListener);
        } catch (Exception ignored) {}
        try {
            if (activeRoomMetaListener != null && activeRoomRef != null) activeRoomRef.removeEventListener(activeRoomMetaListener);
        } catch (Exception ignored) {}
        try {
            if (myWalletRefUid != null && myWalletListenerUid != null) myWalletRefUid.removeEventListener(myWalletListenerUid);
        } catch (Exception ignored) {}
        try {
            if (myWalletRefProfile != null && myWalletListenerProfile != null) myWalletRefProfile.removeEventListener(myWalletListenerProfile);
        } catch (Exception ignored) {}
        resetLocalSessionChatOnExit();
        if (isExiting) {
            try {
                int ms = mySeat();
                if (ms != -1) {
                    DatabaseReference sRef = activeRoomRef.child("seats").child("seat_" + ms);
                    sRef.onDisconnect().cancel();
                    sRef.removeValue();
                }
            } catch (Exception ignored) {}
            try {
                DatabaseReference uRef = activeRoomRef.child("online_users").child(myId);
                uRef.onDisconnect().cancel();
                uRef.removeValue();
            } catch (Exception ignored) {}
        }
    }
}
