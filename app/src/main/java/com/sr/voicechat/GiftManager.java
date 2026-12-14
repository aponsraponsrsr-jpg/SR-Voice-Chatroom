package com.sr.voicechat;

import androidx.annotation.NonNull;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.MutableData;
import com.google.firebase.database.Transaction;
import com.google.firebase.database.ValueEventListener;
import java.util.Calendar;
import java.util.HashMap;
import java.util.Map;

// GIFT MANAGER - Company Controlled - No User Can Fake Dollar / Coins
public class GiftManager {

    public interface GiftCallback {
        void onSuccess(long sentAmount, long exchangeAdded, long newTargetTotal);
        void onFailed(String msg);
    }

    public interface KeyCallback {
        void onResolved(String userKey);
    }

    // NEW PREMIUM GIFT AMOUNTS ONLY - 4 GIFTS
    // Rose 1000, Angel 5000, Rocket 10000, Porsche Car 20000
    public static final long[] GIFT_AMOUNTS = {1000, 5000, 10000, 20000};

    public static String getMonthKey() {
        Calendar c = Calendar.getInstance();
        int m = c.get(Calendar.MONTH) + 1;
        return c.get(Calendar.YEAR) + "-" + (m < 10 ? "0" + m : "" + m);
    }

    public static String getBeforeMonthKey() {
        Calendar c = Calendar.getInstance();
        c.add(Calendar.MONTH, -1);
        int m = c.get(Calendar.MONTH) + 1;
        return c.get(Calendar.YEAR) + "-" + (m < 10 ? "0" + m : "" + m);
    }

    public static String getSvgaUrlForAmount(long amount) {
        if (amount == 1000) return "https://raw.githubusercontent.com/Arifur-Rahaman-Arif/SR-Voice-Chatroom/main/rose.svga";
        if (amount == 5000) return "https://raw.githubusercontent.com/Arifur-Rahaman-Arif/SR-Voice-Chatroom/main/angel-1.svga";
        if (amount == 10000) return "https://raw.githubusercontent.com/Arifur-Rahaman-Arif/SR-Voice-Chatroom/main/Rocket.svga";
        if (amount == 20000) return "https://raw.githubusercontent.com/Arifur-Rahaman-Arif/SR-Voice-Chatroom/main/posche.svga";
        return "";
    }

    public static String getGiftNameForAmount(long amount) {
        if (amount == 1000) return "Rose";
        if (amount == 5000) return "Angel";
        if (amount == 10000) return "Rocket";
        if (amount == 20000) return "Porsche Car";
        return "Gift";
    }

    private static final long[] TARGETS = {
        288000, 588000, 1190000, 1780000, 3280000, 5780000, 7880000, 9980000,
        13850000, 18850000, 26500000, 34500000, 43500000, 56500000, 76500000,
        88500000, 115500000, 155000000, 210000000, 288000000, 350000000, 460000000
    };
    private static final double[] HOST_SALARY = {1, 2, 4.5, 7, 14, 24, 32, 40, 56, 76, 104, 132, 168, 220, 292, 348, 440, 584, 752, 1024, 1240, 1600};
    private static final double[] AGENCY_SALARY = {0.5, 1, 1.5, 2, 3, 6, 8, 10, 14, 19, 26, 33, 42, 55, 73, 87, 110, 146, 188, 256, 310, 400};

