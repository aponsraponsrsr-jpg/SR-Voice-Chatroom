package com.sr.voicechat;

import android.app.Dialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.Base64;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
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
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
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

    private static final String LEGACY_STUCK_TEXT = "just wait global coming soon inshallah";

    private String roomId, roomOwnerId, myId, myName, myGender, myAge = "22", myCountry, myPhoto, myLevel = "1";
    private boolean amIOwner, amIAdmin, isExiting, entryShowing, passwordPromptShown, passwordVerified;
    private TextView tvRoomName, roomTitleText, roomInfoText, textRankingTotalCoins, textRoomRankNumber, txtEntryName, txtEntryVipName, roomNoticeBarText;
    private ImageView roomHeaderProfileImg, roomHeaderHeadwearImg, imgRoomBackground, imgEntryVip;
    private Button btnRoomSet, btnRoomEdit;
    private View layoutOwnerTools, layoutEntryEffect, layoutRankingBanner, layoutRankPositionPill, chatPopupBar, bottomBarContainer, layoutSingleAnnouncementBar;
    private LinearLayout seatsGridContainer, chatListContainer;
    private RecyclerView rvOnline;
    private DatabaseReference activeRoomRef, roomMetaRef, myWalletRefUid, myWalletRefProfile;
    private SharedPreferences prefs;
    private ImageView dialogRoomPhoto, dialogThemePreview;
    private Uri pickedRoomPhotoUri;
    private String pickedRoomPhotoBase64, customThemeBase64 = "", selectedTheme = "Golden Hearts", selectedLabel = "Party", selectedRoomType = "Party", selectedRoomMode = "Open mode";
    private String currentRoomPhotoUrl = "", currentAnnouncement = "", rankingTab = "daily", selectedGiftName = "Rose", selectedGiftTargetId = "", selectedGiftTargetName = "";
    private int selectedGiftPrice = 10, selectedGiftCount = 1, seatCount = 20;
    private long myWalletBalance, myWalletUidNode, myWalletProfileNode, roomTotalCoins, joinTime, chatSessionStartTime;
    private long lastLocalRoomUpdateTs = 0L;
    private String myFirebaseUid = "";
    private ValueEventListener rankingTotalListener, myWalletListenerUid, myWalletListenerProfile, roomMetaListener, activeRoomMetaListener, seatsListener, onlineCountListener, adminsListener;
    private ChildEventListener chatListener, giftEffectListener, entryListener;
    private Query chatQuery, giftEffectQuery;
    private TextView currentGiftBalanceView;

    private boolean isRoomLocked = false;
    private String roomPassword = "";
    private boolean roomMuteAll = false;
    private boolean effectSwitchOn = true;
    private boolean hideOtherRoomWins = false;
    private String activeChatFilter = "All";
    private TextView filterAll, filterChat, filterGift, filterNotice;
    private ScrollView chatScrollView;
    private final List<String> kickOutRecords = new ArrayList<>();
    private final Set<String> renderedChatKeys = new HashSet<>();
    private final List<String> micRequests = new ArrayList<>();
    private final Map<String, String> adminNamesMap = new HashMap<>();

    private static class StoredChatItem {
        final String key;
        final String category;
        final String senderId;
        final String name;
        final String photo;
        final String country;
        final String gender;
        final String age;
        final String level;
        final String msg;

        StoredChatItem(String key, String category, String senderId, String name, String photo, String country, String gender, String age, String level, String msg) {
            this.key = key;
            this.category = category;
            this.senderId = senderId;
            this.name = name;
            this.photo = photo;
            this.country = country;
            this.gender = gender;
            this.age = age;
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

    private static class DemoThemeItem {
        final String name;
        final String url;

        DemoThemeItem(String name, String url) {
            this.name = name;
            this.url = url;
        }
    }

    private static final DemoThemeItem[] DEMO_THEMES = {
        new DemoThemeItem("Ocean Waves", "https://images.pexels.com/photos/258154/pexels-photo-258154.jpeg?auto=compress&cs=tinysrgb&w=1080"),
        new DemoThemeItem("Romantic Couple", "https://images.pexels.com/photos/1549326/pexels-photo-1549326.jpeg?auto=compress&cs=tinysrgb&w=1080"),
        new DemoThemeItem("Royal Palace", "https://images.pexels.com/photos/1537086/pexels-photo-1537086.jpeg?auto=compress&cs=tinysrgb&w=1080"),
        new DemoThemeItem("Golden Hearts", "https://images.pexels.com/photos/1024960/pexels-photo-1024960.jpeg?auto=compress&cs=tinysrgb&w=1080"),
        new DemoThemeItem("Crystal Hall", "https://images.pexels.com/photos/161758/governor-s-mansion-montgomery-alabama-grand-staircase-161758.jpeg?auto=compress&cs=tinysrgb&w=1080"),
        new DemoThemeItem("Desert Pyramid", "https://images.pexels.com/photos/71241/pyramid-egypt-desert-sky-71241.jpeg?auto=compress&cs=tinysrgb&w=1080"),
        new DemoThemeItem("Desert Sunset", "https://images.pexels.com/photos/1680140/pexels-photo-1680140.jpeg?auto=compress&cs=tinysrgb&w=1080"),
        new DemoThemeItem("Midnight Rain", "https://images.pexels.com/photos/1463530/pexels-photo-1463530.jpeg?auto=compress&cs=tinysrgb&w=1080"),
        new DemoThemeItem("Aurora Night", "https://images.pexels.com/photos/1933239/pexels-photo-1933239.jpeg?auto=compress&cs=tinysrgb&w=1080"),
        new DemoThemeItem("Luxury Gold", "https://images.pexels.com/photos/1308624/pexels-photo-1308624.jpeg?auto=compress&cs=tinysrgb&w=1080")
    };

    private final List<StoredChatItem> storedChatItems = new ArrayList<>();

    private static final int MAX_SEATS = 20;
    private View[] seatViews = new View[MAX_SEATS];
    private ImageView[] seatImgViews = new ImageView[MAX_SEATS];
    private TextView[] seatLetterViews = new TextView[MAX_SEATS], seatNameViews = new TextView[MAX_SEATS], seatCoinViews = new TextView[MAX_SEATS], seatMicViews = new TextView[MAX_SEATS];
    private Map<String, String> seatUserId = new HashMap<>(), seatUserName = new HashMap<>(), seatUserPhoto = new HashMap<>();
    private Map<String, Boolean> seatMuted = new HashMap<>(), seatLocked = new HashMap<>();
    private Map<String, Long> seatShowCoins = new HashMap<>();
    private Map<String, Integer> seatVipCache = new HashMap<>();
    private List<GiftTargetEntry> giftTargets = new ArrayList<>();
    private Set<String> seenGiftEffectIds = new HashSet<>();

    private String sanitizeText(String raw) {
        if (raw == null) return "";
        String t = raw.trim();
        if (t.equalsIgnoreCase(LEGACY_STUCK_TEXT) || t.toLowerCase(Locale.ROOT).contains("coming soon inshallah")) {
            return "";
        }
        return t;
    }

    private boolean isSameUser(String a, String b) {
        if (TextUtils.isEmpty(a) || TextUtils.isEmpty(b)) return false;
        String sa = a.trim();
        String sb = b.trim();
        if (sa.equals(sb)) return true;
        if (!TextUtils.isEmpty(myFirebaseUid)) {
            if (sa.equals(myId) && sb.equals(myFirebaseUid)) return true;
            if (sb.equals(myId) && sa.equals(myFirebaseUid)) return true;
        }
        return false;
    }

    private boolean isRoomOwnerUser(String uid) {
        return isSameUser(uid, roomOwnerId);
    }

    private boolean isRoomAdminUser(String uid) {
        if (TextUtils.isEmpty(uid)) return false;
        for (String key : adminNamesMap.keySet()) {
            if (isSameUser(uid, key)) return true;
        }
        return false;
    }

    private GradientDrawable pillDrawable(int fillColor, float radiusDp) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(fillColor);
        gd.setCornerRadius(dp(radiusDp));
        return gd;
    }

    private GradientDrawable strokePillDrawable(int fillColor, int strokeColor, float strokeWidthDp, float radiusDp) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(fillColor);
        gd.setStroke((int) dp(strokeWidthDp), strokeColor);
        gd.setCornerRadius(dp(radiusDp));
        return gd;
    }

    private GradientDrawable gradientPillDrawable(int startColor, int endColor, float radiusDp) {
        GradientDrawable gd = new GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            new int[]{startColor, endColor}
        );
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
        if (s >= 200000000L) return 28;
        if (s >= 100000000L) return 25;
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
        if (v >= 1000L) return String.format(Locale.US, "%.1fk", v / 1000.0);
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
        if (TextUtils.isEmpty(tid)) {
            cb.accept(0);
            return;
        }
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
            if (url.trim().startsWith("http")) Glide.with(this).load(url.trim()).dontAnimate().circleCrop().into(iv);
            else if (url.trim().startsWith("content://") || url.trim().startsWith("file://")) Glide.with(this).load(Uri.parse(url.trim())).dontAnimate().circleCrop().into(iv);
            else {
                byte[] b = Base64.decode(url.trim(), Base64.DEFAULT);
                Glide.with(this).load(b).dontAnimate().circleCrop().into(iv);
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
            if (url.trim().startsWith("http") || url.trim().startsWith("content://") || url.trim().startsWith("file://")) Glide.with(this).load(url.trim()).dontAnimate().into(iv);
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
                if (photo.trim().startsWith("http")) Glide.with(this).load(photo.trim()).dontAnimate().circleCrop().into(iv);
                else if (photo.trim().startsWith("content://") || photo.trim().startsWith("file://")) Glide.with(this).load(Uri.parse(photo.trim())).dontAnimate().circleCrop().into(iv);
                else {
                    byte[] b = Base64.decode(photo.trim(), Base64.DEFAULT);
                    Glide.with(this).load(b).dontAnimate().circleCrop().into(iv);
                }
            } catch (Exception e) {
                iv.setVisibility(View.GONE);
                lt.setVisibility(View.VISIBLE);
                lt.setText("🎤");
                lt.setTextSize(seatCount >= 20 ? 15f : 18f);
                lt.setTextColor(0xFFFFF3D6);
                lt.setTypeface(null, Typeface.BOLD);
            }
        } else {
            iv.setVisibility(View.GONE);
            iv.setImageDrawable(null);
            lt.setVisibility(View.VISIBLE);
            lt.setText("🎤");
            lt.setTextSize(seatCount >= 20 ? 15f : 18f);
            lt.setTextColor(0xFFFFF3D6);
            lt.setTypeface(null, Typeface.BOLD);
        }
    }

    private void loadRoomPhoto(ImageView iv) {
        if (iv == null) return;
        String url = currentRoomPhotoUrl;
        if (url == null || url.trim().isEmpty() || url.equals("null")) {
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
            if (!amIOwner) {
                Toast.makeText(this, "Only Room Owner can change room photo", Toast.LENGTH_SHORT).show();
                return;
            }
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
                    currentRoomPhotoUrl = pickedRoomPhotoBase64;
                    if (roomHeaderProfileImg != null) loadRoomPhoto(roomHeaderProfileImg);
                }
            } catch (Exception e) {
                pickedRoomPhotoBase64 = null;
            }
            if (dialogRoomPhoto != null) Glide.with(this).load(uri).dontAnimate().circleCrop().into(dialogRoomPhoto);
        }
    });

    private ActivityResultLauncher<String> pickCustomThemeLauncher = registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
        if (uri != null) {
            if (!amIOwner) {
                Toast.makeText(this, "Only Room Owner can change room theme", Toast.LENGTH_SHORT).show();
                return;
            }
            try {
                InputStream is = getContentResolver().openInputStream(uri);
                Bitmap bmp = BitmapFactory.decodeStream(is);
                if (is != null) is.close();
                if (bmp != null) {
                    ByteArrayOutputStream baos = new ByteArrayOutputStream();
                    Bitmap sc = Bitmap.createScaledBitmap(bmp, 720, 1280, true);
                    sc.compress(Bitmap.CompressFormat.JPEG, 65, baos);
                    customThemeBase64 = Base64.encodeToString(baos.toByteArray(), Base64.DEFAULT);
                    selectedTheme = "Custom Theme";
                    lastLocalRoomUpdateTs = System.currentTimeMillis();
                    applyTheme(selectedTheme);
                    if (dialogThemePreview != null) {
                        Glide.with(this).load(uri).centerCrop().into(dialogThemePreview);
                    }
                    Map<String, Object> u = new HashMap<>();
                    u.put("theme", selectedTheme);
                    u.put("customThemeBase64", customThemeBase64);
                    u.put("updatedAt", lastLocalRoomUpdateTs);
                    activeRoomRef.updateChildren(u);
                    roomMetaRef.updateChildren(u);
                    saveCache(
                        (roomTitleText != null && !TextUtils.isEmpty(roomTitleText.getText())) ? roomTitleText.getText().toString() : (myName + "'s Room"),
                        currentRoomPhotoUrl
                    );
                    Toast.makeText(this, "Custom room theme applied!", Toast.LENGTH_SHORT).show();
                }
            } catch (Exception e) {
                Toast.makeText(this, "Failed to load custom theme image", Toast.LENGTH_SHORT).show();
            }
        }
    });

    private String themeUrl(String th) {
        if (th != null) {
            for (DemoThemeItem item : DEMO_THEMES) {
                if (item.name.equalsIgnoreCase(th.trim())) return item.url;
            }
            if ("Moonlight Couple".equalsIgnoreCase(th.trim())) return DEMO_THEMES[1].url;
            if ("Starry Pool".equalsIgnoreCase(th.trim())) return DEMO_THEMES[0].url;
            if ("Village Nature".equalsIgnoreCase(th.trim()) || "Wildlife Forest".equalsIgnoreCase(th.trim())) return DEMO_THEMES[2].url;
        }
        return DEMO_THEMES[3].url;
    }

    private void applyTheme(String th) {
        selectedTheme = (th == null || th.trim().isEmpty()) ? "Golden Hearts" : th.trim();
        if (imgRoomBackground == null) return;
        imgRoomBackground.setVisibility(View.VISIBLE);
        imgRoomBackground.setAlpha(1f);

        imgRoomBackground.post(() -> {
            if (isFinishing() || isDestroyed() || imgRoomBackground == null) return;
            try {
                if ("Custom Theme".equals(selectedTheme) && !TextUtils.isEmpty(customThemeBase64)) {
                    byte[] decoded = Base64.decode(customThemeBase64.trim(), Base64.DEFAULT);
                    Glide.with(VoiceRoomActivity.this)
                        .load(decoded)
                        .dontAnimate()
                        .centerCrop()
                        .into(imgRoomBackground);
                } else {
                    String url = themeUrl(selectedTheme);
                    Glide.with(VoiceRoomActivity.this)
                        .load(url)
                        .dontAnimate()
                        .centerCrop()
                        .into(imgRoomBackground);
                }
                imgRoomBackground.requestLayout();
                imgRoomBackground.invalidate();
            } catch (Exception ignored) {}
        });
    }

    private void stylePremiumChrome() {
        View headerPill = findViewById(R.id.layoutRoomHeaderPill);
        if (headerPill != null) headerPill.setBackground(strokePillDrawable(0x771C1917, 0x66FFD56B, 1f, 23f));

        View minBtn = findViewById(R.id.btnMinimizeRoom);
        if (minBtn != null) minBtn.setBackground(strokePillDrawable(0x661A1718, 0x55FFD56B, 0.8f, 17f));

        View pwrBtn = findViewById(R.id.btnPower);
        if (pwrBtn != null) pwrBtn.setBackground(strokePillDrawable(0x661A1718, 0x55FFD56B, 0.8f, 17f));

        if (layoutRankingBanner != null) {
            layoutRankingBanner.setBackground(strokePillDrawable(0x772B2216, 0x66FFD56B, 0.9f, 13f));
        }
        if (layoutRankPositionPill != null) {
            layoutRankPositionPill.setBackground(strokePillDrawable(0x772B2216, 0x66FFD56B, 0.9f, 13f));
        }

        View onlinePill = findViewById(R.id.layoutOnlinePill);
        if (onlinePill != null) onlinePill.setBackground(strokePillDrawable(0x661C1B22, 0x44FFFFFF, 0.8f, 13f));

        View openChat = findViewById(R.id.btnOpenChat);
        if (openChat != null) openChat.setBackground(strokePillDrawable(0x66222026, 0x44FFFFFF, 0.8f, 19f));

        View giftBox = findViewById(R.id.btnGiftBox);
        if (giftBox != null) giftBox.setBackground(gradientPillDrawable(0xFFFF3D57, 0xFFFF7B54, 20f));

        View gameBtn = findViewById(R.id.btnGame);
        if (gameBtn != null) gameBtn.setBackground(strokePillDrawable(0x66222026, 0x44FFD56B, 0.8f, 19f));

        View roomTools = findViewById(R.id.btnRoomTools);
        if (roomTools != null) roomTools.setBackground(strokePillDrawable(0x66222026, 0x66FFD56B, 0.9f, 19f));

        View micToggle = findViewById(R.id.btnMicToggle);
        if (micToggle != null) micToggle.setBackground(strokePillDrawable(0x66222026, 0x66FFD56B, 0.9f, 19f));

        View floatReward = findViewById(R.id.btnFloatReward);
        if (floatReward != null) floatReward.setBackground(strokePillDrawable(0x88381E12, 0xBBFFD56B, 1f, 21f));

        View floatWheel = findViewById(R.id.btnFloatLuckyWheel);
        if (floatWheel != null) floatWheel.setBackground(strokePillDrawable(0x88321445, 0xBBFF4081, 1f, 21f));

        View floatRocket = findViewById(R.id.btnFloatRocket);
        if (floatRocket != null) floatRocket.setBackground(strokePillDrawable(0x8812283A, 0xBB40C4FF, 1f, 20f));

        if (chatPopupBar != null) {
            chatPopupBar.setBackgroundColor(0xFFFFFFFF);
            chatPopupBar.setPadding((int) dp(10), (int) dp(8), (int) dp(10), (int) dp(8));
        }

        EditText inputInline = findViewById(R.id.inputChatMessage);
        if (inputInline != null) {
            inputInline.setBackground(pillDrawable(0xFFF3F4F6, 12f));
            inputInline.setHint("Type your words here!");
            inputInline.setHintTextColor(0xFFA0A5B1);
            inputInline.setTextColor(0xFF1A1A1A);
            inputInline.setPadding((int) dp(14), (int) dp(10), (int) dp(14), (int) dp(10));
        }

        TextView sendInline = findViewById(R.id.btnChatOption);
        if (sendInline != null) {
            sendInline.setText("↑");
            sendInline.setTextColor(0xFFFFFFFF);
            sendInline.setTextSize(18f);
            sendInline.setTypeface(null, Typeface.BOLD);
            sendInline.setGravity(Gravity.CENTER);
            sendInline.setBackground(pillDrawable(0xFFFFD600, 22f));
            ViewGroup.LayoutParams sLp = sendInline.getLayoutParams();
            if (sLp != null) {
                sLp.width = (int) dp(40);
                sLp.height = (int) dp(40);
                sendInline.setLayoutParams(sLp);
            }
        }

        if (roomNoticeBarText != null) {
            roomNoticeBarText.setBackground(strokePillDrawable(0x88241A12, 0x88F5C344, 1f, 12f));
            roomNoticeBarText.setPadding((int) dp(12), (int) dp(7), (int) dp(12), (int) dp(7));
            roomNoticeBarText.setTextColor(0xFFFFE082);
            roomNoticeBarText.setTextSize(12.5f);
            roomNoticeBarText.setTypeface(null, Typeface.BOLD);
        }
    }

    private void setupKeyboardLift() {
        try {
            if (getWindow() != null) {
                getWindow().setSoftInputMode(
                    WindowManager.LayoutParams.SOFT_INPUT_STATE_HIDDEN | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
                );
            }
        } catch (Exception ignored) {}

        View root = findViewById(android.R.id.content);
        if (root != null) {
            ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
                int imeBottom = insets.getInsets(WindowInsetsCompat.Type.ime()).bottom;
                int sysBottom = insets.getInsets(WindowInsetsCompat.Type.systemBars()).bottom;
                int padBottom = Math.max(imeBottom, sysBottom);
                v.setPadding(v.getPaddingLeft(), v.getPaddingTop(), v.getPaddingRight(), padBottom);
                if (imeBottom > 0) {
                    if (chatPopupBar != null && chatPopupBar.getVisibility() == View.VISIBLE) {
                        chatPopupBar.setVisibility(View.VISIBLE);
                        chatPopupBar.setAlpha(1f);
                        chatPopupBar.setTranslationY(0f);
                        chatPopupBar.bringToFront();
                        chatPopupBar.requestLayout();
                        chatPopupBar.invalidate();
                    }
                    if (chatScrollView != null) {
                        chatScrollView.post(() -> chatScrollView.fullScroll(View.FOCUS_DOWN));
                    }
                }
                return insets;
            });
        }
    }
    @Override
    protected void onCreate(Bundle s) {
        super.onCreate(s);
        setContentView(R.layout.activity_voice_room);
        setupKeyboardLift();

        joinTime = System.currentTimeMillis();
        chatSessionStartTime = joinTime;
        prefs = getSharedPreferences("SR_USER", MODE_PRIVATE);
        myId = prefs.getString("PROFILE_ID", "");
        if (myId.isEmpty()) myId = prefs.getString("MY_9_DIGIT_ID", "");
        if (myId.isEmpty()) myId = prefs.getString("MY_ID", "");
        try {
            FirebaseUser fu = FirebaseAuth.getInstance().getCurrentUser();
            if (fu != null && fu.getUid() != null) myFirebaseUid = fu.getUid();
        } catch (Exception ignored) {}
        if (myId.isEmpty() && !myFirebaseUid.isEmpty()) myId = myFirebaseUid;

        myName = prefs.getString("USER_NAME", "User");
        if (myName == null || myName.trim().isEmpty()) myName = "User";
        myGender = prefs.getString("USER_GENDER", "");
        myAge = prefs.getString("USER_AGE", "22");
        if (myAge == null || myAge.trim().isEmpty()) myAge = "22";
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
        if (io == null || io.trim().isEmpty()) io = getIntent().getStringExtra("OWNER_ID");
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
        roomNoticeBarText = findViewById(R.id.roomNoticeBarText);
        layoutSingleAnnouncementBar = findViewById(R.id.layoutSingleAnnouncementBar);
        layoutEntryEffect = findViewById(R.id.layoutEntryEffect);
        imgEntryVip = findViewById(R.id.imgEntryVip);
        txtEntryName = findViewById(R.id.txtEntryName);
        txtEntryVipName = findViewById(R.id.txtEntryVipName);
        layoutRankingBanner = findViewById(R.id.layoutRankingBanner);
        layoutRankPositionPill = findViewById(R.id.layoutRankPositionPill);
        textRankingTotalCoins = findViewById(R.id.textRankingTotalCoins);
        textRoomRankNumber = findViewById(R.id.textRoomRankNumber);
        seatsGridContainer = findViewById(R.id.seatsGridContainer);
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

        View headerPill = findViewById(R.id.layoutRoomHeaderPill);
        if (headerPill != null) headerPill.setOnClickListener(v -> openHeaderPopup());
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
        View.OnClickListener openOnlineClick = v -> openOnlineSheetWithTabs("Online list");
        if (ol != null) ol.setOnClickListener(openOnlineClick);
        if (tc != null) tc.setOnClickListener(openOnlineClick);
        if (op != null) op.setOnClickListener(openOnlineClick);

        View rt = findViewById(R.id.btnRoomTools);
        if (rt != null) rt.setOnClickListener(v -> showBasicToolsBottomSheet());
        View gm = findViewById(R.id.btnGame);
        if (gm != null) gm.setOnClickListener(v -> openGameList());
        if (btnRoomSet != null) btnRoomSet.setOnClickListener(v -> openRoomSet());

        View minBtn = findViewById(R.id.btnMinimizeRoom);
        if (minBtn != null) minBtn.setOnClickListener(v -> {
            isExiting = false;
            finish();
        });

        ImageButton pw = findViewById(R.id.btnPower);
        if (pw != null) pw.setOnClickListener(v -> showPowerMenu());
        View gb = findViewById(R.id.btnGiftBox);
        if (gb != null) gb.setOnClickListener(v -> openGiftDialog(myId, myName));
        View mt = findViewById(R.id.btnMicToggle);
        if (mt != null) mt.setOnClickListener(v -> toggleMyMicState());

        View fReward = findViewById(R.id.btnFloatReward);
        if (fReward != null) fReward.setOnClickListener(v -> openWealthLeaderboard());
        View fWheel = findViewById(R.id.btnFloatLuckyWheel);
        if (fWheel != null) fWheel.setOnClickListener(v -> openLuckBox());
        View fRocket = findViewById(R.id.btnFloatRocket);
        if (fRocket != null) fRocket.setOnClickListener(v -> openReward());

        View closeChatBtn = findViewById(R.id.btnCloseChatInput);
        if (closeChatBtn != null) closeChatBtn.setOnClickListener(v -> hideChatPopup());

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

        View btnEmoji = findViewById(R.id.btnQuickEmoji);
        if (btnEmoji != null && inputInline != null) {
            btnEmoji.setOnClickListener(v -> {
                String[] emojis = {"😊", "❤️", "🔥", "🎉", "👑", "🌹", "👏", "😍"};
                new AlertDialog.Builder(this).setTitle("Quick Emoji").setItems(emojis, (d, w) -> {
                    inputInline.append(emojis[w]);
                }).show();
            });
        }

        View btnSticker = findViewById(R.id.btnQuickSticker);
        if (btnSticker != null && inputInline != null) {
            btnSticker.setOnClickListener(v -> {
                String[] quickPhrases = {"Welcome everyone! 🎉", "Hello friends! 👋", "Nice song! 🎶", "Let's party! 🔥"};
                new AlertDialog.Builder(this).setTitle("Quick Message").setItems(quickPhrases, (d, w) -> {
                    inputInline.setText(quickPhrases[w]);
                    inputInline.setSelection(inputInline.getText().length());
                }).show();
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
        if (bottomBarContainer != null) bottomBarContainer.setVisibility(View.GONE);
        chatPopupBar.setVisibility(View.VISIBLE);
        chatPopupBar.setAlpha(1f);
        chatPopupBar.setTranslationY(0f);
        chatPopupBar.bringToFront();
        if (chatScrollView != null) {
            chatScrollView.post(() -> chatScrollView.fullScroll(View.FOCUS_DOWN));
        }
        EditText inputInline = findViewById(R.id.inputChatMessage);
        if (inputInline != null) {
            inputInline.requestFocus();
            inputInline.postDelayed(() -> {
                try {
                    InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
                    if (imm != null) imm.showSoftInput(inputInline, InputMethodManager.SHOW_FORCED);
                } catch (Exception ignored) {}
                if (chatPopupBar != null) {
                    chatPopupBar.setVisibility(View.VISIBLE);
                    chatPopupBar.bringToFront();
                }
                if (chatScrollView != null) chatScrollView.fullScroll(View.FOCUS_DOWN);
            }, 100);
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
            mt.setBackground(strokePillDrawable(0x66222026, 0x66FFD56B, 0.9f, 19f));
        } else {
            boolean muted = Boolean.TRUE.equals(seatMuted.get("seat_" + s));
            mt.setText(muted ? "🔇" : "🎤");
            mt.setBackground(pillDrawable(muted ? 0x99FF5252 : 0x9900C853, 19f));
        }
    }

    private void setupChatFilterTabs() {
        filterAll = findViewById(R.id.filterAll);
        filterChat = findViewById(R.id.filterChat);
        filterGift = findViewById(R.id.filterGift);
        filterNotice = findViewById(R.id.filterNotice);

        if (filterAll != null) filterAll.setOnClickListener(v -> applyChatFilter("All"));
        if (filterChat != null) filterChat.setOnClickListener(v -> applyChatFilter("Chat"));
        if (filterGift != null) filterGift.setOnClickListener(v -> applyChatFilter("Lucky"));
        if (filterNotice != null) filterNotice.setOnClickListener(v -> applyChatFilter("Game"));
        refreshFilterTabUI();
    }

    private void applyChatFilter(String filter) {
        activeChatFilter = filter;
        refreshFilterTabUI();
        rebuildFilteredChatList();
    }

    private void refreshFilterTabUI() {
        TextView[] tabs = {filterAll, filterChat, filterGift, filterNotice};
        String[] keys = {"All", "Chat", "Lucky", "Game"};
        for (int i = 0; i < tabs.length; i++) {
            if (tabs[i] == null) continue;
            boolean sel = activeChatFilter.equals(keys[i]);
            tabs[i].setTextColor(sel ? 0xFFFFFFFF : 0xFFA4A8B4);
            tabs[i].setTypeface(null, sel ? Typeface.BOLD : Typeface.NORMAL);
            tabs[i].setTextSize(sel ? 14f : 13.5f);
        }
    }

    private void seedInitialWelcomeItem() {
        storedChatItems.clear();
        renderedChatKeys.clear();
        String joinKey = "self_join_" + myId + "_" + chatSessionStartTime;
        renderedChatKeys.add(joinKey);
        storedChatItems.add(new StoredChatItem(joinKey, "Chat", myId, myName, getMyPhoto(), myCountry, myGender, myAge, myLevel, "joined the room"));
        rebuildFilteredChatList();
    }

    private void syncAnnouncementNotice(String announcement) {
        String clean = sanitizeText(announcement);
        currentAnnouncement = clean;

        if (layoutSingleAnnouncementBar != null) {
            layoutSingleAnnouncementBar.setVisibility(clean.isEmpty() ? View.GONE : View.VISIBLE);
        }
        if (roomNoticeBarText != null) {
            if (clean.isEmpty()) {
                roomNoticeBarText.setText("");
                roomNoticeBarText.setVisibility(View.GONE);
            } else {
                roomNoticeBarText.setText("📢 " + clean);
                roomNoticeBarText.setVisibility(View.VISIBLE);
                roomNoticeBarText.setOnClickListener(v -> openHeaderPopup());
            }
        }

        for (int i = storedChatItems.size() - 1; i >= 0; i--) {
            if ("Announcement".equals(storedChatItems.get(i).name)) {
                StoredChatItem old = storedChatItems.remove(i);
                renderedChatKeys.remove(old.key);
            }
        }
        rebuildFilteredChatList();
    }

    private boolean matchesFilter(String category) {
        if ("All".equals(activeChatFilter)) return true;
        if ("Chat".equals(activeChatFilter)) return "Chat".equalsIgnoreCase(category) || "Notice".equalsIgnoreCase(category);
        if ("Lucky".equals(activeChatFilter)) return "Gift".equalsIgnoreCase(category) || "Lucky".equalsIgnoreCase(category);
        if ("Game".equals(activeChatFilter)) return "Game".equalsIgnoreCase(category);
        return true;
    }

    private void recordAndRenderChatItem(String key, String category, String senderId, String name, String photo, String co, String gender, String age, String lv, String msg) {
        String cleanMsg = sanitizeText(msg);
        if (cleanMsg.isEmpty()) return;
        if ("Announcement".equals(name)) return;
        String safeKey = (key == null || key.trim().isEmpty()) ? ("msg_" + System.currentTimeMillis() + "_" + storedChatItems.size()) : key.trim();
        if (renderedChatKeys.contains(safeKey)) return;
        renderedChatKeys.add(safeKey);

        storedChatItems.add(new StoredChatItem(safeKey, category, senderId, name, photo, co, gender, age, lv, cleanMsg));
        if (storedChatItems.size() > 120) {
            StoredChatItem removed = storedChatItems.remove(0);
            if (!removed.key.isEmpty()) renderedChatKeys.remove(removed.key);
        }
        if (matchesFilter(category)) {
            addChatRowToContainer(category, senderId, name, photo, co, gender, age, lv, cleanMsg);
        }
    }

    private void rebuildFilteredChatList() {
        if (chatListContainer == null) return;
        chatListContainer.removeAllViews();
        for (StoredChatItem item : storedChatItems) {
            if (matchesFilter(item.category)) {
                addChatRowToContainer(item.category, item.senderId, item.name, item.photo, item.country, item.gender, item.age, item.level, item.msg);
            }
        }
        if (chatScrollView != null) {
            chatScrollView.post(() -> chatScrollView.fullScroll(View.FOCUS_DOWN));
        }
    }

    private String genderAgeBadgeText(String gender, String age, String lv) {
        String sym = "♂";
        if (gender != null) {
            String g = gender.trim().toLowerCase(Locale.ROOT);
            if (g.startsWith("f") || g.contains("girl") || g.contains("female") || g.contains("মহিলা") || g.contains("নারী")) {
                sym = "♀";
            }
        }
        String safeAge = (age == null || age.trim().isEmpty() || "0".equals(age.trim())) ? ((lv == null || lv.trim().isEmpty()) ? "22" : lv.trim()) : age.trim();
        return sym + " " + safeAge;
    }

    private int genderBadgeColor(String gender) {
        if (gender != null) {
            String g = gender.trim().toLowerCase(Locale.ROOT);
            if (g.startsWith("f") || g.contains("girl") || g.contains("female") || g.contains("মহিলা") || g.contains("নারী")) {
                return 0xFFEC407A;
            }
        }
        return 0xFF2998FF;
    }

    private void addChatRowToContainer(String category, String senderId, String n, String ph, String co, String gender, String age, String lv, String msg) {
        if (chatListContainer == null) return;
        chatListContainer.setVisibility(View.VISIBLE);
        if (chatScrollView != null) chatScrollView.setVisibility(View.VISIBLE);

        String safeName = (n == null || n.trim().isEmpty()) ? "User" : n.trim();

        if ("joined the room".equals(msg)) {
            LinearLayout joinPill = new LinearLayout(this);
            joinPill.setOrientation(LinearLayout.HORIZONTAL);
            joinPill.setGravity(Gravity.CENTER_VERTICAL);
            joinPill.setPadding((int) dp(10), (int) dp(5), (int) dp(12), (int) dp(5));
            joinPill.setBackground(pillDrawable(0x6618171E, 14f));
            LinearLayout.LayoutParams jLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
            );
            jLp.bottomMargin = (int) dp(6);
            joinPill.setLayoutParams(jLp);

            TextView tvJoin = new TextView(this);
            tvJoin.setText(safeName + " : joined the room");
            tvJoin.setTextColor(0xFF9EE6FF);
            tvJoin.setTextSize(12.5f);
            tvJoin.setTypeface(null, Typeface.BOLD);
            joinPill.addView(tvJoin);

            chatListContainer.addView(joinPill);
            scrollChatToBottom();
            return;
        }

        LinearLayout outerRow = new LinearLayout(this);
        outerRow.setOrientation(LinearLayout.HORIZONTAL);
        outerRow.setGravity(Gravity.TOP);
        LinearLayout.LayoutParams oLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        oLp.bottomMargin = (int) dp(8);
        outerRow.setLayoutParams(oLp);

        FrameLayout avatarWrap = new FrameLayout(this);
        LinearLayout.LayoutParams aLp = new LinearLayout.LayoutParams((int) dp(34), (int) dp(34));
        aLp.rightMargin = (int) dp(8);
        avatarWrap.setLayoutParams(aLp);
        avatarWrap.setBackground(strokePillDrawable(0xFF5A5256, 0x88FFD56B, 1f, 17f));

        TextView avatarLetter = new TextView(this);
        avatarLetter.setLayoutParams(new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
        ));
        avatarLetter.setGravity(Gravity.CENTER);
        avatarLetter.setText(safeName.substring(0, 1).toUpperCase(Locale.ROOT));
        avatarLetter.setTextColor(0xFFFFFFFF);
        avatarLetter.setTextSize(14f);
        avatarLetter.setTypeface(null, Typeface.BOLD);
        avatarWrap.addView(avatarLetter);

        ImageView iv = new ImageView(this);
        iv.setLayoutParams(new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
        ));
        if (ph != null && !ph.trim().isEmpty() && !ph.equals("null")) {
            avatarLetter.setVisibility(View.GONE);
            loadPhoto(iv, ph);
        }
        avatarWrap.addView(iv);
        outerRow.addView(avatarWrap);

        LinearLayout rightCol = new LinearLayout(this);
        rightCol.setOrientation(LinearLayout.VERTICAL);

        LinearLayout metaRow = new LinearLayout(this);
        metaRow.setOrientation(LinearLayout.HORIZONTAL);
        metaRow.setGravity(Gravity.CENTER_VERTICAL);

        TextView nameTv = new TextView(this);
        nameTv.setText(safeName);
        nameTv.setTextColor(0xFFFFFFFF);
        nameTv.setTextSize(13f);
        nameTv.setTypeface(null, Typeface.BOLD);
        metaRow.addView(nameTv);

        TextView glBadge = new TextView(this);
        glBadge.setText(genderAgeBadgeText(gender, age, lv));
        glBadge.setTextColor(0xFFFFFFFF);
        glBadge.setTextSize(10f);
        glBadge.setTypeface(null, Typeface.BOLD);
        glBadge.setPadding((int) dp(7), (int) dp(1.5f), (int) dp(7), (int) dp(1.5f));
        glBadge.setBackground(pillDrawable(genderBadgeColor(gender), 10f));
        LinearLayout.LayoutParams glLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        glLp.leftMargin = (int) dp(6);
        glBadge.setLayoutParams(glLp);
        metaRow.addView(glBadge);

        if (isRoomOwnerUser(senderId)) {
            TextView ownerBadge = new TextView(this);
            ownerBadge.setText("🏠 Owner");
            ownerBadge.setTextColor(0xFFFFFFFF);
            ownerBadge.setTextSize(10f);
            ownerBadge.setTypeface(null, Typeface.BOLD);
            ownerBadge.setPadding((int) dp(8), (int) dp(1.5f), (int) dp(8), (int) dp(1.5f));
            ownerBadge.setBackground(gradientPillDrawable(0xFF42A5F5, 0xFF1E88E5, 10f));
            LinearLayout.LayoutParams owLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
            );
            owLp.leftMargin = (int) dp(5);
            ownerBadge.setLayoutParams(owLp);
            metaRow.addView(ownerBadge);
        } else if (isRoomAdminUser(senderId)) {
            TextView adminBadge = new TextView(this);
            adminBadge.setText("⭐ Admin");
            adminBadge.setTextColor(0xFF1A1200);
            adminBadge.setTextSize(10f);
            adminBadge.setTypeface(null, Typeface.BOLD);
            adminBadge.setPadding((int) dp(8), (int) dp(1.5f), (int) dp(8), (int) dp(1.5f));
            adminBadge.setBackground(gradientPillDrawable(0xFFFFD56B, 0xFFF5A623, 10f));
            LinearLayout.LayoutParams adLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
            );
            adLp.leftMargin = (int) dp(5);
            adminBadge.setLayoutParams(adLp);
            metaRow.addView(adminBadge);
        } else {
            TextView memberBadge = new TextView(this);
            memberBadge.setText("👤 Member");
            memberBadge.setTextColor(0xFFE0E6ED);
            memberBadge.setTextSize(10f);
            memberBadge.setTypeface(null, Typeface.BOLD);
            memberBadge.setPadding((int) dp(7), (int) dp(1.5f), (int) dp(7), (int) dp(1.5f));
            memberBadge.setBackground(strokePillDrawable(0xAA263238, 0x88CFD8DC, 1f, 10f));
            LinearLayout.LayoutParams mbBadgeLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
            );
            mbBadgeLp.leftMargin = (int) dp(5);
            memberBadge.setLayoutParams(mbBadgeLp);
            metaRow.addView(memberBadge);
        }

        rightCol.addView(metaRow);

        TextView msgBubble = new TextView(this);
        msgBubble.setText(msg);
        msgBubble.setTextColor("Gift".equals(category) ? 0xFFFFD56B : 0xFFFFFFFF);
        msgBubble.setTextSize(13.5f);
        msgBubble.setPadding((int) dp(12), (int) dp(6), (int) dp(12), (int) dp(6));
        int bubbleColor = "Gift".equals(category) ? 0x996A1B9A : 0x881D1A21;
        msgBubble.setBackground(strokePillDrawable(bubbleColor, 0x33FFD56B, 0.7f, 12f));
        LinearLayout.LayoutParams mbLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        mbLp.topMargin = (int) dp(4);
        msgBubble.setLayoutParams(mbLp);
        rightCol.addView(msgBubble);

        outerRow.addView(rightCol);
        outerRow.setOnClickListener(v -> {
            if (!TextUtils.isEmpty(senderId)) {
                openMiniProfile(senderId, safeName, ph == null ? "" : ph);
            }
        });

        chatListContainer.addView(outerRow);
        scrollChatToBottom();
    }

    private void scrollChatToBottom() {
        if (chatListContainer != null && chatListContainer.getChildCount() > 80) {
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

        recordAndRenderChatItem(pushKey, "Chat", myId, myName, curPhoto, myCountry, myGender, myAge, myLevel, cleanMsg);

        Map<String, Object> m = new HashMap<>();
        m.put("roomId", roomId);
        m.put("roomOwnerId", roomOwnerId);
        m.put("senderId", myId);
        m.put("senderName", myName);
        m.put("senderPhoto", curPhoto);
        m.put("senderCountry", myCountry);
        m.put("senderGender", myGender == null ? "" : myGender);
        m.put("senderAge", myAge == null ? "22" : myAge);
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

                String sid = sn.child("senderId").getValue(String.class);
                String n = sn.child("senderName").getValue(String.class);
                String ph = sn.child("senderPhoto").getValue(String.class);
                String co = sn.child("senderCountry").getValue(String.class);
                String gd = sn.child("senderGender").getValue(String.class);
                Object rawAge = sn.child("senderAge").getValue();
                String age = rawAge == null ? "" : String.valueOf(rawAge);
                Object rawLv = sn.child("senderLevel").getValue();
                String lv = rawLv == null ? "1" : String.valueOf(rawLv);
                String msg = sn.child("msg").getValue(String.class);
                String cat = sn.child("category").getValue(String.class);
                if (n == null || n.trim().isEmpty()) n = "User";
                if (msg == null) msg = "";
                if (co == null) co = "";
                if (gd == null) gd = "";
                if (lv.trim().isEmpty()) lv = "1";
                if (TextUtils.isEmpty(cat)) {
                    cat = (msg.startsWith("🎁") || sn.child("giftName").getValue() != null) ? "Gift" : "Chat";
                }
                if (msg.trim().isEmpty()) return;

                recordAndRenderChatItem(key, cat, sid == null ? "" : sid, n, ph, co, gd, age, lv, msg);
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
        if (textRankingTotalCoins != null) textRankingTotalCoins.setText("0");
        if (textRoomRankNumber != null) textRoomRankNumber.setText("Ranking: 1");
        View oc = findViewById(R.id.textRoomCoins);
        if (oc != null) oc.setVisibility(View.GONE);
        if (layoutRankingBanner != null) layoutRankingBanner.setOnClickListener(v -> openWealthLeaderboard());
        if (layoutRankPositionPill != null) layoutRankPositionPill.setOnClickListener(v -> openWealthLeaderboard());
        View cup = findViewById(R.id.btnInRoomRanking);
        if (cup != null) cup.setOnClickListener(v -> openWealthLeaderboard());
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
                if (textRankingTotalCoins != null) textRankingTotalCoins.setText(fmt(roomTotalCoins));
                if (textRoomRankNumber != null) {
                    int rankNum = t > 0 ? Math.max(1, 52 - (int) Math.min(51, t / 1000)) : 52;
                    textRoomRankNumber.setText("Ranking: " + rankNum);
                }
            }

            public void onCancelled(@NonNull DatabaseError e) {}
        };
        activeRoomRef.child("ranking").child("daily").addValueEventListener(rankingTotalListener);
    }

    private void openWealthLeaderboard() {
        BottomSheetDialog d = new BottomSheetDialog(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding((int) dp(16), (int) dp(18), (int) dp(16), (int) dp(24));
        GradientDrawable bg = new GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{0xFF3A160B, 0xFF1A0D0A}
        );
        bg.setCornerRadii(new float[]{dp(26), dp(26), dp(26), dp(26), 0, 0, 0, 0});
        root.setBackground(bg);

        TextView header = new TextView(this);
        header.setText("👑  Wealth  👑");
        header.setTextColor(0xFFFFD56B);
        header.setTextSize(20f);
        header.setTypeface(null, Typeface.BOLD);
        header.setGravity(Gravity.CENTER);
        root.addView(header);

        LinearLayout tabRow = new LinearLayout(this);
        tabRow.setOrientation(LinearLayout.HORIZONTAL);
        tabRow.setGravity(Gravity.CENTER);
        tabRow.setPadding(0, (int) dp(12), 0, (int) dp(8));

        TextView btnDaily = new TextView(this);
        btnDaily.setText("Daily");
        btnDaily.setPadding((int) dp(24), (int) dp(7), (int) dp(24), (int) dp(7));
        btnDaily.setTextSize(13.5f);
        btnDaily.setTypeface(null, Typeface.BOLD);

        TextView btnWeekly = new TextView(this);
        btnWeekly.setText("Weekly");
        btnWeekly.setPadding((int) dp(24), (int) dp(7), (int) dp(24), (int) dp(7));
        btnWeekly.setTextSize(13.5f);
        btnWeekly.setTypeface(null, Typeface.BOLD);
        LinearLayout.LayoutParams wLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        wLp.leftMargin = (int) dp(10);
        btnWeekly.setLayoutParams(wLp);

        tabRow.addView(btnDaily);
        tabRow.addView(btnWeekly);
        root.addView(tabRow);

        TextView countdownTv = new TextView(this);
        countdownTv.setText("Reset Countdown: 07:16:00");
        countdownTv.setTextColor(0xFFD7B98E);
        countdownTv.setTextSize(12f);
        countdownTv.setGravity(Gravity.CENTER);
        countdownTv.setPadding(0, 0, 0, (int) dp(12));
        root.addView(countdownTv);

        LinearLayout podiumBox = new LinearLayout(this);
        podiumBox.setOrientation(LinearLayout.VERTICAL);
        root.addView(podiumBox);

        LinearLayout listBox = new LinearLayout(this);
        listBox.setOrientation(LinearLayout.VERTICAL);
        listBox.setPadding(0, (int) dp(10), 0, 0);
        root.addView(listBox);

        Runnable refreshTabs = () -> {
            boolean isDaily = "daily".equals(rankingTab);
            btnDaily.setBackground(pillDrawable(isDaily ? 0xFFF5C344 : 0x33FFFFFF, 18f));
            btnDaily.setTextColor(isDaily ? 0xFF1A1200 : 0xFFFFFFFF);
            btnWeekly.setBackground(pillDrawable(!isDaily ? 0xFFF5C344 : 0x33FFFFFF, 18f));
            btnWeekly.setTextColor(!isDaily ? 0xFF1A1200 : 0xFFFFFFFF);
        };

        Runnable loadData = () -> {
            refreshTabs.run();
            activeRoomRef.child("ranking").child(rankingTab).addListenerForSingleValueEvent(new ValueEventListener() {
                public void onDataChange(@NonNull DataSnapshot sn) {
                    podiumBox.removeAllViews();
                    listBox.removeAllViews();
                    List<DataSnapshot> arr = new ArrayList<>();
                    for (DataSnapshot c : sn.getChildren()) {
                        if (getLong(c, "coins") > 0) arr.add(c);
                    }
                    arr.sort((a, b) -> Long.compare(getLong(b, "coins"), getLong(a, "coins")));

                    if (!arr.isEmpty()) {
                        podiumBox.addView(buildPodiumCard(1, arr.get(0), true, d));
                    }
                    if (arr.size() >= 2) {
                        LinearLayout row23 = new LinearLayout(VoiceRoomActivity.this);
                        row23.setOrientation(LinearLayout.HORIZONTAL);
                        LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                        );
                        rLp.topMargin = (int) dp(8);
                        row23.setLayoutParams(rLp);

                        View c2 = buildPodiumCard(2, arr.get(1), false, d);
                        LinearLayout.LayoutParams c2Lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                        c2Lp.rightMargin = (int) dp(6);
                        c2.setLayoutParams(c2Lp);
                        row23.addView(c2);

                        if (arr.size() >= 3) {
                            View c3 = buildPodiumCard(3, arr.get(2), false, d);
                            LinearLayout.LayoutParams c3Lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                            c3Lp.leftMargin = (int) dp(6);
                            c3.setLayoutParams(c3Lp);
                            row23.addView(c3);
                        }
                        podiumBox.addView(row23);
                    }

                    for (int i = 3; i < Math.min(30, arr.size()); i++) {
                        DataSnapshot c = arr.get(i);
                        String n = c.child("name").getValue(String.class);
                        long co = getLong(c, "coins");
                        String ph = c.child("photo").getValue(String.class);
                        String uid = c.getKey() == null ? "" : c.getKey();
                        addOnlineRowCard(listBox, i + 1, uid, n == null ? "User" : n, ph == null ? "" : ph, "", fmt(co) + " 🪙", d);
                    }

                    if (arr.isEmpty()) {
                        TextView empty = new TextView(VoiceRoomActivity.this);
                        empty.setText("📦\nNo Data");
                        empty.setTextColor(0xFFB8A690);
                        empty.setTextSize(14f);
                        empty.setGravity(Gravity.CENTER);
                        empty.setPadding(0, (int) dp(36), 0, (int) dp(24));
                        listBox.addView(empty);
                    }
                }

                public void onCancelled(@NonNull DatabaseError e) {}
            });
        };

        btnDaily.setOnClickListener(v -> {
            rankingTab = "daily";
            loadData.run();
        });
        btnWeekly.setOnClickListener(v -> {
            rankingTab = "weekly";
            loadData.run();
        });

        loadData.run();
        d.setContentView(root);
        d.show();
    }

    private View buildPodiumCard(int rank, DataSnapshot snap, boolean isFirst, BottomSheetDialog sheet) {
        String uid = snap.getKey() == null ? "" : snap.getKey();
        String name = snap.child("name").getValue(String.class);
        if (name == null || name.isEmpty()) name = "User";
        String photo = snap.child("photo").getValue(String.class);
        long coins = getLong(snap, "coins");

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER);
        card.setPadding((int) dp(12), (int) dp(12), (int) dp(12), (int) dp(12));
        int borderCol = rank == 1 ? 0xFFFFD54F : (rank == 2 ? 0xFFB0BEC5 : 0xFFFFAB91);
        card.setBackground(strokePillDrawable(0x664A1E10, borderCol, 1.5f, 18f));

        TextView crown = new TextView(this);
        crown.setText(rank == 1 ? "👑 #1" : (rank == 2 ? "🥈 #2" : "🥉 #3"));
        crown.setTextColor(borderCol);
        crown.setTextSize(12.5f);
        crown.setTypeface(null, Typeface.BOLD);
        card.addView(crown);

        int avatarSize = isFirst ? (int) dp(64) : (int) dp(52);
        FrameLayout avBox = new FrameLayout(this);
        LinearLayout.LayoutParams aLp = new LinearLayout.LayoutParams(avatarSize, avatarSize);
        aLp.topMargin = (int) dp(6);
        avBox.setLayoutParams(aLp);
        avBox.setBackground(strokePillDrawable(0xFF4E342E, borderCol, 2f, isFirst ? 32f : 26f));

        TextView letter = new TextView(this);
        letter.setLayoutParams(new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
        ));
        letter.setGravity(Gravity.CENTER);
        letter.setText(name.substring(0, 1).toUpperCase(Locale.ROOT));
        letter.setTextColor(0xFFFFFFFF);
        letter.setTextSize(isFirst ? 22f : 18f);
        letter.setTypeface(null, Typeface.BOLD);
        avBox.addView(letter);

        ImageView iv = new ImageView(this);
        iv.setLayoutParams(new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
        ));
        if (photo != null && !photo.trim().isEmpty() && !photo.equals("null")) {
            letter.setVisibility(View.GONE);
            loadPhoto(iv, photo);
        }
        avBox.addView(iv);
        card.addView(avBox);

        TextView tvName = new TextView(this);
        tvName.setText(name);
        tvName.setTextColor(0xFFFFFFFF);
        tvName.setTextSize(13.5f);
        tvName.setTypeface(null, Typeface.BOLD);
        tvName.setPadding(0, (int) dp(6), 0, (int) dp(2));
        card.addView(tvName);

        TextView tvCoins = new TextView(this);
        tvCoins.setText("🪙 " + fmt(coins));
        tvCoins.setTextColor(0xFFFFD56B);
        tvCoins.setTextSize(12.5f);
        tvCoins.setTypeface(null, Typeface.BOLD);
        card.addView(tvCoins);

        final String fName = name;
        final String fPhoto = photo == null ? "" : photo;
        card.setOnClickListener(v -> {
            sheet.dismiss();
            openMiniProfile(uid, fName, fPhoto);
        });
        return card;
    }

    private void buildDynamicSeatsGrid() {
        if (seatsGridContainer == null) return;
        seatsGridContainer.removeAllViews();

        if (seatCount == 9) {
            LinearLayout topRow = new LinearLayout(this);
            topRow.setOrientation(LinearLayout.HORIZONTAL);
            topRow.setGravity(Gravity.CENTER);
            topRow.setPadding(0, (int) dp(4), 0, (int) dp(6));
            View s0 = createSingleSeatView(0, false);
            LinearLayout.LayoutParams s0Lp = new LinearLayout.LayoutParams((int) dp(78), ViewGroup.LayoutParams.WRAP_CONTENT);
            s0.setLayoutParams(s0Lp);
            topRow.addView(s0);
            seatsGridContainer.addView(topRow);

            seatsGridContainer.addView(createSeatRowRange(1, 4));
            seatsGridContainer.addView(createSeatRowRange(5, 8));
        } else {
            int totalRows = seatCount <= 10 ? 2 : (seatCount <= 15 ? 3 : 4);
            for (int r = 0; r < totalRows; r++) {
                int start = r * 5;
                int end = Math.min(seatCount - 1, start + 4);
                seatsGridContainer.addView(createSeatRowRange(start, end));
            }
        }
        updateSeatsUI();
    }

    private LinearLayout createSeatRowRange(int startIdx, int endIdx) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER);
        int vertPad = seatCount >= 20 ? (int) dp(2) : (int) dp(5);
        row.setPadding(0, vertPad, 0, vertPad);
        for (int i = startIdx; i <= endIdx; i++) {
            row.addView(createSingleSeatView(i, true));
        }
        return row;
    }

    private View createSingleSeatView(int idx, boolean useWeight) {
        boolean compact = seatCount >= 20;
        int circleSize = compact ? (int) dp(46) : (int) dp(54);

        LinearLayout cell = new LinearLayout(this);
        cell.setOrientation(LinearLayout.VERTICAL);
        cell.setGravity(Gravity.CENTER);
        cell.setPadding((int) dp(2), (int) dp(2), (int) dp(2), (int) dp(2));
        if (useWeight) {
            cell.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        }

        FrameLayout frame = new FrameLayout(this);
        frame.setLayoutParams(new LinearLayout.LayoutParams(circleSize, circleSize));
        GradientDrawable discBg = new GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{0x885A5258, 0x662E2832}
        );
        discBg.setCornerRadius(circleSize / 2f);
        discBg.setStroke((int) dp(1.3f), 0x66FFE0A3);
        frame.setBackground(discBg);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            frame.setElevation(dp(2f));
        }

        ImageView img = new ImageView(this);
        img.setLayoutParams(new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
        ));
        img.setScaleType(ImageView.ScaleType.CENTER_CROP);
        img.setVisibility(View.GONE);
        frame.addView(img);

        TextView letter = new TextView(this);
        letter.setLayoutParams(new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
        ));
        letter.setGravity(Gravity.CENTER);
        letter.setText("🎤");
        letter.setTextColor(0xFFFFF3D6);
        letter.setTextSize(compact ? 15f : 18f);
        frame.addView(letter);

        TextView micBadge = new TextView(this);
        FrameLayout.LayoutParams mLp = new FrameLayout.LayoutParams((int) dp(16), (int) dp(16));
        mLp.gravity = Gravity.BOTTOM | Gravity.END;
        micBadge.setLayoutParams(mLp);
        micBadge.setGravity(Gravity.CENTER);
        micBadge.setText("🔇");
        micBadge.setTextSize(9f);
        micBadge.setBackground(pillDrawable(0xE6D32F2F, 8f));
        micBadge.setVisibility(View.GONE);
        frame.addView(micBadge);

        cell.addView(frame);

        TextView nameTv = new TextView(this);
        nameTv.setText(String.valueOf(idx + 1));
        nameTv.setTextColor(0xFFEAECEF);
        nameTv.setTextSize(compact ? 11f : 12f);
        nameTv.setMaxLines(1);
        nameTv.setEllipsize(TextUtils.TruncateAt.END);
        nameTv.setGravity(Gravity.CENTER);
        nameTv.setPadding(0, (int) dp(3), 0, 0);
        cell.addView(nameTv);

        TextView coinTv = new TextView(this);
        coinTv.setText("🪙 0");
        coinTv.setTextColor(0xFFFFD56B);
        coinTv.setTextSize(9.5f);
        coinTv.setTypeface(null, Typeface.BOLD);
        coinTv.setGravity(Gravity.CENTER);
        coinTv.setVisibility(View.GONE);
        cell.addView(coinTv);

        seatViews[idx] = cell;
        seatImgViews[idx] = img;
        seatLetterViews[idx] = letter;
        seatNameViews[idx] = nameTv;
        seatCoinViews[idx] = coinTv;
        seatMicViews[idx] = micBadge;

        final int seatIndex = idx;
        cell.setOnClickListener(v -> onSeatClicked(seatIndex));
        return cell;
    }

    private void applySeatCount() {
        buildDynamicSeatsGrid();
    }

    private void setupSeats() {
        buildDynamicSeatsGrid();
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
        for (int i = 0; i < seatCount && i < MAX_SEATS; i++) {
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
                lt.setText(locked ? "🔒" : "🎤");
                lt.setTextColor(locked ? 0xFFFF8A80 : 0xFFFFF3D6);
                lt.setTextSize(seatCount >= 20 ? 15f : 18f);
                if (nm != null) {
                    nm.setText(String.valueOf(i + 1));
                    nm.setTextColor(0xFFEAECEF);
                }
                if (co != null) co.setVisibility(View.GONE);
                if (mic != null) mic.setVisibility(View.GONE);
            } else {
                String name = seatUserName.get(key);
                if (name == null) name = "User";
                boolean muted = Boolean.TRUE.equals(seatMuted.get(key)) || roomMuteAll;
                String photo = seatUserPhoto.get(key);
                if (photo == null) photo = "";
                loadSeatPhoto(img, lt, photo, name);
                long sh = seatShowCoins.get(key) == null ? 0 : seatShowCoins.get(key);
                if (co != null) {
                    if (sh > 0) {
                        co.setVisibility(View.VISIBLE);
                        co.setText("🪙 " + fmt(sh));
                    } else {
                        co.setVisibility(View.GONE);
                    }
                }
                if (mic != null) {
                    if (muted) {
                        mic.setVisibility(View.VISIBLE);
                        mic.setText("🔇");
                    } else {
                        mic.setVisibility(View.GONE);
                    }
                }
                Integer cv = seatVipCache.get(uid);
                if (cv != null && cv > 0) {
                    if (nm != null) nm.setText(vipEmoji(cv) + " " + name);
                } else {
                    if (nm != null) nm.setText(name);
                    final String fu = uid;
                    final int fi = i;
                    final String fn = name;
                    fetchVip(fu, vip -> {
                        seatVipCache.put(fu, vip);
                        if (vip > 0 && seatNameViews[fi] != null) seatNameViews[fi].setText(vipEmoji(vip) + " " + fn);
                    });
                }
            }
        }
    }

    private int mySeat() {
        for (int i = 0; i < MAX_SEATS; i++) if (isSameUser(myId, seatUserId.get("seat_" + i))) return i;
        return -1;
    }

    private void showSeatActionSheet(String title, List<String> labels, List<Runnable> actions) {
        BottomSheetDialog sheet = new BottomSheetDialog(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding((int) dp(16), (int) dp(16), (int) dp(16), (int) dp(24));
        GradientDrawable bg = new GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{0xFF282218, 0xFF141210}
        );
        bg.setCornerRadii(new float[]{dp(24), dp(24), dp(24), dp(24), 0, 0, 0, 0});
        root.setBackground(bg);

        if (!TextUtils.isEmpty(title)) {
            TextView tvTitle = new TextView(this);
            tvTitle.setText(title);
            tvTitle.setTextColor(0xFFFFD56B);
            tvTitle.setTextSize(14.5f);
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
            item.setBackground(strokePillDrawable(0x22FFFFFF, 0x33FFD56B, 0.8f, 14f));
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
        boolean mine = isSameUser(myId, occ);
        boolean privileged = amIOwner || amIAdmin;
        int currentMySeat = mySeat();

        if (empty) {
            if (locked && !privileged) {
                Toast.makeText(this, "This seat is Locked", Toast.LENGTH_SHORT).show();
                return;
            }
            if ("Assigned mode".equals(selectedRoomMode) && !privileged) {
                micRequests.add(myName + " (ID: " + myId + ") requested Seat " + (idx + 1));
                Toast.makeText(this, "Mic request sent to Room Owner", Toast.LENGTH_SHORT).show();
                return;
            }
            List<String> opts = new ArrayList<>();
            List<Runnable> acts = new ArrayList<>();

            opts.add("Take the Mic");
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
                opts.add(locked ? "Unlock the Mic" : "Lock the Mic");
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
            opts.add(locked ? "Unlock the Mic" : "Lock the Mic");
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
    }

    private void kickSeat(int i) {
        if (!amIOwner && !amIAdmin) {
            Toast.makeText(this, "Only Owner / Admin can kick from seat", Toast.LENGTH_SHORT).show();
            return;
        }
        String kickedName = seatUserName.get("seat_" + i);
        String kickedId = seatUserId.get("seat_" + i);
        if (kickedName != null && !kickedName.isEmpty()) {
            kickOutRecords.add("Seat " + (i + 1) + ": " + kickedName + " (" + (kickedId == null ? "" : kickedId) + ")");
        }
        activeRoomRef.child("seats").child("seat_" + i).removeValue();
        Toast.makeText(this, "Removed from Seat " + (i + 1), Toast.LENGTH_SHORT).show();
    }

    private void toggleMute(int i) {
        String occUid = seatUserId.get("seat_" + i);
        boolean mine = isSameUser(myId, occUid);
        if (!mine && !amIOwner && !amIAdmin) {
            Toast.makeText(this, "Only Owner / Admin can mute others", Toast.LENGTH_SHORT).show();
            return;
        }
        String k = "seat_" + i;
        boolean cur = Boolean.TRUE.equals(seatMuted.get(k));
        boolean nextMuted = !cur;
        seatMuted.put(k, nextMuted);
        updateSeatsUI();
        syncMicButtonVisual();
        activeRoomRef.child("seats").child(k).child("muted").setValue(nextMuted);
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
    }

    private void inviteToSeat(int idx) {
        if (!amIOwner && !amIAdmin) {
            Toast.makeText(this, "Only Owner / Admin can invite to seat", Toast.LENGTH_SHORT).show();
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
                    if (c.getKey() == null || isSameUser(c.getKey(), myId)) continue;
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
                    for (GiftTargetEntry tt : targets) if (isSameUser(myId, tt.id)) hasSelf = true;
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
        if (tphoto.isEmpty() && isSameUser(myId, tid)) tphoto = getMyPhoto();
        Map<String, Object> gm = new HashMap<>();
        gm.put("roomId", roomId);
        gm.put("roomOwnerId", roomOwnerId);
        gm.put("senderId", myId);
        gm.put("senderName", myName);
        gm.put("senderPhoto", getMyPhoto());
        gm.put("senderCountry", myCountry);
        gm.put("senderGender", myGender == null ? "" : myGender);
        gm.put("senderAge", myAge == null ? "22" : myAge);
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
        if (isSameUser(myId, tid)) return;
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
            for (int i = 0; i < MAX_SEATS; i++) if (isSameUser(pid, seatUserId.get("seat_" + i))) {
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
                if (!effectSwitchOn) return;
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
                if (sn.getKey() == null || isSameUser(sn.getKey(), myId)) return;
                String n = sn.child("name").getValue(String.class);
                if (n == null || n.trim().isEmpty()) n = "User";
                String gd = sn.child("gender").getValue(String.class);
                String age = sn.child("age").getValue() == null ? "22" : String.valueOf(sn.child("age").getValue());
                String lv = sn.child("level").getValue() == null ? "1" : String.valueOf(sn.child("level").getValue());
                String ph = sn.child("photo").getValue(String.class);
                showVipEntry(sn.getKey(), n);
                String entryKey = "entry_" + sn.getKey() + "_" + System.currentTimeMillis();
                recordAndRenderChatItem(entryKey, "Chat", sn.getKey(), n, ph == null ? "" : ph, "", gd == null ? "" : gd, age, lv, "joined the room");
            }

            public void onChildChanged(@NonNull DataSnapshot s, String p) {}
            public void onChildRemoved(@NonNull DataSnapshot s) {}
            public void onChildMoved(@NonNull DataSnapshot s, String p) {}
            public void onCancelled(@NonNull DatabaseError e) {}
        };
        activeRoomRef.child("online_users").addChildEventListener(entryListener);
    }

    private void showVipEntry(String uid, String name) {
        if (!effectSwitchOn) return;
        String safeName = (name == null || name.trim().isEmpty()) ? "User" : name.trim();
        fetchVip(uid, vip -> {
            try {
                if (layoutEntryEffect != null) {
                    if (entryShowing) return;
                    entryShowing = true;
                    boolean hasVip = vip >= 1 && vip <= 8;
                    if (txtEntryName != null) {
                        txtEntryName.setText((hasVip ? (vipEmoji(vip) + "  ") : "✨  ") + safeName + " joined the room");
                    }
                    if (txtEntryVipName != null) {
                        if (hasVip) {
                            txtEntryVipName.setVisibility(View.VISIBLE);
                            txtEntryVipName.setText("VIP " + vip + " • " + vipName(vip));
                        } else {
                            txtEntryVipName.setVisibility(View.GONE);
                        }
                    }
                    if (imgEntryVip != null) {
                        if (hasVip) {
                            int dr = vipDrawable(vip);
                            if (dr != 0) {
                                imgEntryVip.setVisibility(View.VISIBLE);
                                imgEntryVip.setImageResource(dr);
                            } else {
                                imgEntryVip.setVisibility(View.GONE);
                            }
                        } else {
                            imgEntryVip.setVisibility(View.GONE);
                        }
                    }

                    layoutEntryEffect.setVisibility(View.VISIBLE);
                    layoutEntryEffect.bringToFront();
                    layoutEntryEffect.setAlpha(0f);
                    layoutEntryEffect.post(() -> {
                        float w = layoutEntryEffect.getWidth() > 0 ? layoutEntryEffect.getWidth() : dp(360);
                        layoutEntryEffect.setTranslationX(w * 0.85f);
                        layoutEntryEffect.animate()
                            .translationX(0f)
                            .alpha(1f)
                            .setDuration(420)
                            .start();
                    });

                    layoutEntryEffect.postDelayed(() -> {
                        try {
                            float w = layoutEntryEffect.getWidth() > 0 ? layoutEntryEffect.getWidth() : dp(360);
                            layoutEntryEffect.animate()
                                .translationX(-w * 0.85f)
                                .alpha(0f)
                                .setDuration(380)
                                .withEndAction(() -> {
                                    layoutEntryEffect.setTranslationX(0f);
                                    layoutEntryEffect.setVisibility(View.GONE);
                                    entryShowing = false;
                                }).start();
                        } catch (Exception ignored) {
                            entryShowing = false;
                        }
                    }, 2600);

                    layoutEntryEffect.setOnClickListener(v -> {
                        layoutEntryEffect.setTranslationX(0f);
                        layoutEntryEffect.setVisibility(View.GONE);
                        entryShowing = false;
                    });
                }
            } catch (Exception ignored) {
                entryShowing = false;
            }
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
        m.put("age", myAge == null ? "22" : myAge);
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
                u.put("gender", myGender == null ? "" : myGender);
                u.put("age", myAge == null ? "22" : myAge);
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
        showChatPopupInstant();
    }

    private void openOnlineSheetWithTabs(String initialTab) {
        BottomSheetDialog d = new BottomSheetDialog(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding((int) dp(16), (int) dp(10), (int) dp(16), (int) dp(24));
        GradientDrawable bg = new GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{0xFF28221D, 0xFF171514}
        );
        bg.setCornerRadii(new float[]{dp(26), dp(26), dp(26), dp(26), 0, 0, 0, 0});
        root.setBackground(bg);

        View handle = new View(this);
        LinearLayout.LayoutParams hLp = new LinearLayout.LayoutParams((int) dp(38), (int) dp(4));
        hLp.gravity = Gravity.CENTER_HORIZONTAL;
        hLp.bottomMargin = (int) dp(12);
        handle.setLayoutParams(hLp);
        handle.setBackground(pillDrawable(0x66FFFFFF, 2f));
        root.addView(handle);

        LinearLayout tabsRow = new LinearLayout(this);
        tabsRow.setOrientation(LinearLayout.HORIZONTAL);
        tabsRow.setGravity(Gravity.CENTER);
        tabsRow.setPadding(0, 0, 0, (int) dp(10));

        String[] tabTitles = {"Online list", "Room admin", "Top charts", "Block list"};
        TextView[] tabViews = new TextView[tabTitles.length];
        final String[] selectedTab = {initialTab};

        ScrollView sv = new ScrollView(this);
        LinearLayout.LayoutParams svLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, (int) dp(340)
        );
        sv.setLayoutParams(svLp);

        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        sv.addView(list);

        Runnable renderTab = () -> {
            for (int i = 0; i < tabViews.length; i++) {
                boolean active = tabTitles[i].equals(selectedTab[0]);
                tabViews[i].setTextColor(active ? 0xFFFFFFFF : 0xFF9C9892);
                tabViews[i].setTypeface(null, active ? Typeface.BOLD : Typeface.NORMAL);
                tabViews[i].setTextSize(active ? 14.5f : 13.5f);
            }
            list.removeAllViews();

            if ("Online list".equals(selectedTab[0])) {
                activeRoomRef.child("online_users").addListenerForSingleValueEvent(new ValueEventListener() {
                    public void onDataChange(@NonNull DataSnapshot sn) {
                        list.removeAllViews();
                        List<DataSnapshot> items = new ArrayList<>();
                        boolean hasMe = false;
                        for (DataSnapshot c : sn.getChildren()) {
                            if (c.getKey() == null) continue;
                            items.add(c);
                            if (isSameUser(c.getKey(), myId)) hasMe = true;
                        }
                        if (!hasMe && myId != null && !myId.isEmpty()) {
                            addVideoStyleUserRow(list, myId, myName, getMyPhoto(), myGender, myAge, myLevel, "", d);
                        }
                        for (DataSnapshot c : items) {
                            String uid = c.getKey();
                            Object rawName = c.child("name").getValue();
                            String n = (rawName == null || String.valueOf(rawName).trim().isEmpty()) ? "User" : String.valueOf(rawName).trim();
                            String gd = c.child("gender").getValue(String.class);
                            String age = c.child("age").getValue() == null ? "22" : String.valueOf(c.child("age").getValue());
                            String lv = c.child("level").getValue() == null ? "1" : String.valueOf(c.child("level").getValue());
                            String ph = c.child("photo").getValue(String.class);
                            if (ph == null || ph.isEmpty()) ph = c.child("photoUrl").getValue(String.class);
                            addVideoStyleUserRow(list, uid, n, ph == null ? "" : ph, gd == null ? "" : gd, age, lv, "", d);
                        }
                    }

                    public void onCancelled(@NonNull DatabaseError e) {}
                });
            } else if ("Room admin".equals(selectedTab[0])) {
                if (amIOwner) {
                    Button btnAddAdmin = new Button(VoiceRoomActivity.this);
                    btnAddAdmin.setText("+ Add Room Admin");
                    btnAddAdmin.setAllCaps(false);
                    btnAddAdmin.setTextColor(0xFF1A1200);
                    btnAddAdmin.setTypeface(null, Typeface.BOLD);
                    btnAddAdmin.setBackground(pillDrawable(0xFFF5C344, 14f));
                    LinearLayout.LayoutParams addLp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                    );
                    addLp.bottomMargin = (int) dp(10);
                    btnAddAdmin.setLayoutParams(addLp);
                    btnAddAdmin.setOnClickListener(v -> {
                        d.dismiss();
                        showAddAdminDialog();
                    });
                    list.addView(btnAddAdmin);
                }

                activeRoomRef.child("admins").addListenerForSingleValueEvent(new ValueEventListener() {
                    public void onDataChange(@NonNull DataSnapshot sn) {
                        boolean any = false;
                        for (DataSnapshot c : sn.getChildren()) {
                            String aid = c.getKey();
                            if (aid == null) continue;
                            boolean isAdm = Boolean.TRUE.equals(c.getValue(Boolean.class))
                                || Boolean.TRUE.equals(c.child("active").getValue(Boolean.class));
                            if (!isAdm) continue;
                            any = true;
                            String aName = c.child("name").getValue(String.class);
                            if (TextUtils.isEmpty(aName)) aName = adminNamesMap.get(aid);
                            if (TextUtils.isEmpty(aName)) aName = "Admin (" + aid + ")";

                            LinearLayout rowWrap = new LinearLayout(VoiceRoomActivity.this);
                            rowWrap.setOrientation(LinearLayout.HORIZONTAL);
                            rowWrap.setGravity(Gravity.CENTER_VERTICAL);
                            addVideoStyleUserRow(rowWrap, aid, aName, "", "", "24", "20", amIOwner ? "Remove" : "Admin", d);
                            if (amIOwner && rowWrap.getChildCount() > 0) {
                                View lastChild = rowWrap.getChildAt(rowWrap.getChildCount() - 1);
                                if (lastChild instanceof TextView) {
                                    lastChild.setOnClickListener(remV -> {
                                        activeRoomRef.child("admins").child(aid).removeValue();
                                        Toast.makeText(VoiceRoomActivity.this, "Admin removed", Toast.LENGTH_SHORT).show();
                                        d.dismiss();
                                    });
                                }
                            }
                            list.addView(rowWrap);
                        }
                        if (!any) {
                            addNoDataView(list);
                        }
                    }

                    public void onCancelled(@NonNull DatabaseError e) {
                        addNoDataView(list);
                    }
                });
            } else if ("Top charts".equals(selectedTab[0])) {
                activeRoomRef.child("ranking").child("daily").addListenerForSingleValueEvent(new ValueEventListener() {
                    public void onDataChange(@NonNull DataSnapshot sn) {
                        list.removeAllViews();
                        List<DataSnapshot> arr = new ArrayList<>();
                        for (DataSnapshot c : sn.getChildren()) if (getLong(c, "coins") > 0) arr.add(c);
                        arr.sort((a, b) -> Long.compare(getLong(b, "coins"), getLong(a, "coins")));
                        for (DataSnapshot c : arr) {
                            String uid = c.getKey() == null ? "" : c.getKey();
                            String n = c.child("name").getValue(String.class);
                            String ph = c.child("photo").getValue(String.class);
                            long co = getLong(c, "coins");
                            addVideoStyleUserRow(list, uid, n == null ? "User" : n, ph == null ? "" : ph, "", "25", "28", fmt(co), d);
                        }
                        if (arr.isEmpty()) addNoDataView(list);
                    }

                    public void onCancelled(@NonNull DatabaseError e) {
                        addNoDataView(list);
                    }
                });
            } else {
                if (kickOutRecords.isEmpty()) {
                    addNoDataView(list);
                } else {
                    for (int i = 0; i < kickOutRecords.size(); i++) {
                        final int idx = i;
                        String rec = kickOutRecords.get(i);
                        LinearLayout row = new LinearLayout(VoiceRoomActivity.this);
                        row.setOrientation(LinearLayout.HORIZONTAL);
                        row.setGravity(Gravity.CENTER_VERTICAL);
                        row.setPadding((int) dp(12), (int) dp(10), (int) dp(12), (int) dp(10));
                        row.setBackground(strokePillDrawable(0x22FFFFFF, 0x33FFD56B, 0.8f, 12f));
                        LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                        );
                        rLp.bottomMargin = (int) dp(8);
                        row.setLayoutParams(rLp);

                        TextView tv = new TextView(VoiceRoomActivity.this);
                        tv.setText(rec);
                        tv.setTextColor(0xFFFFFFFF);
                        tv.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        row.addView(tv);

                        if (amIOwner || amIAdmin) {
                            TextView unblock = new TextView(VoiceRoomActivity.this);
                            unblock.setText("Remove");
                            unblock.setTextColor(0xFFFFD56B);
                            unblock.setTypeface(null, Typeface.BOLD);
                            unblock.setOnClickListener(v -> {
                                kickOutRecords.remove(idx);
                                Toast.makeText(VoiceRoomActivity.this, "Removed from block list", Toast.LENGTH_SHORT).show();
                                d.dismiss();
                            });
                            row.addView(unblock);
                        }
                        list.addView(row);
                    }
                }
            }
        };

        for (int i = 0; i < tabTitles.length; i++) {
            final String title = tabTitles[i];
            TextView tv = new TextView(this);
            tv.setText(title);
            tv.setPadding((int) dp(10), (int) dp(6), (int) dp(10), (int) dp(6));
            tv.setOnClickListener(v -> {
                selectedTab[0] = title;
                renderTab.run();
            });
            tabViews[i] = tv;
            tabsRow.addView(tv);
        }

        root.addView(tabsRow);
        root.addView(sv);
        renderTab.run();

        d.setContentView(root);
        d.show();
    }

    private void showAddAdminDialog() {
        if (!amIOwner) {
            Toast.makeText(this, "Only Room Owner can add Admin", Toast.LENGTH_SHORT).show();
            return;
        }
        AlertDialog.Builder b = new AlertDialog.Builder(this);
        b.setTitle("Add Room Admin");
        EditText et = new EditText(this);
        et.setHint("Enter User ID");
        b.setView(et);
        b.setPositiveButton("Add", (dlg, w) -> {
            String targetId = et.getText().toString().trim();
            if (targetId.isEmpty()) {
                Toast.makeText(this, "Enter a valid ID", Toast.LENGTH_SHORT).show();
                return;
            }
            if (isRoomOwnerUser(targetId)) {
                Toast.makeText(this, "User is already Room Owner", Toast.LENGTH_SHORT).show();
                return;
            }
            Map<String, Object> admData = new HashMap<>();
            admData.put("active", true);
            admData.put("assignedBy", myId);
            admData.put("assignedAt", System.currentTimeMillis());
            activeRoomRef.child("admins").child(targetId).setValue(admData);
            Toast.makeText(this, "Admin added: " + targetId, Toast.LENGTH_SHORT).show();
        });
        b.setNegativeButton("Cancel", null);
        b.show();
    }

    private void addNoDataView(LinearLayout parent) {
        TextView tv = new TextView(this);
        tv.setText("No Data");
        tv.setTextColor(0xFF9E9A94);
        tv.setTextSize(14f);
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(0, (int) dp(110), 0, (int) dp(110));
        parent.addView(tv);
    }

    private void addVideoStyleUserRow(LinearLayout parent, String uid, String name, String photo, String gender, String age, String level, String rightScore, BottomSheetDialog parentSheet) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding((int) dp(8), (int) dp(10), (int) dp(8), (int) dp(10));

        FrameLayout avWrap = new FrameLayout(this);
        LinearLayout.LayoutParams aLp = new LinearLayout.LayoutParams((int) dp(48), (int) dp(48));
        aLp.rightMargin = (int) dp(12);
        avWrap.setLayoutParams(aLp);
        avWrap.setBackground(pillDrawable(0xFF5D5752, 24f));

        TextView letter = new TextView(this);
        letter.setLayoutParams(new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
        ));
        letter.setGravity(Gravity.CENTER);
        String safeName = (name == null || name.isEmpty()) ? "User" : name;
        letter.setText(safeName.substring(0, 1).toUpperCase(Locale.ROOT));
        letter.setTextColor(0xFFFFFFFF);
        letter.setTextSize(18f);
        letter.setTypeface(null, Typeface.BOLD);
        avWrap.addView(letter);

        ImageView iv = new ImageView(this);
        iv.setLayoutParams(new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
        ));
        if (photo != null && !photo.trim().isEmpty() && !photo.equals("null")) {
            letter.setVisibility(View.GONE);
            loadPhoto(iv, photo);
        }
        avWrap.addView(iv);
        row.addView(avWrap);

        LinearLayout center = new LinearLayout(this);
        center.setOrientation(LinearLayout.VERTICAL);
        center.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        LinearLayout nameLine = new LinearLayout(this);
        nameLine.setOrientation(LinearLayout.HORIZONTAL);
        nameLine.setGravity(Gravity.CENTER_VERTICAL);

        TextView nmTv = new TextView(this);
        nmTv.setText(safeName);
        nmTv.setTextColor(0xFFFFFFFF);
        nmTv.setTextSize(15f);
        nmTv.setTypeface(null, Typeface.BOLD);
        nameLine.addView(nmTv);

        TextView lvBadge = new TextView(this);
        lvBadge.setText(genderAgeBadgeText(gender, age, level));
        lvBadge.setTextColor(0xFFFFFFFF);
        lvBadge.setTextSize(10f);
        lvBadge.setTypeface(null, Typeface.BOLD);
        lvBadge.setPadding((int) dp(7), (int) dp(1.5f), (int) dp(7), (int) dp(1.5f));
        lvBadge.setBackground(pillDrawable(genderBadgeColor(gender), 10f));
        LinearLayout.LayoutParams lvLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        lvLp.leftMargin = (int) dp(6);
        lvBadge.setLayoutParams(lvLp);
        nameLine.addView(lvBadge);

        center.addView(nameLine);

        LinearLayout badgesLine = new LinearLayout(this);
        badgesLine.setOrientation(LinearLayout.HORIZONTAL);
        badgesLine.setPadding(0, (int) dp(4), 0, 0);

        if (isRoomOwnerUser(uid)) {
            TextView own = new TextView(this);
            own.setText("🏠 Owner");
            own.setTextColor(0xFFFFFFFF);
            own.setTextSize(10f);
            own.setTypeface(null, Typeface.BOLD);
            own.setPadding((int) dp(8), (int) dp(2), (int) dp(8), (int) dp(2));
            own.setBackground(gradientPillDrawable(0xFF42A5F5, 0xFF1E88E5, 10f));
            badgesLine.addView(own);
        } else if (isRoomAdminUser(uid)) {
            TextView adm = new TextView(this);
            adm.setText("⭐ Admin");
            adm.setTextColor(0xFF1A1200);
            adm.setTextSize(10f);
            adm.setTypeface(null, Typeface.BOLD);
            adm.setPadding((int) dp(8), (int) dp(2), (int) dp(8), (int) dp(2));
            adm.setBackground(gradientPillDrawable(0xFFFFD56B, 0xFFF5A623, 10f));
            badgesLine.addView(adm);
        } else {
            TextView mem = new TextView(this);
            mem.setText("👤 Member");
            mem.setTextColor(0xFFE0E6ED);
            mem.setTextSize(10f);
            mem.setTypeface(null, Typeface.BOLD);
            mem.setPadding((int) dp(7), (int) dp(2), (int) dp(7), (int) dp(2));
            mem.setBackground(strokePillDrawable(0xAA263238, 0x88CFD8DC, 1f, 10f));
            badgesLine.addView(mem);
        }

        center.addView(badgesLine);
        row.addView(center);

        if (!TextUtils.isEmpty(rightScore)) {
            TextView scoreTv = new TextView(this);
            scoreTv.setText(rightScore);
            scoreTv.setTextColor(0xFFFFD56B);
            scoreTv.setTextSize(15f);
            scoreTv.setTypeface(null, Typeface.BOLD);
            row.addView(scoreTv);
        }

        row.setOnClickListener(v -> {
            parentSheet.dismiss();
            openMiniProfile(uid, safeName, photo);
        });
        parent.addView(row);
    }

    private void addOnlineRowCard(LinearLayout parent, int serial, String uid, String name, String photo, String country, String level, BottomSheetDialog parentSheet) {
        addVideoStyleUserRow(parent, uid, serial + ". " + name, photo, "", "24", level, "", parentSheet);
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

        if (amIOwner && !isRoomOwnerUser(tid) && !isSameUser(myId, tid)) {
            Button btnAdmin = new Button(this);
            btnAdmin.setText("Make / Toggle Room Admin");
            btnAdmin.setOnClickListener(x -> {
                activeRoomRef.child("admins").child(tid).get().addOnSuccessListener(as -> {
                    boolean cur = as.exists() && (Boolean.TRUE.equals(as.getValue(Boolean.class)) || Boolean.TRUE.equals(as.child("active").getValue(Boolean.class)));
                    if (cur) {
                        activeRoomRef.child("admins").child(tid).removeValue();
                        Toast.makeText(this, "Removed from Admin", Toast.LENGTH_SHORT).show();
                    } else {
                        Map<String, Object> ad = new HashMap<>();
                        ad.put("active", true);
                        ad.put("name", tname);
                        ad.put("assignedBy", myId);
                        activeRoomRef.child("admins").child(tid).setValue(ad);
                        Toast.makeText(this, "Promoted to Room Admin", Toast.LENGTH_SHORT).show();
                    }
                    d.dismiss();
                });
            });
            lay.addView(btnAdmin);
        }

        Button add = new Button(this);
        add.setText("Add Friend");
        add.setOnClickListener(x -> {
            if (isSameUser(tid, myId)) {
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
            if (isSameUser(tid, myId)) {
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
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding((int) dp(18), (int) dp(18), (int) dp(18), (int) dp(28));
        GradientDrawable bg = new GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{0xFF282019, 0xFF161311}
        );
        bg.setCornerRadii(new float[]{dp(26), dp(26), dp(26), dp(26), 0, 0, 0, 0});
        root.setBackground(bg);

        String displayTitle = (roomTitleText != null && !TextUtils.isEmpty(roomTitleText.getText()))
            ? roomTitleText.getText().toString() : "SR Voice Chat Room";

        LinearLayout topRow = new LinearLayout(this);
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        topRow.setGravity(Gravity.CENTER_VERTICAL);

        FrameLayout avBox = new FrameLayout(this);
        LinearLayout.LayoutParams aLp = new LinearLayout.LayoutParams((int) dp(58), (int) dp(58));
        aLp.rightMargin = (int) dp(12);
        avBox.setLayoutParams(aLp);
        avBox.setBackground(strokePillDrawable(0xFF4A3828, 0xFFFFD56B, 2f, 29f));

        TextView letter = new TextView(this);
        letter.setLayoutParams(new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
        ));
        letter.setGravity(Gravity.CENTER);
        letter.setText(displayTitle.substring(0, 1).toUpperCase(Locale.ROOT));
        letter.setTextColor(0xFFFFFFFF);
        letter.setTextSize(22f);
        letter.setTypeface(null, Typeface.BOLD);
        avBox.addView(letter);

        ImageView iv = new ImageView(this);
        iv.setLayoutParams(new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
        ));
        if (currentRoomPhotoUrl != null && !currentRoomPhotoUrl.trim().isEmpty() && !currentRoomPhotoUrl.equals("null")) {
            letter.setVisibility(View.GONE);
            loadRoomPhoto(iv);
        }
        avBox.addView(iv);
        topRow.addView(avBox);

        LinearLayout infoCol = new LinearLayout(this);
        infoCol.setOrientation(LinearLayout.VERTICAL);
        infoCol.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView titleTv = new TextView(this);
        titleTv.setText(displayTitle);
        titleTv.setTextColor(0xFFFFFFFF);
        titleTv.setTextSize(17f);
        titleTv.setTypeface(null, Typeface.BOLD);
        infoCol.addView(titleTv);

        TextView idTv = new TextView(this);
        idTv.setText("ID: " + roomOwnerId + "  📋");
        idTv.setTextColor(0xFFFFD56B);
        idTv.setTextSize(12.5f);
        idTv.setPadding(0, (int) dp(3), 0, (int) dp(4));
        idTv.setOnClickListener(v -> {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("RoomID", roomOwnerId));
            Toast.makeText(this, "Room ID Copied", Toast.LENGTH_SHORT).show();
        });
        infoCol.addView(idTv);

        LinearLayout badgeRow = new LinearLayout(this);
        badgeRow.setOrientation(LinearLayout.HORIZONTAL);
        badgeRow.setGravity(Gravity.CENTER_VERTICAL);

        TextView tagBadge = new TextView(this);
        tagBadge.setText("🔥 " + selectedLabel);
        tagBadge.setTextColor(0xFFFFFFFF);
        tagBadge.setTextSize(10.5f);
        tagBadge.setTypeface(null, Typeface.BOLD);
        tagBadge.setPadding((int) dp(8), (int) dp(2), (int) dp(8), (int) dp(2));
        tagBadge.setBackground(pillDrawable(0x998D4E2A, 10f));
        badgeRow.addView(tagBadge);

        TextView modeBadge = new TextView(this);
        modeBadge.setText(selectedRoomMode);
        modeBadge.setTextColor(0xFFFFE082);
        modeBadge.setTextSize(10.5f);
        modeBadge.setTypeface(null, Typeface.BOLD);
        modeBadge.setPadding((int) dp(8), (int) dp(2), (int) dp(8), (int) dp(2));
        modeBadge.setBackground(strokePillDrawable(0x662B2216, 0x88FFD56B, 1f, 10f));
        LinearLayout.LayoutParams mLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        mLp.leftMargin = (int) dp(6);
        modeBadge.setLayoutParams(mLp);
        badgeRow.addView(modeBadge);

        infoCol.addView(badgeRow);
        topRow.addView(infoCol);

        TextView followBtn = new TextView(this);
        followBtn.setText("+ Follow");
        followBtn.setTextColor(0xFF1A1200);
        followBtn.setTextSize(12.5f);
        followBtn.setTypeface(null, Typeface.BOLD);
        followBtn.setPadding((int) dp(14), (int) dp(7), (int) dp(14), (int) dp(7));
        followBtn.setBackground(pillDrawable(0xFFF5C344, 16f));
        followBtn.setOnClickListener(v -> {
            if (isSameUser(roomOwnerId, myId)) {
                Toast.makeText(this, "This is your room", Toast.LENGTH_SHORT).show();
                return;
            }
            resolveKey(roomOwnerId, tk -> resolveKey(myId, mk -> {
                if (tk.isEmpty() || mk.isEmpty()) return;
                FirebaseDatabase.getInstance().getReference("users").child(mk).child("following").child(tk).setValue(true);
                FirebaseDatabase.getInstance().getReference("users").child(tk).child("followers").child(mk).setValue(true);
                Toast.makeText(this, "Followed Room Owner ❤️", Toast.LENGTH_SHORT).show();
            }));
        });
        topRow.addView(followBtn);

        root.addView(topRow);

        TextView noticeLabel = new TextView(this);
        noticeLabel.setText("Room Introduction / Announcement");
        noticeLabel.setTextColor(0xFFD6C7B2);
        noticeLabel.setTextSize(12.5f);
        noticeLabel.setTypeface(null, Typeface.BOLD);
        noticeLabel.setPadding(0, (int) dp(16), 0, (int) dp(6));
        root.addView(noticeLabel);

        TextView noticeBody = new TextView(this);
        noticeBody.setText(currentAnnouncement.isEmpty()
            ? "Welcome to our voice chat room! Tap Edit Room to set a custom room introduction."
            : currentAnnouncement);
        noticeBody.setTextColor(0xFFFFFFFF);
        noticeBody.setTextSize(13.5f);
        noticeBody.setPadding((int) dp(14), (int) dp(12), (int) dp(14), (int) dp(12));
        noticeBody.setBackground(pillDrawable(0x22FFFFFF, 14f));
        root.addView(noticeBody);

        if (amIOwner) {
            TextView editNoticeBtn = new TextView(this);
            editNoticeBtn.setText("✏️ Edit Room & Announcement");
            editNoticeBtn.setTextColor(0xFF1A1200);
            editNoticeBtn.setTextSize(13.5f);
            editNoticeBtn.setTypeface(null, Typeface.BOLD);
            editNoticeBtn.setGravity(Gravity.CENTER);
            editNoticeBtn.setPadding(0, (int) dp(11), 0, (int) dp(11));
            editNoticeBtn.setBackground(pillDrawable(0xFFF5C344, 14f));
            LinearLayout.LayoutParams eLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            );
            eLp.topMargin = (int) dp(12);
            editNoticeBtn.setLayoutParams(eLp);
            editNoticeBtn.setOnClickListener(v -> {
                d.dismiss();
                openRoomSet();
            });
            root.addView(editNoticeBtn);
        }

        d.setContentView(root);
        d.show();
    }

    private void showBasicToolsBottomSheet() {
        BottomSheetDialog d = new BottomSheetDialog(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding((int) dp(16), (int) dp(14), (int) dp(16), (int) dp(26));
        GradientDrawable bg = new GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{0xFF18181B, 0xFF0E0E10}
        );
        bg.setCornerRadii(new float[]{dp(26), dp(26), dp(26), dp(26), 0, 0, 0, 0});
        root.setBackground(bg);

        View handle = new View(this);
        LinearLayout.LayoutParams hLp = new LinearLayout.LayoutParams((int) dp(38), (int) dp(4));
        hLp.gravity = Gravity.CENTER_HORIZONTAL;
        hLp.bottomMargin = (int) dp(14);
        handle.setLayoutParams(hLp);
        handle.setBackground(pillDrawable(0x44FFFFFF, 2f));
        root.addView(handle);

        TextView titleTv = new TextView(this);
        titleTv.setText("Room tools");
        titleTv.setTextColor(0xFFF4F4F5);
        titleTv.setTextSize(16f);
        titleTv.setTypeface(null, Typeface.BOLD);
        titleTv.setPadding((int) dp(4), 0, 0, (int) dp(14));
        root.addView(titleTv);

        String[] names = {
            "Room Mute",
            "Enable Effects",
            "Hide Other Room Wins",
            "Lock",
            "Room Theme",
            "Clear chat",
            "Clear Charm",
            "Requests to Mic",
            "Room setting"
        };
        String[] icons = {
            "🔇",
            "✨",
            "🚫",
            "🔒",
            "🖼️",
            "🧹",
            "💎",
            "🎤",
            "⚙️"
        };

        int totalItems = names.length;
        int rows = (int) Math.ceil(totalItems / 4.0);
        for (int row = 0; row < rows; row++) {
            LinearLayout rowLay = new LinearLayout(this);
            rowLay.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            );
            if (row > 0) rLp.topMargin = (int) dp(14);
            rowLay.setLayoutParams(rLp);

            for (int col = 0; col < 4; col++) {
                final int idx = row * 4 + col;
                if (idx >= totalItems) {
                    LinearLayout emptySlot = new LinearLayout(this);
                    emptySlot.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                    rowLay.addView(emptySlot);
                    continue;
                }
                if ((idx == 0 || idx == 3 || idx == 4 || idx == 6 || idx == 8) && !amIOwner && !amIAdmin) {
                    LinearLayout emptySlot = new LinearLayout(this);
                    emptySlot.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                    rowLay.addView(emptySlot);
                    continue;
                }

                LinearLayout cell = new LinearLayout(this);
                cell.setOrientation(LinearLayout.VERTICAL);
                cell.setGravity(Gravity.CENTER_HORIZONTAL);
                cell.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                cell.setPadding((int) dp(4), (int) dp(4), (int) dp(4), (int) dp(4));

                FrameLayout iconCircle = new FrameLayout(this);
                LinearLayout.LayoutParams icLp = new LinearLayout.LayoutParams((int) dp(52), (int) dp(52));
                iconCircle.setLayoutParams(icLp);
                iconCircle.setBackground(strokePillDrawable(0xFF222226, 0x33FFFFFF, 0.8f, 26f));

                TextView icTv = new TextView(this);
                icTv.setLayoutParams(new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
                ));
                icTv.setGravity(Gravity.CENTER);
                icTv.setText(icons[idx]);
                icTv.setTextColor(0xFFE4E4E7);
                icTv.setTextSize(20f);
                iconCircle.addView(icTv);
                cell.addView(iconCircle);

                String subLabel = names[idx];
                if (idx == 0 && roomMuteAll) subLabel = "Unmute Room";
                if (idx == 1) subLabel = effectSwitchOn ? "Effects On" : "Enable Effects";
                if (idx == 3 && isRoomLocked) subLabel = "Unlock";

                TextView lblTv = new TextView(this);
                lblTv.setText(subLabel);
                lblTv.setTextColor(0xFFD4D4D8);
                lblTv.setTextSize(11f);
                lblTv.setGravity(Gravity.CENTER);
                lblTv.setMaxLines(2);
                lblTv.setPadding(0, (int) dp(6), 0, 0);
                cell.addView(lblTv);

                cell.setOnClickListener(v -> {
                    d.dismiss();
                    handleRoomToolAction(idx);
                });
                rowLay.addView(cell);
            }
            root.addView(rowLay);
        }

        d.setContentView(root);
        d.show();
    }

    private void handleRoomToolAction(int idx) {
        switch (idx) {
            case 0:
                if (!amIOwner && !amIAdmin) {
                    Toast.makeText(this, "Only Owner / Admin can mute room", Toast.LENGTH_SHORT).show();
                    return;
                }
                roomMuteAll = !roomMuteAll;
                lastLocalRoomUpdateTs = System.currentTimeMillis();
                activeRoomRef.child("muteAll").setValue(roomMuteAll);
                activeRoomRef.child("updatedAt").setValue(lastLocalRoomUpdateTs);
                roomMetaRef.child("muteAll").setValue(roomMuteAll);
                roomMetaRef.child("updatedAt").setValue(lastLocalRoomUpdateTs);
                updateSeatsUI();
                Toast.makeText(this, roomMuteAll ? "Room mics muted" : "Room mics unmuted", Toast.LENGTH_SHORT).show();
                break;
            case 1:
                effectSwitchOn = !effectSwitchOn;
                Toast.makeText(this, effectSwitchOn ? "Gift & Entry Effects ON" : "Effects OFF", Toast.LENGTH_SHORT).show();
                break;
            case 2:
                hideOtherRoomWins = !hideOtherRoomWins;
                Toast.makeText(this, hideOtherRoomWins ? "Other room wins hidden" : "Other room wins visible", Toast.LENGTH_SHORT).show();
                break;
            case 3:
                if (!amIOwner && !amIAdmin) {
                    Toast.makeText(this, "Only Owner / Admin can lock room", Toast.LENGTH_SHORT).show();
                    return;
                }
                isRoomLocked = !isRoomLocked;
                lastLocalRoomUpdateTs = System.currentTimeMillis();
                activeRoomRef.child("locked").setValue(isRoomLocked);
                activeRoomRef.child("updatedAt").setValue(lastLocalRoomUpdateTs);
                roomMetaRef.child("locked").setValue(isRoomLocked);
                roomMetaRef.child("updatedAt").setValue(lastLocalRoomUpdateTs);
                Toast.makeText(this, isRoomLocked ? "Room Locked" : "Room Unlocked", Toast.LENGTH_SHORT).show();
                break;
            case 4:
                if (amIOwner) openRoomSet();
                else Toast.makeText(this, "Only Room Owner can change Theme", Toast.LENGTH_SHORT).show();
                break;
            case 5:
                storedChatItems.clear();
                renderedChatKeys.clear();
                if (chatListContainer != null) chatListContainer.removeAllViews();
                Toast.makeText(this, "Chat cleared", Toast.LENGTH_SHORT).show();
                break;
            case 6:
                if (!amIOwner && !amIAdmin) {
                    Toast.makeText(this, "Only Owner / Admin can clear charm", Toast.LENGTH_SHORT).show();
                    return;
                }
                for (int i = 0; i < MAX_SEATS; i++) {
                    seatShowCoins.put("seat_" + i, 0L);
                    activeRoomRef.child("seats").child("seat_" + i).child("liveShowCoins").setValue(0);
                }
                updateSeatsUI();
                Toast.makeText(this, "Seat charm coins cleared", Toast.LENGTH_SHORT).show();
                break;
            case 7:
                showMicOrderDialog();
                break;
            case 8:
                if (amIOwner) openRoomSet();
                else Toast.makeText(this, "Only Room Owner can open Room setting", Toast.LENGTH_SHORT).show();
                break;
        }
    }

    private void showMicOrderDialog() {
        StringBuilder sb = new StringBuilder();
        sb.append("Room Mode: ").append(selectedRoomMode).append("\n\n");
        boolean anyMic = false;
        for (int i = 0; i < seatCount; i++) {
            String uid = seatUserId.get("seat_" + i);
            if (uid != null && !uid.isEmpty()) {
                anyMic = true;
                String nm = seatUserName.get("seat_" + i);
                boolean mu = Boolean.TRUE.equals(seatMuted.get("seat_" + i));
                sb.append("Seat ").append(i + 1).append(": ").append(nm == null ? "User" : nm)
                    .append(mu ? " (Muted)" : " (Active)").append("\n");
            }
        }
        if (!anyMic) sb.append("No users currently on mic.\n");
        if (!micRequests.isEmpty()) {
            sb.append("\nMic Requests:\n");
            for (String req : micRequests) sb.append("• ").append(req).append("\n");
        }
        new AlertDialog.Builder(this)
            .setTitle("Mic Order & Requests")
            .setMessage(sb.toString().trim())
            .setPositiveButton("OK", null)
            .show();
    }

    private View buildMicPreviewCard(int count, boolean selected) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams((int) dp(104), (int) dp(108));
        cLp.rightMargin = (int) dp(10);
        card.setLayoutParams(cLp);
        card.setBackground(strokePillDrawable(
            selected ? 0xFF3A2918 : 0xFF281D14,
            selected ? 0xFFF5C344 : 0x44FFD56B,
            selected ? 2f : 1f,
            14f
        ));

        FrameLayout micsBox = new FrameLayout(this);
        micsBox.setLayoutParams(new LinearLayout.LayoutParams((int) dp(78), (int) dp(60)));

        int cols = 5;
        int rows = (int) Math.ceil(count / (double) cols);
        float iconSizeSp = count >= 15 ? 9.5f : 11.5f;

        LinearLayout miniGrid = new LinearLayout(this);
        miniGrid.setOrientation(LinearLayout.VERTICAL);
        miniGrid.setGravity(Gravity.CENTER);
        miniGrid.setLayoutParams(new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
        ));
        int placed = 0;
        for (int r = 0; r < rows; r++) {
            LinearLayout rLay = new LinearLayout(this);
            rLay.setOrientation(LinearLayout.HORIZONTAL);
            rLay.setGravity(Gravity.CENTER);
            for (int c = 0; c < cols && placed < count; c++) {
                placed++;
                TextView micIcon = new TextView(this);
                LinearLayout.LayoutParams mLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
                );
                mLp.setMargins((int) dp(1.5f), (int) dp(1.5f), (int) dp(1.5f), (int) dp(1.5f));
                micIcon.setLayoutParams(mLp);
                micIcon.setText("🎤");
                micIcon.setTextSize(iconSizeSp);
                micIcon.setTextColor(selected ? 0xFFFFD56B : 0xFFD9C7B2);
                rLay.addView(micIcon);
            }
            miniGrid.addView(rLay);
        }
        micsBox.addView(miniGrid);

        if (selected) {
            TextView checkBadge = new TextView(this);
            FrameLayout.LayoutParams chLp = new FrameLayout.LayoutParams((int) dp(18), (int) dp(18));
            chLp.gravity = Gravity.TOP | Gravity.END;
            checkBadge.setLayoutParams(chLp);
            checkBadge.setGravity(Gravity.CENTER);
            checkBadge.setText("✓");
            checkBadge.setTextColor(0xFF1A1200);
            checkBadge.setTextSize(10f);
            checkBadge.setTypeface(null, Typeface.BOLD);
            checkBadge.setBackground(pillDrawable(0xFFF5C344, 9f));
            micsBox.addView(checkBadge);
        }

        card.addView(micsBox);

        TextView lbl = new TextView(this);
        lbl.setText(count + " Mic");
        lbl.setTextColor(selected ? 0xFFFFD56B : 0xFFD9C7B2);
        lbl.setTextSize(12f);
        lbl.setTypeface(null, selected ? Typeface.BOLD : Typeface.NORMAL);
        lbl.setPadding(0, (int) dp(4), 0, 0);
        card.addView(lbl);
        return card;
    }

    private void openRoomSet() {
        if (!amIOwner) {
            Toast.makeText(this, "Only Room Owner can edit room settings", Toast.LENGTH_SHORT).show();
            return;
        }

        Dialog fullDialog = new Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        fullDialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        LinearLayout screenRoot = new LinearLayout(this);
        screenRoot.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable screenBg = new GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{0xFF231810, 0xFF18110C, 0xFF120D09}
        );
        screenRoot.setBackground(screenBg);

        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setPadding((int) dp(14), (int) dp(14), (int) dp(14), (int) dp(12));

        TextView backBtn = new TextView(this);
        backBtn.setText("←");
        backBtn.setTextColor(0xFFFFFFFF);
        backBtn.setTextSize(22f);
        backBtn.setPadding((int) dp(6), (int) dp(2), (int) dp(14), (int) dp(2));
        backBtn.setOnClickListener(v -> fullDialog.dismiss());
        topBar.addView(backBtn);

        TextView topTitle = new TextView(this);
        topTitle.setText("Room setting");
        topTitle.setTextColor(0xFFFFFFFF);
        topTitle.setTextSize(18f);
        topTitle.setTypeface(null, Typeface.BOLD);
        topTitle.setGravity(Gravity.CENTER);
        topTitle.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        topBar.addView(topTitle);

        View spacer = new View(this);
        spacer.setLayoutParams(new LinearLayout.LayoutParams((int) dp(32), (int) dp(1)));
        topBar.addView(spacer);

        screenRoot.addView(topBar);

        ScrollView scroll = new ScrollView(this);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
        ));

        LinearLayout lay = new LinearLayout(this);
        lay.setOrientation(LinearLayout.VERTICAL);
        lay.setPadding((int) dp(14), (int) dp(6), (int) dp(14), (int) dp(24));

        LinearLayout coverCard = new LinearLayout(this);
        coverCard.setOrientation(LinearLayout.HORIZONTAL);
        coverCard.setGravity(Gravity.CENTER_VERTICAL);
        coverCard.setPadding((int) dp(14), (int) dp(10), (int) dp(14), (int) dp(10));
        coverCard.setBackground(pillDrawable(0xFF2B1E14, 14f));
        LinearLayout.LayoutParams ccLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        ccLp.bottomMargin = (int) dp(10);
        coverCard.setLayoutParams(ccLp);

        TextView coverLbl = new TextView(this);
        coverLbl.setText("Room cover");
        coverLbl.setTextColor(0xFFFFFFFF);
        coverLbl.setTextSize(14.5f);
        coverLbl.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        coverCard.addView(coverLbl);

        dialogRoomPhoto = new ImageView(this);
        dialogRoomPhoto.setLayoutParams(new LinearLayout.LayoutParams((int) dp(42), (int) dp(42)));
        loadRoomPhoto(dialogRoomPhoto);
        coverCard.addView(dialogRoomPhoto);

        coverCard.setOnClickListener(v -> pickRoomPhoto.launch("image/*"));
        lay.addView(coverCard);

        String curRoomTitle = (roomTitleText != null && !TextUtils.isEmpty(roomTitleText.getText()))
            ? roomTitleText.getText().toString() : (myName + "'s room");
        LinearLayout nameCard = new LinearLayout(this);
        nameCard.setOrientation(LinearLayout.HORIZONTAL);
        nameCard.setGravity(Gravity.CENTER_VERTICAL);
        nameCard.setPadding((int) dp(14), (int) dp(8), (int) dp(14), (int) dp(8));
        nameCard.setBackground(pillDrawable(0xFF2B1E14, 14f));
        LinearLayout.LayoutParams nmcLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        nmcLp.bottomMargin = (int) dp(10);
        nameCard.setLayoutParams(nmcLp);

        TextView nameLbl = new TextView(this);
        nameLbl.setText("Room name");
        nameLbl.setTextColor(0xFFFFFFFF);
        nameLbl.setTextSize(14.5f);
        nameCard.addView(nameLbl);

        EditText etN = new EditText(this);
        etN.setText(curRoomTitle);
        etN.setHint("Enter room name");
        etN.setTextColor(0xFFE2D3C1);
        etN.setHintTextColor(0xFF8F7E6B);
        etN.setTextSize(14f);
        etN.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        etN.setBackgroundColor(android.graphics.Color.TRANSPARENT);
        etN.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        nameCard.addView(etN);
        lay.addView(nameCard);

        LinearLayout introCard = new LinearLayout(this);
        introCard.setOrientation(LinearLayout.VERTICAL);
        introCard.setPadding((int) dp(14), (int) dp(12), (int) dp(14), (int) dp(12));
        introCard.setBackground(pillDrawable(0xFF2B1E14, 14f));
        LinearLayout.LayoutParams icLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        icLp.bottomMargin = (int) dp(10);
        introCard.setLayoutParams(icLp);

        TextView introLbl = new TextView(this);
        introLbl.setText("Room introduction");
        introLbl.setTextColor(0xFFFFFFFF);
        introLbl.setTextSize(14.5f);
        introLbl.setPadding(0, 0, 0, (int) dp(8));
        introCard.addView(introLbl);

        EditText etA = new EditText(this);
        etA.setText(sanitizeText(currentAnnouncement));
        etA.setHint("Write room announcement...");
        etA.setTextColor(0xFFE2D3C1);
        etA.setHintTextColor(0xFF8F7E6B);
        etA.setTextSize(13.5f);
        etA.setMinLines(3);
        etA.setGravity(Gravity.TOP | Gravity.START);
        etA.setBackground(pillDrawable(0xFF22170F, 10f));
        etA.setPadding((int) dp(10), (int) dp(10), (int) dp(10), (int) dp(10));
        introCard.addView(etA);
        lay.addView(introCard);

        LinearLayout typeCard = new LinearLayout(this);
        typeCard.setOrientation(LinearLayout.HORIZONTAL);
        typeCard.setGravity(Gravity.CENTER_VERTICAL);
        typeCard.setPadding((int) dp(14), (int) dp(14), (int) dp(14), (int) dp(14));
        typeCard.setBackground(pillDrawable(0xFF2B1E14, 14f));
        LinearLayout.LayoutParams tcLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        tcLp.bottomMargin = (int) dp(14);
        typeCard.setLayoutParams(tcLp);

        TextView typeLbl = new TextView(this);
        typeLbl.setText("Room Type");
        typeLbl.setTextColor(0xFFFFFFFF);
        typeLbl.setTextSize(14.5f);
        typeLbl.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        typeCard.addView(typeLbl);

        TextView typeVal = new TextView(this);
        typeVal.setText(selectedRoomType);
        typeVal.setTextColor(0xFFD9C7B2);
        typeVal.setTextSize(13.5f);
        typeCard.addView(typeVal);

        typeCard.setOnClickListener(v -> {
            String[] types = {"Party", "Chat", "Music", "Gaming", "VIP"};
            new AlertDialog.Builder(this).setTitle("Room Type").setItems(types, (dd, w) -> {
                selectedRoomType = types[w];
                selectedLabel = types[w];
                typeVal.setText(selectedRoomType);
            }).show();
        });
        lay.addView(typeCard);

        TextView micSecLbl = new TextView(this);
        micSecLbl.setText("Mic setting");
        micSecLbl.setTextColor(0xFFFFFFFF);
        micSecLbl.setTextSize(14.5f);
        micSecLbl.setPadding((int) dp(2), 0, 0, (int) dp(8));
        lay.addView(micSecLbl);

        HorizontalScrollView micScroll = new HorizontalScrollView(this);
        micScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout.LayoutParams msLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        msLp.bottomMargin = (int) dp(14);
        micScroll.setLayoutParams(msLp);

        LinearLayout micRow = new LinearLayout(this);
        micRow.setOrientation(LinearLayout.HORIZONTAL);
        int[] micChoices = {9, 10, 15, 20};
        final Runnable[] refreshMicCards = {null};
        refreshMicCards[0] = () -> {
            micRow.removeAllViews();
            for (int mc : micChoices) {
                View card = buildMicPreviewCard(mc, seatCount == mc);
                card.setOnClickListener(v -> {
                    seatCount = mc;
                    refreshMicCards[0].run();
                });
                micRow.addView(card);
            }
        };
        refreshMicCards[0].run();
        micScroll.addView(micRow);
        lay.addView(micScroll);

        TextView modeSecLbl = new TextView(this);
        modeSecLbl.setText("Room Mode");
        modeSecLbl.setTextColor(0xFFFFFFFF);
        modeSecLbl.setTextSize(14.5f);
        modeSecLbl.setPadding((int) dp(2), 0, 0, (int) dp(8));
        lay.addView(modeSecLbl);

        LinearLayout modeRow = new LinearLayout(this);
        modeRow.setOrientation(LinearLayout.HORIZONTAL);
        modeRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams mdLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        mdLp.bottomMargin = (int) dp(14);
        modeRow.setLayoutParams(mdLp);

        TextView openModeBtn = new TextView(this);
        TextView assignedModeBtn = new TextView(this);
        Runnable refreshModeUI = () -> {
            boolean isOpen = "Open mode".equals(selectedRoomMode);
            openModeBtn.setText((isOpen ? "◉ " : "○ ") + "Open mode");
            openModeBtn.setTextColor(isOpen ? 0xFFF5C344 : 0xFFD9C7B2);
            openModeBtn.setTypeface(null, isOpen ? Typeface.BOLD : Typeface.NORMAL);
            assignedModeBtn.setText((!isOpen ? "◉ " : "○ ") + "Assigned mode");
            assignedModeBtn.setTextColor(!isOpen ? 0xFFF5C344 : 0xFFD9C7B2);
            assignedModeBtn.setTypeface(null, !isOpen ? Typeface.BOLD : Typeface.NORMAL);
        };
        openModeBtn.setTextSize(13.5f);
        openModeBtn.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        openModeBtn.setOnClickListener(v -> {
            selectedRoomMode = "Open mode";
            refreshModeUI.run();
        });

        assignedModeBtn.setTextSize(13.5f);
        assignedModeBtn.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        assignedModeBtn.setOnClickListener(v -> {
            selectedRoomMode = "Assigned mode";
            refreshModeUI.run();
        });

        refreshModeUI.run();
        modeRow.addView(openModeBtn);
        modeRow.addView(assignedModeBtn);
        lay.addView(modeRow);

        TextView labelSecLbl = new TextView(this);
        labelSecLbl.setText("Room Label");
        labelSecLbl.setTextColor(0xFFFFFFFF);
        labelSecLbl.setTextSize(14.5f);
        labelSecLbl.setPadding((int) dp(2), 0, 0, (int) dp(8));
        lay.addView(labelSecLbl);

        String[] labelsList = {"Party", "Friends", "Chat", "Game", "Music", "Couple"};
        String[] labelIcons = {"🎉", "👥", "💬", "🎮", "🎵", "❤️"};
        LinearLayout chipRow1 = new LinearLayout(this);
        chipRow1.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams cr1Lp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        cr1Lp.bottomMargin = (int) dp(8);
        chipRow1.setLayoutParams(cr1Lp);

        LinearLayout chipRow2 = new LinearLayout(this);
        chipRow2.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams cr2Lp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        cr2Lp.bottomMargin = (int) dp(14);
        chipRow2.setLayoutParams(cr2Lp);

        final Runnable[] refreshLabelChips = {null};
        refreshLabelChips[0] = () -> {
            chipRow1.removeAllViews();
            chipRow2.removeAllViews();
            for (int i = 0; i < labelsList.length; i++) {
                final String lbName = labelsList[i];
                final String lbIcon = labelIcons[i];
                boolean active = lbName.equalsIgnoreCase(selectedLabel);
                TextView chip = new TextView(this);
                chip.setText(lbIcon + " " + lbName);
                chip.setTextColor(active ? 0xFF1A1200 : 0xFFE2D3C1);
                chip.setTextSize(12.5f);
                chip.setTypeface(null, active ? Typeface.BOLD : Typeface.NORMAL);
                chip.setGravity(Gravity.CENTER);
                chip.setPadding((int) dp(10), (int) dp(8), (int) dp(10), (int) dp(8));
                chip.setBackground(pillDrawable(active ? 0xFFF5C344 : 0xFF2B1E14, 10f));
                LinearLayout.LayoutParams chLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                if (i % 3 != 2) chLp.rightMargin = (int) dp(8);
                chip.setLayoutParams(chLp);
                chip.setOnClickListener(v -> {
                    selectedLabel = lbName;
                    selectedRoomType = lbName;
                    refreshLabelChips[0].run();
                });
                if (i < 3) chipRow1.addView(chip);
                else chipRow2.addView(chip);
            }
        };
        refreshLabelChips[0].run();
        lay.addView(chipRow1);
        lay.addView(chipRow2);

        TextView themeSecLbl = new TextView(this);
        themeSecLbl.setText("Room Theme");
        themeSecLbl.setTextColor(0xFFFFFFFF);
        themeSecLbl.setTextSize(14.5f);
        themeSecLbl.setPadding((int) dp(2), 0, 0, (int) dp(8));
        lay.addView(themeSecLbl);

        HorizontalScrollView themeScroll = new HorizontalScrollView(this);
        themeScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout.LayoutParams tsLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        tsLp.bottomMargin = (int) dp(14);
        themeScroll.setLayoutParams(tsLp);

        LinearLayout themeRow = new LinearLayout(this);
        themeRow.setOrientation(LinearLayout.HORIZONTAL);

        final Runnable[] refreshThemeCards = {null};
        refreshThemeCards[0] = () -> {
            themeRow.removeAllViews();

            LinearLayout upCard = new LinearLayout(this);
            upCard.setOrientation(LinearLayout.VERTICAL);
            upCard.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams uLp = new LinearLayout.LayoutParams((int) dp(92), (int) dp(126));
            uLp.rightMargin = (int) dp(10);
            upCard.setLayoutParams(uLp);
            boolean customActive = "Custom Theme".equals(selectedTheme);
            upCard.setBackground(strokePillDrawable(
                0xFF2B1E14,
                customActive ? 0xFFF5C344 : 0x44FFD56B,
                customActive ? 2f : 1f,
                12f
            ));

            TextView upArrow = new TextView(this);
            upArrow.setText("⬆");
            upArrow.setTextColor(0xFFFFFFFF);
            upArrow.setTextSize(20f);
            upCard.addView(upArrow);

            TextView upLbl = new TextView(this);
            upLbl.setText("Upload");
            upLbl.setTextColor(0xFFFFFFFF);
            upLbl.setTextSize(12.5f);
            upLbl.setPadding(0, (int) dp(4), 0, (int) dp(2));
            upCard.addView(upLbl);

            TextView maxLbl = new TextView(this);
            maxLbl.setText("Max 2 MB");
            maxLbl.setTextColor(0xFF9C8A76);
            maxLbl.setTextSize(10.5f);
            upCard.addView(maxLbl);

            upCard.setOnClickListener(v -> pickCustomThemeLauncher.launch("image/*"));
            themeRow.addView(upCard);

            for (DemoThemeItem item : DEMO_THEMES) {
                boolean isSel = item.name.equalsIgnoreCase(selectedTheme);
                FrameLayout tCard = new FrameLayout(this);
                LinearLayout.LayoutParams tLp = new LinearLayout.LayoutParams((int) dp(92), (int) dp(126));
                tLp.rightMargin = (int) dp(10);
                tCard.setLayoutParams(tLp);
                tCard.setBackground(strokePillDrawable(
                    0xFF2B1E14,
                    isSel ? 0xFFF5C344 : 0x33FFD56B,
                    isSel ? 2.5f : 1f,
                    12f
                ));

                ImageView thumb = new ImageView(this);
                thumb.setLayoutParams(new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
                ));
                thumb.setScaleType(ImageView.ScaleType.CENTER_CROP);
                try {
                    Glide.with(VoiceRoomActivity.this).load(item.url).centerCrop().into(thumb);
                } catch (Exception ignored) {}
                tCard.addView(thumb);

                if (isSel) {
                    TextView chk = new TextView(this);
                    FrameLayout.LayoutParams chLp = new FrameLayout.LayoutParams((int) dp(20), (int) dp(20));
                    chLp.gravity = Gravity.TOP | Gravity.END;
                    chLp.topMargin = (int) dp(5);
                    chLp.rightMargin = (int) dp(5);
                    chk.setLayoutParams(chLp);
                    chk.setGravity(Gravity.CENTER);
                    chk.setText("✓");
                    chk.setTextColor(0xFF1A1200);
                    chk.setTextSize(11f);
                    chk.setTypeface(null, Typeface.BOLD);
                    chk.setBackground(pillDrawable(0xFFF5C344, 10f));
                    tCard.addView(chk);
                }

                tCard.setOnClickListener(v -> {
                    selectedTheme = item.name;
                    customThemeBase64 = "";
                    applyTheme(selectedTheme);
                    refreshThemeCards[0].run();
                });
                themeRow.addView(tCard);
            }
        };
        refreshThemeCards[0].run();
        themeScroll.addView(themeRow);
        lay.addView(themeScroll);

        LinearLayout blockRow = new LinearLayout(this);
        blockRow.setOrientation(LinearLayout.HORIZONTAL);
        blockRow.setGravity(Gravity.CENTER_VERTICAL);
        blockRow.setPadding((int) dp(14), (int) dp(14), (int) dp(14), (int) dp(14));
        blockRow.setBackground(pillDrawable(0xFF2B1E14, 14f));
        LinearLayout.LayoutParams blLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        blLp.bottomMargin = (int) dp(10);
        blockRow.setLayoutParams(blLp);

        TextView blTv = new TextView(this);
        blTv.setText("Block List");
        blTv.setTextColor(0xFFFFFFFF);
        blTv.setTextSize(14.5f);
        blTv.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        blockRow.addView(blTv);

        TextView blArrow = new TextView(this);
        blArrow.setText("›");
        blArrow.setTextColor(0xFF9C8A76);
        blArrow.setTextSize(20f);
        blockRow.addView(blArrow);

        blockRow.setOnClickListener(v -> {
            fullDialog.dismiss();
            openOnlineSheetWithTabs("Block list");
        });
        lay.addView(blockRow);

        LinearLayout adminRow = new LinearLayout(this);
        adminRow.setOrientation(LinearLayout.HORIZONTAL);
        adminRow.setGravity(Gravity.CENTER_VERTICAL);
        adminRow.setPadding((int) dp(14), (int) dp(14), (int) dp(14), (int) dp(14));
        adminRow.setBackground(pillDrawable(0xFF2B1E14, 14f));

        TextView adTv = new TextView(this);
        adTv.setText("Room Admin");
        adTv.setTextColor(0xFFFFFFFF);
        adTv.setTextSize(14.5f);
        adTv.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        adminRow.addView(adTv);

        TextView adArrow = new TextView(this);
        adArrow.setText("›");
        adArrow.setTextColor(0xFF9C8A76);
        adArrow.setTextSize(20f);
        adminRow.addView(adArrow);

        adminRow.setOnClickListener(v -> {
            fullDialog.dismiss();
            openOnlineSheetWithTabs("Room admin");
        });
        lay.addView(adminRow);

        scroll.addView(lay);
        screenRoot.addView(scroll);

        LinearLayout saveBar = new LinearLayout(this);
        saveBar.setOrientation(LinearLayout.VERTICAL);
        saveBar.setPadding((int) dp(16), (int) dp(10), (int) dp(16), (int) dp(18));
        saveBar.setBackgroundColor(0xFF160F0A);

        TextView saveBtn = new TextView(this);
        saveBtn.setText("Save");
        saveBtn.setTextColor(0xFF1A1200);
        saveBtn.setTextSize(16f);
        saveBtn.setTypeface(null, Typeface.BOLD);
        saveBtn.setGravity(Gravity.CENTER);
        saveBtn.setPadding(0, (int) dp(13), 0, (int) dp(13));
        saveBtn.setBackground(gradientPillDrawable(0xFFFFD56B, 0xFFE59A1C, 24f));

        saveBtn.setOnClickListener(v -> {
            if (!amIOwner) {
                Toast.makeText(this, "Only Room Owner can save settings", Toast.LENGTH_SHORT).show();
                return;
            }
            String rn = etN.getText().toString().trim();
            String an = sanitizeText(etA.getText().toString().trim());
            if (rn.isEmpty()) rn = myName + "'s room";
            currentAnnouncement = an;
            syncAnnouncementNotice(an);

            String ph = currentRoomPhotoUrl;
            if (pickedRoomPhotoBase64 != null && !pickedRoomPhotoBase64.isEmpty()) ph = pickedRoomPhotoBase64;
            else if (pickedRoomPhotoUri != null) ph = pickedRoomPhotoUri.toString();
            currentRoomPhotoUrl = ph;
            if (roomHeaderProfileImg != null) loadRoomPhoto(roomHeaderProfileImg);

            long savedAt = System.currentTimeMillis();
            lastLocalRoomUpdateTs = savedAt;

            Map<String, Object> m = new HashMap<>();
            m.put("roomId", roomId);
            m.put("roomOwnerId", roomOwnerId);
            m.put("ownerId", roomOwnerId);
            m.put("ownerName", myName);
            m.put("roomName", rn);
            m.put("title", rn);
            m.put("announcement", an);
            m.put("password", roomPassword);
            m.put("locked", isRoomLocked);
            m.put("muteAll", roomMuteAll);
            m.put("seatCount", seatCount);
            m.put("roomMode", selectedRoomMode);
            m.put("theme", selectedTheme);
            m.put("customThemeBase64", customThemeBase64);
            m.put("label", selectedLabel);
            m.put("roomType", selectedRoomType);
            m.put("photo", ph);
            m.put("photoUrl", ph);
            m.put("isActive", true);
            m.put("updatedAt", savedAt);

            activeRoomRef.updateChildren(m);
            roomMetaRef.updateChildren(m);
            applyTheme(selectedTheme);
            applySeatCount();
            updateSeatsUI();
            if (roomTitleText != null) roomTitleText.setText(rn);
            if (tvRoomName != null) tvRoomName.setText(rn);
            saveCache(rn, ph);
            Toast.makeText(this, "Room settings updated!", Toast.LENGTH_SHORT).show();
            fullDialog.dismiss();
        });

        etN.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            public void onTextChanged(CharSequence s, int start, int before, int count) {}
            public void afterTextChanged(Editable s) {
                saveBtn.setAlpha(1f);
            }
        });
        etA.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            public void onTextChanged(CharSequence s, int start, int before, int count) {}
            public void afterTextChanged(Editable s) {
                saveBtn.setAlpha(1f);
            }
        });

        saveBar.addView(saveBtn);
        screenRoot.addView(saveBar);

        fullDialog.setContentView(screenRoot);
        if (fullDialog.getWindow() != null) {
            fullDialog.getWindow().setLayout(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            );
        }
        fullDialog.show();
    }

    private void saveCache(String rn, String ph) {
        try {
            getSharedPreferences("SR_ROOM_CACHE_" + roomOwnerId, MODE_PRIVATE).edit()
                .putString("roomName", rn)
                .putString("photo", ph)
                .putString("announcement", sanitizeText(currentAnnouncement))
                .putString("theme", selectedTheme)
                .putString("customThemeBase64", customThemeBase64)
                .putString("label", selectedLabel)
                .putString("roomType", selectedRoomType)
                .putString("roomMode", selectedRoomMode)
                .putInt("seatCount", seatCount)
                .putLong("updatedAt", lastLocalRoomUpdateTs)
                .apply();
        } catch (Exception ignored) {}
    }

    private void restoreCache() {
        try {
            SharedPreferences c = getSharedPreferences("SR_ROOM_CACHE_" + roomOwnerId, MODE_PRIVATE);
            String rn = c.getString("roomName", "");
            String ph = c.getString("photo", "");
            String th = c.getString("theme", "Golden Hearts");
            String cth = c.getString("customThemeBase64", "");
            String lb = c.getString("label", "Party");
            String rt = c.getString("roomType", lb);
            String md = c.getString("roomMode", "Open mode");
            String an = sanitizeText(c.getString("announcement", ""));
            int sc = c.getInt("seatCount", 20);
            long cachedTs = c.getLong("updatedAt", 0L);
            if (cachedTs > lastLocalRoomUpdateTs) lastLocalRoomUpdateTs = cachedTs;
            if (sc == 9 || sc == 10 || sc == 15 || sc == 20) seatCount = sc;
            if (!rn.isEmpty()) {
                if (roomTitleText != null) roomTitleText.setText(rn);
                if (tvRoomName != null) tvRoomName.setText(rn);
            }
            if (!ph.isEmpty()) {
                currentRoomPhotoUrl = ph;
                if (roomHeaderProfileImg != null) loadRoomPhoto(roomHeaderProfileImg);
            }
            if (!lb.isEmpty()) selectedLabel = lb;
            if (!rt.isEmpty()) selectedRoomType = rt;
            if (!md.isEmpty()) selectedRoomMode = md;
            currentAnnouncement = an;
            syncAnnouncementNotice(an);
            customThemeBase64 = cth;
            selectedTheme = th;
            applyTheme(th);
        } catch (Exception ignored) {}
    }

    private void checkRole() {
        amIOwner = isSameUser(myId, roomOwnerId);
        if (layoutOwnerTools != null) layoutOwnerTools.setVisibility(View.GONE);

        if (adminsListener != null && activeRoomRef != null) {
            try {
                activeRoomRef.child("admins").removeEventListener(adminsListener);
            } catch (Exception ignored) {}
        }
        adminsListener = new ValueEventListener() {
            public void onDataChange(@NonNull DataSnapshot sn) {
                boolean foundAdmin = false;
                adminNamesMap.clear();
                for (DataSnapshot c : sn.getChildren()) {
                    String aid = c.getKey();
                    if (aid == null) continue;
                    boolean active = Boolean.TRUE.equals(c.getValue(Boolean.class))
                        || Boolean.TRUE.equals(c.child("active").getValue(Boolean.class));
                    if (active) {
                        String aname = c.child("name").getValue(String.class);
                        if (!TextUtils.isEmpty(aname)) adminNamesMap.put(aid, aname);
                        if (isSameUser(myId, aid)) foundAdmin = true;
                    }
                }
                amIAdmin = foundAdmin;
                updateSeatsUI();
                rebuildFilteredChatList();
            }

            public void onCancelled(@NonNull DatabaseError e) {}
        };
        activeRoomRef.child("admins").addValueEventListener(adminsListener);
    }

    private void promptRoomPasswordIfNeeded() {
        if (amIOwner || passwordVerified || passwordPromptShown) return;
        if (!isRoomLocked && TextUtils.isEmpty(roomPassword)) return;
        passwordPromptShown = true;

        EditText et = new EditText(this);
        et.setHint("Enter Room Password");
        et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);

        AlertDialog dlg = new AlertDialog.Builder(this)
            .setTitle("🔒 Locked Room")
            .setMessage("This room is locked by the Owner. Please enter the room password to join.")
            .setView(et)
            .setCancelable(false)
            .setPositiveButton("Enter", null)
            .setNegativeButton("Exit", (d, w) -> exitRoom(false))
            .create();

        dlg.setOnShowListener(dialogInterface -> {
            Button pos = dlg.getButton(AlertDialog.BUTTON_POSITIVE);
            pos.setOnClickListener(v -> {
                String entered = et.getText().toString().trim();
                if (!TextUtils.isEmpty(roomPassword) && roomPassword.equals(entered)) {
                    passwordVerified = true;
                    dlg.dismiss();
                    Toast.makeText(this, "Room unlocked!", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(this, "Wrong password! Try again.", Toast.LENGTH_SHORT).show();
                }
            });
        });
        dlg.show();
    }

    private void applyRoomSnapshot(@NonNull DataSnapshot sn) {
        if (!sn.exists()) return;
        long remoteTs = getLong(sn, "updatedAt");
        if (lastLocalRoomUpdateTs > 0 && remoteTs > 0 && remoteTs < lastLocalRoomUpdateTs) {
            return;
        }
        if (remoteTs > lastLocalRoomUpdateTs) {
            lastLocalRoomUpdateTs = remoteTs;
        }

        String rn = sn.child("roomName").getValue(String.class);
        if (rn == null || rn.isEmpty()) rn = sn.child("title").getValue(String.class);
        if (rn == null || rn.isEmpty()) rn = sn.child("name").getValue(String.class);
        if (rn != null && !rn.isEmpty()) {
            if (roomTitleText != null) roomTitleText.setText(rn);
            if (tvRoomName != null) tvRoomName.setText(rn);
        }
        String ph = sn.child("photo").getValue(String.class);
        if (ph == null || ph.isEmpty()) ph = sn.child("photoUrl").getValue(String.class);
        if (ph != null && !ph.isEmpty()) {
            currentRoomPhotoUrl = ph;
            if (roomHeaderProfileImg != null) loadRoomPhoto(roomHeaderProfileImg);
        }
        String cth = sn.child("customThemeBase64").getValue(String.class);
        if (cth != null) customThemeBase64 = cth;

        String th = sn.child("theme").getValue(String.class);
        if (th != null && !th.isEmpty()) {
            selectedTheme = th;
            applyTheme(selectedTheme);
        }
        String lb = sn.child("label").getValue(String.class);
        if (lb != null && !lb.isEmpty()) selectedLabel = lb;

        String rt = sn.child("roomType").getValue(String.class);
        if (rt != null && !rt.isEmpty()) selectedRoomType = rt;
        else if (lb != null && !lb.isEmpty()) selectedRoomType = lb;

        String md = sn.child("roomMode").getValue(String.class);
        if (md != null && !md.isEmpty()) selectedRoomMode = md;

        Object scObj = sn.child("seatCount").getValue();
        if (scObj != null) {
            try {
                int parsedSc = Integer.parseInt(String.valueOf(scObj));
                if ((parsedSc == 9 || parsedSc == 10 || parsedSc == 15 || parsedSc == 20) && parsedSc != seatCount) {
                    seatCount = parsedSc;
                    applySeatCount();
                }
            } catch (Exception ignored) {}
        }

        Boolean lk = sn.child("locked").getValue(Boolean.class);
        if (lk != null) isRoomLocked = lk;
        Boolean ma = sn.child("muteAll").getValue(Boolean.class);
        if (ma != null) roomMuteAll = ma;
        String pw = sn.child("password").getValue(String.class);
        if (pw != null) roomPassword = pw;

        promptRoomPasswordIfNeeded();

        if (sn.hasChild("announcement")) {
            String an = sanitizeText(sn.child("announcement").getValue(String.class));
            syncAnnouncementNotice(an);
        }

        if (rn != null && !rn.isEmpty()) saveCache(rn, currentRoomPhotoUrl);
    }

    private void loadRoomInfo() {
        if (activeRoomMetaListener != null && activeRoomRef != null) {
            try {
                activeRoomRef.removeEventListener(activeRoomMetaListener);
            } catch (Exception ignored) {}
        }
        activeRoomMetaListener = new ValueEventListener() {
            public void onDataChange(@NonNull DataSnapshot sn) {
                if (sn.exists()) {
                    applyRoomSnapshot(sn);
                } else {
                    roomMetaRef.addListenerForSingleValueEvent(new ValueEventListener() {
                        public void onDataChange(@NonNull DataSnapshot ms) {
                            if (ms.exists()) applyRoomSnapshot(ms);
                        }

                        public void onCancelled(@NonNull DatabaseError e) {}
                    });
                }
            }

            public void onCancelled(@NonNull DatabaseError e) {}
        };
        activeRoomRef.addValueEventListener(activeRoomMetaListener);

        if (roomMetaListener != null && roomMetaRef != null) {
            try {
                roomMetaRef.removeEventListener(roomMetaListener);
            } catch (Exception ignored) {}
        }
        roomMetaListener = new ValueEventListener() {
            public void onDataChange(@NonNull DataSnapshot ms) {
                if (ms.exists()) applyRoomSnapshot(ms);
            }

            public void onCancelled(@NonNull DatabaseError e) {}
        };
        roomMetaRef.addValueEventListener(roomMetaListener);
    }

    private void syncPhoto() {
        resolveKey(myId, rk -> {
            if (rk == null || rk.isEmpty()) return;
            FirebaseDatabase.getInstance().getReference("users").child(rk).get().addOnSuccessListener(s -> {
                if (!s.exists()) return;
                String[] ks = {"photo", "photoUrl", "profilePhoto", "avatar", "imageUrl", "userPhoto"};
                for (String k : ks) {
                    String v = s.child(k).getValue(String.class);
                    if (v != null && !v.trim().isEmpty() && !v.equals("null")) {
                        myPhoto = v.trim();
                        if (prefs != null) prefs.edit().putString("USER_PHOTO", myPhoto).apply();
                        break;
                    }
                }
                String un = s.child("name").getValue(String.class);
                if (un != null && !un.trim().isEmpty()) {
                    myName = un.trim();
                    if (prefs != null) prefs.edit().putString("USER_NAME", myName).apply();
                }
                String gd = s.child("gender").getValue(String.class);
                if (gd != null && !gd.trim().isEmpty()) {
                    myGender = gd.trim();
                    if (prefs != null) prefs.edit().putString("USER_GENDER", myGender).apply();
                }
                Object ageObj = s.child("age").getValue();
                if (ageObj != null && !String.valueOf(ageObj).trim().isEmpty()) {
                    myAge = String.valueOf(ageObj).trim();
                    if (prefs != null) prefs.edit().putString("USER_AGE", myAge).apply();
                }
                Object lvObj = s.child("level").getValue();
                if (lvObj != null && !String.valueOf(lvObj).trim().isEmpty()) {
                    myLevel = String.valueOf(lvObj).trim();
                    if (prefs != null) prefs.edit().putString("USER_LEVEL", myLevel).apply();
                }
                if (activeRoomRef != null && myId != null && !myId.isEmpty()) {
                    Map<String, Object> u = new HashMap<>();
                    u.put("name", myName);
                    u.put("photo", myPhoto);
                    u.put("photoUrl", myPhoto);
                    u.put("gender", myGender == null ? "" : myGender);
                    u.put("age", myAge == null ? "22" : myAge);
                    u.put("level", myLevel);
                    DatabaseReference userOnlineRef = activeRoomRef.child("online_users").child(myId);
                    userOnlineRef.updateChildren(u);
                    userOnlineRef.onDisconnect().removeValue();
                }
            });
        });
    }

    private void openGameList() {
        BottomSheetDialog d = new BottomSheetDialog(this);
        LinearLayout lay = new LinearLayout(this);
        lay.setOrientation(LinearLayout.VERTICAL);
        lay.setPadding(30, 30, 30, 30);
        String[] g = {"🎰 Lucky Wheel", "🎲 Dice Roll", "🪙 Coin Flip", "🎯 Spin & Win"};
        for (String s : g) {
            Button b = new Button(this);
            b.setText(s);
            b.setOnClickListener(v -> {
                d.dismiss();
                playGame(s);
            });
            lay.addView(b);
        }
        d.setContentView(lay);
        d.show();
    }

    private void playGame(String g) {
        int bet = 50;
        resolveKey(myId, senderKey -> {
            if (senderKey == null || senderKey.isEmpty()) {
                Toast.makeText(this, "Wallet not found", Toast.LENGTH_SHORT).show();
                return;
            }
            DatabaseReference sr = FirebaseDatabase.getInstance().getReference("users").child(senderKey);
            sr.addListenerForSingleValueEvent(new ValueEventListener() {
                public void onDataChange(@NonNull DataSnapshot ss) {
                    long real = readWallet(ss);
                    if (real < bet) {
                        Toast.makeText(VoiceRoomActivity.this, "Need " + bet + " Coins to play!", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    boolean win = Math.random() < 0.45;
                    long delta = win ? bet : -bet;
                    long fin = Math.max(0L, real + delta);
                    Map<String, Object> up = new HashMap<>();
                    up.put("coins", fin);
                    up.put("coinBalance", fin);
                    up.put("walletCoins", fin);
                    up.put("sendingCoins", fin);
                    sr.updateChildren(up);
                    myWalletBalance = fin;
                    String msg = win
                        ? ("🎮 " + myName + " won " + bet + " Coins in " + g + " 🎉")
                        : ("🎮 " + myName + " tried " + g + " (" + bet + " Coins)");
                    Map<String, Object> gm = new HashMap<>();
                    gm.put("roomId", roomId);
                    gm.put("roomOwnerId", roomOwnerId);
                    gm.put("senderId", myId);
                    gm.put("senderName", myName);
                    gm.put("senderPhoto", getMyPhoto());
                    gm.put("senderCountry", myCountry);
                    gm.put("senderGender", myGender == null ? "" : myGender);
                    gm.put("senderAge", myAge == null ? "22" : myAge);
                    gm.put("senderLevel", myLevel);
                    gm.put("category", "Game");
                    gm.put("msg", msg);
                    gm.put("time", System.currentTimeMillis());
                    activeRoomRef.child("chats").push().setValue(gm);
                    Toast.makeText(VoiceRoomActivity.this, win ? ("You won +" + bet + " Coins!") : ("-" + bet + " Coins"), Toast.LENGTH_SHORT).show();
                }

                public void onCancelled(@NonNull DatabaseError e) {}
            });
        });
    }

    private void openLuckBox() {
        playGame("🎰 Lucky Box");
    }

    private void openReward() {
        new AlertDialog.Builder(this)
            .setTitle("🚀 Room Boost & Rewards")
            .setMessage("Send gifts or play room games to climb the Wealth leaderboard and earn charm/wealth levels!")
            .setPositiveButton("OK", null)
            .show();
    }

    private void showPowerMenu() {
        BottomSheetDialog d = new BottomSheetDialog(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding((int) dp(18), (int) dp(16), (int) dp(18), (int) dp(26));
        GradientDrawable bg = new GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{0xFF282219, 0xFF151312}
        );
        bg.setCornerRadii(new float[]{dp(26), dp(26), dp(26), dp(26), 0, 0, 0, 0});
        root.setBackground(bg);

        TextView title = new TextView(this);
        title.setText("Room Action");
        title.setTextColor(0xFFFFD56B);
        title.setTextSize(16f);
        title.setTypeface(null, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, 0, 0, (int) dp(14));
        root.addView(title);

        TextView keepBtn = new TextView(this);
        keepBtn.setText("📌 Keep (Minimize Room)");
        keepBtn.setTextColor(0xFFFFFFFF);
        keepBtn.setTextSize(15f);
        keepBtn.setTypeface(null, Typeface.BOLD);
        keepBtn.setGravity(Gravity.CENTER);
        keepBtn.setPadding(0, (int) dp(13), 0, (int) dp(13));
        keepBtn.setBackground(strokePillDrawable(0x443B2E1E, 0x88FFD56B, 1f, 15f));
        LinearLayout.LayoutParams kLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        kLp.bottomMargin = (int) dp(10);
        keepBtn.setLayoutParams(kLp);
        keepBtn.setOnClickListener(v -> {
            d.dismiss();
            isExiting = false;
            finish();
        });
        root.addView(keepBtn);

        TextView lv = new TextView(this);
        lv.setText("🚪 Exit Room");
        lv.setTextColor(0xFFFFFFFF);
        lv.setTextSize(15f);
        lv.setTypeface(null, Typeface.BOLD);
        lv.setGravity(Gravity.CENTER);
        lv.setPadding(0, (int) dp(13), 0, (int) dp(13));
        lv.setBackground(pillDrawable(0x66D32F2F, 15f));
        LinearLayout.LayoutParams lLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        lLp.bottomMargin = (int) dp(10);
        lv.setLayoutParams(lLp);
        lv.setOnClickListener(v -> {
            d.dismiss();
            exitRoom(false);
        });
        root.addView(lv);

        if (amIOwner) {
            TextView cl = new TextView(this);
            cl.setText("🔒 Close Room");
            cl.setTextColor(0xFFFF8A80);
            cl.setTextSize(15f);
            cl.setTypeface(null, Typeface.BOLD);
            cl.setGravity(Gravity.CENTER);
            cl.setPadding(0, (int) dp(13), 0, (int) dp(13));
            cl.setBackground(strokePillDrawable(0x444A1818, 0x88FF5252, 1f, 15f));
            cl.setOnClickListener(v -> {
                d.dismiss();
                exitRoom(true);
            });
            root.addView(cl);
        }

        d.setContentView(root);
        d.show();
    }

    private void exitRoom(boolean closeRoom) {
        if (isExiting) return;
        isExiting = true;
        int ms = mySeat();
        if (ms != -1) leaveSeat(ms);
        if (activeRoomRef != null && myId != null && !myId.isEmpty()) {
            DatabaseReference uRef = activeRoomRef.child("online_users").child(myId);
            uRef.onDisconnect().cancel();
            uRef.removeValue();
        }
        if (closeRoom && amIOwner && activeRoomRef != null) {
            activeRoomRef.removeValue();
            roomMetaRef.child("isActive").setValue(false);
        }
        resetLocalSessionChatOnExit();
        finish();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        try {
            if (rankingTotalListener != null && activeRoomRef != null)
                activeRoomRef.child("ranking").child("daily").removeEventListener(rankingTotalListener);
        } catch (Exception ignored) {}
        try {
            if (myWalletListenerUid != null && myWalletRefUid != null)
                myWalletRefUid.removeEventListener(myWalletListenerUid);
        } catch (Exception ignored) {}
        try {
            if (myWalletListenerProfile != null && myWalletRefProfile != null)
                myWalletRefProfile.removeEventListener(myWalletListenerProfile);
        } catch (Exception ignored) {}
        try {
            if (roomMetaListener != null && roomMetaRef != null)
                roomMetaRef.removeEventListener(roomMetaListener);
        } catch (Exception ignored) {}
        try {
            if (activeRoomMetaListener != null && activeRoomRef != null)
                activeRoomRef.removeEventListener(activeRoomMetaListener);
        } catch (Exception ignored) {}
        try {
            if (seatsListener != null && activeRoomRef != null)
                activeRoomRef.child("seats").removeEventListener(seatsListener);
        } catch (Exception ignored) {}
        try {
            if (onlineCountListener != null && activeRoomRef != null)
                activeRoomRef.child("online_users").removeEventListener(onlineCountListener);
        } catch (Exception ignored) {}
        try {
            if (adminsListener != null && activeRoomRef != null)
                activeRoomRef.child("admins").removeEventListener(adminsListener);
        } catch (Exception ignored) {}
        try {
            if (chatListener != null && chatQuery != null)
                chatQuery.removeEventListener(chatListener);
        } catch (Exception ignored) {}
        try {
            if (giftEffectListener != null && giftEffectQuery != null)
                giftEffectQuery.removeEventListener(giftEffectListener);
        } catch (Exception ignored) {}
        try {
            if (entryListener != null && activeRoomRef != null)
                activeRoomRef.child("online_users").removeEventListener(entryListener);
        } catch (Exception ignored) {}

        if (isExiting || isFinishing()) {
            resetLocalSessionChatOnExit();
        }
    }
}
