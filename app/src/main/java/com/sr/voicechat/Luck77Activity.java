package com.sr.voicechat;
import android.animation.ValueAnimator;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.os.Handler;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

public class Luck77Activity extends AppCompatActivity {
private String roomId="",roomOwnerId="",myId="",myName="",myPhoto="";
private SharedPreferences prefs;
private long myBalance=100000;
private TextView tvBalance,tvTimer,tvRound,tvWin;
private WheelView wheel;
private LinearLayout historyRow;
private TextView tvBetMelon,tvBetSeven,tvBetPlum;
private long betMelon=0,betSeven=0,betPlum=0;
private long selectedChip=100;
private String lastBetType="";
private long lastBetMelon=0,lastBetSeven=0,lastBetPlum=0;
private boolean bettingOpen=true;
private int roundNo=1;
private List<String> history=new ArrayList<>();
private Random rnd=new Random();
private Handler handler=new Handler();

// 8 ঘর - 2 নম্বর ছবির মতো
private String[] items={"MELON","PLUM","SEVEN","MELON","PLUM","MELON","PLUM","MELON"};
private String[] itemEmoji={"🍉","🍇","7️⃣7️⃣","🍉","🍇","🍉","🍇","🍉"};
private int[] itemMult={2,2,8,2,2,2,2,2};
private String[] itemLabel={"WATERMELON","PLUM","77","WATERMELON","PLUM","WATERMELON","PLUM","WATERMELON"};

@Override protected void onCreate(Bundle s){
super.onCreate(s);
prefs=getSharedPreferences("SR_USER",MODE_PRIVATE);
myId=prefs.getString("PROFILE_ID",""); if(myId.isEmpty()) myId=prefs.getString("MY_9DIGIT_ID","");
myName=prefs.getString("USER_NAME","User");
myPhoto=prefs.getString("USER_PHOTO","");
roomId=getIntent().getStringExtra("ROOM_ID"); if(roomId==null) roomId="";
roomOwnerId=getIntent().getStringExtra("ROOM_OWNER_ID"); if(roomOwnerId==null) roomOwnerId=roomId;
String n=getIntent().getStringExtra("user_name"); if(n!=null&&!n.isEmpty()) myName=n;
String id=getIntent().getStringExtra("user_id"); if(id!=null&&!id.isEmpty()) myId=id;
loadBalance();
buildUI();
startRound();
}

private void loadBalance(){
try{ myBalance=prefs.getLong("MY_COINS",100000); }catch(Exception e){ myBalance=100000; }
if(myId!=null&&!myId.isEmpty()){
try{
FirebaseDatabase.getInstance().getReference("users").child(myId).child("coins").addListenerForSingleValueEvent(new ValueEventListener(){
@Override public void onDataChange(DataSnapshot snap){ try{ if(snap.exists()&&snap.getValue()!=null){ myBalance=Long.parseLong(String.valueOf(snap.getValue())); updateBalanceUI(); } }catch(Exception e){} }
@Override public void onCancelled(DatabaseError e){}
});
}catch(Exception e){}
}
}
private void saveBalance(){
try{ prefs.edit().putLong("MY_COINS",myBalance).apply(); }catch(Exception e){}
if(myId!=null&&!myId.isEmpty()){
try{ FirebaseDatabase.getInstance().getReference("users").child(myId).child("coins").setValue(myBalance); }catch(Exception e){}
}
updateBalanceUI();
}
private void updateBalanceUI(){ if(tvBalance!=null) tvBalance.setText("🪙 "+format(myBalance)); }
private String format(long v){ if(v>=1000000) return String.format("%.1fM",v/1000000.0); if(v>=1000) return String.format("%.1fK",v/1000.0); return String.valueOf(v); }

private void buildUI(){
ScrollView sv=new ScrollView(this); sv.setBackgroundColor(0xFF0B0B2E);
LinearLayout root=new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setPadding(16,16,16,16);
sv.addView(root); setContentView(sv);

// ===== TOP BAR =====
LinearLayout top=new LinearLayout(this); top.setOrientation(LinearLayout.HORIZONTAL); top.setGravity(Gravity.CENTER_VERTICAL);
top.setBackgroundColor(0xFF1A0B3D); top.setPadding(16,14,16,14);
TextView back=new TextView(this); back.setText("⬅"); back.setTextSize(22); back.setTextColor(0xFFFFFFFF); back.setPadding(0,0,16,0);
back.setOnClickListener(v->finish());
TextView title=new TextView(this); title.setText("🎰 LUCK 77"); title.setTextSize(20); title.setTextColor(0xFFFFD700); title.setTypeface(null,android.graphics.Typeface.BOLD);
LinearLayout.LayoutParams tp=new LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1); title.setLayoutParams(tp);
tvBalance=new TextView(this); tvBalance.setText("🪙 "+format(myBalance)); tvBalance.setTextSize(16); tvBalance.setTextColor(0xFFFFD700); tvBalance.setTypeface(null,android.graphics.Typeface.BOLD);
tvBalance.setBackgroundColor(0xFF2A1B4E); tvBalance.setPadding(18,8,18,8);
top.addView(back); top.addView(title); top.addView(tvBalance); root.addView(top);

// ===== ROUND + HISTORY =====
LinearLayout row2=new LinearLayout(this); row2.setOrientation(LinearLayout.HORIZONTAL); row2.setPadding(0,14,0,6);
tvRound=new TextView(this); tvRound.setText("Round #1"); tvRound.setTextColor(0xFFFFFFFF); tvRound.setTextSize(14);
tvWin=new TextView(this); tvWin.setText(""); tvWin.setTextColor(0xFF00FF00); tvWin.setTextSize(14); tvWin.setGravity(Gravity.END);
LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1); tvWin.setLayoutParams(rp);
row2.addView(tvRound); row2.addView(tvWin); root.addView(row2);

