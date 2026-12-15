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
    private TextView tvRoomName, roomTitleText, roomInfoText, textRankingTotalCoins, textRoomRankNumber, txtEntryName, txtEntryVipName;
    private ImageView roomHeaderProfileImg, roomHeaderHeadwearImg, imgRoomBackground, imgEntryVip;
    private Button btnRoomSet, btnRoomEdit;
    private View layoutOwnerTools, layoutEntryEffect, layoutRankingBanner, layoutRankPositionPill, chatPopupBar, bottomBarContainer;
    private LinearLayout seatsGridContainer, chatListContainer;
    private RecyclerView rvOnline;
    private DatabaseReference activeRoomRef, roomMetaRef, myWalletRefUid, myWalletRefProfile;
    private SharedPreferences prefs;
    private ImageView dialogRoomPhoto;
    private Uri pickedRoomPhotoUri;
    private String pickedRoomPhotoBase64, selectedTheme = "Desert Sunset", selectedLabel = "Party", selectedRoomType = "Party", selectedRoomMode = "Open mode";
    private String currentRoomPhotoUrl = "", currentAnnouncement = "", rankingTab = "daily", selectedGiftName = "Rose", selectedGiftTargetId = "", selectedGiftTargetName = "";
    private int selectedGiftPrice = 10, selectedGiftCount = 1, seatCount = 9;
    private long myWalletBalance, myWalletUidNode, myWalletProfileNode, roomTotalCoins, joinTime, chatSessionStartTime;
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
        final String level;
        final String msg;

        StoredChatItem(String key, String category, String senderId, String name, String photo, String country, String level, String msg) {
            this.key = key;
            this.category = category;
            this.senderId = senderId;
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
            lt.setTextSize(17f);
            lt.setTextColor(0xFFFFFFFF);
            lt.setTypeface(null, Typeface.BOLD);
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
                }
            } catch (Exception e) {
                pickedRoomPhotoBase64 = null;
            }
            if (dialogRoomPhoto != null) Glide.with(this).load(uri).circleCrop().into(dialogRoomPhoto);
        }
    });

    private String themeUrl(String th) {
        if ("Royal Palace".equals(th)) return "https://images.pexels.com/photos/1537086/pexels-photo-1537086.jpeg?auto=compress&cs=tinysrgb&w=1080";
        if ("Starry Pool".equals(th)) return "https://images.pexels.com/photos/258154/pexels-photo-258154.jpeg?auto=compress&cs=tinysrgb&w=1080";
        if ("Moonlight Couple".equals(th)) return "https://images.pexels.com/photos/1549326/pexels-photo-1549326.jpeg?auto=compress&cs=tinysrgb&w=1080";
        if ("Golden Hearts".equals(th)) return "https://images.pexels.com/photos/1024960/pexels-photo-1024960.jpeg?auto=compress&cs=tinysrgb&w=1080";
        if ("Crystal Hall".equals(th)) return "https://images.pexels.com/photos/161758/governor-s-mansion-montgomery-alabama-grand-staircase-161758.jpeg?auto=compress&cs=tinysrgb&w=1080";
        if ("Desert Pyramid".equals(th)) return "https://images.pexels.com/photos/71241/pyramid-egypt-desert-sky-71241.jpeg?auto=compress&cs=tinysrgb&w=1080";
        if ("Desert Sunset".equals(th)) return "https://images.pexels.com/photos/1680140/pexels-photo-1680140.jpeg?auto=compress&cs=tinysrgb&w=1080";
        return "";
    }

    private void applyTheme(String th) {
        selectedTheme = th;
        if (imgRoomBackground == null) return;
        String url = themeUrl(th);
        if (url.isEmpty()) {
            imgRoomBackground.setImageDrawable(null);
            imgRoomBackground.setBackgroundColor(0xFF140F1E);
            return;
        }
        try {
            Glide.with(this).load(url).centerCrop().into(imgRoomBackground);
        } catch (Exception ignored) {}
    }

    private void stylePremiumChrome() {
        View headerPill = findViewById(R.id.layoutRoomHeaderPill);
        if (headerPill != null) headerPill.setBackground(pillDrawable(0x661C1917, 22f));

        View minBtn = findViewById(R.id.btnMinimizeRoom);
        if (minBtn != null) minBtn.setBackground(pillDrawable(0x551A1718, 17f));

        View pwrBtn = findViewById(R.id.btnPower);
        if (pwrBtn != null) pwrBtn.setBackground(pillDrawable(0x551A1718, 17f));

        if (layoutRankingBanner != null) {
            layoutRankingBanner.setBackground(strokePillDrawable(0x662B2216, 0x55FFD56B, 0.8f, 13f));
        }
        if (layoutRankPositionPill != null) {
            layoutRankPositionPill.setBackground(strokePillDrawable(0x662B2216, 0x55FFD56B, 0.8f, 13f));
        }

        View onlinePill = findViewById(R.id.layoutOnlinePill);
        if (onlinePill != null) onlinePill.setBackground(pillDrawable(0x661C1B22, 13f));

        View openChat = findViewById(R.id.btnOpenChat);
        if (openChat != null) openChat.setBackground(pillDrawable(0x55222026, 19f));

        View giftBox = findViewById(R.id.btnGiftBox);
        if (giftBox != null) giftBox.setBackground(pillDrawable(0xCCFF3D57, 20f));

        View gameBtn = findViewById(R.id.btnGame);
        if (gameBtn != null) gameBtn.setBackground(pillDrawable(0x55222026, 19f));

        View roomTools = findViewById(R.id.btnRoomTools);
        if (roomTools != null) roomTools.setBackground(pillDrawable(0x55222026, 19f));

        View micToggle = findViewById(R.id.btnMicToggle);
        if (micToggle != null) micToggle.setBackground(pillDrawable(0x55222026, 19f));

        View floatReward = findViewById(R.id.btnFloatReward);
        if (floatReward != null) floatReward.setBackground(strokePillDrawable(0x88381E12, 0xAAFFD56B, 1f, 22f));

        View floatWheel = findViewById(R.id.btnFloatLuckyWheel);
        if (floatWheel != null) floatWheel.setBackground(strokePillDrawable(0x88321445, 0xAAFF4081, 1f, 22f));

        View floatRocket = findViewById(R.id.btnFloatRocket);
        if (floatRocket != null) floatRocket.setBackground(strokePillDrawable(0x8812283A, 0xAA40C4FF, 1f, 20f));

        EditText inputInline = findViewById(R.id.inputChatMessage);
        if (inputInline != null) inputInline.setBackground(pillDrawable(0x26FFFFFF, 20f));

        TextView sendInline = findViewById(R.id.btnChatOption);
        if (sendInline != null) sendInline.setBackground(pillDrawable(0xFFF5C344, 20f));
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
        try {
            FirebaseUser fu = FirebaseAuth.getInstance().getCurrentUser();
            if (fu != null && fu.getUid() != null) myFirebaseUid = fu.getUid();
        } catch (Exception ignored) {}
        if (myId.isEmpty() && !myFirebaseUid.isEmpty()) myId = myFirebaseUid;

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
            mt.setBackground(pillDrawable(0x55222026, 19f));
        } else {
            boolean muted = Boolean.TRUE.equals(seatMuted.get("seat_" + s));
            mt.setText(muted ? "🔇" : "🎤");
            mt.setBackground(pillDrawable(muted ? 0x88FF5252 : 0x8800C853, 19f));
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
        storedChatItems.add(new StoredChatItem(joinKey, "Chat", myId, myName, getMyPhoto(), myCountry, myLevel, "joined the room"));
        if (!TextUtils.isEmpty(currentAnnouncement)) {
            String annKey = "room_ann_" + roomOwnerId + "_" + currentAnnouncement.hashCode();
            renderedChatKeys.add(annKey);
            storedChatItems.add(new StoredChatItem(annKey, "Chat", roomOwnerId, "Announcement", currentRoomPhotoUrl, "", "1", currentAnnouncement));
        }
        rebuildFilteredChatList();
    }

    private void syncAnnouncementNotice(String announcement) {
        String clean = announcement == null ? "" : announcement.trim();
        boolean changed = !clean.equals(currentAnnouncement);
        currentAnnouncement = clean;
        TextView legacyNotice = findViewById(R.id.roomNoticeBarText);
        if (legacyNotice != null) legacyNotice.setVisibility(View.GONE);

        if (changed) {
            if (!clean.isEmpty()) {
                String annKey = "room_ann_" + roomOwnerId + "_" + clean.hashCode();
                if (!renderedChatKeys.contains(annKey)) {
                    renderedChatKeys.add(annKey);
                    storedChatItems.add(new StoredChatItem(annKey, "Chat", roomOwnerId, "Announcement", currentRoomPhotoUrl, "", "1", clean));
                }
            }
            rebuildFilteredChatList();
        }
    }

    private boolean matchesFilter(String category) {
        if ("All".equals(activeChatFilter)) return true;
        if ("Chat".equals(activeChatFilter)) return "Chat".equalsIgnoreCase(category) || "Notice".equalsIgnoreCase(category);
        if ("Lucky".equals(activeChatFilter)) return "Gift".equalsIgnoreCase(category) || "Lucky".equalsIgnoreCase(category);
        if ("Game".equals(activeChatFilter)) return "Game".equalsIgnoreCase(category);
        return true;
    }

    private void recordAndRenderChatItem(String key, String category, String senderId, String name, String photo, String co, String lv, String msg) {
        if (msg == null || msg.trim().isEmpty()) return;
        String safeKey = (key == null || key.trim().isEmpty()) ? ("msg_" + System.currentTimeMillis() + "_" + storedChatItems.size()) : key.trim();
        if (renderedChatKeys.contains(safeKey)) return;
        renderedChatKeys.add(safeKey);

        storedChatItems.add(new StoredChatItem(safeKey, category, senderId, name, photo, co, lv, msg));
        if (storedChatItems.size() > 120) {
            StoredChatItem removed = storedChatItems.remove(0);
            if (!removed.key.isEmpty()) renderedChatKeys.remove(removed.key);
        }
        if (matchesFilter(category)) {
            addChatRowToContainer(category, senderId, name, photo, co, lv, msg);
        }
    }

    private void rebuildFilteredChatList() {
        if (chatListContainer == null) return;
        chatListContainer.removeAllViews();
        for (StoredChatItem item : storedChatItems) {
            if (matchesFilter(item.category)) {
                addChatRowToContainer(item.category, item.senderId, item.name, item.photo, item.country, item.level, item.msg);
            }
        }
        if (chatScrollView != null) {
            chatScrollView.post(() -> chatScrollView.fullScroll(View.FOCUS_DOWN));
        }
    }

    private void addChatRowToContainer(String category, String senderId, String n, String ph, String co, String lv, String msg) {
        if (chatListContainer == null) return;
        chatListContainer.setVisibility(View.VISIBLE);
        if (chatScrollView != null) chatScrollView.setVisibility(View.VISIBLE);

        // Compact join line matching demo: "<Name> : joined the room"
        if ("joined the room".equals(msg)) {
            LinearLayout joinPill = new LinearLayout(this);
            joinPill.setOrientation(LinearLayout.HORIZONTAL);
            joinPill.setGravity(Gravity.CENTER_VERTICAL);
            joinPill.setPadding((int) dp(10), (int) dp(5), (int) dp(12), (int) dp(5));
            joinPill.setBackground(pillDrawable(0x5518171E, 14f));
            LinearLayout.LayoutParams jLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
            );
            jLp.bottomMargin = (int) dp(6);
            joinPill.setLayoutParams(jLp);

            TextView tvJoin = new TextView(this);
            tvJoin.setText((n == null || n.isEmpty() ? "User" : n) + " : joined the room");
            tvJoin.setTextColor(0xFF9EE6FF);
            tvJoin.setTextSize(12.5f);
            tvJoin.setTypeface(null, Typeface.BOLD);
            joinPill.addView(tvJoin);

            chatListContainer.addView(joinPill);
            scrollChatToBottom();
            return;
        }

        // Announcement card inside chat area
        if ("Announcement".equals(n) && isRoomOwnerUser(senderId)) {
            LinearLayout annCard = new LinearLayout(this);
            annCard.setOrientation(LinearLayout.VERTICAL);
            annCard.setPadding((int) dp(12), (int) dp(8), (int) dp(12), (int) dp(8));
            annCard.setBackground(strokePillDrawable(0x882A1F14, 0x88F5C344, 1f, 14f));
            LinearLayout.LayoutParams aLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
            );
            aLp.bottomMargin = (int) dp(7);
            annCard.setLayoutParams(aLp);

            TextView annHdr = new TextView(this);
            annHdr.setText("📢 Announcement");
            annHdr.setTextColor(0xFFF5C344);
            annHdr.setTextSize(11f);
            annHdr.setTypeface(null, Typeface.BOLD);
            annCard.addView(annHdr);

            TextView annTxt = new TextView(this);
            annTxt.setText(msg);
            annTxt.setTextColor(0xFFFFFFFF);
            annTxt.setTextSize(13f);
            annTxt.setPadding(0, (int) dp(2), 0, 0);
            annCard.addView(annTxt);

            chatListContainer.addView(annCard);
            scrollChatToBottom();
            return;
        }

        // Standard Chat Row (Avatar + Name + Lv + Owner/Knight Badges + Bubble)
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
        avatarWrap.setBackground(pillDrawable(0xFF4A4852, 17f));

        TextView avatarLetter = new TextView(this);
        avatarLetter.setLayoutParams(new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
        ));
        avatarLetter.setGravity(Gravity.CENTER);
        String safeName = (n == null || n.isEmpty()) ? "User" : n;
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
        nameTv.setTextColor(0xFFEAECEF);
        nameTv.setTextSize(12.5f);
        nameTv.setTypeface(null, Typeface.BOLD);
        metaRow.addView(nameTv);

        TextView lvBadge = new TextView(this);
        lvBadge.setText("Lv." + (lv == null || lv.isEmpty() ? "1" : lv));
        lvBadge.setTextColor(0xFFFFFFFF);
        lvBadge.setTextSize(9.5f);
        lvBadge.setTypeface(null, Typeface.BOLD);
        lvBadge.setPadding((int) dp(6), (int) dp(1), (int) dp(6), (int) dp(1));
        lvBadge.setBackground(pillDrawable(0xFF2196F3, 8f));
        LinearLayout.LayoutParams lvLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        lvLp.leftMargin = (int) dp(5);
        lvBadge.setLayoutParams(lvLp);
        metaRow.addView(lvBadge);

        if (isRoomOwnerUser(senderId)) {
            TextView ownerBadge = new TextView(this);
            ownerBadge.setText("🏠 Owner");
            ownerBadge.setTextColor(0xFF1A1200);
            ownerBadge.setTextSize(9.5f);
            ownerBadge.setTypeface(null, Typeface.BOLD);
            ownerBadge.setPadding((int) dp(6), (int) dp(1), (int) dp(6), (int) dp(1));
            ownerBadge.setBackground(pillDrawable(0xFFF5C344, 8f));
            LinearLayout.LayoutParams owLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
            );
            owLp.leftMargin = (int) dp(4);
            ownerBadge.setLayoutParams(owLp);
            metaRow.addView(ownerBadge);
        }

        TextView knightBadge = new TextView(this);
        knightBadge.setText("🛡️ Knight");
        knightBadge.setTextColor(0xFFFFFFFF);
        knightBadge.setTextSize(9.5f);
        knightBadge.setTypeface(null, Typeface.BOLD);
        knightBadge.setPadding((int) dp(6), (int) dp(1), (int) dp(6), (int) dp(1));
        knightBadge.setBackground(pillDrawable(0xFF455A64, 8f));
        LinearLayout.LayoutParams knLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        knLp.leftMargin = (int) dp(4);
        knightBadge.setLayoutParams(knLp);
        metaRow.addView(knightBadge);

        rightCol.addView(metaRow);

        TextView msgBubble = new TextView(this);
        msgBubble.setText(msg);
        msgBubble.setTextColor("Gift".equals(category) ? 0xFFFFD56B : 0xFFFFFFFF);
        msgBubble.setTextSize(13f);
        msgBubble.setPadding((int) dp(12), (int) dp(6), (int) dp(12), (int) dp(6));
        int bubbleColor = "Gift".equals(category) ? 0x996A1B9A : 0x8824222B;
        msgBubble.setBackground(pillDrawable(bubbleColor, 14f));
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

        recordAndRenderChatItem(pushKey, "Chat", myId, myName, curPhoto, myCountry, myLevel, cleanMsg);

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

                recordAndRenderChatItem(key, cat, sid == null ? "" : sid, n, ph, co, lv, msg);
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
        frame.setBackground(strokePillDrawable(0x4D2A2422, 0x33FFD56B, 1f, circleSize / 2f / getResources().getDisplayMetrics().density));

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
        letter.setTextColor(0xFFFFD56B);
        letter.setTextSize(compact ? 17f : 20f);
        frame.addView(letter);

        // Kept hidden on occupied seats so no mic icon floats over user avatar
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
                lt.setTextColor(locked ? 0xFFFF8A80 : 0xFFFFD56B);
                lt.setTextSize(seatCount >= 20 ? 17f : 20f);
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
                // Only show a small mute indicator when muted; never float a mic icon over active user photo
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
            new int[]{0xFF23252C, 0xFF141519}
        );
        bg.setCornerRadii(new float[]{dp(24), dp(24), dp(24), dp(24), 0, 0, 0, 0});
        root.setBackground(bg);

        if (!TextUtils.isEmpty(title)) {
            TextView tvTitle = new TextView(this);
            tvTitle.setText(title);
            tvTitle.setTextColor(0xFFFFD56B);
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
                showVipEntry(sn.getKey(), n);
                String entryKey = "entry_" + sn.getKey() + "_" + System.currentTimeMillis();
                recordAndRenderChatItem(entryKey, "Chat", sn.getKey(), n, "", "", "1", "joined the room");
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
                            addVideoStyleUserRow(list, myId, myName, getMyPhoto(), myLevel, "", d);
                        }
                        for (DataSnapshot c : items) {
                            String uid = c.getKey();
                            Object rawName = c.child("name").getValue();
                            String n = (rawName == null || String.valueOf(rawName).trim().isEmpty()) ? "User" : String.valueOf(rawName).trim();
                            String lv = c.child("level").getValue() == null ? "1" : String.valueOf(c.child("level").getValue());
                            String ph = c.child("photo").getValue(String.class);
                            if (ph == null || ph.isEmpty()) ph = c.child("photoUrl").getValue(String.class);
                            addVideoStyleUserRow(list, uid, n, ph == null ? "" : ph, lv, "", d);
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
                            addVideoStyleUserRow(rowWrap, aid, aName, "", "20", amIOwner ? "Remove" : "Admin", d);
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
                            addVideoStyleUserRow(list, uid, n == null ? "User" : n, ph == null ? "" : ph, "28", fmt(co), d);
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
                    for (String rec : kickOutRecords) {
                        TextView tv = new TextView(VoiceRoomActivity.this);
                        tv.setText(rec);
                        tv.setTextColor(0xFFFFFFFF);
                        tv.setPadding((int) dp(12), (int) dp(10), (int) dp(12), (int) dp(10));
                        list.addView(tv);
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

    private void addVideoStyleUserRow(LinearLayout parent, String uid, String name, String photo, String level, String rightScore, BottomSheetDialog parentSheet) {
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
        lvBadge.setText("Lv." + level);
        lvBadge.setTextColor(0xFFFFFFFF);
        lvBadge.setTextSize(10f);
        lvBadge.setTypeface(null, Typeface.BOLD);
        lvBadge.setPadding((int) dp(6), (int) dp(1), (int) dp(6), (int) dp(1));
        lvBadge.setBackground(pillDrawable(0xFF2196F3, 8f));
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
            own.setTextColor(0xFF1A1200);
            own.setTextSize(10f);
            own.setTypeface(null, Typeface.BOLD);
            own.setPadding((int) dp(7), (int) dp(2), (int) dp(7), (int) dp(2));
            own.setBackground(pillDrawable(0xFFF5C344, 8f));
            badgesLine.addView(own);
        }

        TextView knt = new TextView(this);
        knt.setText("🛡️ Knight");
        knt.setTextColor(0xFFFFFFFF);
        knt.setTextSize(10f);
        knt.setTypeface(null, Typeface.BOLD);
        knt.setPadding((int) dp(7), (int) dp(2), (int) dp(7), (int) dp(2));
        knt.setBackground(pillDrawable(0xFF455A64, 8f));
        LinearLayout.LayoutParams kLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        kLp.leftMargin = (int) dp(5);
        knt.setLayoutParams(kLp);
        badgesLine.addView(knt);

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
        addVideoStyleUserRow(parent, uid, serial + ". " + name, photo, level, "", parentSheet);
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
            new int[]{0xFF282119, 0xFF171412}
        );
        bg.setCornerRadii(new float[]{dp(26), dp(26), dp(26), dp(26), 0, 0, 0, 0});
        root.setBackground(bg);

        LinearLayout topRow = new LinearLayout(this);
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        topRow.setGravity(Gravity.CENTER_VERTICAL);

        androidx.cardview.widget.CardView card = new androidx.cardview.widget.CardView(this);
        card.setLayoutParams(new LinearLayout.LayoutParams((int) dp(64), (int) dp(64)));
        card.setRadius(dp(16));
        card.setCardBackgroundColor(0xFF3E3226);

        ImageView iv = new ImageView(this);
        iv.setLayoutParams(new ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
        ));
        iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
        loadRoomPhoto(iv);
        card.addView(iv);
        topRow.addView(card);

        LinearLayout infoCol = new LinearLayout(this);
        infoCol.setOrientation(LinearLayout.VERTICAL);
        infoCol.setPadding((int) dp(14), 0, 0, 0);

        TextView titleTv = new TextView(this);
        titleTv.setText(roomTitleText != null ? roomTitleText.getText().toString() : "Room");
        titleTv.setTextColor(0xFFFFFFFF);
        titleTv.setTextSize(17f);
        titleTv.setTypeface(null, Typeface.BOLD);
        infoCol.addView(titleTv);

        TextView idTv = new TextView(this);
        idTv.setText("Owner ID: " + roomOwnerId + "  📋");
        idTv.setTextColor(0xFFD0C7B8);
        idTv.setTextSize(13f);
        idTv.setPadding(0, (int) dp(6), 0, 0);
        idTv.setOnClickListener(x -> {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("Room ID", roomOwnerId));
            Toast.makeText(this, "ID Copied", Toast.LENGTH_SHORT).show();
        });
        infoCol.addView(idTv);

        topRow.addView(infoCol);
        root.addView(topRow);

        LinearLayout introCard = new LinearLayout(this);
        introCard.setOrientation(LinearLayout.VERTICAL);
        introCard.setPadding((int) dp(14), (int) dp(14), (int) dp(14), (int) dp(14));
        introCard.setBackground(pillDrawable(0x18FFFFFF, 14f));
        LinearLayout.LayoutParams icLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        icLp.topMargin = (int) dp(16);
        introCard.setLayoutParams(icLp);

        LinearLayout introHeader = new LinearLayout(this);
        introHeader.setOrientation(LinearLayout.HORIZONTAL);
        introHeader.setGravity(Gravity.CENTER_VERTICAL);

        TextView introTitle = new TextView(this);
        introTitle.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        introTitle.setText("Room introduction");
        introTitle.setTextColor(0xFFFFFFFF);
        introTitle.setTextSize(14.5f);
        introTitle.setTypeface(null, Typeface.BOLD);
        introHeader.addView(introTitle);

        if (amIOwner) {
            TextView arrow = new TextView(this);
            arrow.setText(">");
            arrow.setTextColor(0xFFAAAAAA);
            arrow.setTextSize(16f);
            introHeader.addView(arrow);
        }
        introCard.addView(introHeader);

        TextView introBody = new TextView(this);
        introBody.setText(currentAnnouncement.isEmpty() ? "--" : currentAnnouncement);
        introBody.setTextColor(0xFFB8B2A8);
        introBody.setTextSize(13f);
        introBody.setPadding(0, (int) dp(8), 0, 0);
        introCard.addView(introBody);

        if (amIOwner) {
            introCard.setOnClickListener(v -> {
                d.dismiss();
                openRoomSet();
            });
        }
        root.addView(introCard);

        d.setContentView(root);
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
        amIOwner = isRoomOwnerUser(myId) || isRoomOwnerUser(myFirebaseUid);
        if (adminsListener != null && activeRoomRef != null) {
            try {
                activeRoomRef.child("admins").removeEventListener(adminsListener);
            } catch (Exception ignored) {}
        }
        adminsListener = new ValueEventListener() {
            public void onDataChange(@NonNull DataSnapshot sn) {
                adminNamesMap.clear();
                boolean foundAdmin = false;
                for (DataSnapshot c : sn.getChildren()) {
                    String k = c.getKey();
                    if (k == null) continue;
                    boolean active = Boolean.TRUE.equals(c.getValue(Boolean.class))
                        || Boolean.TRUE.equals(c.child("active").getValue(Boolean.class));
                    if (!active) continue;
                    String nm = c.child("name").getValue(String.class);
                    if (!TextUtils.isEmpty(nm)) adminNamesMap.put(k, nm);
                    if (isSameUser(k, myId) || isSameUser(k, myFirebaseUid)) {
                        foundAdmin = true;
                    }
                }
                amIAdmin = !amIOwner && foundAdmin;
                updateOwnerUI();
            }

            public void onCancelled(@NonNull DatabaseError e) {
                updateOwnerUI();
            }
        };
        activeRoomRef.child("admins").addValueEventListener(adminsListener);
        updateOwnerUI();
    }

    private void updateOwnerUI() {
        if (layoutOwnerTools != null) layoutOwnerTools.setVisibility(View.GONE);
        if (btnRoomSet != null) btnRoomSet.setVisibility(amIOwner ? View.VISIBLE : View.GONE);
        if (btnRoomEdit != null) {
            btnRoomEdit.setVisibility(amIOwner ? View.VISIBLE : View.GONE);
            btnRoomEdit.setOnClickListener(v -> openRoomSet());
        }
    }

    private void applyHeader(DataSnapshot sn) {
        if (!sn.exists()) return;
        try {
            String dbOwner = null;
            if (sn.child("roomOwnerId").getValue() != null) dbOwner = String.valueOf(sn.child("roomOwnerId").getValue()).trim();
            if (TextUtils.isEmpty(dbOwner) && sn.child("ownerId").getValue() != null) dbOwner = String.valueOf(sn.child("ownerId").getValue()).trim();
            if (TextUtils.isEmpty(dbOwner) && sn.child("creatorId").getValue() != null) dbOwner = String.valueOf(sn.child("creatorId").getValue()).trim();
            if (!TextUtils.isEmpty(dbOwner) && !dbOwner.equals(roomOwnerId)) {
                roomOwnerId = dbOwner;
                if (roomInfoText != null) roomInfoText.setText("ID: " + roomOwnerId);
                amIOwner = isRoomOwnerUser(myId) || isRoomOwnerUser(myFirebaseUid);
                amIAdmin = !amIOwner && amIAdmin;
                updateOwnerUI();
            }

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
            String rType = sn.child("roomType").getValue(String.class);
            String rMode = sn.child("roomMode").getValue(String.class);
            Boolean lk = sn.child("locked").getValue(Boolean.class);
            String pw = sn.child("password").getValue(String.class);
            Object scObj = sn.child("seatCount").getValue();
            if (scObj != null) {
                try {
                    int newSc = Integer.parseInt(String.valueOf(scObj));
                    if ((newSc == 9 || newSc == 10 || newSc == 15 || newSc == 20) && newSc != seatCount) {
                        seatCount = newSc;
                        applySeatCount();
                    }
                } catch (Exception ignored) {}
            }

            if (lk != null) isRoomLocked = lk;
            if (pw != null) roomPassword = pw;
            if (rType != null && !rType.isEmpty()) selectedRoomType = rType;
            if (rMode != null && !rMode.isEmpty()) selectedRoomMode = rMode;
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
            int sc = prefs.getInt(k + "_SEAT_COUNT", 9);
            if (sc == 9 || sc == 10 || sc == 15 || sc == 20) seatCount = sc;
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
                .putInt(k + "_SEAT_COUNT", seatCount)
                .apply();
        } catch (Exception ignored) {}
    }

    // Room Tools Bottom Sheet with Owner vs Admin vs Member permission enforcement
    private void showBasicToolsBottomSheet() {
        BottomSheetDialog sheet = new BottomSheetDialog(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding((int) dp(16), (int) dp(16), (int) dp(16), (int) dp(28));
        GradientDrawable bg = new GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{0xFF282524, 0xFF1A1818}
        );
        bg.setCornerRadii(new float[]{dp(26), dp(26), dp(26), dp(26), 0, 0, 0, 0});
        root.setBackground(bg);

        TextView tBasic = new TextView(this);
        String roleTag = amIOwner ? "Room tools (Owner)" : (amIAdmin ? "Room tools (Admin)" : "Room tools");
        tBasic.setText(roleTag);
        tBasic.setTextColor(0xFFFFFFFF);
        tBasic.setTextSize(16f);
        tBasic.setTypeface(null, Typeface.BOLD);
        tBasic.setGravity(Gravity.CENTER);
        tBasic.setPadding(0, 0, 0, (int) dp(18));
        root.addView(tBasic);

        List<String[]> itemsList = new ArrayList<>();
        if (amIOwner) {
            itemsList.add(new String[]{roomMuteAll ? "Room Unmute" : "Room Mute", "🔇", roomMuteAll ? "ON" : "OFF"});
            itemsList.add(new String[]{"Enable Effects", "✨", effectSwitchOn ? "ON" : "OFF"});
            itemsList.add(new String[]{"Hide Other Room Wins", "🏆", hideOtherRoomWins ? "ON" : "OFF"});
            itemsList.add(new String[]{isRoomLocked ? "Unlock" : "Lock", "🔒", ""});
            itemsList.add(new String[]{"Room Theme", "🖼️", ""});
            itemsList.add(new String[]{"Clear chat", "🧹", ""});
            itemsList.add(new String[]{"Clear Charm", "🗑️", ""});
            itemsList.add(new String[]{"Requests to Mic", "🎙️", ""});
            itemsList.add(new String[]{"Room setting", "⚙️", ""});
        } else if (amIAdmin) {
            itemsList.add(new String[]{"Clear chat", "🧹", ""});
            itemsList.add(new String[]{"Requests to Mic", "🎙️", ""});
            itemsList.add(new String[]{"Enable Effects", "✨", effectSwitchOn ? "ON" : "OFF"});
            itemsList.add(new String[]{"Hide Other Room Wins", "🏆", hideOtherRoomWins ? "ON" : "OFF"});
        } else {
            itemsList.add(new String[]{"Enable Effects", "✨", effectSwitchOn ? "ON" : "OFF"});
            itemsList.add(new String[]{"Hide Other Room Wins", "🏆", hideOtherRoomWins ? "ON" : "OFF"});
        }

        String[][] toolItems = itemsList.toArray(new String[0][]);
        root.addView(buildVideoToolsGrid(toolItems, label -> {
            sheet.dismiss();
            handleVideoToolClick(label);
        }));

        sheet.setContentView(root);
        sheet.show();
    }

    private interface OnToolSelected {
        void onSelect(String label);
    }

    private LinearLayout buildVideoToolsGrid(String[][] items, OnToolSelected cb) {
        LinearLayout grid = new LinearLayout(this);
        grid.setOrientation(LinearLayout.VERTICAL);
        int cols = 4;
        for (int i = 0; i < items.length; i += cols) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            );
            rLp.bottomMargin = (int) dp(18);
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
                    final String toggleState = items[idx][2];

                    FrameLayout iconWrap = new FrameLayout(this);
                    iconWrap.setLayoutParams(new LinearLayout.LayoutParams((int) dp(54), (int) dp(54)));

                    TextView ic = new TextView(this);
                    FrameLayout.LayoutParams icLp = new FrameLayout.LayoutParams((int) dp(48), (int) dp(48));
                    icLp.gravity = Gravity.CENTER;
                    ic.setLayoutParams(icLp);
                    ic.setText(emo);
                    ic.setTextSize(20f);
                    ic.setGravity(Gravity.CENTER);
                    ic.setBackground(pillDrawable(0x22FFFFFF, 24f));
                    iconWrap.addView(ic);

                    if (!TextUtils.isEmpty(toggleState)) {
                        TextView switchPill = new TextView(this);
                        FrameLayout.LayoutParams swLp = new FrameLayout.LayoutParams((int) dp(24), (int) dp(13));
                        swLp.gravity = Gravity.TOP | Gravity.END;
                        switchPill.setLayoutParams(swLp);
                        boolean isOn = "ON".equals(toggleState);
                        switchPill.setBackground(pillDrawable(isOn ? 0xFFF5C344 : 0x66FFFFFF, 7f));
                        switchPill.setText(isOn ? "● " : " ●");
                        switchPill.setTextColor(0xFFFFFFFF);
                        switchPill.setTextSize(8f);
                        switchPill.setGravity(isOn ? Gravity.END | Gravity.CENTER_VERTICAL : Gravity.START | Gravity.CENTER_VERTICAL);
                        iconWrap.addView(switchPill);
                    }

                    cell.addView(iconWrap);

                    TextView tv = new TextView(this);
                    tv.setText(lbl);
                    tv.setTextColor(0xFFD6D3CE);
                    tv.setTextSize(11f);
                    tv.setGravity(Gravity.CENTER);
                    tv.setMaxLines(2);
                    tv.setPadding((int) dp(2), (int) dp(6), (int) dp(2), 0);
                    cell.addView(tv);

                    cell.setOnClickListener(v -> cb.onSelect(lbl));
                }
                row.addView(cell);
            }
            grid.addView(row);
        }
        return grid;
    }

    private void handleVideoToolClick(String label) {
        if ("Room Mute".equals(label) || "Room Unmute".equals(label)) {
            if (!amIOwner) {
                Toast.makeText(this, "Only Room Owner can mute the whole room", Toast.LENGTH_SHORT).show();
                return;
            }
            roomMuteAll = !roomMuteAll;
            updateSeatsUI();
            Toast.makeText(this, roomMuteAll ? "All Mics Muted" : "Room Unmuted", Toast.LENGTH_SHORT).show();
        } else if ("Enable Effects".equals(label)) {
            effectSwitchOn = !effectSwitchOn;
            Toast.makeText(this, effectSwitchOn ? "Effects Enabled" : "Effects Disabled", Toast.LENGTH_SHORT).show();
        } else if ("Hide Other Room Wins".equals(label)) {
            hideOtherRoomWins = !hideOtherRoomWins;
            Toast.makeText(this, hideOtherRoomWins ? "Other Room Wins Hidden" : "Other Room Wins Visible", Toast.LENGTH_SHORT).show();
        } else if ("Lock".equals(label) || "Unlock".equals(label)) {
            if (!amIOwner) {
                Toast.makeText(this, "Only Room Owner can set room lock or password", Toast.LENGTH_SHORT).show();
                return;
            }
            if (isRoomLocked) showLockedRoomOptionsDialog();
            else showSetRoomPasswordDialog();
        } else if ("Room Theme".equals(label) || "Room setting".equals(label)) {
            if (!amIOwner) {
                Toast.makeText(this, "Only Room Owner can access Room setting", Toast.LENGTH_SHORT).show();
                return;
            }
            openRoomSet();
        } else if ("Clear chat".equals(label)) {
            if (!amIOwner && !amIAdmin) {
                Toast.makeText(this, "Only Owner / Admin can clear chat", Toast.LENGTH_SHORT).show();
                return;
            }
            clearChat();
        } else if ("Clear Charm".equals(label)) {
            if (!amIOwner) {
                Toast.makeText(this, "Only Room Owner can clear room charm", Toast.LENGTH_SHORT).show();
                return;
            }
            clearRoomCharm();
        } else if ("Requests to Mic".equals(label)) {
            if (!amIOwner && !amIAdmin) {
                Toast.makeText(this, "Only Owner / Admin can view mic requests", Toast.LENGTH_SHORT).show();
                return;
            }
            openMicRequestsDialog();
        }
    }

    private void openMicRequestsDialog() {
        StringBuilder sb = new StringBuilder();
        if (micRequests.isEmpty()) {
            sb.append("No pending mic requests.");
        } else {
            for (int i = 0; i < micRequests.size(); i++) {
                sb.append(i + 1).append(". ").append(micRequests.get(i)).append("\n");
            }
        }
        new AlertDialog.Builder(this)
            .setTitle("Requests to Mic")
            .setMessage(sb.toString())
            .setPositiveButton("OK", null)
            .show();
    }

    private void clearRoomCharm() {
        if (!amIOwner) {
            Toast.makeText(this, "Only Room Owner can clear charm", Toast.LENGTH_SHORT).show();
            return;
        }
        for (int i = 0; i < MAX_SEATS; i++) {
            activeRoomRef.child("seats").child("seat_" + i).child("liveShowCoins").setValue(0);
        }
        activeRoomRef.child("ranking").child("daily").removeValue();
        roomTotalCoins = 0;
        if (textRankingTotalCoins != null) textRankingTotalCoins.setText("0");
        Toast.makeText(this, "Charm cleared", Toast.LENGTH_SHORT).show();
    }

    private void showLockedRoomOptionsDialog() {
        if (!amIOwner) {
            Toast.makeText(this, "Only Room Owner can manage room lock", Toast.LENGTH_SHORT).show();
            return;
        }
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
            Toast.makeText(this, "Room unlocked", Toast.LENGTH_SHORT).show();
        });
        lay.addView(btnUnlock);

        d.setContentView(lay);
        d.show();
    }

    private void showSetRoomPasswordDialog() {
        if (!amIOwner) {
            Toast.makeText(this, "Only Room Owner can set room password", Toast.LENGTH_SHORT).show();
            return;
        }
        Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(40, 36, 40, 36);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xFF231E18);
        bg.setCornerRadius(36f);
        box.setBackground(bg);

        TextView title = new TextView(this);
        title.setText("Set room password");
        title.setTextColor(0xFFFFFFFF);
        title.setTextSize(17f);
        title.setTypeface(null, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        box.addView(title);

        EditText et = new EditText(this);
        et.setHint("Please enter a 1~6 password");
        et.setTextColor(0xFFFFFFFF);
        et.setHintTextColor(0xFFAAAAAA);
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
        btnConfirm.setTextColor(0xFF1A1200);
        btnConfirm.setTypeface(null, Typeface.BOLD);
        btnConfirm.setBackground(pillDrawable(0xFFF5C344, 20f));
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
            Toast.makeText(this, "Room Locked", Toast.LENGTH_SHORT).show();
        });
        box.addView(btnConfirm);

        dialog.setContentView(box);
        dialog.show();
    }

    private void persistRoomLockState() {
        if (!amIOwner) return;
        Map<String, Object> m = new HashMap<>();
        m.put("locked", isRoomLocked);
        m.put("password", roomPassword);
        if (roomMetaRef != null) roomMetaRef.updateChildren(m);
        if (activeRoomRef != null) activeRoomRef.updateChildren(m);
    }

    private void clearChat() {
        if (!amIOwner && !amIAdmin) {
            Toast.makeText(this, "Only Owner / Admin can clear chat", Toast.LENGTH_SHORT).show();
            return;
        }
        storedChatItems.clear();
        renderedChatKeys.clear();
        if (chatListContainer != null) chatListContainer.removeAllViews();
        activeRoomRef.child("chats").removeValue();
        Toast.makeText(this, "Chat Cleaned", Toast.LENGTH_SHORT).show();
    }

    // Owner-only Room Setting Dialog
    private void openRoomSet() {
        if (!amIOwner) {
            Toast.makeText(this, "Only Room Owner can change room settings", Toast.LENGTH_SHORT).show();
            return;
        }
        pickedRoomPhotoUri = null;
        pickedRoomPhotoBase64 = null;

        Dialog dialog = new Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFF1F1912);

        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setPadding((int) dp(14), (int) dp(14), (int) dp(14), (int) dp(14));

        TextView backBtn = new TextView(this);
        backBtn.setText("‹");
        backBtn.setTextColor(0xFFFFFFFF);
        backBtn.setTextSize(28f);
        backBtn.setPadding((int) dp(6), 0, (int) dp(12), 0);
        backBtn.setOnClickListener(v -> dialog.dismiss());
        topBar.addView(backBtn);

        TextView pageTitle = new TextView(this);
        pageTitle.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        pageTitle.setText("Room setting");
        pageTitle.setTextColor(0xFFF5C344);
        pageTitle.setTextSize(17f);
        pageTitle.setTypeface(null, Typeface.BOLD);
        pageTitle.setGravity(Gravity.CENTER);
        topBar.addView(pageTitle);

        View spacer = new View(this);
        spacer.setLayoutParams(new LinearLayout.LayoutParams((int) dp(26), (int) dp(1)));
        topBar.addView(spacer);
        root.addView(topBar);

        ScrollView scroll = new ScrollView(this);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
        ));
        scroll.setFillViewport(true);

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding((int) dp(14), (int) dp(6), (int) dp(14), (int) dp(24));

        LinearLayout card1 = new LinearLayout(this);
        card1.setOrientation(LinearLayout.VERTICAL);
        card1.setPadding((int) dp(14), (int) dp(14), (int) dp(14), (int) dp(14));
        card1.setBackground(pillDrawable(0xFF2B231A, 16f));

        LinearLayout coverRow = new LinearLayout(this);
        coverRow.setOrientation(LinearLayout.HORIZONTAL);
        coverRow.setGravity(Gravity.CENTER_VERTICAL);
        coverRow.setPadding(0, (int) dp(4), 0, (int) dp(12));

        TextView lblCover = new TextView(this);
        lblCover.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        lblCover.setText("Room cover");
        lblCover.setTextColor(0xFFFFFFFF);
        lblCover.setTextSize(14.5f);
        lblCover.setTypeface(null, Typeface.BOLD);
        coverRow.addView(lblCover);

        androidx.cardview.widget.CardView coverCard = new androidx.cardview.widget.CardView(this);
        coverCard.setLayoutParams(new LinearLayout.LayoutParams((int) dp(44), (int) dp(44)));
        coverCard.setRadius(dp(10));
        coverCard.setCardBackgroundColor(0xFF3E3226);

        dialogRoomPhoto = new ImageView(this);
        dialogRoomPhoto.setLayoutParams(new ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
        ));
        dialogRoomPhoto.setScaleType(ImageView.ScaleType.CENTER_CROP);
        loadRoomPhoto(dialogRoomPhoto);
        coverCard.addView(dialogRoomPhoto);
        coverRow.addView(coverCard);

        TextView covArrow = new TextView(this);
        covArrow.setText("  >");
        covArrow.setTextColor(0xFFAAAAAA);
        covArrow.setTextSize(15f);
        coverRow.addView(covArrow);
        coverRow.setOnClickListener(v -> pickRoomPhoto.launch("image/*"));
        card1.addView(coverRow);

        LinearLayout nameRow = new LinearLayout(this);
        nameRow.setOrientation(LinearLayout.HORIZONTAL);
        nameRow.setGravity(Gravity.CENTER_VERTICAL);
        nameRow.setPadding(0, (int) dp(8), 0, (int) dp(12));

        TextView lblName = new TextView(this);
        lblName.setText("Room name");
        lblName.setTextColor(0xFFFFFFFF);
        lblName.setTextSize(14.5f);
        lblName.setTypeface(null, Typeface.BOLD);
        nameRow.addView(lblName);

        EditText etName = new EditText(this);
        etName.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        etName.setGravity(Gravity.END);
        etName.setBackground(null);
        etName.setTextColor(0xFFF5C344);
        etName.setTextSize(14f);
        etName.setSingleLine(true);
        etName.setText(roomTitleText != null ? roomTitleText.getText().toString() : "Room");
        nameRow.addView(etName);
        card1.addView(nameRow);

        TextView lblIntro = new TextView(this);
        lblIntro.setText("Room introduction");
        lblIntro.setTextColor(0xFFFFFFFF);
        lblIntro.setTextSize(14.5f);
        lblIntro.setTypeface(null, Typeface.BOLD);
        lblIntro.setPadding(0, (int) dp(4), 0, (int) dp(8));
        card1.addView(lblIntro);

        EditText etAnn = new EditText(this);
        etAnn.setHint("Write room announcement...");
        etAnn.setHintTextColor(0xFF9C9388);
        etAnn.setTextColor(0xFFFFFFFF);
        etAnn.setTextSize(13.5f);
        etAnn.setGravity(Gravity.TOP | Gravity.START);
        etAnn.setMinLines(3);
        etAnn.setPadding((int) dp(12), (int) dp(12), (int) dp(12), (int) dp(12));
        etAnn.setBackground(pillDrawable(0xFF3A3127, 12f));
        etAnn.setText(currentAnnouncement);
        card1.addView(etAnn);

        content.addView(card1);

        LinearLayout typeRow = new LinearLayout(this);
        typeRow.setOrientation(LinearLayout.HORIZONTAL);
        typeRow.setGravity(Gravity.CENTER_VERTICAL);
        typeRow.setPadding((int) dp(14), (int) dp(14), (int) dp(14), (int) dp(14));
        typeRow.setBackground(pillDrawable(0xFF2B231A, 14f));
        LinearLayout.LayoutParams trLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        trLp.topMargin = (int) dp(12);
        typeRow.setLayoutParams(trLp);

        TextView lblType = new TextView(this);
        lblType.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        lblType.setText("Room Type");
        lblType.setTextColor(0xFFFFFFFF);
        lblType.setTextSize(14.5f);
        lblType.setTypeface(null, Typeface.BOLD);
        typeRow.addView(lblType);

        TextView valType = new TextView(this);
        valType.setText(selectedRoomType);
        valType.setTextColor(0xFFFFFFFF);
        valType.setTextSize(14f);
        valType.setTypeface(null, Typeface.BOLD);
        typeRow.addView(valType);

        typeRow.setOnClickListener(v -> {
            String[] types = {"Party", "Chat", "Music", "Game"};
            new AlertDialog.Builder(this).setTitle("Room Type").setItems(types, (dd, w) -> {
                selectedRoomType = types[w];
                valType.setText(selectedRoomType);
            }).show();
        });
        content.addView(typeRow);

        TextView lblMicSet = new TextView(this);
        lblMicSet.setText("Mic setting");
        lblMicSet.setTextColor(0xFFFFFFFF);
        lblMicSet.setTextSize(15f);
        lblMicSet.setTypeface(null, Typeface.BOLD);
        lblMicSet.setPadding(0, (int) dp(16), 0, (int) dp(10));
        content.addView(lblMicSet);

        HorizontalScrollView micHScroll = new HorizontalScrollView(this);
        micHScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout micCardsRow = new LinearLayout(this);
        micCardsRow.setOrientation(LinearLayout.HORIZONTAL);

        final int[] tempSeatCount = {seatCount};
        int[] micOptions = {9, 10, 15, 20};
        LinearLayout[] micOptionCards = new LinearLayout[micOptions.length];
        TextView[] micCheckBadges = new TextView[micOptions.length];

        Runnable refreshMicCards = () -> {
            for (int i = 0; i < micOptions.length; i++) {
                boolean isSel = tempSeatCount[0] == micOptions[i];
                micOptionCards[i].setBackground(
                    isSel ? strokePillDrawable(0xFF33291D, 0xFFF5C344, 1.8f, 14f) : pillDrawable(0xFF2B231A, 14f)
                );
                micCheckBadges[i].setVisibility(isSel ? View.VISIBLE : View.GONE);
            }
        };

        for (int i = 0; i < micOptions.length; i++) {
            final int countVal = micOptions[i];
            LinearLayout mCard = new LinearLayout(this);
            mCard.setOrientation(LinearLayout.VERTICAL);
            mCard.setGravity(Gravity.CENTER_HORIZONTAL);
            mCard.setPadding((int) dp(8), (int) dp(8), (int) dp(8), (int) dp(10));
            LinearLayout.LayoutParams mcLp = new LinearLayout.LayoutParams((int) dp(108), (int) dp(122));
            mcLp.rightMargin = (int) dp(10);
            mCard.setLayoutParams(mcLp);

            FrameLayout previewBox = new FrameLayout(this);
            previewBox.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, (int) dp(82)
            ));

            TextView dotsPreview = new TextView(this);
            dotsPreview.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
            ));
            dotsPreview.setGravity(Gravity.CENTER);
            dotsPreview.setTextColor(0xFFD6CEC2);
            dotsPreview.setTextSize(countVal == 20 ? 9f : 10.5f);
            if (countVal == 9) dotsPreview.setText("🎙️\n🎙️ 🎙️ 🎙️ 🎙️\n🎙️ 🎙️ 🎙️ 🎙️");
            else if (countVal == 10) dotsPreview.setText("🎙️ 🎙️ 🎙️ 🎙️ 🎙️\n🎙️ 🎙️ 🎙️ 🎙️ 🎙️");
            else if (countVal == 15) dotsPreview.setText("🎙️ 🎙️ 🎙️ 🎙️ 🎙️\n🎙️ 🎙️ 🎙️ 🎙️ 🎙️\n🎙️ 🎙️ 🎙️ 🎙️ 🎙️");
            else dotsPreview.setText("🎙️ 🎙️ 🎙️ 🎙️ 🎙️\n🎙️ 🎙️ 🎙️ 🎙️ 🎙️\n🎙️ 🎙️ 🎙️ 🎙️ 🎙️\n🎙️ 🎙️ 🎙️ 🎙️ 🎙️");
            previewBox.addView(dotsPreview);

            TextView chk = new TextView(this);
            FrameLayout.LayoutParams chkLp = new FrameLayout.LayoutParams((int) dp(20), (int) dp(20));
            chkLp.gravity = Gravity.TOP | Gravity.END;
            chk.setLayoutParams(chkLp);
            chk.setText("✓");
            chk.setTextColor(0xFF1A1200);
            chk.setTextSize(12f);
            chk.setTypeface(null, Typeface.BOLD);
            chk.setGravity(Gravity.CENTER);
            chk.setBackground(pillDrawable(0xFFF5C344, 10f));
            previewBox.addView(chk);

            mCard.addView(previewBox);

            TextView mLbl = new TextView(this);
            mLbl.setText(countVal + " Mic");
            mLbl.setTextColor(0xFFFFFFFF);
            mLbl.setTextSize(13f);
            mLbl.setTypeface(null, Typeface.BOLD);
            mLbl.setPadding(0, (int) dp(4), 0, 0);
            mCard.addView(mLbl);

            mCard.setOnClickListener(v -> {
                tempSeatCount[0] = countVal;
                refreshMicCards.run();
            });

            micOptionCards[i] = mCard;
            micCheckBadges[i] = chk;
            micCardsRow.addView(mCard);
        }
        refreshMicCards.run();
        micHScroll.addView(micCardsRow);
        content.addView(micHScroll);

        TextView lblMode = new TextView(this);
        lblMode.setText("Room Mode");
        lblMode.setTextColor(0xFFFFFFFF);
        lblMode.setTextSize(15f);
        lblMode.setTypeface(null, Typeface.BOLD);
        lblMode.setPadding(0, (int) dp(16), 0, (int) dp(10));
        content.addView(lblMode);

        LinearLayout modeCard = new LinearLayout(this);
        modeCard.setOrientation(LinearLayout.HORIZONTAL);
        modeCard.setGravity(Gravity.CENTER_VERTICAL);
        modeCard.setPadding((int) dp(14), (int) dp(14), (int) dp(14), (int) dp(14));
        modeCard.setBackground(pillDrawable(0xFF2B231A, 14f));

        final String[] tempMode = {selectedRoomMode};
        TextView btnOpenMode = new TextView(this);
        btnOpenMode.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        btnOpenMode.setTextSize(14f);
        btnOpenMode.setTypeface(null, Typeface.BOLD);

        TextView btnAssignedMode = new TextView(this);
        btnAssignedMode.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        btnAssignedMode.setTextSize(14f);
        btnAssignedMode.setTypeface(null, Typeface.BOLD);

        Runnable refreshMode = () -> {
            boolean isOpen = "Open mode".equals(tempMode[0]);
            btnOpenMode.setText((isOpen ? "🟡 " : "⚪ ") + "Open mode");
            btnOpenMode.setTextColor(isOpen ? 0xFFFFFFFF : 0xFFB0A89E);
            btnAssignedMode.setText((!isOpen ? "🟡 " : "⚪ ") + "Assigned mode");
            btnAssignedMode.setTextColor(!isOpen ? 0xFFFFFFFF : 0xFFB0A89E);
        };
        btnOpenMode.setOnClickListener(v -> {
            tempMode[0] = "Open mode";
            refreshMode.run();
        });
        btnAssignedMode.setOnClickListener(v -> {
            tempMode[0] = "Assigned mode";
            refreshMode.run();
        });
        refreshMode.run();

        modeCard.addView(btnOpenMode);
        modeCard.addView(btnAssignedMode);
        content.addView(modeCard);

        TextView lblLabel = new TextView(this);
        lblLabel.setText("Room Label");
        lblLabel.setTextColor(0xFFFFFFFF);
        lblLabel.setTextSize(15f);
        lblLabel.setTypeface(null, Typeface.BOLD);
        lblLabel.setPadding(0, (int) dp(16), 0, (int) dp(10));
        content.addView(lblLabel);

        String[][] labelItems = {
            {"Party", "🎉"}, {"Friends", "🙌"}, {"Chat", "💬"},
            {"Game", "🎮"}, {"Music", "🎵"}, {"Couple", "❤️"}
        };
        final String[] tempLabel = {selectedLabel};
        List<TextView> labelChipViews = new ArrayList<>();

        Runnable refreshLabels = () -> {
            for (int i = 0; i < labelItems.length; i++) {
                boolean isSel = labelItems[i][0].equals(tempLabel[0]);
                TextView chip = labelChipViews.get(i);
                chip.setBackground(pillDrawable(isSel ? 0xFFF5C344 : 0xFF2B231A, 12f));
                chip.setTextColor(isSel ? 0xFF1A1200 : 0xFFFFFFFF);
            }
        };

        for (int r = 0; r < 2; r++) {
            LinearLayout lRow = new LinearLayout(this);
            lRow.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams lrLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            );
            lrLp.bottomMargin = (int) dp(8);
            lRow.setLayoutParams(lrLp);

            for (int c = 0; c < 3; c++) {
                int idx = r * 3 + c;
                final String lName = labelItems[idx][0];
                final String lEmo = labelItems[idx][1];
                TextView chip = new TextView(this);
                chip.setText(lEmo + " " + lName);
                chip.setTextSize(13.5f);
                chip.setTypeface(null, Typeface.BOLD);
                chip.setGravity(Gravity.CENTER);
                chip.setPadding((int) dp(8), (int) dp(10), (int) dp(8), (int) dp(10));
                LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                if (c < 2) cLp.rightMargin = (int) dp(8);
                chip.setLayoutParams(cLp);
                chip.setOnClickListener(v -> {
                    tempLabel[0] = lName;
                    refreshLabels.run();
                });
                labelChipViews.add(chip);
                lRow.addView(chip);
            }
            content.addView(lRow);
        }
        refreshLabels.run();

        TextView lblTheme = new TextView(this);
        lblTheme.setText("Room Theme");
        lblTheme.setTextColor(0xFFFFFFFF);
        lblTheme.setTextSize(15f);
        lblTheme.setTypeface(null, Typeface.BOLD);
        lblTheme.setPadding(0, (int) dp(14), 0, (int) dp(10));
        content.addView(lblTheme);

        HorizontalScrollView themeHScroll = new HorizontalScrollView(this);
        themeHScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout themeRow = new LinearLayout(this);
        themeRow.setOrientation(LinearLayout.HORIZONTAL);

        String[] themeNames = {"Royal Palace", "Starry Pool", "Moonlight Couple", "Golden Hearts", "Crystal Hall", "Desert Pyramid", "Desert Sunset"};
        final String[] tempTheme = {selectedTheme};
        FrameLayout[] themeCards = new FrameLayout[themeNames.length];
        TextView[] themeChecks = new TextView[themeNames.length];

        Runnable refreshThemes = () -> {
            for (int i = 0; i < themeNames.length; i++) {
                boolean isSel = themeNames[i].equals(tempTheme[0]);
                themeCards[i].setBackground(
                    isSel ? strokePillDrawable(0xFF2B231A, 0xFFF5C344, 2f, 14f) : pillDrawable(0xFF2B231A, 14f)
                );
                themeChecks[i].setVisibility(isSel ? View.VISIBLE : View.GONE);
            }
        };

        for (int i = 0; i < themeNames.length; i++) {
            final String thName = themeNames[i];
            FrameLayout tCard = new FrameLayout(this);
            LinearLayout.LayoutParams tcLp = new LinearLayout.LayoutParams((int) dp(104), (int) dp(138));
            tcLp.rightMargin = (int) dp(10);
            tCard.setLayoutParams(tcLp);
            tCard.setPadding((int) dp(3), (int) dp(3), (int) dp(3), (int) dp(3));

            androidx.cardview.widget.CardView innerCard = new androidx.cardview.widget.CardView(this);
            innerCard.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
            ));
            innerCard.setRadius(dp(12));
            innerCard.setCardBackgroundColor(0xFF33291D);

            ImageView tImg = new ImageView(this);
            tImg.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
            ));
            tImg.setScaleType(ImageView.ScaleType.CENTER_CROP);
            Glide.with(this).load(themeUrl(thName)).centerCrop().into(tImg);
            innerCard.addView(tImg);
            tCard.addView(innerCard);

            TextView chk = new TextView(this);
            FrameLayout.LayoutParams chkLp = new FrameLayout.LayoutParams((int) dp(22), (int) dp(22));
            chkLp.gravity = Gravity.TOP | Gravity.END;
            chkLp.setMargins(0, (int) dp(6), (int) dp(6), 0);
            chk.setLayoutParams(chkLp);
            chk.setText("✓");
            chk.setTextColor(0xFF1A1200);
            chk.setTextSize(12f);
            chk.setTypeface(null, Typeface.BOLD);
            chk.setGravity(Gravity.CENTER);
            chk.setBackground(pillDrawable(0xFFF5C344, 11f));
            tCard.addView(chk);

            tCard.setOnClickListener(v -> {
                tempTheme[0] = thName;
                refreshThemes.run();
            });

            themeCards[i] = tCard;
            themeChecks[i] = chk;
            themeRow.addView(tCard);
        }
        refreshThemes.run();
        themeHScroll.addView(themeRow);
        content.addView(themeHScroll);

        LinearLayout blockRow = buildSettingNavRow("Block List");
        blockRow.setOnClickListener(v -> {
            dialog.dismiss();
            openOnlineSheetWithTabs("Block list");
        });
        content.addView(blockRow);

        LinearLayout adminRow = buildSettingNavRow("Room Admin");
        adminRow.setOnClickListener(v -> {
            dialog.dismiss();
            openOnlineSheetWithTabs("Room admin");
        });
        content.addView(adminRow);

        scroll.addView(content);
        root.addView(scroll);

        FrameLayout bottomWrap = new FrameLayout(this);
        bottomWrap.setPadding((int) dp(14), (int) dp(10), (int) dp(14), (int) dp(16));
        bottomWrap.setBackgroundColor(0xFF1F1912);

        Button btnSave = new Button(this);
        btnSave.setLayoutParams(new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, (int) dp(48)
        ));
        btnSave.setText("Save");
        btnSave.setAllCaps(false);
        btnSave.setTextColor(0xFF1A1200);
        btnSave.setTextSize(16f);
        btnSave.setTypeface(null, Typeface.BOLD);
        btnSave.setBackground(pillDrawable(0xFFF5C344, 24f));
        btnSave.setOnClickListener(v -> {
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
            selectedRoomMode = tempMode[0];
            selectedLabel = tempLabel[0];
            selectedTheme = tempTheme[0];
            seatCount = tempSeatCount[0];

            if (tvRoomName != null) tvRoomName.setText(nn);
            if (roomTitleText != null) roomTitleText.setText(nn);
            if (roomHeaderProfileImg != null) loadRoomPhoto(roomHeaderProfileImg);
            syncAnnouncementNotice(na);
            applyTheme(selectedTheme);
            applySeatCount();
            saveCache(nn, fp, na, selectedTheme, selectedLabel);

            Map<String, Object> map = new HashMap<>();
            map.put("roomName", nn);
            map.put("name", nn);
            map.put("announcement", na);
            map.put("roomBio", na);
            map.put("theme", selectedTheme);
            map.put("roomLabel", selectedLabel);
            map.put("roomType", selectedRoomType);
            map.put("roomMode", selectedRoomMode);
            map.put("seatCount", seatCount);
            map.put("roomPhoto", fp);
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
            am.put("roomType", selectedRoomType);
            am.put("roomMode", selectedRoomMode);
            am.put("seatCount", seatCount);
            am.put("roomOwnerImage", fp);
            am.put("roomId", roomOwnerId);
            am.put("ownerId", roomOwnerId);
            am.put("roomOwnerId", roomOwnerId);
            am.put("updatedAt", System.currentTimeMillis());
            activeRoomRef.updateChildren(am);

            dialog.dismiss();
            Toast.makeText(this, "Room Saved", Toast.LENGTH_SHORT).show();
        });
        bottomWrap.addView(btnSave);
        root.addView(bottomWrap);

        dialog.setContentView(root);
        dialog.show();
    }

    private LinearLayout buildSettingNavRow(String label) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding((int) dp(14), (int) dp(15), (int) dp(14), (int) dp(15));
        row.setBackground(pillDrawable(0xFF2B231A, 14f));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        lp.topMargin = (int) dp(12);
        row.setLayoutParams(lp);

        TextView tv = new TextView(this);
        tv.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        tv.setText(label);
        tv.setTextColor(0xFFFFFFFF);
        tv.setTextSize(14.5f);
        tv.setTypeface(null, Typeface.BOLD);
        row.addView(tv);

        TextView arrow = new TextView(this);
        arrow.setText(">");
        arrow.setTextColor(0xFF9E968C);
        arrow.setTextSize(16f);
        row.addView(arrow);
        return row;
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
            if (adminsListener != null && activeRoomRef != null) activeRoomRef.child("admins").removeEventListener(adminsListener);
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
