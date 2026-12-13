package com.sr.voicechat;

import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import java.util.HashMap;
import java.util.Map;

public class FamilyActivity extends AppCompatActivity {
    private LinearLayout familyListBox;
    private SharedPreferences prefs;
    private String myId = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences("SR_USER", MODE_PRIVATE);
        myId = prefs.getString("MY_9_DIGIT_ID", prefs.getString("PROFILE_ID", "")).trim();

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
        title.setText("🏰 Family");
        title.setTextColor(Color.parseColor("#FFD700"));
        title.setTextSize(18f);
        title.setTypeface(null, Typeface.BOLD);
        topBar.addView(title);
        root.addView(topBar);

        Button btnCreate = new Button(this);
        btnCreate.setText("Create family");
        btnCreate.setAllCaps(false);
        btnCreate.setTextColor(Color.WHITE);
        btnCreate.setTextSize(14f);
        btnCreate.setTypeface(null, Typeface.BOLD);
        GradientDrawable cBg = new GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            new int[]{Color.parseColor("#FF8F00"), Color.parseColor("#FF4081")}
        );
        cBg.setCornerRadius(14f * d);
        btnCreate.setBackground(cBg);
        LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int)(44 * d));
        cLp.setMargins((int)(14 * d), (int)(12 * d), (int)(14 * d), (int)(8 * d));
        btnCreate.setLayoutParams(cLp);
        btnCreate.setOnClickListener(v -> showCreateFamilyDialog());
        root.addView(btnCreate);

        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        familyListBox = new LinearLayout(this);
        familyListBox.setOrientation(LinearLayout.VERTICAL);
        familyListBox.setPadding((int)(14 * d), (int)(6 * d), (int)(14 * d), (int)(24 * d));
        sv.addView(familyListBox);
        root.addView(sv);

        setContentView(root);
        loadFamilies();
    }

    private void showCreateFamilyDialog() {
        final EditText input = new EditText(this);
        input.setHint("Enter Family Name...");
        new AlertDialog.Builder(this)
            .setTitle("🏰 Create Family")
            .setView(input)
            .setPositiveButton("Create", (d, w) -> {
                String name = input.getText().toString().trim();
                if (name.isEmpty()) {
                    Toast.makeText(this, "Enter a family name", Toast.LENGTH_SHORT).show();
                    return;
                }
                Map<String, Object> fam = new HashMap<>();
                fam.put("name", name);
                fam.put("leaderId", myId);
                fam.put("points", 100);
                fam.put("createdAt", System.currentTimeMillis());
                FirebaseDatabase.getInstance().getReference("families").push().setValue(fam);
                Toast.makeText(this, "Family created: " + name, Toast.LENGTH_SHORT).show();
                loadFamilies();
            })
            .setNegativeButton("Cancel", null)
            .show();
    }

    private void loadFamilies() {
        if (familyListBox == null) return;
        familyListBox.removeAllViews();
        float d = getResources().getDisplayMetrics().density;

        FirebaseDatabase.getInstance().getReference("families").limitToLast(25)
            .addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    familyListBox.removeAllViews();
                    int idx = 0;
                    for (DataSnapshot child : snapshot.getChildren()) {
                        idx++;
                        String name = String.valueOf(child.child("name").getValue() != null ? child.child("name").getValue() : "SR Family");
                        String leader = String.valueOf(child.child("leaderId").getValue() != null ? child.child("leaderId").getValue() : "");
                        Object ptsObj = child.child("points").getValue();
                        String pts = ptsObj != null ? String.valueOf(ptsObj) : "0";

                        LinearLayout row = new LinearLayout(FamilyActivity.this);
                        row.setOrientation(LinearLayout.HORIZONTAL);
                        row.setGravity(Gravity.CENTER_VERTICAL);
                        row.setPadding((int)(14 * d), (int)(12 * d), (int)(14 * d), (int)(12 * d));
                        GradientDrawable rowBg = new GradientDrawable(
                            GradientDrawable.Orientation.LEFT_RIGHT,
                            new int[]{Color.parseColor("#1D103D"), Color.parseColor("#140B2A")}
                        );
                        rowBg.setCornerRadius(14f * d);
                        rowBg.setStroke((int)(1f * d), Color.parseColor("#472C7A"));
                        row.setBackground(rowBg);
                        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                        lp.bottomMargin = (int)(8 * d);
                        row.setLayoutParams(lp);

                        TextView rank = new TextView(FamilyActivity.this);
                        rank.setText("#" + idx);
                        rank.setTextColor(Color.parseColor("#FFD700"));
                        rank.setTypeface(null, Typeface.BOLD);
                        rank.setPadding(0, 0, (int)(12 * d), 0);
                        row.addView(rank);

                        LinearLayout info = new LinearLayout(FamilyActivity.this);
                        info.setOrientation(LinearLayout.VERTICAL);
                        info.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        TextView tvName = new TextView(FamilyActivity.this);
                        tvName.setText(name);
                        tvName.setTextColor(Color.WHITE);
                        tvName.setTextSize(14f);
                        tvName.setTypeface(null, Typeface.BOLD);
                        TextView tvLead = new TextView(FamilyActivity.this);
                        tvLead.setText("Leader ID: " + (leader.isEmpty() ? "N/A" : leader));
                        tvLead.setTextColor(Color.parseColor("#B0BEC5"));
                        tvLead.setTextSize(11f);
                        info.addView(tvName);
                        info.addView(tvLead);
                        row.addView(info);

                        TextView tvPts = new TextView(FamilyActivity.this);
                        tvPts.setText("🔥 " + pts);
                        tvPts.setTextColor(Color.parseColor("#FFD700"));
                        tvPts.setTypeface(null, Typeface.BOLD);
                        row.addView(tvPts);

                        familyListBox.addView(row);
                    }
                    if (idx == 0) {
                        TextView empty = new TextView(FamilyActivity.this);
                        empty.setText("No families yet. Tap 'Create family' to start one.");
                        empty.setTextColor(Color.parseColor("#B0BEC5"));
                        empty.setGravity(Gravity.CENTER);
                        empty.setPadding(0, (int)(20 * d), 0, 0);
                        familyListBox.addView(empty);
                    }
                }

                @Override
                public void onCancelled(@NonNull DatabaseError error) {}
            });
    }
}