TextView hLabel=new TextView(this); hLabel.setText("Recent Results:"); hLabel.setTextColor(0xFFAAAAAA); hLabel.setTextSize(12); root.addView(hLabel);
historyRow=new LinearLayout(this); historyRow.setOrientation(LinearLayout.HORIZONTAL); historyRow.setPadding(0,6,0,6); root.addView(historyRow);
refreshHistory();

// ===== WHEEL - GOLDEN PREMIUM =====
FrameLayout wheelWrap=new FrameLayout(this);
FrameLayout.LayoutParams wp=new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 760);
wheelWrap.setLayoutParams(wp);
wheel=new WheelView(this); wheel.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
wheelWrap.addView(wheel);
// Center Timer Circle
LinearLayout center=new LinearLayout(this); center.setOrientation(LinearLayout.VERTICAL); center.setGravity(Gravity.CENTER);
center.setBackgroundColor(0xFF0B0B2E); center.setPadding(28,28,28,28);
FrameLayout.LayoutParams cp=new FrameLayout.LayoutParams(220,220); cp.gravity=Gravity.CENTER; center.setLayoutParams(cp);
tvTimer=new TextView(this); tvTimer.setText("12"); tvTimer.setTextSize(48); tvTimer.setTextColor(0xFFFFD700); tvTimer.setTypeface(null,android.graphics.Typeface.BOLD); tvTimer.setGravity(Gravity.CENTER);
TextView tvSec=new TextView(this); tvSec.setText("SECONDS"); tvSec.setTextColor(0xFFFFFFFF); tvSec.setTextSize(12); tvSec.setGravity(Gravity.CENTER);
center.addView(tvTimer); center.addView(tvSec);
wheelWrap.addView(center);
root.addView(wheelWrap);

TextView hint=new TextView(this); hint.setText("⏰ Betting open - Place your bet!"); hint.setTextColor(0xFFFFD700); hint.setGravity(Gravity.CENTER); hint.setPadding(0,8,0,14); hint.setTextSize(14); root.addView(hint);

// ===== 3 BET CARDS - 2 নম্বর ছবির মতো =====
LinearLayout betRow=new LinearLayout(this); betRow.setOrientation(LinearLayout.HORIZONTAL); betRow.setWeightSum(3);
betRow.addView(makeBetCard("MELON","🍉","WATERMELON","x2",0xFF2E7D32));
betRow.addView(makeBetCard("SEVEN","7️⃣7️⃣","LUCK 77","x8",0xFFFFD700));
betRow.addView(makeBetCard("PLUM","🍇","PLUM","x2",0xFF6A1B9A));
root.addView(betRow);

// Bet amounts under cards
LinearLayout amtRow=new LinearLayout(this); amtRow.setOrientation(LinearLayout.HORIZONTAL); amtRow.setWeightSum(3); amtRow.setPadding(0,6,0,0);
tvBetMelon=makeAmtText(); tvBetSeven=makeAmtText(); tvBetPlum=makeAmtText();
amtRow.addView(tvBetMelon); amtRow.addView(tvBetSeven); amtRow.addView(tvBetPlum); root.addView(amtRow);

