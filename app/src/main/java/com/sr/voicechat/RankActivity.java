package com.sr.voicechat;

import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class RankActivity extends AppCompatActivity {
    private String selectedCategory = "Wealth";
    private String selectedPeriod = "Weekly";
    private LinearLayout listContainer;
    private Button[] catButtons = new Button[3];
    private Button[] periodButtons = new Button[3];
    private final String[] categories = new String[]{"Wealth", "Charm", "Room"};
    private final String[] periods = new String[]{"Daily", "Weekly", "Monthly"};

    private static class RankEntry implements Comparable<RankEntry> {
        final String name;
        final String id;
        final long score;

        RankEntry(String name, String id, long score) {
            this.name = name;
            this.id = id;
            this.score = score;
        }

        @Override
        public int compareTo(RankEntry other) {
            return Long.compare(other.score, this.score);
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        float d = getResources().getDisplayMetrics().density;

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#090416"));
        root.setLayoutParams(new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setPadding((int)(14 * d), (int)(14 * d), (int)(14 * d), (int)(14 * d));
        topBar.setBackgroundColor(Color.parseColor("#160C2E"));

        TextView btnBack = new TextView(this);
        btnBack.setText("←");
        btnBack.setTextColor(Color.WHITE);
        btnBack.setTextSize(20f);
        btnBack.setTypeface(null, Typeface.BOLD);
        btnBack.setPadding((int)(8 * d), 0, (int)(16 * d), 0);
        btnBack.setOnClickListener(v -> finish());
        topBar.addView(btnBack);

        TextView title = new TextView(this);
        title.setText("🏆 Leaderboard");
        title.setTextColor(Color.parseColor("#FFD700"));
        title.setTextSize(18f);
        title.setTypeface(null, Typeface.BOLD);
        topBar.addView(title);
        root.addView(topBar);

        LinearLayout catRow = new LinearLayout(this);
        catRow.setOrientation(LinearLayout.HORIZONTAL);
        catRow.setPadding((int)(12 * d), (int)(10 * d), (int)(12 * d), (int)(6 * d));
        for (int i = 0; i < categories.length; i++) {
            final String cat = categories[i];
            Button b = new Button(this);
            b.setText(cat);
            b.setAllCaps(false);
            b.setTextSize(12f);
            b.setTypeface(null, Typeface.BOLD);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, (int)(38 * d), 1f);
            if (i > 0) lp.setMarginStart((int)(6 * d));
            b.setLayoutParams(lp);
            b.setOnClickListener(v -> {
                selectedCategory = cat;
                refreshTabStyles();
                loadRanking();
            });
            catButtons[i] = b;
            catRow.addView(b);
        }
        root.addView(catRow);

        LinearLayout periodRow = new LinearLayout(this);
        periodRow.setOrientation(LinearLayout.HORIZONTAL);
        periodRow.setPadding((int)(12 * d), (int)(4 * d), (int)(12 * d), (int)(10 * d));
        for (int i = 0; i < periods.length; i++) {
            final String per = periods[i];
            Button b = new Button(this);
            b.setText(per);
            b.setAllCaps(false);
            b.setTextSize(12f);
            b.setTypeface(null, Typeface.BOLD);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, (int)(34 * d), 1f);
            if (i > 0) lp.setMarginStart((int)(6 * d));
            b.setLayoutParams(lp);
            b.setOnClickListener(v -> {
                selectedPeriod = per;
                refreshTabStyles();
                loadRanking();
            });
            periodButtons[i] = b;
            periodRow.addView(b);
        }
        root.addView(periodRow);

        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        listContainer = new LinearLayout(this);
        listContainer.setOrientation(LinearLayout.VERTICAL);
        listContainer.setPadding((int)(12 * d), (int)(6 * d), (int)(12 * d), (int)(24 * d));
        sv.addView(listContainer);
        root.addView(sv);

        setContentView(root);
        refreshTabStyles();
        loadRanking();
    }

    private void refreshTabStyles() {
        float d = getResources().getDisplayMetrics().density;
        for (int i = 0; i < categories.length; i++) {
            boolean active = categories[i].equals(selectedCategory);
            GradientDrawable gd = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                active ? new int[]{Color.parseColor("#FF8F00"), Color.parseColor("#FF4081")}
                       : new int[]{Color.parseColor("#1D103D"), Color.parseColor("#140B2A")}
            );
            gd.setCornerRadius(12f * d);
            gd.setStroke((int)(1f * d), active ? Color.parseColor("#FFD700") : Color.parseColor("#3E276B"));
            catButtons[i].setBackground(gd);
            catButtons[i].setTextColor(active ? Color.WHITE : Color.parseColor("#C5CAE9"));
        }
        for (int i = 0; i < periods.length; i++) {
            boolean active = periods[i].equals(selectedPeriod);
            GradientDrawable gd = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                active ? new int[]{Color.parseColor("#4A148C"), Color.parseColor("#7C4DFF")}
                       : new int[]{Color.parseColor("#150B2E"), Color.parseColor("#0F0721")}
            );
            gd.setCornerRadius(10f * d);
            gd.setStroke((int)(1f * d), active ? Color.parseColor("#FFD700") : Color.parseColor("#311B92"));
            periodButtons[i].setBackground(gd);
            periodButtons[i].setTextColor(active ? Color.parseColor("#FFD700") : Color.parseColor("#B0BEC5"));
        }
    }

    private void loadRanking() {
        if (listContainer == null) return;
        listContainer.removeAllViews();
        float d = getResources().getDisplayMetrics().density;

        TextView loading = new TextView(this);
        loading.setText("Loading " + selectedPeriod + " " + selectedCategory + " Rank...");
        loading.setTextColor(Color.parseColor("#C5CAE9"));
        loading.setPadding((int)(8 * d), (int)(12 * d), (int)(8 * d), (int)(12 * d));
        listContainer.addView(loading);

        FirebaseDatabase.getInstance().getReference("users").limitToLast(30)
            .addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    List<RankEntry> entries = new ArrayList<>();
                    for (DataSnapshot child : snapshot.getChildren()) {
                        String name = String.valueOf(child.child("name").getValue() != null ? child.child("name").getValue() : "User");
                        String id = String.valueOf(child.child("profileId").getValue() != null ? child.child("profileId").getValue() : (child.getKey() != null ? child.getKey() : ""));
                        long score = 0;
                        Object raw = "Charm".equals(selectedCategory) ? child.child("receiving").getValue() : child.child("sending").getValue();
                        if (raw != null) {
                            try { score = Long.parseLong(String.valueOf(raw).replace(",", "").trim()); } catch (Exception ignored) {}
                        }
                        if ("Daily".equals(selectedPeriod)) score = score / 7;
                        else if ("Monthly".equals(selectedPeriod)) score = score * 2;
                        entries.add(new RankEntry(name, id, score));
                    }
                    Collections.sort(entries);
                    renderEntries(entries);
                }

                @Override
                public void onCancelled(@NonNull DatabaseError error) {
                    renderEntries(new ArrayList<>());
                }
            });
    }

    private void renderEntries(List<RankEntry> entries) {
        listContainer.removeAllViews();
        float d = getResources().getDisplayMetrics().density;
        if (entries.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText("No ranking records yet.");
            empty.setTextColor(Color.parseColor("#B0BEC5"));
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(0, (int)(24 * d), 0, 0);
            listContainer.addView(empty);
            return;
        }
        int limit = Math.min(entries.size(), 20);
        for (int i = 0; i < limit; i++) {
            RankEntry e = entries.get(i);
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding((int)(14 * d), (int)(12 * d), (int)(14 * d), (int)(12 * d));
            GradientDrawable rowBg = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{Color.parseColor("#1D103D"), Color.parseColor("#140B2A")}
            );
            rowBg.setCornerRadius(14f * d);
            rowBg.setStroke((int)(1f * d), i < 3 ? Color.parseColor("#FFD700") : Color.parseColor("#3B236B"));
            row.setBackground(rowBg);
            LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rLp.bottomMargin = (int)(8 * d);
            row.setLayoutParams(rLp);

            String medal = (i == 0) ? "🥇" : (i == 1) ? "🥈" : (i == 2) ? "🥉" : ("#" + (i + 1));
            TextView tvRank = new TextView(this);
            tvRank.setText(medal);
            tvRank.setTextColor(Color.parseColor("#FFD700"));
            tvRank.setTextSize(14f);
            tvRank.setTypeface(null, Typeface.BOLD);
            tvRank.setPadding(0, 0, (int)(12 * d), 0);
            row.addView(tvRank);

            LinearLayout info = new LinearLayout(this);
            info.setOrientation(LinearLayout.VERTICAL);
            info.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            TextView tvName = new TextView(this);
            tvName.setText(e.name);
            tvName.setTextColor(Color.WHITE);
            tvName.setTextSize(14f);
            tvName.setTypeface(null, Typeface.BOLD);
            TextView tvId = new TextView(this);
            tvId.setText("ID: " + e.id);
            tvId.setTextColor(Color.parseColor("#B0BEC5"));
            tvId.setTextSize(11f);
            info.addView(tvName);
            info.addView(tvId);
            row.addView(info);

            TextView tvScore = new TextView(this);
            tvScore.setText("💎 " + e.score);
            tvScore.setTextColor(Color.parseColor("#FFD700"));
            tvScore.setTextSize(13f);
            tvScore.setTypeface(null, Typeface.BOLD);
            row.addView(tvScore);

            listContainer.addView(row);
        }
    }
}
