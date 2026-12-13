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
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import java.util.HashMap;
import java.util.Map;

public class CpActivity extends AppCompatActivity {
    private SharedPreferences prefs;
    private String myId = "";
    private TextView tvPartnerInfo, tvCpLevel;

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
        title.setText("💞 CP Space");
        title.setTextColor(Color.parseColor("#FFD700"));
        title.setTextSize(18f);
        title.setTypeface(null, Typeface.BOLD);
        topBar.addView(title);
        root.addView(topBar);

        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding((int)(16 * d), (int)(18 * d), (int)(16 * d), (int)(28 * d));
        sv.addView(body);
        root.addView(sv);

        LinearLayout cpCard = new LinearLayout(this);
        cpCard.setOrientation(LinearLayout.VERTICAL);
        cpCard.setGravity(Gravity.CENTER);
        cpCard.setPadding((int)(20 * d), (int)(24 * d), (int)(20 * d), (int)(24 * d));
        GradientDrawable cardBg = new GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            new int[]{Color.parseColor("#4A148C"), Color.parseColor("#880E4F")}
        );
        cardBg.setCornerRadius(20f * d);
        cardBg.setStroke((int)(1.5f * d), Color.parseColor("#FF80AB"));
        cpCard.setBackground(cardBg);

        TextView badge = new TextView(this);
        badge.setText("💞 PARTNER BOND");
        badge.setTextColor(Color.parseColor("#FFD700"));
        badge.setTextSize(14f);
        badge.setTypeface(null, Typeface.BOLD);
        cpCard.addView(badge);

        tvCpLevel = new TextView(this);
        tvCpLevel.setText("CP Lv.1 • Intimacy 0");
        tvCpLevel.setTextColor(Color.WHITE);
        tvCpLevel.setTextSize(16f);
        tvCpLevel.setTypeface(null, Typeface.BOLD);
        tvCpLevel.setPadding(0, (int)(10 * d), 0, (int)(6 * d));
        cpCard.addView(tvCpLevel);

        tvPartnerInfo = new TextView(this);
        tvPartnerInfo.setText("My ID: " + (myId.isEmpty() ? "N/A" : myId) + "\nPartner: Not Bound Yet");
        tvPartnerInfo.setTextColor(Color.parseColor("#FCE4EC"));
        tvPartnerInfo.setTextSize(13f);
        tvPartnerInfo.setGravity(Gravity.CENTER);
        cpCard.addView(tvPartnerInfo);

        body.addView(cpCard);

        Button btnBind = new Button(this);
        btnBind.setText("Bind CP");
        btnBind.setAllCaps(false);
        btnBind.setTextColor(Color.WHITE);
        btnBind.setTextSize(15f);
        btnBind.setTypeface(null, Typeface.BOLD);
        GradientDrawable btnBg = new GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            new int[]{Color.parseColor("#FF4081"), Color.parseColor("#FF8F00")}
        );
        btnBg.setCornerRadius(16f * d);
        btnBind.setBackground(btnBg);
        LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int)(48 * d));
        bLp.topMargin = (int)(18 * d);
        btnBind.setLayoutParams(bLp);
        btnBind.setOnClickListener(v -> showBindCpDialog());
        body.addView(btnBind);

        setContentView(root);
        loadCpData();
    }

    private void showBindCpDialog() {
        if (myId.isEmpty()) {
            Toast.makeText(this, "Profile ID not found", Toast.LENGTH_SHORT).show();
            return;
        }
        final EditText input = new EditText(this);
        input.setHint("Enter Partner ID...");
        new AlertDialog.Builder(this)
            .setTitle("💞 Bind CP")
            .setView(input)
            .setPositiveButton("Bind", (d, w) -> {
                String partnerId = input.getText().toString().trim();
                if (partnerId.isEmpty() || partnerId.equals(myId)) {
                    Toast.makeText(this, "Enter a valid Partner ID", Toast.LENGTH_SHORT).show();
                    return;
                }
                Map<String, Object> data = new HashMap<>();
                data.put("userId", myId);
                data.put("partnerId", partnerId);
                data.put("cpLevel", 1);
                data.put("intimacy", 0);
                data.put("updatedAt", System.currentTimeMillis());
                FirebaseDatabase.getInstance().getReference("cp_relations").child(myId).setValue(data);
                Toast.makeText(this, "CP Bound with " + partnerId, Toast.LENGTH_SHORT).show();
                loadCpData();
            })
            .setNegativeButton("Cancel", null)
            .show();
    }

    private void loadCpData() {
        if (myId.isEmpty()) return;
        DatabaseReference ref = FirebaseDatabase.getInstance().getReference("cp_relations").child(myId);
        ref.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snap) {
                if (!snap.exists()) return;
                Object p = snap.child("partnerId").getValue();
                Object lvl = snap.child("cpLevel").getValue();
                Object pts = snap.child("intimacy").getValue();
                String partner = p != null ? String.valueOf(p) : "Not Bound Yet";
                String level = lvl != null ? String.valueOf(lvl) : "1";
                String intimacy = pts != null ? String.valueOf(pts) : "0";
                if (tvCpLevel != null) tvCpLevel.setText("CP Lv." + level + " • Intimacy " + intimacy);
                if (tvPartnerInfo != null) tvPartnerInfo.setText("My ID: " + myId + "\nPartner ID: " + partner);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }
}