// ===== CHIPS =====
TextView chipLabel=new TextView(this); chipLabel.setText("Select Chip:"); chipLabel.setTextColor(0xFFFFFFFF); chipLabel.setPadding(0,18,0,8); root.addView(chipLabel);
LinearLayout chipRow=new LinearLayout(this); chipRow.setOrientation(LinearLayout.HORIZONTAL); chipRow.setWeightSum(4);
chipRow.addView(makeChip("100",100,0xFFFFD700));
chipRow.addView(makeChip("1K",1000,0xFFFF9800));
chipRow.addView(makeChip("10K",10000,0xFFE91E63));
chipRow.addView(makeChip("100K",100000,0xFF9C27B0));
root.addView(chipRow);

// ===== BUTTONS =====
LinearLayout btnRow=new LinearLayout(this); btnRow.setOrientation(LinearLayout.HORIZONTAL); btnRow.setPadding(0,18,0,10);
Button btnRepeat=new Button(this); btnRepeat.setText("🔁 REPEAT"); btnRepeat.setBackgroundColor(0xFFE91E63); btnRepeat.setTextColor(0xFFFFFFFF);
Button btnClear=new Button(this); btnClear.setText("❌ CLEAR"); btnClear.setBackgroundColor(0xFF444444); btnClear.setTextColor(0xFFFFFFFF);
Button btnAll=new Button(this); btnAll.setText("💰 ALL IN"); btnAll.setBackgroundColor(0xFFFF9800); btnAll.setTextColor(0xFFFFFFFF);
LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1); bp.setMargins(6,0,6,0);
btnRepeat.setLayoutParams(bp); btnClear.setLayoutParams(bp); btnAll.setLayoutParams(bp);
btnRepeat.setOnClickListener(v->doRepeat());
btnClear.setOnClickListener(v->{ if(!bettingOpen){ Toast.makeText(this,"Betting closed",Toast.LENGTH_SHORT).show(); return; } clearBets(); });
btnAll.setOnClickListener(v->{ if(!bettingOpen) return; placeBet("SEVEN", myBalance/2); });
btnRow.addView(btnRepeat); btnRow.addView(btnClear); btnRow.addView(btnAll); root.addView(btnRow);

TextView note=new TextView(this); note.setText("🍉 Watermelon x2  •  7️⃣7️⃣ LUCK 77 x8  •  🍇 Plum x2\nWin = Bet x Multiplier  •  Good Luck! 🍀"); note.setTextColor(0xFFAAAAAA); note.setGravity(Gravity.CENTER); note.setPadding(0,8,0,20); root.addView(note);
}

private TextView makeAmtText(){ TextView t=new TextView(this); t.setText("Bet: 0"); t.setTextColor(0xFFFFFFFF); t.setGravity(Gravity.CENTER); t.setTextSize(13); LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1); t.setLayoutParams(p); return t; }

private View makeBetCard(String type,String emoji,String name,String mult,int color){
LinearLayout card=new LinearLayout(this); card.setOrientation(LinearLayout.VERTICAL); card.setGravity(Gravity.CENTER); card.setPadding(8,16,8,16);
card.setBackgroundColor(0xFF1A1333);
LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1); p.setMargins(6,0,6,0); card.setLayoutParams(p);
TextView e=new TextView(this); e.setText(emoji); e.setTextSize(42); e.setGravity(Gravity.CENTER);
TextView n=new TextView(this); n.setText(name); n.setTextColor(0xFFFFFFFF); n.setGravity(Gravity.CENTER); n.setTypeface(null,android.graphics.Typeface.BOLD); n.setTextSize(13);
TextView m=new TextView(this); m.setText(mult); m.setTextColor(0xFFFFD700); m.setGravity(Gravity.CENTER); m.setTextSize(20); m.setTypeface(null,android.graphics.Typeface.BOLD);
TextView tap=new TextView(this); tap.setText("TAP TO BET"); tap.setTextColor(0xFF00FF00); tap.setGravity(Gravity.CENTER); tap.setTextSize(11);
card.addView(e); card.addView(n); card.addView(m); card.addView(tap);
card.setOnClickListener(v->placeBet(type, selectedChip));
return card;
}
private View makeChip(String label,long val,int color){
TextView c=new TextView(this); c.setText(label); c.setTextSize(16); c.setTypeface(null,android.graphics.Typeface.BOLD); c.setGravity(Gravity.CENTER);
c.setTextColor(val==selectedChip?0xFF000000:0xFFFFFFFF);
c.setBackgroundColor(val==selectedChip?0xFFFFD700:0xFF2A1B4E); c.setPadding(0,18,0,18);
LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1); p.setMargins(6,0,6,0); c.setLayoutParams(p);
c.setOnClickListener(v->{ selectedChip=val; buildUI(); startRoundKeepTime(); });
return c;
}
private void startRoundKeepTime(){ /* chip click rebuild - keep timer running, do nothing */ }