    public static void resolveUserKey(String uidOrProfileId, KeyCallback cb) {
        if (uidOrProfileId == null || uidOrProfileId.trim().isEmpty()) {
            if (cb != null) cb.onResolved("");
            return;
        }
        String raw = uidOrProfileId.trim();
        DatabaseReference usersRef = FirebaseDatabase.getInstance().getReference("users");
        usersRef.child(raw).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    if (cb != null) cb.onResolved(raw);
                    return;
                }
                queryUserField(usersRef, raw, "profileId", cb);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                if (cb != null) cb.onResolved(raw);
            }
        });
    }

    private static void queryUserField(DatabaseReference usersRef, String val, String field, KeyCallback cb) {
        usersRef.orderByChild(field).equalTo(val).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    for (DataSnapshot child : snapshot.getChildren()) {
                        if (child.getKey() != null) {
                            if (cb != null) cb.onResolved(child.getKey());
                            return;
                        }
                    }
                }
                if ("profileId".equals(field)) {
                    queryUserField(usersRef, val, "displayId", cb);
                } else if ("displayId".equals(field)) {
                    queryUserField(usersRef, val, "my9DigitId", cb);
                } else {
                    if (cb != null) cb.onResolved(val);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                if (cb != null) cb.onResolved(val);
            }
        });
    }

    public static void sendGift(String senderUid, String receiverUid, long giftAmount, GiftCallback cb) {
        if (senderUid == null || senderUid.trim().isEmpty() || receiverUid == null || receiverUid.trim().isEmpty()) {
            if (cb != null) cb.onFailed("Invalid User");
            return;
        }
        if (giftAmount <= 0) {
            if (cb != null) cb.onFailed("Invalid Amount");
            return;
        }
        boolean allowed = false;
        for (long a : GIFT_AMOUNTS) {
            if (a == giftAmount) {
                allowed = true;
                break;
            }
        }
        if (!allowed) {
            if (cb != null) cb.onFailed("This gift is removed");
            return;
        }

        final String rawSender = senderUid.trim();
        final String rawReceiver = receiverUid.trim();

        resolveUserKey(rawSender, senderKey -> {
            if (senderKey == null || senderKey.isEmpty()) {
                if (cb != null) cb.onFailed("Sender wallet not found");
                return;
            }
            resolveUserKey(rawReceiver, receiverKey -> {
                if (receiverKey == null || receiverKey.isEmpty()) {
                    if (cb != null) cb.onFailed("Receiver wallet not found");
                    return;
                }
                deductSenderCoins(senderKey, receiverKey, giftAmount, cb);
            });
        });
    }

    private static void deductSenderCoins(String senderKey, String receiverKey, long giftAmount, GiftCallback cb) {
        DatabaseReference senderRef = FirebaseDatabase.getInstance().getReference("users").child(senderKey);
        senderRef.child("coins").runTransaction(new Transaction.Handler() {
            @NonNull
            @Override
            public Transaction.Result doTransaction(@NonNull MutableData current) {
                long coins = toLong(current.getValue());
                if (coins < giftAmount) {
                    return Transaction.abort();
                }
                current.setValue(coins - giftAmount);
                return Transaction.success(current);
            }

            @Override
            public void onComplete(DatabaseError err, boolean committed, DataSnapshot snap) {
                if (err != null || !committed) {
                    if (cb != null) cb.onFailed("Not enough Coins in Wallet");
                    return;
                }
                applyToReceiverAtomic(senderKey, receiverKey, giftAmount, cb);
            }
        });
    }

    private static void applyToReceiverAtomic(String senderKey, String receiverKey, long giftAmount, GiftCallback cb) {
        final String monthKey = getMonthKey();
        final long exchange = (long) (giftAmount * 0.30);
        final long[] finalMonthlyTotal = {0L};

        DatabaseReference receiverRef = FirebaseDatabase.getInstance().getReference("users").child(receiverKey);
        receiverRef.runTransaction(new Transaction.Handler() {
            @NonNull
            @Override
            public Transaction.Result doTransaction(@NonNull MutableData current) {
                long wallet = toLong(current.child("coins").getValue());
                current.child("coins").setValue(wallet + exchange);

                long prevMonthCoins = toLong(current.child("monthly").child(monthKey).child("receivedCoins").getValue());
                long monthlyTotal = prevMonthCoins + giftAmount;
                current.child("monthly").child(monthKey).child("receivedCoins").setValue(monthlyTotal);
                finalMonthlyTotal[0] = monthlyTotal;

                long oldTotal = toLong(current.child("totalReceivedCoins").getValue());
                current.child("totalReceivedCoins").setValue(oldTotal + giftAmount);

                int level = 0;
                double hostSalary = 0.0;
                double agencySalary = 0.0;
                for (int i = 0; i < TARGETS.length; i++) {
                    if (monthlyTotal >= TARGETS[i]) {
                        level = i + 1;
                        hostSalary = HOST_SALARY[i];
                        agencySalary = AGENCY_SALARY[i];
                    }
                }

                current.child("currentLevel").setValue(level);
                current.child("hostSalaryUSD").setValue(hostSalary);
                current.child("agencyCommissionUSD").setValue(agencySalary);
                current.child("totalSalaryUSD").setValue(hostSalary + agencySalary);

                current.child("monthly").child(monthKey).child("hostSalaryUSD").setValue(hostSalary);
                current.child("monthly").child(monthKey).child("agencyCommissionUSD").setValue(agencySalary);
                current.child("monthly").child(monthKey).child("level").setValue(level);

                return Transaction.success(current);
            }

            @Override
            public void onComplete(DatabaseError err, boolean committed, DataSnapshot snap) {
                if (err != null || !committed) {
                    if (cb != null) cb.onFailed("Receiver update failed");
                    return;
                }
                long totalAfter = finalMonthlyTotal[0];
                if (snap != null && snap.exists()) {
                    long fromSnap = toLong(snap.child("monthly").child(monthKey).child("receivedCoins").getValue());
                    if (fromSnap > 0) totalAfter = fromSnap;
                }
                saveGiftHistory(senderKey, receiverKey, giftAmount, exchange, monthKey, totalAfter);
                if (cb != null) cb.onSuccess(giftAmount, exchange, totalAfter);
            }
        });
    }

    private static void saveGiftHistory(String senderUid, String receiverUid, long amount, long exchange, String monthKey, long monthlyTotal) {
        try {
            DatabaseReference hist = FirebaseDatabase.getInstance().getReference("giftHistory").push();
            Map<String, Object> m = new HashMap<>();
            m.put("senderUid", senderUid);
            m.put("receiverUid", receiverUid);
            m.put("giftName", getGiftNameForAmount(amount));
            m.put("giftAmount", amount);
            m.put("exchange30", exchange);
            m.put("isSelfGift", senderUid.equals(receiverUid));
            m.put("monthKey", monthKey);
            m.put("monthlyTotalAfterGift", monthlyTotal);
            m.put("timestamp", System.currentTimeMillis());
            hist.setValue(m);
        } catch (Exception ignored) {}
    }

    private static long toLong(Object o) {
        if (o == null) return 0L;
        try {
            if (o instanceof Long) return (Long) o;
            if (o instanceof Integer) return ((Integer) o).longValue();
            if (o instanceof Double) return ((Double) o).longValue();
            if (o instanceof Float) return ((Float) o).longValue();
            String cleaned = String.valueOf(o).replace(",", "").trim();
            if (cleaned.isEmpty()) return 0L;
            return Long.parseLong(cleaned);
        } catch (Exception e) {
            return 0L;
        }
    }
}
