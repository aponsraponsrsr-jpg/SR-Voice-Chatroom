package com.sr.voicechat;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class ChatRoomActivity extends AppCompatActivity {

    private Button btnMic, btnGame, btnGift;
    private TextView txtSeatShow;
    private boolean isMicOn = false;

    private String roomId = "";
    private int mySeatNo = -1;
    private String myUid = "";
    private String myName = "Guest";

    private String selectedReceiverUid = "";
    private int selectedReceiverSeatNo = -1;
    private String selectedReceiverName = "";

    private SharedPreferences prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat_room);

        prefs = getSharedPreferences("SR_USER", MODE_PRIVATE);

        btnMic = findViewById(R.id.btnMic);
        btnGame = findViewById(R.id.btnGame);
        btnGift = findViewById(R.id.btnGift);
        txtSeatShow = findViewById(R.id.txtSeatShow);

        if (getIntent() != null) {
            String extraRoomId = getIntent().getStringExtra("roomId");
            if (TextUtils.isEmpty(extraRoomId)) {
                extraRoomId = getIntent().getStringExtra("ROOM_ID");
            }
            if (!TextUtils.isEmpty(extraRoomId)) {
                roomId = extraRoomId.trim();
            }

            mySeatNo = getIntent().getIntExtra("seatNo", -1);

            String extraReceiverUid = getIntent().getStringExtra("receiverUid");
            if (!TextUtils.isEmpty(extraReceiverUid)) {
                selectedReceiverUid = extraReceiverUid.trim();
            }
            selectedReceiverSeatNo = getIntent().getIntExtra("receiverSeatNo", -1);

            String extraReceiverName = getIntent().getStringExtra("receiverName");
            if (!TextUtils.isEmpty(extraReceiverName)) {
                selectedReceiverName = extraReceiverName.trim();
            }
        }

        resolveCurrentUser();

        if (TextUtils.isEmpty(selectedReceiverUid)) {
            selectedReceiverUid = myUid;
            selectedReceiverSeatNo = mySeatNo;
            selectedReceiverName = myName;
        } else if (TextUtils.isEmpty(selectedReceiverName)) {
            selectedReceiverName = "User";
        }

        if (!TextUtils.isEmpty(roomId) && mySeatNo >= 0 && !TextUtils.isEmpty(myUid)) {
            SeatGiftManager.onUserSitOnSeat(roomId, mySeatNo, myUid, myName);
            SeatGiftManager.listenSeatShow(roomId, mySeatNo, (showCoins, isOccupied, banner) -> {
                if (txtSeatShow != null) {
                    if (!isOccupied || showCoins <= 0) {
                        txtSeatShow.setText("");
                    } else {
                        txtSeatShow.setText(String.valueOf(showCoins));
                    }
                }
            });
        }

        if (btnMic != null) {
            btnMic.setText(isMicOn ? "🎤 Mic ON" : "🎤 Mic OFF");
            btnMic.setOnClickListener(v -> {
                if (mySeatNo < 0) {
                    Toast.makeText(this, "Age seat e bosun", Toast.LENGTH_SHORT).show();
                    return;
                }
                isMicOn = !isMicOn;
                btnMic.setText(isMicOn ? "🎤 Mic ON" : "🎤 Mic OFF");
                Toast.makeText(this, isMicOn ? "Mic ON" : "Mic OFF", Toast.LENGTH_SHORT).show();
            });
        }

        if (btnGame != null) {
            btnGame.setOnClickListener(v -> {
                Intent gameIntent = new Intent(ChatRoomActivity.this, FruitPartyActivity.class);
                gameIntent.putExtra("roomId", roomId);
                gameIntent.putExtra("myUid", myUid);
                gameIntent.putExtra("myName", myName);
                startActivity(gameIntent);
            });
        }

        if (btnGift != null) {
            btnGift.setOnClickListener(v -> {
                resolveCurrentUser();
                if (TextUtils.isEmpty(myUid)) {
                    Toast.makeText(this, "Login koro age", Toast.LENGTH_SHORT).show();
                    return;
                }
                String targetUid = TextUtils.isEmpty(selectedReceiverUid) ? myUid : selectedReceiverUid;
                int targetSeat = selectedReceiverSeatNo >= 0 ? selectedReceiverSeatNo : mySeatNo;
                String targetName = TextUtils.isEmpty(selectedReceiverName) ? myName : selectedReceiverName;

                GiftBoxDialog.show(this, (giftName, giftAmount, giftEmoji) ->
                    sendGiftToUser(targetUid, targetSeat, targetName, giftAmount, giftName)
                );
            });
        }
    }

    private void resolveCurrentUser() {
        try {
            FirebaseUser fu = FirebaseAuth.getInstance().getCurrentUser();
            if (fu != null && !TextUtils.isEmpty(fu.getUid())) {
                myUid = fu.getUid().trim();
                if (!TextUtils.isEmpty(fu.getDisplayName())) {
                    myName = fu.getDisplayName().trim();
                }
            }
        } catch (Exception ignored) {}

        if (prefs != null) {
            String prefProfileId = prefs.getString("PROFILE_ID", "");
            if (TextUtils.isEmpty(myUid) && !TextUtils.isEmpty(prefProfileId)) {
                myUid = prefProfileId.trim();
            }
            String prefName = prefs.getString("USER_NAME", "");
            if (!TextUtils.isEmpty(prefName) && ("Guest".equals(myName) || TextUtils.isEmpty(myName))) {
                myName = prefName.trim();
            }
        }

        if (TextUtils.isEmpty(myName)) {
            myName = "Guest";
        }
    }

    public void updateSelectedReceiver(String receiverUid, int receiverSeatNo, String receiverName) {
        if (!TextUtils.isEmpty(receiverUid)) {
            selectedReceiverUid = receiverUid.trim();
        }
        selectedReceiverSeatNo = receiverSeatNo;
        selectedReceiverName = TextUtils.isEmpty(receiverName) ? "User" : receiverName.trim();
    }

    public void sendGiftToUser(String receiverUid, int receiverSeatNo, String receiverName, long giftAmount, String giftName) {
        resolveCurrentUser();
        if (TextUtils.isEmpty(myUid)) {
            Toast.makeText(this, "Login koro age", Toast.LENGTH_SHORT).show();
            return;
        }
        if (TextUtils.isEmpty(receiverUid)) {
            Toast.makeText(this, "Receiver select koro age", Toast.LENGTH_SHORT).show();
            return;
        }
        if (TextUtils.isEmpty(roomId)) {
            Toast.makeText(this, "Room e dhuko age", Toast.LENGTH_SHORT).show();
            return;
        }
        if (giftAmount <= 0) {
            Toast.makeText(this, "Valid gift amount select koro", Toast.LENGTH_SHORT).show();
            return;
        }

        final String safeReceiverName = TextUtils.isEmpty(receiverName) ? "User" : receiverName.trim();
        final String safeGiftName = TextUtils.isEmpty(giftName) ? "Gift" : giftName.trim();

        GiftManager.sendGift(myUid, receiverUid, giftAmount, new GiftManager.GiftCallback() {
            @Override
            public void onSuccess(long sentAmount, long exchangeAdded, long newTargetTotal) {
                if (receiverSeatNo >= 0) {
                    SeatGiftManager.onGiftReceivedShowOnly(
                        roomId, receiverSeatNo, myName, safeReceiverName, sentAmount, safeGiftName
                    );
                }
                Toast.makeText(
                    ChatRoomActivity.this,
                    "Gift Sent: " + sentAmount + " Coins (" + safeGiftName + ")",
                    Toast.LENGTH_SHORT
                ).show();
            }

            @Override
            public void onFailed(String msg) {
                Toast.makeText(
                    ChatRoomActivity.this,
                    TextUtils.isEmpty(msg) ? "Gift send failed" : msg,
                    Toast.LENGTH_SHORT
                ).show();
            }
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        try {
            if (!TextUtils.isEmpty(roomId) && mySeatNo >= 0) {
                SeatGiftManager.onUserLeaveSeat(roomId, mySeatNo);
            }
        } catch (Exception ignored) {
            // Activity closing
        }
    }
}