private void placeBet(String type,long amount){
if(!bettingOpen){ Toast.makeText(this,"Betting closed - Wait for next round",Toast.LENGTH_SHORT).show(); return; }
if(amount<=0){ Toast.makeText(this,"Select chip first",Toast.LENGTH_SHORT).show(); return; }
if(amount>myBalance){ Toast.makeText(this,"Not enough coins!",Toast.LENGTH_SHORT).show(); return; }
myBalance-=amount; saveBalance();
if(type.equals("MELON")) betMelon+=amount;
else if(type.equals("SEVEN")) betSeven+=amount;
else if(type.equals("PLUM")) betPlum+=amount;
updateBetUI();
Toast.makeText(this,"Bet "+format(amount)+" on "+type+" 🎰",Toast.LENGTH_SHORT).show();
}
private void updateBetUI(){
if(tvBetMelon!=null) tvBetMelon.setText("Bet: "+format(betMelon));
if(tvBetSeven!=null) tvBetSeven.setText("Bet: "+format(betSeven));
if(tvBetPlum!=null) tvBetPlum.setText("Bet: "+format(betPlum));
}
private void clearBets(){
long total=betMelon+betSeven+betPlum; myBalance+=total; saveBalance();
betMelon=0; betSeven=0; betPlum=0; updateBetUI();
}
private void doRepeat(){
if(!bettingOpen) return;
if(lastBetMelon==0&&lastBetSeven==0&&lastBetPlum==0){ Toast.makeText(this,"No previous bet",Toast.LENGTH_SHORT).show(); return; }
long total=lastBetMelon+lastBetSeven+lastBetPlum;
if(total>myBalance){ Toast.makeText(this,"Not enough coins for repeat",Toast.LENGTH_SHORT).show(); return; }
myBalance-=total; saveBalance();
betMelon+=lastBetMelon; betSeven+=lastBetSeven; betPlum+=lastBetPlum; updateBetUI();
Toast.makeText(this,"Repeated last bet 🔁",Toast.LENGTH_SHORT).show();
}

// ===== ROUND LOGIC =====
private CountDownTimer timer;
private void startRound(){
bettingOpen=true; betMelon=0; betSeven=0; betPlum=0; updateBetUI();
if(tvRound!=null) tvRound.setText("Round #"+roundNo);
if(tvWin!=null) tvWin.setText("");
if(timer!=null) timer.cancel();
timer=new CountDownTimer(15000,1000){
@Override public void onTick(long ms){ if(tvTimer!=null) tvTimer.setText(String.valueOf(ms/1000)); }
@Override public void onFinish(){ if(tvTimer!=null) tvTimer.setText("0"); spinWheel(); }
};
timer.start();
}
private void spinWheel(){
bettingOpen=false;
if(betMelon==0&&betSeven==0&&betPlum==0){
Toast.makeText(this,"No bet - Auto spinning...",Toast.LENGTH_SHORT).show();
}
lastBetMelon=betMelon; lastBetSeven=betSeven; lastBetPlum=betPlum;
int winIdx=rnd.nextInt(8);
// 77 কে একটু রেয়ার করি - স্ট্রং সিস্টেম
if(winIdx==2 && rnd.nextInt(100)<55){ winIdx=rnd.nextInt(8); if(winIdx==2) winIdx=0; }
wheel.spinTo(winIdx, ()->{
String winType=items[winIdx];
int mult=itemMult[winIdx];
long winAmount=0;
if(winType.equals("MELON")) winAmount=betMelon*mult;
else if(winType.equals("SEVEN")) winAmount=betSeven*mult;
else if(winType.equals("PLUM")) winAmount=betPlum*mult;
history.add(0, winType); if(history.size()>10) history.remove(history.size()-1);
refreshHistory();
if(winAmount>0){
myBalance+=winAmount; saveBalance();
if(tvWin!=null) tvWin.setText("WIN +"+format(winAmount)+" 🎉");
Toast.makeText(Luck77Activity.this,"🎉 YOU WIN "+format(winAmount)+"! "+itemEmoji[winIdx]+" "+itemLabel[winIdx],Toast.LENGTH_LONG).show();
}else{
if(tvWin!=null) tvWin.setText("No Win - Try Again");
Toast.makeText(Luck77Activity.this,itemEmoji[winIdx]+" "+itemLabel[winIdx]+" - Better luck next round!",Toast.LENGTH_SHORT).show();
}
roundNo++;
handler.postDelayed(()->startRound(), 3000);
});
}
private void refreshHistory(){
if(historyRow==null) return; historyRow.removeAllViews();
for(String h: history){
TextView t=new TextView(this); t.setText(h.equals("SEVEN")?"77":h.equals("MELON")?"🍉":"🍇"); t.setTextSize(18); t.setGravity(Gravity.CENTER);
t.setBackgroundColor(h.equals("SEVEN")?0xFFFFD700:0xFF2A1B4E); t.setTextColor(h.equals("SEVEN")?0xFF000000:0xFFFFFFFF);
t.setPadding(16,10,16,10);
LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(92,92); p.setMargins(6,0,6,0); t.setLayoutParams(p);
historyRow.addView(t);
}
if(history.isEmpty()){ TextView e=new TextView(this); e.setText("No history yet"); e.setTextColor(0xFF888888); historyRow.addView(e); }
}

