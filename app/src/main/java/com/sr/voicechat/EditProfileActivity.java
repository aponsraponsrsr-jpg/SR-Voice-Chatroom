package com.sr.voicechat;

import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Base64;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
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
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import com.google.firebase.storage.UploadTask;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

public class EditProfileActivity extends AppCompatActivity {
    private EditText etProfileName;
    private TextView tvSelectedGender, tvSelectedCountry, tvPermanentId, titleView;
    private ImageView ivProfilePhoto;
    private Button btnSaveProfile;
    private SharedPreferences prefs;
    private DatabaseReference userRef, usersRef;
    private String firebaseUid = "", userEmail = "", selectedGender = "Male", selectedCountry = "Bangladesh";
    private String selectedPhotoUrl = "", selectedPhotoBase64 = "", oldPhotoUrl = "";
    private Uri pickedImageUri = null;
    private Bitmap pickedBitmap = null;
    private boolean isLocked = false, isSaving = false, isEditMode = false;
    private final String[] countriesList = {"Bangladesh","Saudi Arabia","India","United Arab Emirates","Pakistan","United States","United Kingdom","Malaysia","Oman","Qatar","Kuwait","Bahrain","Iraq","Canada","Nepal","Sri Lanka","Indonesia","Philippines","Egypt","Turkey","Iran","Afghanistan","Myanmar","Thailand","Vietnam","China","Japan","South Korea","Australia","Germany","France","Italy","Spain","Netherlands","Russia","Brazil","Mexico","South Africa","Nigeria","Kenya","Morocco","Algeria","Jordan","Lebanon","Yemen","Syria","Uzbekistan","Kazakhstan","Singapore","Hong Kong","New Zealand"};

