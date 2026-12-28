package com.sr.voicechat;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GoogleAuthProvider;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import java.util.HashMap;
import java.util.Map;

public class LoginActivity extends AppCompatActivity {
    private static final int RC_SIGN_IN = 9001;
    private GoogleSignInClient mGoogleSignInClient;
    private FirebaseAuth mAuth;
    private SharedPreferences prefs;
    private boolean isNavigating = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);
        prefs = getSharedPreferences("SR_USER", MODE_PRIVATE);
        mAuth = FirebaseAuth.getInstance();
        GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(getString(R.string.default_web_client_id))
                .requestEmail().build();
        mGoogleSignInClient = GoogleSignIn.getClient(this, gso);
        Button btnGoogle = findViewById(R.id.btnGoogleLogin);
        if (btnGoogle != null) {
            btnGoogle.setOnClickListener(v -> { if (isNavigating) return; signIn(); });
        }
        FirebaseUser user = mAuth.getCurrentUser();
        if (user != null) checkUserInFirebase(user.getUid(), user.getEmail());
    }

    private void signIn() {
        try {
            Intent signInIntent = mGoogleSignInClient.getSignInIntent();
            startActivityForResult(signInIntent, RC_SIGN_IN);
        } catch (Exception e) {
            Toast.makeText(this, "Google Play Service Problem: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == RC_SIGN_IN) {
            if (resultCode != RESULT_OK) { isNavigating = false; Toast.makeText(this, "You Cancelled Google Login", Toast.LENGTH_SHORT).show(); return; }
            Task<GoogleSignInAccount> task = GoogleSignIn.getSignedInAccountFromIntent(data);
            try {
                GoogleSignInAccount account = task.getResult(ApiException.class);
                if (account != null) firebaseAuthWithGoogle(account.getIdToken());
            } catch (ApiException e) { isNavigating = false; Toast.makeText(this, "Google Sign-In Failed: " + e.getStatusCode(), Toast.LENGTH_SHORT).show(); }
        }
    }

    private void firebaseAuthWithGoogle(String idToken) {
        if (idToken == null) { Toast.makeText(this, "ID Token Null - Check google-services.json", Toast.LENGTH_LONG).show(); return; }
        AuthCredential credential = GoogleAuthProvider.getCredential(idToken, null);
        mAuth.signInWithCredential(credential).addOnCompleteListener(this, task -> {
            if (task.isSuccessful()) {
                FirebaseUser user = mAuth.getCurrentUser();
                if (user != null) checkUserInFirebase(user.getUid(), user.getEmail());
            } else {
                isNavigating = false;
                String msg = task.getException() != null ? task.getException().getMessage() : "Unknown";
                Toast.makeText(this, "Firebase Auth Failed: " + msg, Toast.LENGTH_LONG).show();
            }
        });
    }

    // ============ PERMANENT ID SYSTEM ============
    // UID = server er asol chabi, kokhono bodlabe na
    // Permanent ID = prothom din paoa 9/10 digit ID, ajibon same
    // Display/Short ID = shudhu show korar jonno, VIP hole choto hote pare
    // id_mapping/{jekono ID} -> uid + permanentId
    // Tai Admin short ID diye coin dileo asol UID tei jabe

    private String clean(Object v) {
        if (v == null) return "";
        String s = String.valueOf(v).trim();
        return s.equals("null") ? "" : s;
    }

    private String getPermanentId(DataSnapshot s) {
        if (s != null && s.exists()) {
            String v = clean(s.child("permanentId").getValue());
            if (!v.isEmpty()) return v;
            v = clean(s.child("my9DigitId").getValue());
            if (!v.isEmpty()) return v;
            v = clean(s.child("my9Id").getValue());
            if (!v.isEmpty()) return v;
        }
        return "";
    }

    private String getDisplayId(DataSnapshot s, String permanentId) {
        if (s != null && s.exists()) {
            String v = clean(s.child("displayId").getValue());
            if (!v.isEmpty()) return v;
            v = clean(s.child("shortId").getValue());
            if (!v.isEmpty()) return v;
            v = clean(s.child("uniqueId").getValue());
            if (!v.isEmpty()) return v;
        }
        // Server e na thakle local theke nibo na, karon onno account er ID lege jete pare
        return permanentId;
    }

    private String getPhoto(DataSnapshot s) {
        if (s != null && s.exists()) {
            String v = clean(s.child("photoUrl").getValue());
            if (!v.isEmpty()) return v;
            v = clean(s.child("photo").getValue());
            if (!v.isEmpty()) return v;
            v = clean(s.child("photoBase64").getValue());
            if (!v.isEmpty()) return v;
        }
        return "";
    }

    private void saveLocalIds(String firebaseUid, String permanentId, String displayId) {
        prefs.edit()
            .putString("FIREBASE_UID", firebaseUid)
            .putString("ORIGINAL_ID", firebaseUid)
            .putString("MY_9_DIGIT_ID", permanentId)
            .putString("PERMANENT_ID", permanentId)
            .putString("MY_ID", permanentId)
            .putString("SHORT_ID", displayId)
            .putString("DISPLAY_ID", displayId)
            .putString("UNIQUE_ID", displayId)
            .apply();
    }

    private void ensureIdMapping(String firebaseUid, String permanentId, String displayId) {
        if (firebaseUid == null || firebaseUid.isEmpty() || permanentId == null || permanentId.isEmpty()) return;
        DatabaseReference mapRef = FirebaseDatabase.getInstance().getReference("id_mapping");
        Map<String, Object> data = new HashMap<>();
        data.put("uid", firebaseUid);
        data.put("permanentId", permanentId);
        data.put("displayId", displayId);
        data.put("shortId", displayId);
        // Permanent ID diye khujleo pabe
        mapRef.child(permanentId).updateChildren(data);
        // Short/Display ID diye khujleo eki UID pabe
        if (displayId != null && !displayId.isEmpty() && !displayId.equals(permanentId)) {
            mapRef.child(displayId).updateChildren(data);
        }
    }

    private void fixUserFields(DatabaseReference ref, String firebaseUid, String permanentId, String displayId, String email) {
        if (permanentId == null || permanentId.isEmpty()) return;
        Map<String, Object> fix = new HashMap<>();
        fix.put("uid", firebaseUid);
        fix.put("originalId", firebaseUid);
        fix.put("permanentId", permanentId);
        fix.put("my9DigitId", permanentId);
        fix.put("my9Id", permanentId);
        fix.put("shortId", displayId);
        fix.put("displayId", displayId);
        fix.put("uniqueId", displayId);
        if (email != null && !email.isEmpty()) fix.put("email", email);
        // Coin / Wallet / VIP / Target e ekhane hat deoa hobe na
        ref.updateChildren(fix);
    }

    private void checkUserInFirebase(String firebaseUid, String email) {
        if (isNavigating) return;
        DatabaseReference ref = FirebaseDatabase.getInstance().getReference("users").child(firebaseUid);
        ref.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override public void onDataChange(DataSnapshot s) {
                String permanentId = getPermanentId(s);
                String displayId = getDisplayId(s, permanentId);

                // CASE 1 - Purano User: Profile complete
                if (s.exists() && !permanentId.isEmpty() && s.hasChild("gender") && s.hasChild("country")) {
                    String name = s.child("name").getValue(String.class);
                    String gender = s.child("gender").getValue(String.class);
                    String country = s.child("country").getValue(String.class);
                    String photo = getPhoto(s);

                    saveLocalIds(firebaseUid, permanentId, displayId);
                    prefs.edit()
                        .putString("USER_NAME", name != null ? name : "")
                        .putString("USER_GENDER", gender != null ? gender : "")
                        .putString("USER_COUNTRY", country != null ? country : "")
                        .putString("USER_EMAIL", email != null ? email : "")
                        .putString("USER_PHOTO", photo)
                        .putString("PROFILE_PHOTO", photo)
                        .putBoolean("IS_PROFILE_SETUP_DONE", true).apply();

                    fixUserFields(ref, firebaseUid, permanentId, displayId, email);
                    ensureIdMapping(firebaseUid, permanentId, displayId);
                    goHome();
                    return;
                }

                // CASE 2 - Half Profile: ID ache, Gender/Country nai
                if (s.exists() && !permanentId.isEmpty()) {
                    String name = s.child("name").getValue(String.class);
                    String photo = getPhoto(s);
                    saveLocalIds(firebaseUid, permanentId, displayId);
                    prefs.edit()
                        .putString("USER_NAME", name != null ? name : "")
                        .putString("USER_EMAIL", email != null ? email : "")
                        .putString("USER_PHOTO", photo)
                        .putBoolean("IS_PROFILE_SETUP_DONE", false).apply();

                    fixUserFields(ref, firebaseUid, permanentId, displayId, email);
                    ensureIdMapping(firebaseUid, permanentId, displayId);
                    goToEdit(firebaseUid, email);
                    return;
                }

                // CASE 3 - Ekdom Notun User
                // Premium Permanent ID EditProfile e ekbar banabe, UID er sathe lock hobe
                goToEdit(firebaseUid, email);
            }
            @Override public void onCancelled(DatabaseError e) { isNavigating = false; Toast.makeText(LoginActivity.this, "Database Error, Try Again", Toast.LENGTH_SHORT).show(); }
        });
    }

    private void goToEdit(String firebaseUid, String email) {
        if (isNavigating) return; isNavigating = true;
        SharedPreferences.Editor e = prefs.edit();
        e.putString("FIREBASE_UID", firebaseUid);
        e.putString("ORIGINAL_ID", firebaseUid);
        e.putString("USER_EMAIL", email != null ? email : "");
        e.putBoolean("IS_PROFILE_SETUP_DONE", false);
        e.apply();
        Intent i = new Intent(LoginActivity.this, EditProfileActivity.class);
        i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(i); finish();
    }

    private void goHome() {
        if (isNavigating) return; isNavigating = true;
        Intent i = new Intent(LoginActivity.this, HomeActivity.class);
        i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(i); finish();
    }
}