// ===== WHEEL VIEW - GOLDEN PREMIUM =====
private class WheelView extends View {
private Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
private float currentAngle=0;
public WheelView(android.content.Context c){ super(c); }
public void spinTo(int targetIdx, Runnable onDone){
float segment=360f/8f;
float targetCenter=targetIdx*segment + segment/2f;
// Pointer উপরে (270 deg) - ওইখানে থামাতে হবে
float need = (270f - targetCenter - currentAngle % 360 + 360*5) % 360 + 360*5;
ValueAnimator anim=ValueAnimator.ofFloat(currentAngle, currentAngle+need);
anim.setDuration(4000); anim.setInterpolator(new DecelerateInterpolator());
anim.addUpdateListener(a->{ currentAngle=(float)a.getAnimatedValue(); invalidate(); });
anim.addListener(new android.animation.AnimatorListenerAdapter(){ @Override public void onAnimationEnd(android.animation.Animator a){ onDone.run(); } });
anim.start();
}
@Override protected void onDraw(Canvas canvas){
super.onDraw(canvas);
int w=getWidth(), h=getHeight(); int cx=w/2, cy=h/2; int radius=Math.min(w,h)/2-10;
// Outer Gold Ring
paint.setStyle(Paint.Style.FILL); paint.setColor(0xFFFFD700);
canvas.drawCircle(cx,cy,radius,paint);
// Inner Dark
paint.setColor(0xFF1A0B3D); canvas.drawCircle(cx,cy,radius-18,paint);
// Bulbs - চারপাশে লাইট
paint.setColor(0xFFFFEB3B);
for(int i=0;i<16;i++){ double a=Math.toRadians(i*22.5); float bx=(float)(cx+Math.cos(a)*(radius-9)); float by=(float)(cy+Math.sin(a)*(radius-9)); canvas.drawCircle(bx,by,10,paint); }
// Segments
for(int i=0;i<8;i++){
float start=currentAngle + i*45f;
paint.setStyle(Paint.Style.FILL);
paint.setColor(i%2==0?0xFF2A1B4E:0xFF3A1B6E);
Path p=new Path(); p.moveTo(cx,cy); p.arcTo(new RectF(cx-radius+28,cy-radius+28,cx+radius-28,cy+radius-28), start, 45f); p.close();
canvas.drawPath(p,paint);
paint.setStyle(Paint.Style.STROKE); paint.setColor(0xFFFFD700); paint.setStrokeWidth(3); canvas.drawPath(p,paint);
// Emoji + Label
double mid=Math.toRadians(start+22.5);
float tx=(float)(cx+Math.cos(mid)*(radius*0.62f));
float ty=(float)(cy+Math.sin(mid)*(radius*0.62f));
paint.setStyle(Paint.Style.FILL); paint.setColor(0xFFFFFFFF); paint.setTextSize(58); paint.setTextAlign(Paint.Align.CENTER);
canvas.drawText(itemEmoji[i], tx, ty, paint);
paint.setTextSize(20); paint.setColor(0xFFFFD700);
canvas.drawText(itemLabel[i], tx, ty+38, paint);
paint.setTextSize(22); paint.setColor(0xFF00FF00);
canvas.drawText("x"+itemMult[i], tx, ty+64, paint);
}
// Top Pointer - GOLD
paint.setStyle(Paint.Style.FILL); paint.setColor(0xFFFFD700);
Path tri=new Path(); tri.moveTo(cx-28, 8); tri.lineTo(cx+28, 8); tri.lineTo(cx, 68); tri.close();
canvas.drawPath(tri,paint);
paint.setColor(0xFFFF0000); canvas.drawCircle(cx, 26, 10, paint);
}
}
@Override protected void onDestroy(){ super.onDestroy(); if(timer!=null) timer.cancel(); handler.removeCallbacksAndMessages(null); }
}