    private final ActivityResultLauncher<Intent> pickImageLauncher = registerForActivityResult(
        new ActivityResultContracts.StartActivityForResult(),
        result -> {
            if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                Uri uri = result.getData().getData();
                if (uri != null) {
                    try {
                        pickedImageUri = uri;
                        InputStream is = getContentResolver().openInputStream(uri);
                        Bitmap bmp = BitmapFactory.decodeStream(is);
                        if (bmp == null) return;
                        int w = bmp.getWidth(); int h = bmp.getHeight(); int max = 400;
                        if (w > max || h > max) {
                            float ratio = Math.min((float)max / w, (float)max / h);
                            pickedBitmap = Bitmap.createScaledBitmap(bmp, (int)(w*ratio), (int)(h*ratio), true);
                            try { bmp.recycle(); } catch (Exception ignored) {}
                        } else pickedBitmap = bmp;
                        Glide.with(EditProfileActivity.this).load(pickedBitmap).circleCrop().into(ivProfilePhoto);
                        selectedPhotoBase64 = bitmapToBase64(pickedBitmap);
                        Toast.makeText(this, "Photo Selected - Now Press Save", Toast.LENGTH_SHORT).show();
                    } catch (Exception e) { Toast.makeText(this, "Photo Failed", Toast.LENGTH_SHORT).show(); }
                }
            }
        });

    private String bitmapToBase64(Bitmap bmp) {
        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            bmp.compress(Bitmap.CompressFormat.JPEG, 60, baos);
            return Base64.encodeToString(baos.toByteArray(), Base64.DEFAULT);
        } catch (Exception e) { return ""; }
    }

    private String getFlag(String c) {
        if (c == null) return "";
        switch (c) {
            case "Bangladesh": return "🇧🇩"; case "Saudi Arabia": return "🇸🇦"; case "India": return "🇮🇳";
            case "United Arab Emirates": return "🇦🇪"; case "Pakistan": return "🇵🇰"; case "United States": return "🇺🇸";
            case "United Kingdom": return "🇬🇧"; case "Malaysia": return "🇲🇾"; case "Oman": return "🇴🇲";
            case "Qatar": return "🇶🇦"; case "Kuwait": return "🇰🇼"; case "Bahrain": return "🇧🇭";
            case "Iraq": return "🇮🇶"; case "Canada": return "🇨🇦"; case "Nepal": return "🇳🇵";
            case "Sri Lanka": return "🇱🇰"; case "Indonesia": return "🇮🇩"; case "Philippines": return "🇵🇭";
            case "Egypt": return "🇪🇬"; case "Turkey": return "🇹🇷"; case "Australia": return "🇦🇺";
            case "Germany": return "🇩🇪"; case "France": return "🇫🇷"; case "Italy": return "🇮🇹";
            case "Spain": return "🇪🇸"; case "Japan": return "🇯🇵"; case "South Korea": return "🇰🇷";
            case "China": return "🇨🇳"; case "Brazil": return "🇧🇷"; case "Russia": return "🇷🇺";
            case "Iran": return "🇮🇷"; case "Afghanistan": return "🇦🇫"; case "Myanmar": return "🇲🇲";
            case "Thailand": return "🇹🇭"; case "Vietnam": return "🇻🇳"; case "Netherlands": return "🇳🇱";
            case "Mexico": return "🇲🇽"; case "South Africa": return "🇿🇦"; case "Nigeria": return "🇳🇬";
            case "Kenya": return "🇰🇪"; case "Morocco": return "🇲🇦"; case "Algeria": return "🇩🇿";
            case "Jordan": return "🇯🇴"; case "Lebanon": return "🇱🇧"; case "Yemen": return "🇾🇪";
            case "Syria": return "🇸🇾"; case "Uzbekistan": return "🇺🇿"; case "Kazakhstan": return "🇰🇿";
            case "Singapore": return "🇸🇬"; case "Hong Kong": return "🇭🇰"; case "New Zealand": return "🇳🇿";
            default: return "🌍";
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences("SR_USER", MODE_PRIVATE);
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user != null) { firebaseUid = user.getUid(); if (user.getEmail() != null) userEmail = user.getEmail(); }
        if (userEmail.isEmpty()) userEmail = prefs.getString("USER_EMAIL", "");
        if (firebaseUid.isEmpty()) firebaseUid = prefs.getString("FIREBASE_UID", "");
        if (firebaseUid.isEmpty()) { Toast.makeText(this, "Login error, please login again", Toast.LENGTH_LONG).show(); finish(); return; }
        usersRef = FirebaseDatabase.getInstance().getReference("users");
        userRef = usersRef.child(firebaseUid);
        isEditMode = getIntent().getBooleanExtra("EDIT_MODE", false);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL); root.setPadding(40,40,40,40); root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{Color.parseColor("#1B1035"), Color.parseColor("#0A0518")}));
        titleView = new TextView(this);
        titleView.setText(isEditMode ? "✏️ Edit Profile" : "⚙️ Complete Your Profile (Permanent)");
        titleView.setTextColor(Color.parseColor("#FFD700")); titleView.setTextSize(18);
        titleView.setTypeface(null, android.graphics.Typeface.BOLD); titleView.setGravity(Gravity.CENTER);
        titleView.setPadding(0,0,0,20); root.addView(titleView);

        LinearLayout photoLayout = new LinearLayout(this); photoLayout.setOrientation(LinearLayout.VERTICAL);
        photoLayout.setGravity(Gravity.CENTER); photoLayout.setPadding(0,0,0,10);
        ivProfilePhoto = new ImageView(this);
        ivProfilePhoto.setImageResource(android.R.drawable.ic_menu_camera);
        ivProfilePhoto.setClipToOutline(true); ivProfilePhoto.setScaleType(ImageView.ScaleType.CENTER_CROP);
        ivProfilePhoto.setOutlineProvider(new ViewOutlineProvider() {
            @Override public void getOutline(View view, Outline outline) { outline.setOval(0, 0, view.getWidth(), view.getHeight()); }
        });
        LinearLayout.LayoutParams photoParams = new LinearLayout.LayoutParams(260,260);
        photoParams.setMargins(0,0,0,10); ivProfilePhoto.setLayoutParams(photoParams);
        ivProfilePhoto.setOnClickListener(v -> openGallery()); photoLayout.addView(ivProfilePhoto);
        TextView tvTapPhoto = new TextView(this); tvTapPhoto.setText("📷 Tap to Select Profile Photo");
        tvTapPhoto.setTextColor(Color.parseColor("#B0BEC5")); tvTapPhoto.setTextSize(13); tvTapPhoto.setGravity(Gravity.CENTER);
        tvTapPhoto.setOnClickListener(v -> openGallery()); photoLayout.addView(tvTapPhoto); root.addView(photoLayout);

        tvPermanentId = new TextView(this); tvPermanentId.setText("Permanent ID: Will be generated on Save (One Time)");
        tvPermanentId.setTextColor(Color.parseColor("#B0BEC5")); tvPermanentId.setTextSize(14);
        tvPermanentId.setPadding(0,10,0,20); tvPermanentId.setGravity(Gravity.CENTER); root.addView(tvPermanentId);

        LinearLayout.LayoutParams p1 = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 140);
        p1.setMargins(0,0,0,20);
        etProfileName = new EditText(this); etProfileName.setHint("Enter Your Name");
        etProfileName.setHintTextColor(Color.parseColor("#757575")); etProfileName.setTextColor(Color.WHITE);
        etProfileName.setPadding(30,30,30,30); etProfileName.setBackgroundColor(Color.parseColor("#2A1B4E"));
        etProfileName.setLayoutParams(p1); root.addView(etProfileName);

        LinearLayout.LayoutParams pGender = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 140);
        pGender.setMargins(0,0,0,20);
        tvSelectedGender = new TextView(this); tvSelectedGender.setText("Gender: Male (Click to Change)");
        tvSelectedGender.setTextColor(Color.WHITE); tvSelectedGender.setTextSize(15); tvSelectedGender.setPadding(30,30,30,30);
        tvSelectedGender.setBackgroundColor(Color.parseColor("#2A1B4E")); tvSelectedGender.setLayoutParams(pGender);
        tvSelectedGender.setOnClickListener(v -> showGenderPickerDialog()); root.addView(tvSelectedGender);

        LinearLayout.LayoutParams pCountry = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 140);
        pCountry.setMargins(0,0,0,20);
        tvSelectedCountry = new TextView(this); tvSelectedCountry.setText("Country: Bangladesh 🇧🇩 (Click to Change)");
        tvSelectedCountry.setTextColor(Color.WHITE); tvSelectedCountry.setTextSize(15); tvSelectedCountry.setPadding(30,30,30,30);
        tvSelectedCountry.setBackgroundColor(Color.parseColor("#2A1B4E")); tvSelectedCountry.setLayoutParams(pCountry);
        tvSelectedCountry.setOnClickListener(v -> showCountryPickerDialog()); root.addView(tvSelectedCountry);

        btnSaveProfile = new Button(this); btnSaveProfile.setText(isEditMode ? "Update Name & Photo" : "Save & Enter Home");
        btnSaveProfile.setTextColor(Color.WHITE); btnSaveProfile.setBackgroundColor(Color.parseColor("#FF4081"));
        LinearLayout.LayoutParams p2 = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 140);
        p2.setMargins(0,30,0,0); btnSaveProfile.setLayoutParams(p2);
        btnSaveProfile.setOnClickListener(v -> saveProfileToFirebase()); root.addView(btnSaveProfile);
        setContentView(root);
        checkIfAlreadyExists();
    }

    private void openGallery() {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        intent.setType("image/*"); pickImageLauncher.launch(intent);
    }

    private void loadPhoto(String url, String base64) {
        if (url != null && !url.isEmpty() && url.startsWith("http")) {
            try { Glide.with(this).load(url).circleCrop().into(ivProfilePhoto); return; } catch (Exception ignored) {}
        }
        if (base64 != null && !base64.isEmpty()) {
            try {
                byte[] bytes = Base64.decode(base64, Base64.DEFAULT);
                Bitmap bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
                if (bmp != null) Glide.with(this).load(bmp).circleCrop().into(ivProfilePhoto);
            } catch (Exception ignored) {}
        }
    }

    private String clean(Object v) { return v == null ? "" : String.valueOf(v).trim(); }

    private String getPermanentId(DataSnapshot s) {
        if (s != null && s.exists()) {
            String v = clean(s.child("permanentId").getValue()); if (!v.isEmpty()) return v;
            v = clean(s.child("my9DigitId").getValue()); if (!v.isEmpty()) return v;
            v = clean(s.child("my9Id").getValue()); if (!v.isEmpty()) return v;
        }
        return "";
    }

    private String getDisplayId(DataSnapshot s, String permanentId) {
        if (s != null && s.exists()) {
            String v = clean(s.child("displayId").getValue()); if (!v.isEmpty()) return v;
            v = clean(s.child("shortId").getValue()); if (!v.isEmpty()) return v;
            v = clean(s.child("uniqueId").getValue()); if (!v.isEmpty()) return v;
        }
        return permanentId;
    }

    private void checkIfAlreadyExists() {
        userRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override public void onDataChange(DataSnapshot s) {
                String permanentId = getPermanentId(s);
                if (s.exists() && !permanentId.isEmpty() && s.hasChild("gender") && s.hasChild("country")) {
                    // Profile complete mane ei page e asha manei Edit korte asche
                    // Age ekhane Home e pathiye dito, tai edit hoto na. Ekhon edit mode lock.
                    isEditMode = true; isLocked = true;
                    titleView.setText("✏️ Edit Profile");
                    btnSaveProfile.setText("Update Name & Photo");
                    String displayId = getDisplayId(s, permanentId);
                    String n = s.child("name").getValue(String.class);
                    String g = s.child("gender").getValue(String.class);
                    String c = s.child("country").getValue(String.class);
                    String photoUrl = s.child("photoUrl").getValue(String.class);
                    if (photoUrl == null || photoUrl.isEmpty()) photoUrl = s.child("photo").getValue(String.class);
                    String base64 = s.child("photoBase64").getValue(String.class);
                    if (photoUrl != null) { oldPhotoUrl = photoUrl; selectedPhotoUrl = photoUrl; }
                    if (n != null) etProfileName.setText(n);
                    if (g != null) selectedGender = g;
                    if (c != null) selectedCountry = c;
                    loadPhoto(photoUrl, base64);
                    tvPermanentId.setText("ID: " + displayId + " (Locked - Cannot Change)");
                    if (g != null) tvSelectedGender.setText("Gender: " + g + " (Locked)");
                    if (c != null) tvSelectedCountry.setText("Country: " + c + " " + getFlag(c) + " (Locked)");
                    return;
                }
                if (s.exists() && !permanentId.isEmpty()) {
                    String displayId = getDisplayId(s, permanentId);
                    tvPermanentId.setText("ID: " + displayId + " (Locked)");
                    String n = s.child("name").getValue(String.class);
                    if (n != null) etProfileName.setText(n);
                    String g = s.child("gender").getValue(String.class);
                    String c = s.child("country").getValue(String.class);
                    if (g != null && !g.isEmpty()) { selectedGender = g; tvSelectedGender.setText("Gender: " + g + " (Locked)"); }
                    if (c != null && !c.isEmpty()) { selectedCountry = c; tvSelectedCountry.setText("Country: " + c + " " + getFlag(c) + " (Locked)"); }
                    if (g != null && c != null) isLocked = true;
                }
            }
            @Override public void onCancelled(DatabaseError e) {}
        });
    }

    private void showGenderPickerDialog() {
        if (isLocked) { Toast.makeText(this, "Gender is Permanent - Cannot Change", Toast.LENGTH_SHORT).show(); return; }
        String[] genders = {"Male","Female"};
        new AlertDialog.Builder(this).setTitle("Select Gender (Permanent)")
            .setItems(genders, (d,w) -> { selectedGender = genders[w]; tvSelectedGender.setText("Gender: " + selectedGender); }).show();
    }

    private void showCountryPickerDialog() {
        if (isLocked) { Toast.makeText(this, "Country is Permanent - Cannot Change", Toast.LENGTH_SHORT).show(); return; }
        String[] display = new String[countriesList.length];
        for (int i=0;i<countriesList.length;i++) display[i] = countriesList[i] + " " + getFlag(countriesList[i]);
        new AlertDialog.Builder(this).setTitle("Select Your Country (Permanent)")
            .setItems(display, (d,w) -> { selectedCountry = countriesList[w]; tvSelectedCountry.setText("Country: " + selectedCountry + " " + getFlag(selectedCountry)); }).show();
    }

    // Premium ID: baje pattern bad, jemon 111111111, 123456789, 100000000
    private String generatePremiumId() {
        Random r = new Random();
        while (true) {
            String id = String.valueOf(100000000 + r.nextInt(900000000));
            if (id.matches("(.)\\1{8}")) continue;
            if (id.equals("123456789") || id.equals("987654321")) continue;
            if (id.contains("0000") || id.contains("1111") || id.contains("9999")) continue;
            return id;
        }
    }

    // ID age id_mapping e reserve hobe, tai ek ID duijon pabe na
    private void generateUniqueIdAndSave(String name) {
        String newId = generatePremiumId();
        DatabaseReference mapRef = FirebaseDatabase.getInstance().getReference("id_mapping").child(newId);
        mapRef.runTransaction(new Transaction.Handler() {
            @Override public Transaction.Result doTransaction(MutableData currentData) {
                Object existingUid = currentData.child("uid").getValue();
                if (existingUid != null && !String.valueOf(existingUid).equals(firebaseUid)) {
                    return Transaction.abort();
                }
                currentData.child("uid").setValue(firebaseUid);
                currentData.child("permanentId").setValue(newId);
                currentData.child("displayId").setValue(newId);
                currentData.child("shortId").setValue(newId);
                return Transaction.success(currentData);
            }
            @Override public void onComplete(DatabaseError error, boolean committed, DataSnapshot s) {
                if (error == null && committed) doTransactionSave(name, newId);
                else generateUniqueIdAndSave(name);
            }
        });
    }

    private void saveProfileToFirebase() {
        if (isSaving) return;
        String name = etProfileName.getText().toString().trim();
        if (name.isEmpty()) { Toast.makeText(this, "Please enter your name!", Toast.LENGTH_SHORT).show(); return; }
        isSaving = true; btnSaveProfile.setEnabled(false); btnSaveProfile.setText("Saving... Please Wait");
        if (pickedBitmap != null) uploadPhotoThenSave(name);
        else proceedToSave(name);
    }

    private void uploadPhotoThenSave(String name) {
        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            pickedBitmap.compress(Bitmap.CompressFormat.JPEG, 60, baos);
            StorageReference ref = FirebaseStorage.getInstance().getReference("profile_photos/" + firebaseUid + ".jpg");
            UploadTask task = ref.putBytes(baos.toByteArray());
            task.addOnSuccessListener(t -> ref.getDownloadUrl().addOnSuccessListener(uri -> {
                selectedPhotoUrl = uri.toString(); selectedPhotoBase64 = ""; proceedToSave(name);
            }).addOnFailureListener(e -> proceedToSave(name)));
            task.addOnFailureListener(e -> { selectedPhotoUrl = oldPhotoUrl; proceedToSave(name); });
        } catch (Exception e) { proceedToSave(name); }
    }

    private void proceedToSave(String name) {
        userRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override public void onDataChange(DataSnapshot s) {
                if (!getPermanentId(s).isEmpty()) doTransactionSave(name, null);
                else generateUniqueIdAndSave(name);
            }
            @Override public void onCancelled(DatabaseError e) { doTransactionSave(name, null); }
        });
    }

    private void doTransactionSave(String name, String preGeneratedId) {
        userRef.runTransaction(new Transaction.Handler() {
            @Override public Transaction.Result doTransaction(MutableData currentData) {
                if (currentData.getValue() == null) {
                    String newId = preGeneratedId != null ? preGeneratedId : generatePremiumId();
                    Map<String,Object> map = new HashMap<>();
                    map.put("uid", firebaseUid); map.put("originalId", firebaseUid); map.put("email", userEmail);
                    map.put("permanentId", newId); map.put("my9DigitId", newId); map.put("my9Id", newId);
                    map.put("shortId", newId); map.put("displayId", newId); map.put("uniqueId", newId);
                    map.put("name", name); map.put("gender", selectedGender); map.put("country", selectedCountry);
                    if (!selectedPhotoUrl.isEmpty()) { map.put("photoUrl", selectedPhotoUrl); map.put("photo", selectedPhotoUrl); }
                    if (!selectedPhotoBase64.isEmpty()) map.put("photoBase64", selectedPhotoBase64);
                    map.put("coins", 0L); map.put("totalReceivedCoins", 0L);
                    map.put("followCount","0"); map.put("fansCount","0"); map.put("visitorCount","0");
                    currentData.setValue(map);
                } else {
                    String permanentId = clean(currentData.child("permanentId").getValue());
                    if (permanentId.isEmpty()) permanentId = clean(currentData.child("my9DigitId").getValue());
                    if (permanentId.isEmpty()) permanentId = clean(currentData.child("my9Id").getValue());
                    if (permanentId.isEmpty()) permanentId = preGeneratedId != null ? preGeneratedId : generatePremiumId();
                    currentData.child("permanentId").setValue(permanentId);
                    currentData.child("my9DigitId").setValue(permanentId);
                    currentData.child("my9Id").setValue(permanentId);
                    currentData.child("originalId").setValue(firebaseUid);
                    currentData.child("uid").setValue(firebaseUid);
                    if (currentData.child("shortId").getValue() == null) currentData.child("shortId").setValue(permanentId);
                    if (currentData.child("displayId").getValue() == null) currentData.child("displayId").setValue(clean(currentData.child("shortId").getValue()));
                    if (currentData.child("uniqueId").getValue() == null) currentData.child("uniqueId").setValue(clean(currentData.child("shortId").getValue()));
                    // Gender/Country ekbar save hole ajibon lock, kokhono overwrite hobe na
                    if (currentData.child("gender").getValue() == null) currentData.child("gender").setValue(selectedGender);
                    if (currentData.child("country").getValue() == null) currentData.child("country").setValue(selectedCountry);
                    // Name/Photo jokhon tokhon change hobe
                    currentData.child("name").setValue(name);
                    if (!selectedPhotoUrl.isEmpty()) {
                        currentData.child("photoUrl").setValue(selectedPhotoUrl);
                        currentData.child("photo").setValue(selectedPhotoUrl);
                    }
                    if (!selectedPhotoBase64.isEmpty()) currentData.child("photoBase64").setValue(selectedPhotoBase64);
                    else if (!selectedPhotoUrl.isEmpty()) currentData.child("photoBase64").setValue(null);
                }
                return Transaction.success(currentData);
            }
            @Override public void onComplete(DatabaseError error, boolean committed, DataSnapshot s) {
                if (error != null || !committed) {
                    isSaving = false; btnSaveProfile.setEnabled(true);
                    btnSaveProfile.setText(isEditMode ? "Update Name & Photo" : "Save & Enter Home");
                    Toast.makeText(EditProfileActivity.this, "Failed, Try Again", Toast.LENGTH_LONG).show(); return;
                }
                String permanentId = clean(s.child("permanentId").getValue());
                if (permanentId.isEmpty()) permanentId = clean(s.child("my9DigitId").getValue());
                String displayId = clean(s.child("displayId").getValue());
                if (displayId.isEmpty()) displayId = clean(s.child("shortId").getValue());
                if (displayId.isEmpty()) displayId = permanentId;
                String finalGender = clean(s.child("gender").getValue());
                String finalCountry = clean(s.child("country").getValue());
                String finalPhoto = clean(s.child("photoUrl").getValue());
                if (finalPhoto.isEmpty()) finalPhoto = clean(s.child("photoBase64").getValue());
                if (finalPhoto.isEmpty()) finalPhoto = selectedPhotoUrl;
                if (finalPhoto.isEmpty()) finalPhoto = selectedPhotoBase64;

                prefs.edit()
                    .putString("FIREBASE_UID", firebaseUid)
                    .putString("MY_9_DIGIT_ID", permanentId).putString("PERMANENT_ID", permanentId)
                    .putString("ORIGINAL_ID", firebaseUid)
                    .putString("SHORT_ID", displayId).putString("DISPLAY_ID", displayId).putString("UNIQUE_ID", displayId)
                    .putString("MY_ID", permanentId)
                    .putString("USER_NAME", name)
                    .putString("USER_GENDER", finalGender.isEmpty() ? selectedGender : finalGender)
                    .putString("USER_COUNTRY", finalCountry.isEmpty() ? selectedCountry : finalCountry)
                    .putString("USER_EMAIL", userEmail)
                    .putString("USER_PHOTO", finalPhoto).putString("PROFILE_PHOTO", finalPhoto)
                    .putBoolean("IS_PROFILE_SETUP_DONE", true).apply();

                if (!permanentId.isEmpty()) {
                    DatabaseReference mapRef = FirebaseDatabase.getInstance().getReference("id_mapping");
                    Map<String,Object> data = new HashMap<>();
                    data.put("uid", firebaseUid); data.put("permanentId", permanentId);
                    data.put("displayId", displayId); data.put("shortId", displayId);
                    mapRef.child(permanentId).updateChildren(data);
                    if (!displayId.isEmpty() && !displayId.equals(permanentId)) mapRef.child(displayId).updateChildren(data);
                }

                Intent broadcast = new Intent("com.sr.voicechat.PROFILE_UPDATED");
                broadcast.putExtra("NEW_PHOTO", finalPhoto); broadcast.putExtra("NEW_NAME", name);
                sendBroadcast(broadcast);

                if (isEditMode) {
                    Toast.makeText(EditProfileActivity.this, "Profile Updated!", Toast.LENGTH_LONG).show();
                    Intent back = new Intent(); back.putExtra("NEW_PHOTO", finalPhoto); back.putExtra("NEW_NAME", name);
                    setResult(RESULT_OK, back); finish();
                } else {
                    Toast.makeText(EditProfileActivity.this, "Profile Saved! Your ID: " + displayId, Toast.LENGTH_LONG).show();
                    Intent intent = new Intent(EditProfileActivity.this, HomeActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent); finish();
                }
            }
        });
    }

    @Override public void onBackPressed() {
        if (isEditMode) super.onBackPressed();
        else Toast.makeText(this, "Please complete your profile setup first!", Toast.LENGTH_SHORT).show();
    }
}
