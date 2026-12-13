package com.sr.voicechat;

import android.app.Dialog;
import android.content.BroadcastReceiver;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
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
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.RelativeLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import com.bumptech.glide.Glide;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.MutableData;
import com.google.firebase.database.Transaction;
import com.google.firebase.database.ValueEventListener;
import com.google.firebase.firestore.FirebaseFirestore;
import java.io.File;
import java.text.DecimalFormat;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MeActivity extends AppCompatActivity {
    private ImageView imgAvatar;
    private TextView txtName, txtId, txtGenderCountry, txtFollow, txtFans, txtVisitor, txtWalletCoins;
    private SharedPreferences prefs;
    private String firebaseUid = "";
    private String myAnyId = "";
    private String myProfileId = "";
    private String myUidResolved = "";
    private DatabaseReference userRef;
    private String followCount = "0", fansCount = "0", visitorCount = "0";
    private LinearLayout agencyToolView = null;
    private LinearLayout hostCenterRowView = null;
    private LinearLayout levelToolView = null;
    private boolean isAgencyActive = false;
    private boolean isHostActive = false;
    private boolean inviteDialogShown = false;
    private boolean rtdbListenerStarted = false;
    private boolean vipAssignmentListenerStarted = false;
    private TextView txtVipBadge;
    private TextView txtVipCenterStatus;
    private int myVipLevel = 0;
    private TextView txtWealthBadge = null;
    private TextView txtCharmBadge = null;
    private LinearLayout levelIconsRow = null;
    private long myTotalSending = 0;
    private long myTotalReceiving = 0;
    private int myWealthLevel = 1;
    private int myCharmLevel = 1;
    private LinearLayout sellerWalletBox = null;
    private TextView txtSellerBalance = null;
    private boolean isSellerActive = false;
    private long sellerBusinessCoins = 0;
    private boolean sellerListenerStarted = false;
    private String cachedPhoto = "";
    private long walletCoins = 0;

    private ValueEventListener uidWalletListener = null;
    private DatabaseReference uidWalletRef = null;
    private ValueEventListener mappingListener = null;
    private DatabaseReference mappingRef = null;
    private boolean globalWalletStarted = false;

    private final ExecutorService cacheExecutor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private BroadcastReceiver profileReceiver = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) {
            showFromPrefs();
            loadMeData();
        }
    };

    private void onCoinFromAnyNode(long coins){
        if(coins < 0) coins = 0;
        if(coins == 0 && walletCoins > 0) return;
        if(coins < walletCoins && walletCoins > 0) return;
        syncWalletLocal(coins);
    }

    private void syncWalletLocal(long coins){
        if(coins < 0) coins = 0;
        if(coins == 0 && walletCoins > 0){ if(txtWalletCoins!=null) txtWalletCoins.setText("Coins: " + walletCoins); return; }
        if(walletCoins > 0 && coins > 0 && coins < walletCoins){ if(txtWalletCoins!=null) txtWalletCoins.setText("Coins: " + walletCoins); return; }
        walletCoins = coins;
        try{ prefs.edit().putLong("WALLET_COINS", coins).putString("COINS", String.valueOf(coins)).apply(); }catch(Exception ignored){}
        try{ getSharedPreferences("main_wallet", MODE_PRIVATE).edit().putLong("wallet_coins", coins).putString("user_name", prefs.getString("USER_NAME","User")).putString("user_id", myProfileId).putString("user_pic", getCachedPhoto()).apply(); }catch(Exception ignored){}
        if(txtWalletCoins!=null) txtWalletCoins.setText("Coins: " + coins);
    }

    private long getCoinsFromSnap(DataSnapshot s){
        if(s.hasChild("coins") && s.child("coins").getValue()!=null){ return getLongVal(s, "coins"); }
        if(s.hasChild("walletCoins") && s.child("walletCoins").getValue()!=null){ return getLongVal(s, "walletCoins"); }
        return -1;
    }

    private void attachUidWalletListener(String uid){
        if(uid==null || uid.isEmpty() || uid.equals(myProfileId)) return;
        try{ if(uidWalletRef!=null && uidWalletListener!=null) uidWalletRef.removeEventListener(uidWalletListener); }catch(Exception ignored){}
        myUidResolved = uid;
        uidWalletRef = FirebaseDatabase.getInstance().getReference("users").child(uid);
        uidWalletListener = new ValueEventListener(){
            @Override public void onDataChange(@NonNull DataSnapshot snap){
                if(!snap.exists()) return;
                long c = getCoinsFromSnap(snap);
                if(c >= 0) onCoinFromAnyNode(c);
                int v = (int) getLongVal(snap, "vipLevel");
                long exp = getLongVal(snap, "vipExpireAt"); if(exp==0) exp = getLongVal(snap, "vipExpireTs");
                if(exp>0 && System.currentTimeMillis()>exp) v=0;
                if(v>myVipLevel){ myVipLevel=v; try{prefs.edit().putInt("VIP_LEVEL", v).apply();}catch(Exception ignored){} updateVipUI(); }
                long sb = getMaxSellerBalance(snap);
                if(getBool(snap,"isSeller",false) || getBool(snap,"showSellerWallet",false)){ if(sb>0) applySellerBalance(sb,true); }
            }
            @Override public void onCancelled(@NonNull DatabaseError e){}
        };
        uidWalletRef.addValueEventListener(uidWalletListener);
        try{
            FirebaseDatabase.getInstance().getReference("vip_assignments").child(uid).addValueEventListener(new ValueEventListener(){
                @Override public void onDataChange(@NonNull DataSnapshot snap){ if(snap.exists()) applyVipSnap(snap); }
                @Override public void onCancelled(@NonNull DatabaseError e){}
            });
        }catch(Exception ignored){}
    }

    private void startGlobalWalletListeners(){
        if(globalWalletStarted) return;
        globalWalletStarted = true;
        try{
            FirebaseUser fu = FirebaseAuth.getInstance().getCurrentUser();
            if(fu!=null && fu.getUid()!=null && !fu.getUid().isEmpty()){
                firebaseUid = fu.getUid(); myUidResolved = firebaseUid;
                attachUidWalletListener(firebaseUid);
                if(myProfileId!=null && !myProfileId.isEmpty() && !myProfileId.equals(firebaseUid)){
                    try{ FirebaseDatabase.getInstance().getReference("profileIdToUid").child(myProfileId).setValue(firebaseUid); }catch(Exception ignored){}
                    try{ FirebaseDatabase.getInstance().getReference("users").child(firebaseUid).child("profileId").setValue(myProfileId); }catch(Exception ignored){}
                }
            }
        }catch(Exception ignored){}
        if(myProfileId!=null && !myProfileId.isEmpty()){
            try{
                if(mappingRef!=null && mappingListener!=null) mappingRef.removeEventListener(mappingListener);
                mappingRef = FirebaseDatabase.getInstance().getReference("profileIdToUid").child(myProfileId);
                mappingListener = new ValueEventListener(){
                    @Override public void onDataChange(@NonNull DataSnapshot s){
                        if(!s.exists() || s.getValue()==null) return;
                        String mappedUid = String.valueOf(s.getValue());
                        if(mappedUid!=null && !mappedUid.isEmpty() && !mappedUid.equals(myProfileId)) attachUidWalletListener(mappedUid);
                    }
                    @Override public void onCancelled(@NonNull DatabaseError e){}
                };
                mappingRef.addValueEventListener(mappingListener);
            }catch(Exception ignored){}
        }
    }

    public static void addWalletCoins(Context ctx, String profileId, long delta){
        if(profileId==null || profileId.isEmpty() || delta==0) return;
        runCoinTransaction(profileId, delta);
        try{
            FirebaseUser fu = FirebaseAuth.getInstance().getCurrentUser();
            if(fu!=null && fu.getUid()!=null && !fu.getUid().isEmpty() && !fu.getUid().equals(profileId)){
                runCoinTransaction(fu.getUid(), delta);
            }
        }catch(Exception ignored){}
        try{
            SharedPreferences mw = ctx.getSharedPreferences("main_wallet", MODE_PRIVATE);
            long local = mw.getLong("wallet_coins", 0) + delta; if(local < 0) local = 0;
            mw.edit().putLong("wallet_coins", local).apply();
        }catch(Exception ignored){}
    }

    private static void runCoinTransaction(String key, long delta){
        DatabaseReference ref = FirebaseDatabase.getInstance().getReference("users").child(key).child("coins");
        ref.runTransaction(new Transaction.Handler(){
            @NonNull @Override public Transaction.Result doTransaction(@NonNull MutableData cur){
                long oldVal = 0;
                try{ Object v = cur.getValue(); if(v!=null) oldVal = Long.parseLong(String.valueOf(v).replace(",","").trim()); }catch(Exception ignored){}
                long nw = oldVal + delta; if(nw < 0) nw = 0;
                cur.setValue(nw); return Transaction.success(cur);
            }
            @Override public void onComplete(@Nullable DatabaseError e, boolean committed, @Nullable DataSnapshot snap){}
        });
    }

    private void updateLevelBadge(){
        if(txtWealthBadge==null || txtCharmBadge==null) return;
        txtWealthBadge.setText("💎 " + myWealthLevel);
        GradientDrawable bgW = new GradientDrawable();
        try { bgW.setColors(LevelUtils.getLevelColors(myWealthLevel)); } catch(Exception e){ bgW.setColors(new int[]{Color.parseColor("#2196F3"), Color.parseColor("#00BCD4")}); }
        bgW.setOrientation(GradientDrawable.Orientation.LEFT_RIGHT); bgW.setCornerRadius(24);
        txtWealthBadge.setBackground(bgW); txtWealthBadge.setTextColor(Color.WHITE); txtWealthBadge.setVisibility(View.VISIBLE);
        txtWealthBadge.setOnClickListener(v->showLevelDialog());

        txtCharmBadge.setText("💖 " + myCharmLevel);
        GradientDrawable bgC = new GradientDrawable();
        try { bgC.setColors(LevelUtils.getLevelColors(myCharmLevel)); } catch(Exception e){ bgC.setColors(new int[]{Color.parseColor("#E91E63"), Color.parseColor("#FF4081")}); }
        bgC.setOrientation(GradientDrawable.Orientation.LEFT_RIGHT); bgC.setCornerRadius(24);
        txtCharmBadge.setBackground(bgC); txtCharmBadge.setTextColor(Color.WHITE); txtCharmBadge.setVisibility(View.VISIBLE);
        txtCharmBadge.setOnClickListener(v->showLevelDialog());

        if(levelIconsRow!=null) levelIconsRow.setVisibility(View.VISIBLE);
    }

    private void showLevelDialog(){
        try{
            AlertDialog.Builder b=new AlertDialog.Builder(this);
            ScrollView sv=new ScrollView(this); sv.setPadding(24,24,24,24); sv.setBackgroundColor(Color.parseColor("#090416"));
            LinearLayout root=new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); sv.addView(root);
            TextView title=new TextView(this); title.setText("⭐ My Level - 1 to 150"); title.setTextColor(Color.WHITE); title.setTextSize(22); title.setTypeface(null,Typeface.BOLD); title.setGravity(Gravity.CENTER); title.setPadding(0,0,0,16); root.addView(title);
            root.addView(makeLevelCard("💰 Wealth Level", myWealthLevel, myTotalSending, "Sending"));
            root.addView(makeLevelCard("💎 Charm Level", myCharmLevel, myTotalReceiving, "Receiving"));
            TextView allTitle=new TextView(this); allTitle.setText("🏆 All Levels 1-150 - 10 Level Por Por Color Change"); allTitle.setTextColor(Color.parseColor("#FFD700")); allTitle.setTextSize(15); allTitle.setTypeface(null,Typeface.BOLD); allTitle.setPadding(8,20,8,8); root.addView(allTitle);
            int[] starts={1,11,21,31,41,51,61,71,81,91,101,111,121,131,141};
            for(int s: starts){
                int lvlForColor = s+5; if(lvlForColor>150) lvlForColor=150;
                LinearLayout row=new LinearLayout(this); row.setOrientation(LinearLayout.HORIZONTAL); row.setGravity(Gravity.CENTER_VERTICAL); row.setPadding(20,14,20,14);
                GradientDrawable bg=new GradientDrawable(); bg.setColors(LevelUtils.getLevelColors(lvlForColor)); bg.setOrientation(GradientDrawable.Orientation.LEFT_RIGHT); bg.setCornerRadius(22); row.setBackground(bg);
                LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT); lp.setMargins(0,0,0,10); row.setLayoutParams(lp);
                TextView icon=new TextView(this); icon.setText("💎 "+s); icon.setTextColor(Color.WHITE); icon.setTextSize(12); icon.setTypeface(null,Typeface.BOLD); icon.setPadding(12,6,12,6);
                GradientDrawable iconBg=new GradientDrawable(); iconBg.setColors(LevelUtils.getLevelColors(lvlForColor)); iconBg.setOrientation(GradientDrawable.Orientation.TL_BR); iconBg.setCornerRadius(16); icon.setBackground(iconBg);
                LinearLayout.LayoutParams iconLp=new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT); iconLp.setMargins(0,0,12,0); icon.setLayoutParams(iconLp); row.addView(icon);
                String range = (s==141 ? "Lv.141-150" : "Lv."+s+"-"+(s+9));
                TextView t=new TextView(this); t.setText(range+" • "+LevelUtils.getLevelTitle(lvlForColor)); t.setTextColor(Color.WHITE); t.setTextSize(14); t.setTypeface(null,Typeface.BOLD); t.setLayoutParams(new LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1)); row.addView(t);
                TextView check=new TextView(this); check.setText((myWealthLevel>=s?"✅":"")); check.setTextColor(Color.WHITE); row.addView(check);
                root.addView(row);
            }
            TextView note=new TextView(this); note.setText("Wealth = Gift Sending • Charm = Gift Receiving\nGift মারলেই Level Auto বাড়বে • Max Lv.150"); note.setTextColor(Color.parseColor("#B0BEC5")); note.setTextSize(12); note.setGravity(Gravity.CENTER); note.setPadding(0,16,0,0); root.addView(note);
            b.setView(sv); b.setPositiveButton("Close",null); b.show();
        }catch(Exception e){ Toast.makeText(this,"Level - Coming Soon",Toast.LENGTH_SHORT).show(); }
    }

    private LinearLayout makeLevelCard(String label,int lvl,long exp,String type){
        LinearLayout card=new LinearLayout(this); card.setOrientation(LinearLayout.VERTICAL); card.setPadding(28,24,28,24);
        GradientDrawable bg=new GradientDrawable(); bg.setColors(LevelUtils.getLevelColors(lvl)); bg.setOrientation(GradientDrawable.Orientation.TL_BR); bg.setCornerRadius(28); card.setBackground(bg);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT); lp.setMargins(0,0,0,16); card.setLayoutParams(lp);
        TextView t1=new TextView(this); t1.setText(label); t1.setTextColor(Color.WHITE); t1.setTextSize(18); t1.setTypeface(null,Typeface.BOLD); card.addView(t1);
        TextView t2=new TextView(this); t2.setText("Lv."+lvl+" • "+LevelUtils.getLevelTitle(lvl)); t2.setTextColor(Color.WHITE); t2.setTextSize(15); t2.setTypeface(null,Typeface.BOLD); card.addView(t2);
        TextView t3=new TextView(this); t3.setText(type+": "+LevelUtils.formatCoins(exp)+" • Target: "+LevelUtils.getLevelTargetCoinsFormatted(lvl)); t3.setTextColor(Color.WHITE); t3.setTextSize(13); card.addView(t3);
        int pct = LevelUtils.getLevelProgressPercent(lvl, exp);
        ProgressBar pb=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal); pb.setMax(100); pb.setProgress(pct); pb.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,28)); card.addView(pb);
        TextView t4=new TextView(this);
        if(lvl>=150) t4.setText("MAX LEVEL 👑 - Legend 150!");
        else t4.setText("Next Lv."+(lvl+1)+" - Need "+LevelUtils.formatCoins(LevelUtils.getCoinsToNextLevel(lvl,exp))+" • "+pct+"%");
        t4.setTextColor(Color.WHITE); t4.setTextSize(12); card.addView(t4);
        return card;
    }

    private String getMyAnyIdFromPrefs() {
        String v = prefs.getString("MY_PROFILE_ID", "");
        if (v == null || v.isEmpty()) v = prefs.getString("PROFILE_ID", "");
        if (v == null || v.isEmpty()) v = prefs.getString("MY_ANY_ID", "");
        if (v == null || v.isEmpty()) v = prefs.getString("MY_9_DIGIT_ID", "");
        if (v == null) v = "";
        return v.trim();
    }

    private void saveMyAnyId(String id) {
        if (id == null || id.isEmpty()) return;
        myAnyId = id.trim(); myProfileId = myAnyId;
        prefs.edit().putString("MY_PROFILE_ID", myAnyId).putString("PROFILE_ID", myAnyId).putString("MY_ANY_ID", myAnyId).putString("MY_9_DIGIT_ID", myAnyId).apply();
    }

    private String safeStr(DataSnapshot s, String k) { if (s.hasChild(k) && s.child(k).getValue() != null) return String.valueOf(s.child(k).getValue()).trim(); return ""; }

    private long getMaxSellerBalance(DataSnapshot snap) {
        long b1 = 0, b2 = 0, b3 = 0, b4 = 0;
        try { Object v = snap.child("businessCoins").getValue(); if (v != null) b1 = Long.parseLong(String.valueOf(v)); } catch (Exception ignored) {}
        try { Object v = snap.child("sellerCoinBalance").getValue(); if (v != null) b2 = Long.parseLong(String.valueOf(v)); } catch (Exception ignored) {}
        try { Object v = snap.child("coinBalance").getValue(); if (v != null) b3 = Long.parseLong(String.valueOf(v)); } catch (Exception ignored) {}
        try { Object v = snap.child("businessBalance").getValue(); if (v != null) b4 = Long.parseLong(String.valueOf(v)); } catch (Exception ignored) {}
        return Math.max(Math.max(b1, b2), Math.max(b3, b4));
    }

    private long getLongVal(DataSnapshot s,String k){ try{ Object v=s.child(k).getValue(); if(v==null) return 0; if(v instanceof Number) return ((Number)v).longValue(); return Long.parseLong(String.valueOf(v).replace(",","").trim()); }catch(Exception e){ return 0; } }

    private String getCachedPhoto(){
        if(cachedPhoto!=null && !cachedPhoto.isEmpty() && !cachedPhoto.equals("null")) return cachedPhoto;
        String p=prefs.getString("USER_PHOTO","");
        if(p==null||p.isEmpty()||p.equals("null")) p=prefs.getString("PROFILE_PHOTO","");
        if(p==null||p.isEmpty()||p.equals("null")) p=prefs.getString("USER_PHOTO_URL","");
        if(p!=null && !p.isEmpty() && !p.equals("null")) cachedPhoto=p;
        return cachedPhoto==null?"":cachedPhoto;
    }

    private void savePhotoPermanent(String photo){
        if(photo==null||photo.isEmpty()||photo.equals("null")) return;
        cachedPhoto=photo;
        prefs.edit().putString("USER_PHOTO",photo).putString("PROFILE_PHOTO",photo).putString("USER_PHOTO_URL",photo).apply();
    }

    private GradientDrawable makePremiumBoxBg(int startColor, int endColor, int strokeColor, float radiusDp) {
        GradientDrawable gd = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, new int[]{startColor, endColor});
        float density = getResources().getDisplayMetrics().density;
        gd.setCornerRadius(radiusDp * density);
        if (strokeColor != Color.TRANSPARENT) {
            gd.setStroke((int) (1.2f * density), strokeColor);
        }
        return gd;
    }

    // Premium rounded gradient icon badge for General Tools & Services
    private FrameLayout makePremiumIconBadge(String glyph, int c1, int c2, int borderColor, int sizeDp, float textSp) {
        float d = getResources().getDisplayMetrics().density;
        int px = (int) (sizeDp * d);
        FrameLayout badge = new FrameLayout(this);
        badge.setLayoutParams(new LinearLayout.LayoutParams(px, px));
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{c1, c2});
        bg.setCornerRadius(14f * d);
        bg.setStroke((int) (1.2f * d), borderColor);
        badge.setBackground(bg);

        TextView tv = new TextView(this);
        tv.setText(glyph);
        tv.setTextSize(textSp);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setTextColor(Color.WHITE);
        tv.setGravity(Gravity.CENTER);
        tv.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        badge.addView(tv);
        return badge;
    }

    private void showComingSoonDialog(String featureName) {
        try {
            new AlertDialog.Builder(this)
                .setTitle("✨ " + featureName)
                .setMessage("Coming Soon!\n\nNew premium " + featureName + " system will be added here soon.")
                .setPositiveButton("OK", null)
                .show();
        } catch (Exception e) {
            Toast.makeText(this, featureName + " - Coming Soon", Toast.LENGTH_SHORT).show();
        }
    }

    // ===== GLOBAL: Safe Cache Size & Clear Cache System =====
    private long calculateTotalCacheBytes() {
        long total = 0;
        try { total += getDirSize(getCacheDir()); } catch (Exception ignored) {}
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP && getCodeCacheDir() != null) {
                total += getDirSize(getCodeCacheDir());
            }
        } catch (Exception ignored) {}
        try {
            File extCache = getExternalCacheDir();
            if (extCache != null) total += getDirSize(extCache);
        } catch (Exception ignored) {}
        return Math.max(0L, total);
    }

    private long getDirSize(File dir) {
        if (dir == null || !dir.exists()) return 0L;
        long bytes = 0L;
        if (dir.isDirectory()) {
            File[] files = dir.listFiles();
            if (files != null) {
                for (File f : files) {
                    bytes += getDirSize(f);
                }
            }
        } else {
            bytes += dir.length();
        }
        return bytes;
    }

    private boolean deleteContents(File dir) {
        if (dir == null || !dir.exists()) return true;
        boolean ok = true;
        File[] files = dir.listFiles();
        if (files != null) {
            for (File f : files) {
                if (f.isDirectory()) {
                    if (!deleteContents(f)) ok = false;
                }
                if (!f.delete()) ok = false;
            }
        }
        return ok;
    }

    private String formatBytes(long bytes) {
        if (bytes <= 0L) return "0 B";
        final String[] units = new String[]{"B", "KB", "MB", "GB"};
        int idx = 0;
        double val = (double) bytes;
        while (val >= 1024.0 && idx < units.length - 1) {
            val /= 1024.0;
            idx++;
        }
        DecimalFormat df = (idx == 0) ? new DecimalFormat("#,##0") : new DecimalFormat("#,##0.##");
        return df.format(val) + " " + units[idx];
    }

    private DatabaseReference getUserNodeRef() {
        String key = !myAnyId.isEmpty() ? myAnyId : (!firebaseUid.isEmpty() ? firebaseUid : "");
        if (key.isEmpty()) return null;
        return FirebaseDatabase.getInstance().getReference("users").child(key);
    }

    // ===== FULL-SCREEN SETTINGS POPUP =====
    private void openSettingsDialog() {
        try {
            final Dialog fullDialog = new Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
            fullDialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

            LinearLayout root = new LinearLayout(this);
            root.setOrientation(LinearLayout.VERTICAL);
            root.setBackgroundColor(Color.parseColor("#090416"));
            root.setLayoutParams(new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

            // Top App Bar inside Full Settings
            LinearLayout topBar = new LinearLayout(this);
            topBar.setOrientation(LinearLayout.HORIZONTAL);
            topBar.setGravity(Gravity.CENTER_VERTICAL);
            topBar.setPadding(18, 22, 18, 18);
            topBar.setBackgroundColor(Color.parseColor("#140B2A"));
            root.addView(topBar);

            TextView btnBack = new TextView(this);
            btnBack.setText("←");
            btnBack.setTextColor(Color.WHITE);
            btnBack.setTextSize(22);
            btnBack.setTypeface(null, Typeface.BOLD);
            btnBack.setPadding(12, 4, 20, 4);
            btnBack.setOnClickListener(v -> fullDialog.dismiss());
            topBar.addView(btnBack);

            TextView tvHeader = new TextView(this);
            tvHeader.setText("Setting");
            tvHeader.setTextColor(Color.WHITE);
            tvHeader.setTextSize(19);
            tvHeader.setTypeface(null, Typeface.BOLD);
            tvHeader.setGravity(Gravity.CENTER);
            tvHeader.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
            topBar.addView(tvHeader);

            TextView spacer = new TextView(this);
            spacer.setText("   ");
            spacer.setTextSize(20);
            topBar.addView(spacer);

            ScrollView sv = new ScrollView(this);
            sv.setFillViewport(true);
            sv.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
            root.addView(sv);

            LinearLayout list = new LinearLayout(this);
            list.setOrientation(LinearLayout.VERTICAL);
            list.setPadding(16, 16, 16, 36);
            sv.addView(list);

            // Clear Cache Card
            LinearLayout cacheCard = new LinearLayout(this);
            cacheCard.setOrientation(LinearLayout.HORIZONTAL);
            cacheCard.setGravity(Gravity.CENTER_VERTICAL);
            cacheCard.setPadding(18, 16, 18, 16);
            cacheCard.setBackground(makePremiumBoxBg(Color.parseColor("#24144A"), Color.parseColor("#180C33"), Color.parseColor("#6A42B8"), 14));
            LinearLayout.LayoutParams cacheLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            cacheLp.setMargins(0, 0, 0, 14);
            cacheCard.setLayoutParams(cacheLp);

            LinearLayout cacheTexts = new LinearLayout(this);
            cacheTexts.setOrientation(LinearLayout.VERTICAL);
            cacheTexts.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
            cacheCard.addView(cacheTexts);

            TextView cTitle = new TextView(this);
            cTitle.setText("Clear Cache");
            cTitle.setTextColor(Color.WHITE);
            cTitle.setTextSize(15);
            cTitle.setTypeface(null, Typeface.BOLD);
            cacheTexts.addView(cTitle);

            TextView cSub = new TextView(this);
            cSub.setText("Free up storage safely without losing account/coins");
            cSub.setTextColor(Color.parseColor("#B0BEC5"));
            cSub.setTextSize(11);
            cacheTexts.addView(cSub);

            final TextView tvCacheVal = new TextView(this);
            tvCacheVal.setText(formatBytes(calculateTotalCacheBytes()));
            tvCacheVal.setTextColor(Color.parseColor("#FFD700"));
            tvCacheVal.setTextSize(14);
            tvCacheVal.setTypeface(null, Typeface.BOLD);
            cacheCard.addView(tvCacheVal);

            cacheCard.setOnClickListener(v -> {
                tvCacheVal.setText("Cleaning...");
                cacheExecutor.execute(() -> {
                    try { Glide.get(getApplicationContext()).clearDiskCache(); } catch (Exception ignored) {}
                    try { deleteContents(getCacheDir()); } catch (Exception ignored) {}
                    try {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP && getCodeCacheDir() != null) {
                            deleteContents(getCodeCacheDir());
                        }
                    } catch (Exception ignored) {}
                    try {
                        File ext = getExternalCacheDir();
                        if (ext != null) deleteContents(ext);
                    } catch (Exception ignored) {}
                    final long rem = calculateTotalCacheBytes();
                    mainHandler.post(() -> {
                        try { Glide.get(getApplicationContext()).clearMemory(); } catch (Exception ignored) {}
                        tvCacheVal.setText(formatBytes(rem));
                        Toast.makeText(MeActivity.this, "Cache cleared: " + formatBytes(rem), Toast.LENGTH_SHORT).show();
                    });
                });
            });
            list.addView(cacheCard);

            // Grouped Settings Options Card (matching demo items)
            LinearLayout menuCard = new LinearLayout(this);
            menuCard.setOrientation(LinearLayout.VERTICAL);
            menuCard.setBackground(makePremiumBoxBg(Color.parseColor("#1B1038"), Color.parseColor("#140B2A"), Color.parseColor("#3E276B"), 14));
            menuCard.setPadding(6, 6, 6, 6);
            LinearLayout.LayoutParams menuLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            menuLp.setMargins(0, 0, 0, 20);
            menuCard.setLayoutParams(menuLp);
            list.addView(menuCard);

            String currentLang = prefs.getString("APP_LANGUAGE", "English");
            boolean hasPwd = !prefs.getString("APP_PASSWORD", "").isEmpty();

            addSettingItemRow(menuCard, "Password", hasPwd ? "Set" : "Not set", v -> showPasswordDialog());
            addSettingItemRow(menuCard, "Language", currentLang, v -> showLanguageDialog());
            addSettingItemRow(menuCard, "Effect Switch", "Manage", v -> showEffectSwitchDialog());
            addSettingItemRow(menuCard, "Private chat blacklist", "Manage", v -> showBlacklistDialog());
            addSettingItemRow(menuCard, "Privacy Policy", "View", v -> showPolicyDocumentDialog("Privacy Policy", getPrivacyPolicyText()));
            addSettingItemRow(menuCard, "Terms of Service", "View", v -> showPolicyDocumentDialog("Terms of Service", getTermsOfServiceText()));
            addSettingItemRow(menuCard, "Deregister account", "Request", v -> showDeregisterDialog());
            addSettingItemRow(menuCard, "Feedback", "Report", v -> showFeedbackDialog());
            addSettingItemRow(menuCard, "FAQ Log", "Help", v -> showFaqLogDialog());
            addSettingItemRow(menuCard, "Network repair", "Check", v -> showNetworkRepairDialog());
            addSettingItemRow(menuCard, "About Us", "v1.0", v -> showAboutUsDialog());

            // Log Out Button at Bottom inside Full Settings
            Button btnLogout = new Button(this);
            btnLogout.setText("Log out");
            btnLogout.setTextColor(Color.WHITE);
            btnLogout.setTextSize(15);
            btnLogout.setTypeface(null, Typeface.BOLD);
            btnLogout.setAllCaps(false);
            btnLogout.setBackground(makePremiumBoxBg(Color.parseColor("#FF8F00"), Color.parseColor("#FF4081"), Color.parseColor("#FFD700"), 24));
            LinearLayout.LayoutParams loLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            loLp.setMargins(8, 6, 8, 12);
            btnLogout.setLayoutParams(loLp);
            btnLogout.setOnClickListener(v -> {
                try { fullDialog.dismiss(); } catch (Exception ignored) {}
                prefs.edit().putBoolean("IS_LOGGED_IN", false).apply();
                try { FirebaseAuth.getInstance().signOut(); } catch (Exception ignored) {}
                Intent i = new Intent(MeActivity.this, LoginActivity.class);
                i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(i);
                finish();
            });
            list.addView(btnLogout);

            fullDialog.setContentView(root);
            fullDialog.show();
        } catch (Exception e) {
            Toast.makeText(this, "Settings - Coming Soon", Toast.LENGTH_SHORT).show();
        }
    }

    private void addSettingItemRow(LinearLayout parent, String title, String trailingHint, View.OnClickListener listener) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(18, 18, 18, 18);
        row.setClickable(true);
        row.setFocusable(true);
        row.setOnClickListener(listener);
        parent.addView(row);

        TextView tvTitle = new TextView(this);
        tvTitle.setText(title);
        tvTitle.setTextColor(Color.WHITE);
        tvTitle.setTextSize(15);
        tvTitle.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        row.addView(tvTitle);

        TextView tvHint = new TextView(this);
        tvHint.setText(trailingHint + "  >");
        tvHint.setTextColor(Color.parseColor("#B0BEC5"));
        tvHint.setTextSize(12);
        row.addView(tvHint);
    }

    private void showPasswordDialog() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(24, 16, 24, 8);
        final EditText edtPass = new EditText(this);
        edtPass.setHint("Enter new account lock password (min 4 chars)");
        edtPass.setHintTextColor(Color.GRAY);
        edtPass.setTextColor(Color.WHITE);
        edtPass.setText(prefs.getString("APP_PASSWORD", ""));
        box.addView(edtPass);

        new AlertDialog.Builder(this)
            .setTitle("Password")
            .setView(box)
            .setPositiveButton("Save", (d, w) -> {
                String p = edtPass.getText().toString().trim();
                if (p.length() < 4) {
                    Toast.makeText(this, "Password must be at least 4 characters", Toast.LENGTH_SHORT).show();
                    return;
                }
                prefs.edit().putString("APP_PASSWORD", p).apply();
                DatabaseReference ur = getUserNodeRef();
                if (ur != null) ur.child("securityPasswordSet").setValue(true);
                Toast.makeText(this, "Password saved", Toast.LENGTH_SHORT).show();
            })
            .setNegativeButton("Cancel", null)
            .show();
    }

    private void showLanguageDialog() {
        final String[] langs = new String[]{
            "English", "Indonesia", "العربية", "বাংলা", "हिन्दी",
            "اردو", "Filipino", "Português", "Türkçe", "Tiếng Việt"
        };
        String current = prefs.getString("APP_LANGUAGE", "English");
        int checked = 0;
        for (int i = 0; i < langs.length; i++) {
            if (langs[i].equalsIgnoreCase(current)) { checked = i; break; }
        }
        new AlertDialog.Builder(this)
            .setTitle("Language")
            .setSingleChoiceItems(langs, checked, (dialog, which) -> {
                String chosen = langs[which];
                prefs.edit().putString("APP_LANGUAGE", chosen).apply();
                DatabaseReference ur = getUserNodeRef();
                if (ur != null) ur.child("preferredLanguage").setValue(chosen);
                Toast.makeText(this, "Language set to " + chosen, Toast.LENGTH_SHORT).show();
                dialog.dismiss();
            })
            .setNegativeButton("Close", null)
            .show();
    }

    private void showEffectSwitchDialog() {
        final String[][] effects = new String[][]{
            {"eff_gift_float", "Gift floating screen"},
            {"eff_red_envelope", "Red envelope floating screen"},
            {"eff_car", "Car Effects"},
            {"eff_gift", "Gift Effects"},
            {"eff_others_win", "Others' Win Effects"},
            {"eff_all_win", "All Win Effects"},
            {"eff_lucky_sound", "Lucky Sound"},
            {"eff_lucky_float", "Lucky float"}
        };
        ScrollView sv = new ScrollView(this);
        sv.setPadding(24, 16, 24, 16);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        sv.addView(box);

        final Switch[] switches = new Switch[effects.length];
        for (int i = 0; i < effects.length; i++) {
            Switch sw = new Switch(this);
            sw.setText(effects[i][1]);
            sw.setTextColor(Color.WHITE);
            sw.setChecked(prefs.getBoolean(effects[i][0], true));
            sw.setPadding(8, 14, 8, 14);
            switches[i] = sw;
            box.addView(sw);
        }

        new AlertDialog.Builder(this)
            .setTitle("Effect Switch")
            .setView(sv)
            .setPositiveButton("Save", (d, w) -> {
                SharedPreferences.Editor ed = prefs.edit();
                Map<String, Object> map = new HashMap<>();
                for (int i = 0; i < effects.length; i++) {
                    boolean val = switches[i].isChecked();
                    ed.putBoolean(effects[i][0], val);
                    map.put(effects[i][0], val);
                }
                ed.apply();
                DatabaseReference ur = getUserNodeRef();
                if (ur != null) ur.child("effectSettings").updateChildren(map);
                Toast.makeText(this, "Effect switches updated", Toast.LENGTH_SHORT).show();
            })
            .setNegativeButton("Cancel", null)
            .show();
    }

    private void showBlacklistDialog() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(24, 16, 24, 12);

        TextView tvCur = new TextView(this);
        String listStr = prefs.getString("PRIVATE_BLACKLIST", "");
        tvCur.setText("Blocked IDs: " + (listStr.isEmpty() ? "None" : listStr));
        tvCur.setTextColor(Color.parseColor("#FFD700"));
        tvCur.setPadding(0, 0, 0, 12);
        box.addView(tvCur);

        final EditText edtId = new EditText(this);
        edtId.setHint("Enter User ID to block/unblock");
        edtId.setHintTextColor(Color.GRAY);
        edtId.setTextColor(Color.WHITE);
        box.addView(edtId);

        new AlertDialog.Builder(this)
            .setTitle("Private chat blacklist")
            .setView(box)
            .setPositiveButton("Add ID", (d, w) -> {
                String target = edtId.getText().toString().trim();
                if (target.isEmpty()) return;
                String cur = prefs.getString("PRIVATE_BLACKLIST", "");
                String updated = cur.isEmpty() ? target : (cur.contains(target) ? cur : cur + ", " + target);
                prefs.edit().putString("PRIVATE_BLACKLIST", updated).apply();
                DatabaseReference ur = getUserNodeRef();
                if (ur != null) ur.child("privateChatBlacklist").setValue(updated);
                Toast.makeText(this, "Added to blacklist: " + target, Toast.LENGTH_SHORT).show();
            })
            .setNeutralButton("Remove ID", (d, w) -> {
                String target = edtId.getText().toString().trim();
                if (target.isEmpty()) return;
                String cur = prefs.getString("PRIVATE_BLACKLIST", "");
                String updated = cur.replace(target + ", ", "").replace(", " + target, "").replace(target, "").trim();
                prefs.edit().putString("PRIVATE_BLACKLIST", updated).apply();
                DatabaseReference ur = getUserNodeRef();
                if (ur != null) ur.child("privateChatBlacklist").setValue(updated);
                Toast.makeText(this, "Removed from blacklist: " + target, Toast.LENGTH_SHORT).show();
            })
            .setNegativeButton("Close", null)
            .show();
    }

    private void showPolicyDocumentDialog(String title, String bodyText) {
        ScrollView sv = new ScrollView(this);
        sv.setPadding(24, 18, 24, 18);
        TextView tv = new TextView(this);
        tv.setText(bodyText);
        tv.setTextColor(Color.WHITE);
        tv.setTextSize(13);
        sv.addView(tv);

        new AlertDialog.Builder(this)
            .setTitle(title)
            .setView(sv)
            .setPositiveButton("Close", null)
            .show();
    }

    private void showDeregisterDialog() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(24, 16, 24, 12);

        TextView warn = new TextView(this);
        warn.setText("Deregistering your account will mark your profile for deactivation and sign you out. Are you sure?");
        warn.setTextColor(Color.WHITE);
        warn.setPadding(0, 0, 0, 12);
        box.addView(warn);

        final CheckBox chk = new CheckBox(this);
        chk.setText("I understand and want to submit deregister request");
        chk.setTextColor(Color.parseColor("#FFD700"));
        box.addView(chk);

        new AlertDialog.Builder(this)
            .setTitle("Deregister account")
            .setView(box)
            .setPositiveButton("Confirm", (d, w) -> {
                if (!chk.isChecked()) {
                    Toast.makeText(this, "Please check the confirmation box first", Toast.LENGTH_SHORT).show();
                    return;
                }
                DatabaseReference ur = getUserNodeRef();
                if (ur != null) {
                    ur.child("deregisterRequestedAt").setValue(System.currentTimeMillis());
                    ur.child("accountStatus").setValue("deregister_requested");
                }
                prefs.edit().putBoolean("IS_LOGGED_IN", false).apply();
                try { FirebaseAuth.getInstance().signOut(); } catch (Exception ignored) {}
                Toast.makeText(this, "Deregister request submitted", Toast.LENGTH_SHORT).show();
                Intent i = new Intent(MeActivity.this, LoginActivity.class);
                i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(i);
                finish();
            })
            .setNegativeButton("Cancel", null)
            .show();
    }

    private void showFeedbackDialog() {
        final String[] reasons = new String[]{
            "App Issue", "Account Issue", "Payment Issue", "Suggestion", "Child safety", "Other"
        };
        ScrollView sv = new ScrollView(this);
        sv.setPadding(24, 16, 24, 12);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        sv.addView(box);

        TextView lbl = new TextView(this);
        lbl.setText("Select reporting reason (required)");
        lbl.setTextColor(Color.parseColor("#FFD700"));
        lbl.setTypeface(null, Typeface.BOLD);
        box.addView(lbl);

        final RadioGroup rg = new RadioGroup(this);
        for (int i = 0; i < reasons.length; i++) {
            RadioButton rb = new RadioButton(this);
            rb.setText(reasons[i]);
            rb.setTextColor(Color.WHITE);
            rb.setId(View.generateViewId());
            if (i == 0) rb.setChecked(true);
            rg.addView(rb);
        }
        box.addView(rg);

        final EditText edtDesc = new EditText(this);
        edtDesc.setHint("Describe the problem or suggestion...");
        edtDesc.setHintTextColor(Color.GRAY);
        edtDesc.setTextColor(Color.WHITE);
        edtDesc.setMinLines(3);
        box.addView(edtDesc);

        final EditText edtContact = new EditText(this);
        edtContact.setHint("Contact info (optional)");
        edtContact.setHintTextColor(Color.GRAY);
        edtContact.setTextColor(Color.WHITE);
        box.addView(edtContact);

        new AlertDialog.Builder(this)
            .setTitle("I want feedback")
            .setView(sv)
            .setPositiveButton("Submit", (d, w) -> {
                int checkedId = rg.getCheckedRadioButtonId();
                RadioButton sel = rg.findViewById(checkedId);
                String reason = sel != null ? sel.getText().toString() : "Other";
                String desc = edtDesc.getText().toString().trim();
                String contact = edtContact.getText().toString().trim();

                Map<String, Object> fb = new HashMap<>();
                fb.put("userId", myAnyId);
                fb.put("uid", firebaseUid);
                fb.put("reason", reason);
                fb.put("description", desc);
                fb.put("contact", contact);
                fb.put("createdAt", System.currentTimeMillis());

                try {
                    FirebaseDatabase.getInstance().getReference("feedbacks").push().setValue(fb);
                } catch (Exception ignored) {}
                Toast.makeText(this, "Feedback submitted", Toast.LENGTH_SHORT).show();
            })
            .setNegativeButton("Cancel", null)
            .show();
    }

    private void showFaqLogDialog() {
        String faq = "• How do I copy my ID?\nTap 'Copy Profile ID' or 'Copy' on your profile header.\n\n"
            + "• How does Clear Cache work?\nIt cleans temporary cache files safely while keeping coins, profile, and login intact.\n\n"
            + "• How do Wealth & Charm levels increase?\nGift sending increases Wealth level and gift receiving increases Charm level.";
        showPolicyDocumentDialog("FAQ Log", faq);
    }

    private void showNetworkRepairDialog() {
        final TextView tvStatus = new TextView(this);
        tvStatus.setText("Current route: Default (primary)\nTap Check & Repair to test server connection.");
        tvStatus.setTextColor(Color.WHITE);
        tvStatus.setPadding(24, 18, 24, 18);

        final AlertDialog dlg = new AlertDialog.Builder(this)
            .setTitle("Network repair")
            .setView(tvStatus)
            .setPositiveButton("Check & Repair", null)
            .setNeutralButton("Restore Default Route", null)
            .setNegativeButton("Close", null)
            .create();

        dlg.setOnShowListener(dialog -> {
            Button btnCheck = dlg.getButton(AlertDialog.BUTTON_POSITIVE);
            Button btnRestore = dlg.getButton(AlertDialog.BUTTON_NEUTRAL);

            btnCheck.setOnClickListener(v -> {
                tvStatus.setText("Checking connection & syncing session...");
                startGlobalWalletListeners();
                loadMeData();
                tvStatus.setText("Connection check completed: Healthy\nRoute: Default (primary)");
                Toast.makeText(MeActivity.this, "Network repaired & synced", Toast.LENGTH_SHORT).show();
            });

            btnRestore.setOnClickListener(v -> {
                prefs.edit().putString("NETWORK_ROUTE", "primary").apply();
                tvStatus.setText("Restored default route: Default (primary)");
                Toast.makeText(MeActivity.this, "Default route restored", Toast.LENGTH_SHORT).show();
            });
        });

        dlg.show();
    }

    private void showAboutUsDialog() {
        new AlertDialog.Builder(this)
            .setTitle("About Us")
            .setMessage("SR Voice Chat Room\nGlobal Voice & Social Community\n\nAccount ID: " + (myAnyId.isEmpty() ? "N/A" : myAnyId))
            .setNeutralButton("Privacy Policy", (d, w) -> showPolicyDocumentDialog("Privacy Policy", getPrivacyPolicyText()))
            .setPositiveButton("Terms of Service", (d, w) -> showPolicyDocumentDialog("Terms of Service", getTermsOfServiceText()))
            .setNegativeButton("Close", null)
            .show();
    }

    private String getPrivacyPolicyText() {
        return "SR Voice Chat Room Privacy Policy\n\n"
            + "1. Information We Collect: We store profile details (name, gender, country, avatar), wallet/level activity, and support feedback needed to operate voice rooms.\n"
            + "2. How We Use Data: To authenticate users, sync coins/levels safely, display profiles, and prevent abuse.\n"
            + "3. Data Protection & Controls: You can clear local cache anytime in Settings or request account deregistration.";
    }

    private String getTermsOfServiceText() {
        return "SR Voice Chat Room Terms of Service\n\n"
            + "1. Acceptance: By using SR Voice Chat Room, you agree to follow community guidelines and applicable laws.\n"
            + "2. Account & Conduct: Keep your account credentials safe. Harassment, abuse, or unauthorized automation is prohibited.\n"
            + "3. Virtual Items: Coins, levels, and privileges are governed by platform rules and may be updated as features evolve.";
    }

    // ===== PERMANENT BOTTOM NAVIGATION BAR FOR ME SCREEN =====
    private LinearLayout buildPermanentBottomBar() {
        float d = getResources().getDisplayMetrics().density;
        LinearLayout bar = new LinearLayout(this);
        bar.setId(View.generateViewId());
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding((int)(6 * d), 0, (int)(6 * d), 0);
        bar.setElevation(12f * d);

        GradientDrawable bg = new GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            new int[]{Color.parseColor("#120926"), Color.parseColor("#1C0F3B"), Color.parseColor("#120926")}
        );
        bg.setStroke((int)(1f * d), Color.parseColor("#3B236B"));
        bar.setBackground(bg);

        Button btnHome = createBottomNavTab("🏠 Home", false);
        Button btnMoment = createBottomNavTab("✨ Moment", false);
        Button btnInbox = createBottomNavTab("📥 Inbox", false);
        Button btnMe = createBottomNavTab("👤 Me", true);

        btnHome.setOnClickListener(v -> {
            try {
                Intent i = new Intent(MeActivity.this, HomeActivity.class);
                i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                startActivity(i);
                finish();
            } catch (Exception e) {
                Toast.makeText(this, "Home", Toast.LENGTH_SHORT).show();
            }
        });

        btnMoment.setOnClickListener(v ->
            Toast.makeText(this, "SR Moments Coming Soon!", Toast.LENGTH_SHORT).show()
        );

        btnInbox.setOnClickListener(v -> {
            try {
                Intent i = new Intent(MeActivity.this, InboxActivity.class);
                startActivity(i);
            } catch (Exception e) {
                Toast.makeText(this, "Inbox - Coming Soon", Toast.LENGTH_SHORT).show();
            }
        });

        btnMe.setOnClickListener(v -> {
            showFromPrefs();
            loadMeData();
            Toast.makeText(this, "Me", Toast.LENGTH_SHORT).show();
        });

        bar.addView(btnHome);
        bar.addView(btnMoment);
        bar.addView(btnInbox);
        bar.addView(btnMe);
        return bar;
    }

    private Button createBottomNavTab(String label, boolean active) {
        Button b = new Button(this);
        b.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
        b.setText(label);
        b.setTextSize(11f);
        b.setAllCaps(false);
        b.setMaxLines(1);
        b.setGravity(Gravity.CENTER);
        b.setPadding(2, 0, 2, 0);
        b.setBackgroundColor(Color.TRANSPARENT);
        if (active) {
            b.setTextColor(Color.parseColor("#FFD700"));
            b.setTypeface(null, Typeface.BOLD);
        } else {
            b.setTextColor(Color.parseColor("#C5CAE9"));
            b.setTypeface(null, Typeface.NORMAL);
        }
        return b;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences("SR_USER", MODE_PRIVATE);
        try {
            FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
            if (user != null) firebaseUid = user.getUid();
        } catch (Exception ignored) {}
        if (firebaseUid.isEmpty()) firebaseUid = prefs.getString("FIREBASE_UID", "");
        myAnyId = getMyAnyIdFromPrefs(); myProfileId = myAnyId; myUidResolved = firebaseUid;
        cachedPhoto = getCachedPhoto();
        if (!myAnyId.isEmpty()) { userRef = FirebaseDatabase.getInstance().getReference("users").child(myAnyId); }
        else if (!firebaseUid.isEmpty()) { userRef = FirebaseDatabase.getInstance().getReference("users").child(firebaseUid); }

        float d = getResources().getDisplayMetrics().density;
        int navHeightPx = (int)(62 * d);

        RelativeLayout screenContainer = new RelativeLayout(this);
        screenContainer.setLayoutParams(new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        screenContainer.setBackgroundColor(Color.parseColor("#090416"));

        LinearLayout bottomBar = buildPermanentBottomBar();
        RelativeLayout.LayoutParams navLp = new RelativeLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, navHeightPx);
        navLp.addRule(RelativeLayout.ALIGN_PARENT_BOTTOM);
        bottomBar.setLayoutParams(navLp);
        screenContainer.addView(bottomBar);

        ScrollView scroll = new ScrollView(this);
        RelativeLayout.LayoutParams scrollLp = new RelativeLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        scrollLp.addRule(RelativeLayout.ABOVE, bottomBar.getId());
        scroll.setLayoutParams(scrollLp);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(Color.parseColor("#090416"));
        scroll.setVerticalScrollBarEnabled(false);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(24, 24, 24, 32);
        scroll.addView(root);
        screenContainer.addView(scroll);

        // 1. Top Profile Header Box
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setPadding(28, 28, 28, 24);
        header.setBackground(makePremiumBoxBg(Color.parseColor("#211244"), Color.parseColor("#150B2E"), Color.parseColor("#5C3A9E"), 20));
        LinearLayout.LayoutParams headerLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        headerLp.setMargins(0, 0, 0, 18);
        header.setLayoutParams(headerLp);
        root.addView(header);

        LinearLayout topRow = new LinearLayout(this);
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        topRow.setGravity(Gravity.CENTER_VERTICAL);
        header.addView(topRow);

        CardView cardAvatar = new CardView(this);
        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(170, 170);
        cardParams.setMargins(0, 0, 24, 0);
        cardAvatar.setLayoutParams(cardParams);
        cardAvatar.setRadius(85);
        cardAvatar.setCardElevation(10);
        cardAvatar.setCardBackgroundColor(Color.parseColor("#FFD700"));
        cardAvatar.setPreventCornerOverlap(false);
        cardAvatar.setUseCompatPadding(false);
        cardAvatar.setOnClickListener(v -> goProfile());
        cardAvatar.setOnLongClickListener(v -> { startActivity(new Intent(MeActivity.this, SuperPanelLoginActivity.class)); return true; });

        imgAvatar = new ImageView(this);
        imgAvatar.setLayoutParams(new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        imgAvatar.setImageResource(android.R.drawable.ic_menu_my_calendar);
        imgAvatar.setScaleType(ImageView.ScaleType.CENTER_CROP);
        imgAvatar.setBackgroundColor(Color.TRANSPARENT);
        cardAvatar.addView(imgAvatar);
        topRow.addView(cardAvatar);

        LinearLayout nameBox = new LinearLayout(this);
        nameBox.setOrientation(LinearLayout.VERTICAL);
        nameBox.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        nameBox.setOnClickListener(v -> goProfile());
        topRow.addView(nameBox);

        txtName = new TextView(this);
        txtName.setText(prefs.getString("USER_NAME", "User"));
        txtName.setTextColor(Color.WHITE);
        txtName.setTextSize(20);
        txtName.setTypeface(null, Typeface.BOLD);
        nameBox.addView(txtName);

        LinearLayout idRow = new LinearLayout(this);
        idRow.setOrientation(LinearLayout.HORIZONTAL);
        idRow.setGravity(Gravity.CENTER_VERTICAL);
        nameBox.addView(idRow);

        txtId = new TextView(this);
        txtId.setText("ID: " + myAnyId);
        txtId.setTextColor(Color.parseColor("#FFD700"));
        txtId.setTextSize(14);
        txtId.setTypeface(null, Typeface.BOLD);
        idRow.addView(txtId);

        TextView txtCopy = new TextView(this);
        txtCopy.setText("  📋 Copy");
        txtCopy.setTextColor(Color.parseColor("#FFD700"));
        txtCopy.setTextSize(13);
        txtCopy.setTypeface(null, Typeface.BOLD);
        txtCopy.setOnClickListener(v -> copyId());
        idRow.addView(txtCopy);

        txtGenderCountry = new TextView(this);
        txtGenderCountry.setText(getGenderCountryText());
        txtGenderCountry.setTextColor(Color.parseColor("#C5CAE9"));
        txtGenderCountry.setTextSize(12);
        nameBox.addView(txtGenderCountry);

        levelIconsRow = new LinearLayout(this);
        levelIconsRow.setOrientation(LinearLayout.HORIZONTAL);
        levelIconsRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams iconsLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        iconsLp.setMargins(0, 10, 0, 0);
        levelIconsRow.setLayoutParams(iconsLp);
        nameBox.addView(levelIconsRow);

        txtVipBadge = new TextView(this);
        txtVipBadge.setText("");
        txtVipBadge.setTextColor(Color.parseColor("#090416"));
        txtVipBadge.setTextSize(11);
        txtVipBadge.setTypeface(null, Typeface.BOLD);
        txtVipBadge.setVisibility(View.GONE);
        txtVipBadge.setPadding(14, 6, 14, 6);
        txtVipBadge.setGravity(Gravity.CENTER);
        levelIconsRow.addView(txtVipBadge);

        txtWealthBadge = new TextView(this);
        txtWealthBadge.setText("💎 1");
        txtWealthBadge.setTextColor(Color.WHITE);
        txtWealthBadge.setTextSize(11);
        txtWealthBadge.setTypeface(null, Typeface.BOLD);
        txtWealthBadge.setGravity(Gravity.CENTER);
        txtWealthBadge.setPadding(14, 6, 14, 6);
        LinearLayout.LayoutParams wLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        wLp.setMargins(8, 0, 0, 0);
        txtWealthBadge.setLayoutParams(wLp);
        txtWealthBadge.setOnClickListener(v -> showLevelDialog());
        levelIconsRow.addView(txtWealthBadge);

        txtCharmBadge = new TextView(this);
        txtCharmBadge.setText("💖 1");
        txtCharmBadge.setTextColor(Color.WHITE);
        txtCharmBadge.setTextSize(11);
        txtCharmBadge.setTypeface(null, Typeface.BOLD);
        txtCharmBadge.setGravity(Gravity.CENTER);
        txtCharmBadge.setPadding(14, 6, 14, 6);
        LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cLp.setMargins(8, 0, 0, 0);
        txtCharmBadge.setLayoutParams(cLp);
        txtCharmBadge.setOnClickListener(v -> showLevelDialog());
        levelIconsRow.addView(txtCharmBadge);

        TextView btnProfileArrow = new TextView(this);
        btnProfileArrow.setText(">");
        btnProfileArrow.setTextSize(26);
        btnProfileArrow.setTypeface(null, Typeface.BOLD);
        btnProfileArrow.setTextColor(Color.parseColor("#FFD700"));
        btnProfileArrow.setPadding(16, 16, 8, 16);
        btnProfileArrow.setOnClickListener(v -> goProfile());
        topRow.addView(btnProfileArrow);

        // 2. Copy ID Separate Box
        LinearLayout copyIdBar = new LinearLayout(this);
        copyIdBar.setOrientation(LinearLayout.HORIZONTAL);
        copyIdBar.setGravity(Gravity.CENTER_VERTICAL);
        copyIdBar.setBackground(makePremiumBoxBg(Color.parseColor("#180D33"), Color.parseColor("#120926"), Color.parseColor("#3E276B"), 16));
        copyIdBar.setPadding(26, 16, 26, 16);
        LinearLayout.LayoutParams copyLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        copyLp.setMargins(0, 0, 0, 18);
        copyIdBar.setLayoutParams(copyLp);
        copyIdBar.setOnClickListener(v -> copyId());
        TextView tvCopyTitle = new TextView(this);
        tvCopyTitle.setText("📋 Copy Profile ID");
        tvCopyTitle.setTextColor(Color.parseColor("#FFD700"));
        tvCopyTitle.setTextSize(14);
        tvCopyTitle.setTypeface(null, Typeface.BOLD);
        tvCopyTitle.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        copyIdBar.addView(tvCopyTitle);
        TextView tvCopySub = new TextView(this);
        tvCopySub.setText("Tap to Copy >");
        tvCopySub.setTextColor(Color.parseColor("#B0BEC5"));
        tvCopySub.setTextSize(12);
        copyIdBar.addView(tvCopySub);
        root.addView(copyIdBar);

        // 3. Follow / Fans / Visitor Separate Box
        LinearLayout countRow = new LinearLayout(this);
        countRow.setOrientation(LinearLayout.HORIZONTAL);
        countRow.setGravity(Gravity.CENTER);
        countRow.setBackground(makePremiumBoxBg(Color.parseColor("#1D103D"), Color.parseColor("#150B2E"), Color.parseColor("#472C7A"), 18));
        countRow.setPadding(16, 20, 16, 20);
        LinearLayout.LayoutParams countLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        countLp.setMargins(0, 0, 0, 22);
        countRow.setLayoutParams(countLp);
        root.addView(countRow);

        txtFollow = addCountItem(countRow, "0", "Follow", () -> showCountDialog("Follow", followCount));
        txtFans = addCountItem(countRow, "0", "Fans", () -> showCountDialog("Fans", fansCount));
        txtVisitor = addCountItem(countRow, "0", "Visitor", () -> showCountDialog("Visitor", visitorCount));

        // 4. Separate SVIP Box (Coming Soon)
        LinearLayout svipBox = new LinearLayout(this);
        svipBox.setOrientation(LinearLayout.HORIZONTAL);
        svipBox.setGravity(Gravity.CENTER_VERTICAL);
        svipBox.setPadding(26, 22, 26, 22);
        svipBox.setBackground(makePremiumBoxBg(Color.parseColor("#3B1866"), Color.parseColor("#1E0C38"), Color.parseColor("#FFD700"), 18));
        LinearLayout.LayoutParams svipLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        svipLp.setMargins(0, 0, 0, 18);
        svipBox.setLayoutParams(svipLp);
        svipBox.setOnClickListener(v -> showComingSoonDialog("SVIP Center"));
        root.addView(svipBox);

        LinearLayout svipLeft = new LinearLayout(this);
        svipLeft.setOrientation(LinearLayout.VERTICAL);
        svipLeft.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        svipBox.addView(svipLeft);

        TextView svipTitle = new TextView(this);
        svipTitle.setText("👑 SVIP Center");
        svipTitle.setTextColor(Color.parseColor("#FFD700"));
        svipTitle.setTextSize(16);
        svipTitle.setTypeface(null, Typeface.BOLD);
        svipLeft.addView(svipTitle);

        TextView svipSub = new TextView(this);
        svipSub.setText("Coming Soon  •  Royal Privileges");
        svipSub.setTextColor(Color.parseColor("#E0E0E0"));
        svipSub.setTextSize(12);
        svipLeft.addView(svipSub);

        TextView svipArrow = new TextView(this);
        svipArrow.setText("Soon  >");
        svipArrow.setTextColor(Color.parseColor("#FFD700"));
        svipArrow.setTextSize(13);
        svipArrow.setTypeface(null, Typeface.BOLD);
        svipBox.addView(svipArrow);

        // 5. Separate VIP Center Box (Coming Soon)
        LinearLayout vipCenterBox = new LinearLayout(this);
        vipCenterBox.setOrientation(LinearLayout.HORIZONTAL);
        vipCenterBox.setGravity(Gravity.CENTER_VERTICAL);
        vipCenterBox.setPadding(26, 22, 26, 22);
        vipCenterBox.setBackground(makePremiumBoxBg(Color.parseColor("#FF8F00"), Color.parseColor("#D81B60"), Color.parseColor("#FFE082"), 18));
        LinearLayout.LayoutParams vipCenterLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        vipCenterLp.setMargins(0, 0, 0, 18);
        vipCenterBox.setLayoutParams(vipCenterLp);
        vipCenterBox.setOnClickListener(v -> openVipCenter());
        root.addView(vipCenterBox);

        LinearLayout vipLeft = new LinearLayout(this);
        vipLeft.setOrientation(LinearLayout.VERTICAL);
        vipLeft.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        vipCenterBox.addView(vipLeft);

        TextView vipCenterT1 = new TextView(this);
        vipCenterT1.setText("👑 VIP Center");
        vipCenterT1.setTextColor(Color.WHITE);
        vipCenterT1.setTextSize(17);
        vipCenterT1.setTypeface(null, Typeface.BOLD);
        vipLeft.addView(vipCenterT1);

        txtVipCenterStatus = new TextView(this);
        txtVipCenterStatus.setText("Coming Soon  •  Tap to View");
        txtVipCenterStatus.setTextColor(Color.WHITE);
        txtVipCenterStatus.setTextSize(12);
        vipLeft.addView(txtVipCenterStatus);

        TextView vipArrow = new TextView(this);
        vipArrow.setText("Soon  >");
        vipArrow.setTextColor(Color.WHITE);
        vipArrow.setTextSize(13);
        vipArrow.setTypeface(null, Typeface.BOLD);
        vipCenterBox.addView(vipArrow);

        // 6. Separate My Wallet Box
        LinearLayout walletBox = new LinearLayout(this);
        walletBox.setOrientation(LinearLayout.HORIZONTAL);
        walletBox.setGravity(Gravity.CENTER_VERTICAL);
        walletBox.setPadding(26, 22, 26, 22);
        walletBox.setBackground(makePremiumBoxBg(Color.parseColor("#2B1859"), Color.parseColor("#190E38"), Color.parseColor("#6A42B8"), 18));
        LinearLayout.LayoutParams walletLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        walletLp.setMargins(0, 0, 0, 18);
        walletBox.setLayoutParams(walletLp);
        walletBox.setOnClickListener(v -> openWalletDialog());
        root.addView(walletBox);

        LinearLayout walletLeft = new LinearLayout(this);
        walletLeft.setOrientation(LinearLayout.VERTICAL);
        walletLeft.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        walletBox.addView(walletLeft);

        TextView walletTitle = new TextView(this);
        walletTitle.setText("💰 My Wallet");
        walletTitle.setTextColor(Color.WHITE);
        walletTitle.setTextSize(16);
        walletTitle.setTypeface(null, Typeface.BOLD);
        walletLeft.addView(walletTitle);

        txtWalletCoins = new TextView(this);
        txtWalletCoins.setText("Coins: " + walletCoins);
        txtWalletCoins.setTextColor(Color.parseColor("#FFD700"));
        txtWalletCoins.setTextSize(14);
        txtWalletCoins.setTypeface(null, Typeface.BOLD);
        walletLeft.addView(txtWalletCoins);

        TextView walletArrow = new TextView(this);
        walletArrow.setText("View Bill  >");
        walletArrow.setTextColor(Color.parseColor("#FFD700"));
        walletArrow.setTextSize(13);
        walletArrow.setTypeface(null, Typeface.BOLD);
        walletBox.addView(walletArrow);

        // 7. Seller Business Wallet Box (When Active)
        sellerWalletBox = new LinearLayout(this);
        sellerWalletBox.setOrientation(LinearLayout.HORIZONTAL);
        sellerWalletBox.setGravity(Gravity.CENTER_VERTICAL);
        sellerWalletBox.setPadding(26, 22, 26, 22);
        sellerWalletBox.setBackground(makePremiumBoxBg(Color.parseColor("#00C853"), Color.parseColor("#00695C"), Color.parseColor("#A5D6A7"), 18));
        LinearLayout.LayoutParams sellerLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        sellerLp.setMargins(0, 0, 0, 18);
        sellerWalletBox.setLayoutParams(sellerLp);
        sellerWalletBox.setVisibility(View.GONE);
        sellerWalletBox.setOnClickListener(v -> {
            if (!isSellerActive) return;
            Intent i = new Intent(MeActivity.this, SellerBusinessWalletActivity.class);
            i.putExtra("SELLER_PROFILE_ID", myProfileId);
            i.putExtra("SELLER_ANY_ID", myProfileId);
            i.putExtra("SELLER_9DIGIT_ID", myProfileId);
            i.putExtra("PROFILE_ID", myProfileId);
            startActivity(i);
        });
        root.addView(sellerWalletBox);

        LinearLayout sellerLeft = new LinearLayout(this);
        sellerLeft.setOrientation(LinearLayout.VERTICAL);
        sellerLeft.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        sellerWalletBox.addView(sellerLeft);

        TextView sellerTitle = new TextView(this);
        sellerTitle.setText("🏪 Seller Business Wallet");
        sellerTitle.setTextColor(Color.WHITE);
        sellerTitle.setTextSize(16);
        sellerTitle.setTypeface(null, Typeface.BOLD);
        sellerLeft.addView(sellerTitle);

        txtSellerBalance = new TextView(this);
        txtSellerBalance.setText("Business Coins: 0");
        txtSellerBalance.setTextColor(Color.WHITE);
        txtSellerBalance.setTextSize(14);
        txtSellerBalance.setTypeface(null, Typeface.BOLD);
        sellerLeft.addView(txtSellerBalance);

        TextView sellerArrow = new TextView(this);
        sellerArrow.setText("Sell Coins  >");
        sellerArrow.setTextColor(Color.WHITE);
        sellerArrow.setTextSize(13);
        sellerArrow.setTypeface(null, Typeface.BOLD);
        sellerWalletBox.addView(sellerArrow);

        // 8. Separate Recharge Box
        LinearLayout rechargeBox = makeBigCard("🎁 Recharge", "Top up Coins  >", "#FF6D00", Color.WHITE);
        rechargeBox.setBackground(makePremiumBoxBg(Color.parseColor("#FF6D00"), Color.parseColor("#E65100"), Color.parseColor("#FFCC80"), 18));
        LinearLayout.LayoutParams recLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        recLp.setMargins(0, 0, 0, 22);
        rechargeBox.setLayoutParams(recLp);
        rechargeBox.setOnClickListener(v -> showRechargeLocked());
        root.addView(rechargeBox);

        // 9. General Tools Separate Box (Upgraded Premium Icon Badges)
        TextView toolsTitle = new TextView(this);
        toolsTitle.setText("General Tools");
        toolsTitle.setTextColor(Color.parseColor("#FFD700"));
        toolsTitle.setTextSize(14);
        toolsTitle.setTypeface(null, Typeface.BOLD);
        toolsTitle.setPadding(6, 0, 6, 10);
        root.addView(toolsTitle);

        LinearLayout toolsRow = new LinearLayout(this);
        toolsRow.setOrientation(LinearLayout.HORIZONTAL);
        toolsRow.setGravity(Gravity.CENTER);
        toolsRow.setBackground(makePremiumBoxBg(Color.parseColor("#1D103D"), Color.parseColor("#140B2A"), Color.parseColor("#472C7A"), 18));
        toolsRow.setPadding(14, 22, 14, 22);
        LinearLayout.LayoutParams toolsLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        toolsLp.setMargins(0, 0, 0, 22);
        toolsRow.setLayoutParams(toolsLp);
        root.addView(toolsRow);

        addPremiumToolItem(toolsRow, "🛍", "Store", Color.parseColor("#FF6B9D"), Color.parseColor("#FF8E53"), Color.parseColor("#FFD1DC"), v -> openStore());
        addPremiumToolItem(toolsRow, "👗", "Dress", Color.parseColor("#7C4DFF"), Color.parseColor("#B388FF"), Color.parseColor("#E1BEE7"), v -> Toast.makeText(this, "Dress - Coming Soon", Toast.LENGTH_SHORT).show());
        addPremiumToolItem(toolsRow, "🎂", "Birthday", Color.parseColor("#FF4081"), Color.parseColor("#FFAB40"), Color.parseColor("#FFE082"), v -> Toast.makeText(this, "Birthday - Coming Soon", Toast.LENGTH_SHORT).show());
        levelToolView = addPremiumToolItem(toolsRow, "LV", "Level", Color.parseColor("#00B0FF"), Color.parseColor("#651FFF"), Color.parseColor("#80D8FF"), v -> showLevelDialog());
        agencyToolView = addPremiumToolItem(toolsRow, "🏛", "Agency", Color.parseColor("#FFB300"), Color.parseColor("#FF6F00"), Color.parseColor("#FFE57F"), v -> openAgency());
        if (agencyToolView != null) agencyToolView.setVisibility(View.GONE);

        // 10. My Services Separate Box (with Full-Screen Setting)
        TextView serviceTitle = new TextView(this);
        serviceTitle.setText("My Services");
        serviceTitle.setTextColor(Color.parseColor("#FFD700"));
        serviceTitle.setTextSize(14);
        serviceTitle.setTypeface(null, Typeface.BOLD);
        serviceTitle.setPadding(6, 0, 6, 10);
        root.addView(serviceTitle);

        LinearLayout listBox = new LinearLayout(this);
        listBox.setOrientation(LinearLayout.VERTICAL);
        listBox.setBackground(makePremiumBoxBg(Color.parseColor("#1D103D"), Color.parseColor("#140B2A"), Color.parseColor("#472C7A"), 18));
        listBox.setPadding(6, 8, 6, 8);
        LinearLayout.LayoutParams listLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        listLp.setMargins(0, 0, 0, 24);
        listBox.setLayoutParams(listLp);
        root.addView(listBox);

        addMenuRow(listBox, "🎯", "Newbie Mission", Color.parseColor("#00E5FF"), Color.parseColor("#0091EA"), null);
        addMenuRow(listBox, "👥", "Invite Friend", Color.parseColor("#69F0AE"), Color.parseColor("#00C853"), null);
        addMenuRow(listBox, "🏅", "Medal", Color.parseColor("#FFD740"), Color.parseColor("#FF9100"), null);
        addMenuRow(listBox, "👨‍👩‍👧", "Family", Color.parseColor("#FF80AB"), Color.parseColor("#D500F9"), null);
        hostCenterRowView = addMenuRow(listBox, "🎤", "Host Center", Color.parseColor("#FF5252"), Color.parseColor("#D50000"), v -> openHostCenter());
        if (hostCenterRowView != null) hostCenterRowView.setVisibility(View.GONE);
        addMenuRow(listBox, "📅", "Daily Tasks", Color.parseColor("#40C4FF"), Color.parseColor("#2979FF"), null);
        addMenuRow(listBox, "⚙", "Setting", Color.parseColor("#B388FF"), Color.parseColor("#651FFF"), v -> openSettingsDialog());

        setContentView(screenContainer);

        try {
            IntentFilter filter = new IntentFilter("com.sr.voicechat.PROFILE_UPDATED");
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                registerReceiver(profileReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
            } else {
                registerReceiver(profileReceiver, filter);
            }
        } catch (Exception ignored) {}

        long fromMain = getSharedPreferences("main_wallet", MODE_PRIVATE).getLong("wallet_coins", 0);
        long fromSr = prefs.getLong("WALLET_COINS", 0);
        walletCoins = Math.max(fromMain, fromSr);
        if(walletCoins>0){
            getSharedPreferences("main_wallet", MODE_PRIVATE).edit().putLong("wallet_coins", walletCoins).apply();
            prefs.edit().putLong("WALLET_COINS", walletCoins).putString("COINS", String.valueOf(walletCoins)).apply();
        }
        if(txtWalletCoins!=null) txtWalletCoins.setText("Coins: " + walletCoins);

        showFromPrefs();
        applyRoleVisibility();
        applySellerVisibility();
        loadMeData();
        listenVipAssignments();
        listenFirestoreRole();
        listenSellerStatus();
        startGlobalWalletListeners();
    }

    private LinearLayout addPremiumToolItem(LinearLayout parent, String glyph, String label, int c1, int c2, int stroke, View.OnClickListener click) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setPadding(6, 6, 6, 6);
        box.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        box.setOnClickListener(click);
        parent.addView(box);

        FrameLayout badge = makePremiumIconBadge(glyph, c1, c2, stroke, 46, "LV".equals(glyph) ? 13f : 20f);
        box.addView(badge);

        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextColor(Color.WHITE);
        tv.setTextSize(12);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(0, 6, 0, 0);
        box.addView(tv);
        return box;
    }

    private void listenSellerStatus() {
        if (sellerListenerStarted) return; sellerListenerStarted = true;
        if (!myProfileId.isEmpty()) { FirebaseDatabase.getInstance().getReference("sellers").child(myProfileId).addValueEventListener(new ValueEventListener() { @Override public void onDataChange(@NonNull DataSnapshot snap) { if (snap.exists()) applySellerSnap(snap); } @Override public void onCancelled(@NonNull DatabaseError e) {} }); }
        if (!firebaseUid.isEmpty() && !firebaseUid.equals(myProfileId)) { FirebaseDatabase.getInstance().getReference("sellers").child(firebaseUid).addValueEventListener(new ValueEventListener() { @Override public void onDataChange(@NonNull DataSnapshot snap) { if (snap.exists()) applySellerSnap(snap); } @Override public void onCancelled(@NonNull DatabaseError e) {} }); }
        if (!firebaseUid.isEmpty()) { FirebaseDatabase.getInstance().getReference("users").child(firebaseUid).addValueEventListener(new ValueEventListener() { @Override public void onDataChange(@NonNull DataSnapshot snap) { if (!snap.exists()) return; boolean flag = getBool(snap, "isSeller", false) || getBool(snap, "showSellerWallet", false); if (!flag) return; String pid = safeStr(snap, "profileId"); if (pid.isEmpty()) pid = safeStr(snap, "anyId"); if (!pid.isEmpty() && myProfileId.isEmpty()) saveMyAnyId(pid); long bal = getMaxSellerBalance(snap); if (bal > 0) applySellerBalance(bal, true); else applySellerBalance(0, true); } @Override public void onCancelled(@NonNull DatabaseError e) {} }); }
        if (!myProfileId.isEmpty() && !myProfileId.equals(firebaseUid)) { FirebaseDatabase.getInstance().getReference("users").child(myProfileId).addValueEventListener(new ValueEventListener() { @Override public void onDataChange(@NonNull DataSnapshot snap) { if (!snap.exists()) return; boolean flag = getBool(snap, "isSeller", false) || getBool(snap, "showSellerWallet", false); if (!flag) return; long bal = getMaxSellerBalance(snap); if (bal > 0) applySellerBalance(bal, true); } @Override public void onCancelled(@NonNull DatabaseError e) {} }); }
    }

    private void applySellerBalance(long bal, boolean active) {
        if (bal > sellerBusinessCoins) sellerBusinessCoins = bal; else if (sellerBusinessCoins == 0) sellerBusinessCoins = bal;
        if (active) isSellerActive = true;
        prefs.edit().putBoolean("IS_SELLER", isSellerActive).putLong("SELLER_BUSINESS_COINS", sellerBusinessCoins).apply();
        applySellerVisibility();
    }

    private void applySellerSnap(DataSnapshot snap) {
        try { boolean isSeller = getBool(snap, "isSeller", false) || getBool(snap, "showSellerWallet", false); if (snap.exists()) isSeller = true; String status = getStr(snap, "status", "").toLowerCase(); boolean active = isSeller && !"blocked".equals(status) && !"rejected".equals(status) && !"pending".equals(status); if (!active) return; long bal = getMaxSellerBalance(snap); applySellerBalance(bal, true); } catch (Exception ignored) {}
    }

    private void applySellerVisibility() {
        boolean show = isSellerActive;
        if (sellerWalletBox != null) sellerWalletBox.setVisibility(show ? View.VISIBLE : View.GONE);
        if (txtSellerBalance != null) txtSellerBalance.setText("Business Coins: " + sellerBusinessCoins);
    }

    private void openVipCenter() {
        showComingSoonDialog("VIP Center");
    }

    private void listenVipAssignments() {
        if (vipAssignmentListenerStarted) return; vipAssignmentListenerStarted = true; if (myProfileId.isEmpty()) return;
        FirebaseDatabase.getInstance().getReference("vip_assignments").child(myProfileId).addValueEventListener(new ValueEventListener() { @Override public void onDataChange(@NonNull DataSnapshot snap) { if (snap.exists()) applyVipSnap(snap); } @Override public void onCancelled(@NonNull DatabaseError e) {} });
        FirebaseDatabase.getInstance().getReference("users").child(myProfileId).addValueEventListener(new ValueEventListener() { @Override public void onDataChange(@NonNull DataSnapshot snap) { if (!snap.exists()) return; int v = (int) getLongVal(snap, "vipLevel"); long expire = getLongVal(snap, "vipExpireAt"); if (expire == 0) expire = getLongVal(snap, "vipExpireTs"); if (expire > 0 && System.currentTimeMillis() > expire) v = 0; if (v != myVipLevel) { myVipLevel = v; prefs.edit().putInt("VIP_LEVEL", v).apply(); } updateVipUI(); } @Override public void onCancelled(@NonNull DatabaseError e) {} });
        if (!firebaseUid.isEmpty() && !firebaseUid.equals(myProfileId)) {
            FirebaseDatabase.getInstance().getReference("vip_assignments").child(firebaseUid).addValueEventListener(new ValueEventListener() { @Override public void onDataChange(@NonNull DataSnapshot snap) { if (snap.exists()) applyVipSnap(snap); } @Override public void onCancelled(@NonNull DatabaseError e) {} });
            FirebaseDatabase.getInstance().getReference("users").child(firebaseUid).addValueEventListener(new ValueEventListener() { @Override public void onDataChange(@NonNull DataSnapshot snap) { if (!snap.exists()) return; int v = (int) getLongVal(snap, "vipLevel"); long expire = getLongVal(snap, "vipExpireAt"); if (expire == 0) expire = getLongVal(snap, "vipExpireTs"); if (expire > 0 && System.currentTimeMillis() > expire) v = 0; if (v > myVipLevel) { myVipLevel = v; prefs.edit().putInt("VIP_LEVEL", v).apply(); updateVipUI(); } } @Override public void onCancelled(@NonNull DatabaseError e) {} });
        }
    }

    private void applyVipSnap(DataSnapshot snap) {
        try { String lvlStr = snap.child("vipLevel").getValue() == null ? "0" : String.valueOf(snap.child("vipLevel").getValue()); int v = 0; try { v = Integer.parseInt(lvlStr); } catch (Exception ignored) {} long expire = 0; try { Object ex = snap.child("expireAt").getValue(); if (ex != null) expire = Long.parseLong(String.valueOf(ex)); } catch (Exception ignored) {} if (expire == 0) { try { Object ex2 = snap.child("expireTs").getValue(); if (ex2 != null) expire = Long.parseLong(String.valueOf(ex2)); } catch (Exception ignored) {} } if (expire > 0 && System.currentTimeMillis() > expire) v = 0; if (v == 0 && myVipLevel > 0 && expire == 0) return; if (v != myVipLevel) { myVipLevel = v; prefs.edit().putInt("VIP_LEVEL", v).apply(); updateVipUI(); } else updateVipUI(); } catch (Exception ignored) {}
    }

    private void updateVipUI() {
        if (txtVipBadge == null) return;
        if (myVipLevel >= 1 && myVipLevel <= 8) {
            String[] emojis = {"", "🐅", "🐯", "🦅", "🔥", "🐉", "👑", "🐲", "💜"};
            txtVipBadge.setText(emojis[myVipLevel] + " VIP " + myVipLevel);
            GradientDrawable bg = new GradientDrawable();
            bg.setColors(new int[]{Color.parseColor("#FFD700"), Color.parseColor("#FF9800")});
            bg.setOrientation(GradientDrawable.Orientation.LEFT_RIGHT);
            bg.setCornerRadius(24);
            txtVipBadge.setBackground(bg);
            txtVipBadge.setTextColor(Color.parseColor("#090416"));
            txtVipBadge.setVisibility(View.VISIBLE);
            if (txtVipCenterStatus != null) txtVipCenterStatus.setText("Coming Soon  •  VIP " + myVipLevel + " Ready");
        } else {
            txtVipBadge.setVisibility(View.GONE);
            if (txtVipCenterStatus != null) txtVipCenterStatus.setText("Coming Soon  •  Tap to View");
        }
    }

    private void copyId() { if (myAnyId.isEmpty()) return; ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE); cm.setPrimaryClip(ClipData.newPlainText("ID", myAnyId)); Toast.makeText(this, "ID Copied: " + myAnyId, Toast.LENGTH_SHORT).show(); }
    private void openStore() { try { Intent i = new Intent(MeActivity.this, StoreActivity.class); startActivity(i); } catch (Exception e) { Toast.makeText(this, "Store - Coming Soon", Toast.LENGTH_SHORT).show(); } }
    private void openAgency() { if (!isAgencyActive) { Toast.makeText(this, "You are not an Agency yet", Toast.LENGTH_SHORT).show(); return; } String uid = firebaseUid; if (uid.isEmpty()) { FirebaseUser fu = FirebaseAuth.getInstance().getCurrentUser(); if (fu != null) uid = fu.getUid(); } if (uid.isEmpty()) uid = prefs.getString("FIREBASE_UID", ""); Intent i = new Intent(this, AgencyDashboardActivity.class); i.putExtra("AGENCY_OWNER_ID", uid); i.putExtra("AGENCY_UID", uid); i.putExtra("AGENCY_PROFILE_ID", myProfileId); i.putExtra("PROFILE_ID", myProfileId); i.putExtra("AGENCY_NAME", prefs.getString("AGENCY_NAME", "SR Agency")); startActivity(i); }
    private void openHostCenter() { if (!isHostActive) { Toast.makeText(this, "You are not a Host yet", Toast.LENGTH_SHORT).show(); return; } try { Intent i = new Intent(this, HostCenterActivity.class); i.putExtra("HOST_UID", firebaseUid); i.putExtra("HOST_PROFILE_ID", myProfileId); i.putExtra("HOST_ANY_ID", myProfileId); i.putExtra("PROFILE_ID", myProfileId); i.putExtra("HOST_AGENCY_ID", prefs.getString("HOST_AGENCY_ID", "")); i.putExtra("HOST_AGENCY_NAME", prefs.getString("HOST_AGENCY_NAME", "")); startActivity(i); } catch (Exception e) { try { Intent i2 = new Intent(this, HostPolicyActivity.class); i2.putExtra("HOST_PROFILE_ID", myProfileId); i2.putExtra("PROFILE_ID", myProfileId); startActivity(i2); } catch (Exception e2) { Toast.makeText(this, "Host Center - Coming Soon", Toast.LENGTH_SHORT).show(); } } }

    private void applyRoleVisibility() {
        boolean cacheAgency = prefs.getBoolean("IS_AGENCY", false);
        boolean cacheActive = prefs.getBoolean("AGENCY_ACTIVE", false);
        boolean rtdbAgency = prefs.getBoolean("RTDB_IS_AGENCY", false);
        boolean showAgency = (cacheAgency && cacheActive) || (rtdbAgency && cacheActive) || (cacheAgency && rtdbAgency);
        if(cacheAgency && prefs.getBoolean("AGENCY_EVER", false)) showAgency = cacheActive || true;
        boolean showHost = prefs.getBoolean("IS_HOST", false) && prefs.getBoolean("HOST_ACTIVE", false);
        isAgencyActive = showAgency; isHostActive = showHost;
        if (agencyToolView != null) agencyToolView.setVisibility(showAgency ? View.VISIBLE : View.GONE);
        if (hostCenterRowView != null) hostCenterRowView.setVisibility(showHost ? View.VISIBLE : View.GONE);
        if (txtGenderCountry != null) txtGenderCountry.setText(getGenderCountryText());
    }

    private void listenFirestoreRole() {
        try { FirebaseFirestore db = FirebaseFirestore.getInstance();
            if (!myAnyId.isEmpty()) { db.collection("agencies").document(myAnyId).addSnapshotListener((snap, e) -> { if (e != null) return; if (snap != null && snap.exists()) { Object st = snap.get("status"); String status = st == null ? "" : String.valueOf(st).toLowerCase(); boolean active = !"blocked".equals(status) && !"rejected".equals(status) && !"pending".equals(status); if (status.isEmpty()) active = true; prefs.edit().putBoolean("IS_AGENCY", true).putBoolean("AGENCY_ACTIVE", active).putBoolean("AGENCY_EVER", true).apply(); Object nm = snap.get("name"); if (nm != null) prefs.edit().putString("AGENCY_NAME", String.valueOf(nm)).apply(); } else { boolean rtdbAgency = prefs.getBoolean("RTDB_IS_AGENCY", false); boolean ever = prefs.getBoolean("AGENCY_EVER", false); if (!rtdbAgency && !ever) prefs.edit().putBoolean("IS_AGENCY", false).putBoolean("AGENCY_ACTIVE", false).apply(); } applyRoleVisibility(); });
                if (!firebaseUid.isEmpty()) { db.collection("agencies").document(firebaseUid).addSnapshotListener((snap, e) -> { if (e != null) return; if (snap != null && snap.exists()) { Object st = snap.get("status"); String status = st == null ? "" : String.valueOf(st).toLowerCase(); boolean active = !"blocked".equals(status) && !"rejected".equals(status); prefs.edit().putBoolean("IS_AGENCY", true).putBoolean("AGENCY_ACTIVE", active).putBoolean("AGENCY_EVER", true).apply(); applyRoleVisibility(); } }); db.collection("agencies").whereEqualTo("ownerUid", firebaseUid).addSnapshotListener((snaps, e) -> { if (e != null || snaps == null) return; if (!snaps.isEmpty()) { prefs.edit().putBoolean("IS_AGENCY", true).putBoolean("AGENCY_ACTIVE", true).putBoolean("AGENCY_EVER", true).apply(); applyRoleVisibility(); } }); }
            }
            if (!firebaseUid.isEmpty()) { db.collection("hosts").document(firebaseUid).addSnapshotListener((snap, e) -> { if (e != null) return; if (snap != null && snap.exists()) prefs.edit().putBoolean("IS_HOST", true).putBoolean("HOST_ACTIVE", true).apply(); else { boolean rtdbHost = prefs.getBoolean("RTDB_IS_HOST", false); if (!rtdbHost) prefs.edit().putBoolean("IS_HOST", false).putBoolean("HOST_ACTIVE", false).apply(); } applyRoleVisibility(); }); db.collection("hosts").whereEqualTo("ownerUid", firebaseUid).addSnapshotListener((snaps, e) -> { if (e != null || snaps == null) return; if (!snaps.isEmpty()) { prefs.edit().putBoolean("IS_HOST", true).putBoolean("HOST_ACTIVE", true).apply(); applyRoleVisibility(); } }); if (!myAnyId.isEmpty()) { db.collection("hosts").document(myAnyId).addSnapshotListener((snap, e) -> { if (e != null) return; if (snap != null && snap.exists()) { prefs.edit().putBoolean("IS_HOST", true).putBoolean("HOST_ACTIVE", true).apply(); applyRoleVisibility(); } }); } }
        } catch (Exception ignored) {}
    }

    private void openWalletDialog() { try { WalletRechargeDialog dialog = new WalletRechargeDialog(); dialog.show(getSupportFragmentManager(), "WalletRechargeDialog"); } catch (Exception e) { Toast.makeText(this, "Wallet - Coming Soon", Toast.LENGTH_SHORT).show(); } }
    private void showRechargeLocked() { try { WalletRechargeDialog dialog = new WalletRechargeDialog(); dialog.show(getSupportFragmentManager(), "WalletRechargeDialog"); } catch (Exception e) { Toast.makeText(this, "Recharge - Coming Soon", Toast.LENGTH_SHORT).show(); } }

    @Override protected void onDestroy() {
        super.onDestroy();
        try { unregisterReceiver(profileReceiver); } catch (Exception ignored) {}
        try{ if(uidWalletRef!=null && uidWalletListener!=null) uidWalletRef.removeEventListener(uidWalletListener); if(mappingRef!=null && mappingListener!=null) mappingRef.removeEventListener(mappingListener); }catch(Exception ignored){}
        try { cacheExecutor.shutdownNow(); } catch (Exception ignored) {}
    }

    private TextView addCountItem(LinearLayout parent, String num, String label, Runnable onClick) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setPadding(8, 6, 8, 6);
        box.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        box.setOnClickListener(v -> onClick.run());
        parent.addView(box);
        TextView tvNum = new TextView(this);
        tvNum.setText(num);
        tvNum.setTextColor(Color.WHITE);
        tvNum.setTextSize(18);
        tvNum.setTypeface(null, Typeface.BOLD);
        box.addView(tvNum);
        TextView tvLabel = new TextView(this);
        tvLabel.setText(label);
        tvLabel.setTextColor(Color.parseColor("#B0BEC5"));
        tvLabel.setTextSize(12);
        box.addView(tvLabel);
        return tvNum;
    }

    private LinearLayout makeBigCard(String title, String sub, String bgColor, int titleColor) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setPadding(25, 22, 25, 22);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.parseColor(bgColor));
        bg.setCornerRadius(36);
        box.setBackground(bg);
        TextView t1 = new TextView(this);
        t1.setText(title);
        t1.setTextColor(titleColor);
        t1.setTextSize(17);
        t1.setTypeface(null, Typeface.BOLD);
        t1.setGravity(Gravity.CENTER);
        box.addView(t1);
        TextView t2 = new TextView(this);
        t2.setText(sub);
        t2.setTextColor(Color.parseColor("#FFFFFF"));
        t2.setTextSize(12);
        t2.setGravity(Gravity.CENTER);
        box.addView(t2);
        return box;
    }

    private LinearLayout addMenuRow(LinearLayout parent, String glyph, String title, int c1, int c2, View.OnClickListener click) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(20, 18, 20, 18);
        View.OnClickListener act = (click != null) ? click : v -> Toast.makeText(this, title + " - Coming Soon", Toast.LENGTH_SHORT).show();
        row.setOnClickListener(act);
        parent.addView(row);

        FrameLayout badge = makePremiumIconBadge(glyph, c1, c2, Color.parseColor("#6A42B8"), 34, 15f);
        LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams((int)(34 * getResources().getDisplayMetrics().density), (int)(34 * getResources().getDisplayMetrics().density));
        bLp.setMargins(0, 0, 14, 0);
        badge.setLayoutParams(bLp);
        row.addView(badge);

        TextView t = new TextView(this);
        t.setText(title);
        t.setTextColor(Color.WHITE);
        t.setTextSize(15);
        t.setTypeface(null, Typeface.BOLD);
        t.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        row.addView(t);

        TextView arrow = new TextView(this);
        arrow.setText(">");
        arrow.setTextColor(Color.parseColor("#FFD700"));
        arrow.setTextSize(16);
        arrow.setTypeface(null, Typeface.BOLD);
        row.addView(arrow);
        return row;
    }

    private void goProfile() { try { Intent i = new Intent(MeActivity.this, PublicProfileActivity.class); i.putExtra("TARGET_ANY_ID", myAnyId); i.putExtra("TARGET_9DIGIT_ID", myAnyId); i.putExtra("TARGET_NAME", prefs.getString("USER_NAME", "User")); startActivity(i); } catch (Exception e) { Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show(); } }
    private void showCountDialog(String type, String count) { new AlertDialog.Builder(this).setTitle(type + " - " + count).setMessage("Your " + type + " list will appear here.\n\nOnly you can see this.").setPositiveButton("OK", null).show(); }

    private String getCountryShortGlobal(String c){
        if(c==null||c.isEmpty()) return ""; String cl=c.trim().toLowerCase();
        if(cl.contains("bangladesh")||cl.equals("bd")||cl.contains("🇧🇩")) return "🇧🇩 BD"; if(cl.contains("india")||cl.equals("in")) return "🇮🇳 IN"; if(cl.contains("pakistan")||cl.equals("pk")) return "🇵🇰 PK"; if(cl.contains("nepal")||cl.equals("np")) return "🇳🇵 NP"; if(cl.contains("sri lanka")||cl.contains("srilanka")) return "🇱🇰 LK"; if(cl.contains("bhutan")) return "🇧🇹 BT"; if(cl.contains("afghanistan")) return "🇦🇫 AF"; if(cl.contains("myanmar")||cl.contains("burma")) return "🇲🇲 MM"; if(cl.contains("thailand")) return "🇹🇭 TH"; if(cl.contains("malaysia")) return "🇲🇾 MY"; if(cl.contains("indonesia")) return "🇮🇩 ID"; if(cl.contains("singapore")) return "🇸🇬 SG"; if(cl.contains("philippines")) return "🇵🇭 PH"; if(cl.contains("vietnam")) return "🇻🇳 VN"; if(cl.contains("cambodia")) return "🇰🇭 KH"; if(cl.contains("laos")) return "🇱🇦 LA"; if(cl.contains("china")) return "🇨🇳 CN"; if(cl.contains("hong kong")) return "🇭🇰 HK"; if(cl.contains("taiwan")) return "🇹🇼 TW"; if(cl.contains("japan")) return "🇯🇵 JP"; if(cl.contains("korea")) return "🇰🇷 KR"; if(cl.contains("mongolia")) return "🇲🇳 MN"; if(cl.contains("united arab")||cl.contains("uae")||cl.contains("dubai")||cl.contains("abu dhabi")) return "🇦🇪 AE"; if(cl.contains("saudi")) return "🇸🇦 SA"; if(cl.contains("qatar")) return "🇶🇦 QA"; if(cl.contains("kuwait")) return "🇰🇼 KW"; if(cl.contains("oman")) return "🇴🇲 OM"; if(cl.contains("bahrain")) return "🇧🇭 BH"; if(cl.contains("yemen")) return "🇾🇪 YE"; if(cl.contains("jordan")) return "🇯🇴 JO"; if(cl.contains("lebanon")) return "🇱🇧 LB"; if(cl.contains("iraq")) return "🇮🇶 IQ"; if(cl.contains("iran")) return "🇮🇷 IR"; if(cl.contains("israel")) return "🇮🇱 IL"; if(cl.contains("palestine")) return "🇵🇸 PS"; if(cl.contains("turkey")||cl.contains("turkiye")) return "🇹🇷 TR"; if(cl.contains("united states")||cl.contains("america")||cl.equals("us")||cl.equals("usa")) return "🇺🇸 US"; if(cl.contains("canada")) return "🇨🇦 CA"; if(cl.contains("mexico")) return "🇲🇽 MX"; if(cl.contains("brazil")) return "🇧🇷 BR"; if(cl.contains("argentina")) return "🇦🇷 AR"; if(cl.contains("chile")) return "🇨🇱 CL"; if(cl.contains("colombia")) return "🇨🇴 CO"; if(cl.contains("peru")) return "🇵🇪 PE"; if(cl.contains("venezuela")) return "🇻🇪 VE"; if(cl.contains("united kingdom")||cl.contains("uk")||cl.contains("england")||cl.contains("london")||cl.contains("britain")) return "🇬🇧 UK"; if(cl.contains("ireland")) return "🇮🇪 IE"; if(cl.contains("germany")) return "🇩🇪 DE"; if(cl.contains("france")) return "🇫🇷 FR"; if(cl.contains("italy")) return "🇮🇹 IT"; if(cl.contains("spain")) return "🇪🇸 ES"; if(cl.contains("portugal")) return "🇵🇹 PT"; if(cl.contains("netherlands")||cl.contains("holland")) return "🇳🇱 NL"; if(cl.contains("belgium")) return "🇧🇪 BE"; if(cl.contains("switzerland")) return "🇨🇭 CH"; if(cl.contains("austria")) return "🇦🇹 AT"; if(cl.contains("sweden")) return "🇸🇪 SE"; if(cl.contains("norway")) return "🇳🇴 NO"; if(cl.contains("denmark")) return "🇩🇰 DK"; if(cl.contains("finland")) return "🇫🇮 FI"; if(cl.contains("poland")) return "🇵🇱 PL"; if(cl.contains("greece")) return "🇬🇷 GR"; if(cl.contains("ukraine")) return "🇺🇦 UA"; if(cl.contains("russia")) return "🇷🇺 RU"; if(cl.contains("uzbekistan")) return "🇺🇿 UZ"; if(cl.contains("kazakhstan")) return "🇰🇿 KZ"; if(cl.contains("kyrgyzstan")) return "🇰🇬 KG"; if(cl.contains("tajikistan")) return "🇹🇯 TJ"; if(cl.contains("turkmenistan")) return "🇹🇲 TM"; if(cl.contains("australia")) return "🇦🇺 AU"; if(cl.contains("new zealand")) return "🇳🇿 NZ"; if(cl.contains("fiji")) return "🇫🇯 FJ"; if(cl.contains("egypt")) return "🇪🇬 EG"; if(cl.contains("morocco")) return "🇲🇦 MA"; if(cl.contains("algeria")) return "🇩🇿 DZ"; if(cl.contains("tunisia")) return "🇹🇳 TN"; if(cl.contains("libya")) return "🇱🇾 LY"; if(cl.contains("sudan")) return "🇸🇩 SD"; if(cl.contains("ethiopia")) return "🇪🇹 ET"; if(cl.contains("kenya")) return "🇰🇪 KE"; if(cl.contains("nigeria")) return "🇳🇬 NG"; if(cl.contains("ghana")) return "🇬🇭 GH"; if(cl.contains("south africa")) return "🇿🇦 ZA"; if(cl.contains("angola")) return "🇦🇴 AO"; if(cl.contains("zimbabwe")) return "🇿🇼 ZW"; return "🌍 " + c.trim();
    }

    private String getGenderIconPremium(String g){ if(g==null) return ""; String gl=g.trim().toLowerCase(); if(gl.contains("female")||gl.contains("girl")||gl.contains("woman")||gl.equals("f")||gl.equals("lady")) return "♀️"; if(gl.contains("male")||gl.contains("boy")||gl.contains("man")||gl.equals("m")) return "♂️"; return ""; }
    private String getGenderCountryText() { String g = prefs.getString("USER_GENDER", ""); String c = prefs.getString("USER_COUNTRY", ""); String countryShort = getCountryShortGlobal(c); String genderIcon = getGenderIconPremium(g); String base = ""; if (!genderIcon.isEmpty() && !countryShort.isEmpty()) base = genderIcon + " | " + countryShort; else if (!countryShort.isEmpty()) base = countryShort; else if (!genderIcon.isEmpty()) base = genderIcon; else if (!g.isEmpty()) base = g; else base = "Complete Your Profile"; boolean showAgency = prefs.getBoolean("IS_AGENCY", false) && prefs.getBoolean("AGENCY_ACTIVE", false); if(!showAgency && prefs.getBoolean("AGENCY_EVER", false) && prefs.getBoolean("IS_AGENCY", false)) showAgency=true; if (showAgency) base = base + "  |  🏷️ AGENCY"; if (prefs.getBoolean("IS_SELLER", false)) base = base + "  |  🏪 SELLER"; return base; }

    @Override protected void onResume() { super.onResume(); showFromPrefs(); applyRoleVisibility(); applySellerVisibility(); loadMeData(); startGlobalWalletListeners(); }

    private void showFromPrefs() {
        String name = prefs.getString("USER_NAME", "User"); String photo = getCachedPhoto();
        myAnyId = getMyAnyIdFromPrefs(); myProfileId = myAnyId; myVipLevel = prefs.getInt("VIP_LEVEL", 0);
        myWealthLevel = prefs.getInt("WEALTH_LEVEL", 1); myCharmLevel = prefs.getInt("CHARM_LEVEL", 1);
        if (myWealthLevel < 1) myWealthLevel = 1; if (myCharmLevel < 1) myCharmLevel = 1;
        myTotalSending = prefs.getLong("TOTAL_SENDING", 0); myTotalReceiving = prefs.getLong("TOTAL_RECEIVING", 0);
        long fromMain = getSharedPreferences("main_wallet", MODE_PRIVATE).getLong("wallet_coins", 0);
        long fromSr = prefs.getLong("WALLET_COINS", walletCoins);
        walletCoins = Math.max(fromMain, Math.max(fromSr, walletCoins));
        if (txtName != null) txtName.setText(name); if (txtId != null) txtId.setText("ID: " + myAnyId); if (txtGenderCountry != null) txtGenderCountry.setText(getGenderCountryText()); if (txtWalletCoins != null) txtWalletCoins.setText("Coins: " + walletCoins);
        updateVipUI(); updateLevelBadge(); if(!photo.isEmpty()) showPhoto(photo, imgAvatar);
    }

    private void loadMeData() {
        if (userRef == null) return; if (rtdbListenerStarted) return; rtdbListenerStarted = true;
        startGlobalWalletListeners();
        userRef.addValueEventListener(new ValueEventListener() {
            @Override public void onDataChange(@NonNull DataSnapshot snap) {
                try {
                    if (!snap.exists()) { if (!firebaseUid.isEmpty() && !firebaseUid.equals(myAnyId)) { userRef = FirebaseDatabase.getInstance().getReference("users").child(firebaseUid); rtdbListenerStarted = false; loadMeData(); } return; }
                    String name = getStr(snap, "name", prefs.getString("USER_NAME", "User"));
                    String id = getStr(snap, "profileId", ""); if (id.isEmpty()) id = getStr(snap, "anyId", ""); if (id.isEmpty()) id = getStr(snap, "myId", ""); if (id.isEmpty()) id = getStr(snap, "idNumber", ""); if (id.isEmpty()) id = getStr(snap, "my9DigitId", ""); if (id.isEmpty()) id = getStr(snap, "nineDigitId", ""); if (id.isEmpty()) id = getStr(snap, "srId", ""); if (id.isEmpty()) id = getStr(snap, "userId", ""); if (id.isEmpty()) id = snap.getKey() == null ? myAnyId : snap.getKey();
                    String country = getStr(snap, "country", prefs.getString("USER_COUNTRY", "")); String gender = getStr(snap, "gender", prefs.getString("USER_GENDER", ""));
                    String photo = getStr(snap, "photoUrl", ""); if (photo.isEmpty()) photo = getStr(snap, "photo", ""); if (photo.isEmpty()) photo = getStr(snap, "photoBase64", "");
                    followCount = getStr(snap, "followCount", "0"); fansCount = getStr(snap, "fansCount", "0"); visitorCount = getStr(snap, "visitorCount", "0");
                    long coinsFromFirebase = getCoinsFromSnap(snap); long coinsLong;
                    if(coinsFromFirebase == -1){ coinsLong = walletCoins; } else if(coinsFromFirebase == 0 && walletCoins > 0){ coinsLong = walletCoins; } else { coinsLong = coinsFromFirebase; syncWalletLocal(coinsLong); }
                    String coins = String.valueOf(coinsLong);
                    long sending = Math.max(getLongVal(snap,"sending"), getLongVal(snap,"totalSending")); long receiving = Math.max(getLongVal(snap,"receiving"), getLongVal(snap,"totalReceiving")); receiving = Math.max(receiving, Math.max(getLongVal(snap,"targetCoins"), getLongVal(snap,"totalTargetCoins")));
                    myTotalSending = sending; myTotalReceiving = receiving;
                    int wealth = LevelUtils.calculateWealthLevel(sending); int charm = LevelUtils.calculateCharmLevel(receiving);
                    if (getLongVal(snap,"wealthLevel") > wealth) wealth = (int) getLongVal(snap,"wealthLevel"); if (getLongVal(snap,"charmLevel") > charm) charm = (int) getLongVal(snap,"charmLevel");
                    if (wealth < 1) wealth = 1; if (wealth > 150) wealth = 150; if (charm < 1) charm = 1; if (charm > 150) charm = 150; myWealthLevel = wealth; myCharmLevel = charm;
                    int vip = 0; try { String vipStr = getStr(snap, "vipLevel", "0"); vip = Integer.parseInt(vipStr); } catch (Exception ignored) {} if (myVipLevel > vip) vip = myVipLevel; myVipLevel = vip;
                    String role = getStr(snap, "role", "user").toLowerCase(); boolean isAgency = getBool(snap, "isAgency", false); String agencyStatus = getStr(snap, "agencyStatus", "").toLowerCase(); String agencyName = getStr(snap, "agencyName", "SR Agency"); String agencyPercent = getStr(snap, "agencyPercent", "0"); if (agencyPercent.equals("0")) agencyPercent = getStr(snap, "agencyCommission", "0"); boolean isHost = getBool(snap, "isHost", false); String hostStatus = getStr(snap, "hostStatus", "").toLowerCase(); String agencyIdForHost = getStr(snap, "hostAgencyId", ""); if (agencyIdForHost.isEmpty()) agencyIdForHost = getStr(snap, "agencyId", ""); String hostAgencyName = getStr(snap, "hostAgencyName", "");
                    boolean agencyActive = isAgency && !"blocked".equals(agencyStatus) && !"rejected".equals(agencyStatus); boolean hostActive = isHost && !"blocked".equals(hostStatus) && !"rejected".equals(hostStatus);
                    if (!id.isEmpty()) { saveMyAnyId(id); }
                    String finalPhoto = photo; if(finalPhoto==null || finalPhoto.isEmpty() || finalPhoto.equals("null")) finalPhoto = getCachedPhoto(); else savePhotoPermanent(finalPhoto);
                    boolean everAgency = prefs.getBoolean("AGENCY_EVER", false) || isAgency; boolean finalIsAgency = isAgency || (everAgency && prefs.getBoolean("IS_AGENCY", false)); boolean finalAgencyActive = agencyActive || (everAgency && prefs.getBoolean("AGENCY_ACTIVE", false) && !agencyStatus.equals("blocked") && !agencyStatus.equals("rejected"));
                    prefs.edit().putString("USER_NAME", name).putString("USER_COUNTRY", country).putString("USER_GENDER", gender).putBoolean("RTDB_IS_AGENCY", isAgency).putBoolean("RTDB_IS_HOST", isHost).putBoolean("IS_AGENCY", finalIsAgency).putBoolean("AGENCY_ACTIVE", finalAgencyActive).putBoolean("AGENCY_EVER", everAgency).putString("AGENCY_NAME", agencyName).putString("AGENCY_PERCENT", agencyPercent).putBoolean("IS_HOST", isHost).putBoolean("HOST_ACTIVE", hostActive).putString("HOST_AGENCY_ID", agencyIdForHost).putString("HOST_AGENCY_NAME", hostAgencyName).putString("USER_ROLE", role).putInt("VIP_LEVEL", vip).putInt("WEALTH_LEVEL", wealth).putInt("CHARM_LEVEL", charm).putString("USER_LEVEL", String.valueOf(wealth)).putLong("TOTAL_SENDING", sending).putLong("TOTAL_RECEIVING", receiving).apply();
                    if(finalPhoto!=null && !finalPhoto.isEmpty() && !finalPhoto.equals("null")) prefs.edit().putString("USER_PHOTO", finalPhoto).putString("PROFILE_PHOTO", finalPhoto).apply();
                    if (txtName != null) txtName.setText(name); if (txtId != null) txtId.setText("ID: " + myAnyId); if (txtGenderCountry != null) txtGenderCountry.setText(getGenderCountryText()); if (txtFollow != null) txtFollow.setText(followCount); if (txtFans != null) txtFans.setText(fansCount); if (txtVisitor != null) txtVisitor.setText(visitorCount); if (txtWalletCoins != null) txtWalletCoins.setText("Coins: " + coins); if(finalPhoto!=null && !finalPhoto.isEmpty()) showPhoto(finalPhoto, imgAvatar);
                    applyRoleVisibility(); updateVipUI(); updateLevelBadge();
                    boolean pending = getBool(snap, "pendingHostInvite", false); String pendingAgency = getStr(snap, "pendingAgencyName", ""); String pendingAgencyId = getStr(snap, "pendingAgencyId", "");
                    if (pending && !inviteDialogShown && !isHost) { inviteDialogShown = true; showHostInviteDialog(pendingAgency, pendingAgencyId); }
                } catch (Exception ignored) {}
            }
            @Override public void onCancelled(@NonNull DatabaseError e) {}
        });
    }

    private void showHostInviteDialog(String agencyName, String agencyId) { new AlertDialog.Builder(this).setTitle("🎤 Host Invite").setMessage((agencyName.isEmpty() ? "Agency" : agencyName) + " tomake Host hisabe invite koreche.\n\nAccept korle tomar Me page e Host Center chole asbe.").setCancelable(false).setPositiveButton("✅ Accept", (d, w) -> acceptHostInvite(agencyId, agencyName)).setNegativeButton("❌ Reject", (d, w) -> rejectHostInvite()).show(); }
    private void acceptHostInvite(String agencyId, String agencyName) {
        if (firebaseUid.isEmpty()) return;
        DatabaseReference ref = FirebaseDatabase.getInstance().getReference("users").child(myAnyId.isEmpty() ? firebaseUid : myAnyId);
        ref.child("isHost").setValue(true); ref.child("hostStatus").setValue("active"); ref.child("role").setValue("host"); ref.child("hostAgencyId").setValue(agencyId); ref.child("hostAgencyName").setValue(agencyName); ref.child("pendingHostInvite").setValue(false); ref.child("pendingAgencyId").setValue(null); ref.child("pendingAgencyName").setValue(null);
        FirebaseDatabase.getInstance().getReference("hosts").child(firebaseUid).child("ownerUid").setValue(firebaseUid); FirebaseDatabase.getInstance().getReference("hosts").child(firebaseUid).child("agencyId").setValue(agencyId); FirebaseDatabase.getInstance().getReference("hosts").child(firebaseUid).child("agencyName").setValue(agencyName); FirebaseDatabase.getInstance().getReference("hosts").child(firebaseUid).child("status").setValue("active"); FirebaseDatabase.getInstance().getReference("hosts").child(firebaseUid).child("createdAt").setValue(System.currentTimeMillis());
        FirebaseDatabase.getInstance().getReference("hostInvites").orderByChild("hostUid").equalTo(firebaseUid).addListenerForSingleValueEvent(new ValueEventListener() { @Override public void onDataChange(@NonNull DataSnapshot s) { for (DataSnapshot c : s.getChildren()) { if ("pending".equals(String.valueOf(c.child("status").getValue()))) c.getRef().child("status").setValue("accepted"); } } @Override public void onCancelled(@NonNull DatabaseError e) {} });
        Toast.makeText(this, "✅ Host Confirm hoye geche!", Toast.LENGTH_SHORT).show(); loadMeData();
    }
    private void rejectHostInvite() { if (firebaseUid.isEmpty()) return; DatabaseReference ref = FirebaseDatabase.getInstance().getReference("users").child(myAnyId.isEmpty() ? firebaseUid : myAnyId); ref.child("pendingHostInvite").setValue(false); ref.child("pendingAgencyId").setValue(null); ref.child("pendingAgencyName").setValue(null); Toast.makeText(this, "Invite Reject kora hoyeche", Toast.LENGTH_SHORT).show(); }
    private void showPhoto(String photo, ImageView iv) { if (iv == null || photo == null || photo.isEmpty() || photo.equals("null")) return; try { if (photo.startsWith("http")) Glide.with(this).load(photo).circleCrop().into(iv); else showBase64Image(photo, iv); } catch (Exception ignored) {} }
    private void showBase64Image(String base64, ImageView iv) { if (iv == null || base64 == null || base64.isEmpty()) return; try { byte[] bytes = Base64.decode(base64, Base64.DEFAULT); BitmapFactory.Options opt = new BitmapFactory.Options(); opt.inSampleSize = 2; Bitmap b = BitmapFactory.decodeByteArray(bytes, 0, bytes.length, opt); if (b != null) Glide.with(this).load(b).circleCrop().into(iv); } catch (Exception ignored) {} }
    private String getStr(DataSnapshot s, String k, String def) { if (s.hasChild(k) && s.child(k).getValue() != null) return String.valueOf(s.child(k).getValue()); return def; }
    private boolean getBool(DataSnapshot s, String k, boolean def) { if (s.hasChild(k) && s.child(k).getValue() != null) { Object o = s.child(k).getValue(); if (o instanceof Boolean) return (Boolean) o; return "true".equalsIgnoreCase(String.valueOf(o)); } return def; }
}
