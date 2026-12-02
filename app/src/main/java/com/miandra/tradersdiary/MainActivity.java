package com.miandra.tradersdiary;

import android.app.Activity;
import android.animation.ValueAnimator;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.content.SharedPreferences;
import android.content.Intent;
import android.net.Uri;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import android.view.*;
import android.view.animation.LinearInterpolator;
import android.webkit.WebView;
import android.webkit.WebSettings;
import android.widget.*;
import android.text.InputType;
import org.json.JSONArray;
import org.json.JSONObject;
import java.text.SimpleDateFormat;
import java.util.*;

public class MainActivity extends Activity {
    private static int BG=0xFF0A1116, PANEL=0xFF121E26, PANEL2=0xFF182630, WHITE=0xFFEAF0F4, MUTED=0xFF8FA1AD, BLUE=0xFF5C9CCB, GREEN=0xFF20D6A0, RED=0xFFFF626A, NAV_BG=0xFF101A21, HERO=0xFF172B38, HERO_TEXT=0xFFA9C2D2, CARD_STROKE=0xFF233541, WALLET_PANEL=0xFF171E30, WALLET_ACTIVE=0xFF102A29;
    private SplashView splash;
    private LinearLayout root, content, nav;
    private SharedPreferences prefs;
    private String page="Accueil";
    private final ArrayList<JSONObject> trades=new ArrayList<>();
    private final ArrayList<JSONObject> accounts=new ArrayList<>();
    private String selectedAccount="";
    private final Handler sessionHandler = new Handler(Looper.getMainLooper());
    private TextView sessionTicker;
    private final Runnable sessionTick = new Runnable() {
        @Override public void run() {
            if (sessionTicker != null && page.equals("Accueil")) {
                sessionTicker.setText(buildSessionStatus());
                sessionHandler.postDelayed(this, 1000);
            }
        }
    };
    private static final int REQUEST_EXPORT_JSON=4101, REQUEST_IMPORT_JSON=4102;

    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        getWindow().setStatusBarColor(BG); getWindow().setNavigationBarColor(NAV_BG);
        prefs=getSharedPreferences("traders_diary",MODE_PRIVATE); applyTheme(); loadTrades(); loadAccounts();
        splash=new SplashView(); setContentView(splash);
        splash.postDelayed(()->{splash.stopAnimation(); showApp();},4000);
    }
    @Override protected void onDestroy(){if(splash!=null)splash.stopAnimation();super.onDestroy();}
    private void applyTheme(){
        boolean light=prefs!=null && prefs.getString("theme","Dark").equals("Light");
        if(light){BG=0xFFF1F4F6;PANEL=0xFFFFFFFF;PANEL2=0xFFE8EEF2;WHITE=0xFF17232B;MUTED=0xFF60717C;BLUE=0xFF286B9A;GREEN=0xFF087F62;RED=0xFFD64B55;NAV_BG=0xFFE5EBEF;HERO=0xFFDCEBE8;HERO_TEXT=0xFF315D56;CARD_STROKE=0xFFD5DEE4;WALLET_PANEL=0xFFE7EDF5;WALLET_ACTIVE=0xFFDCEFEA;}
        else{BG=0xFF0A1116;PANEL=0xFF121E26;PANEL2=0xFF182630;WHITE=0xFFEAF0F4;MUTED=0xFF8FA1AD;BLUE=0xFF5C9CCB;GREEN=0xFF20D6A0;RED=0xFFFF626A;NAV_BG=0xFF101A21;HERO=0xFF172B38;HERO_TEXT=0xFFA9C2D2;CARD_STROKE=0xFF233541;WALLET_PANEL=0xFF171E30;WALLET_ACTIVE=0xFF102A29;}
    }
    private String lang(){return prefs==null?"Français":prefs.getString("language","Français");}
    private String tr(String fr,String en,String mg){if(lang().equals("English"))return en;if(lang().equals("Malagasy"))return mg;return fr;}
    private int dp(float v){return (int)(v*getResources().getDisplayMetrics().density);}
    private void showApp(){
        root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setBackgroundColor(BG);
        content=new LinearLayout(this);content.setOrientation(LinearLayout.VERTICAL);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.addView(content,new ScrollView.LayoutParams(-1,-2));
        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        nav=new LinearLayout(this);nav.setOrientation(LinearLayout.HORIZONTAL);nav.setBackgroundColor(NAV_BG);nav.setPadding(dp(5),dp(8),dp(5),dp(8));
        root.addView(nav,new LinearLayout.LayoutParams(-1,dp(64)));
        setContentView(root); render();
    }
    private TextView text(String s,int size,int color,boolean bold){
        TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(null,1);return t;
    }
    private LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    private LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    private void pad(View v,int l,int t,int r,int b){v.setPadding(dp(l),dp(t),dp(r),dp(b));}
    private GradientDrawable shape(int color,int radius,int stroke){
        GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));if(stroke!=0)d.setStroke(dp(1),stroke);return d;
    }
    private void section(LinearLayout parent,String title,String sub){
        TextView a=text(title,21,WHITE,true);pad(a,0,dp(18),0,dp(4));parent.addView(a);
        if(sub!=null){TextView b=text(sub,12,MUTED,false);parent.addView(b);}
    }
    private LinearLayout card(LinearLayout parent){
        LinearLayout c=column();c.setBackground(shape(PANEL,16,CARD_STROKE));pad(c,16,14,16,14);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(12);parent.addView(c,lp);return c;
    }
    private TextView button(String label,int color){
        TextView b=text(label,14,WHITE,true);b.setGravity(Gravity.CENTER);pad(b,14,13,14,13);b.setBackground(shape(color,12,0));return b;
    }
    private EditText field(String hint,int type){
        EditText e=new EditText(this);e.setSingleLine(true);e.setTextSize(14);e.setTextColor(WHITE);e.setHintTextColor(MUTED);e.setHint(hint);e.setInputType(type);e.setBackground(shape(PANEL2,10,CARD_STROKE));pad(e,12,8,12,8);return e;
    }
    private void render(){
        sessionHandler.removeCallbacks(sessionTick);sessionTicker=null;
        content.removeAllViews();content.setPadding(dp(18),dp(8),dp(18),dp(20));
        if(page.equals("Accueil"))home();else if(page.equals("Journal"))journal();else if(page.equals("Ajouter"))addTrade();else if(page.equals("Portefeuille"))portfolio();else if(page.equals("Paramètres"))settings();else if(page.equals("Analyses"))analytics();else more();
        nav.removeAllViews();
        String[] labels={"Accueil","Journal","Ajouter","Analyses","Portefeuille"};
        String[] icons={"⌂","▤","+","◫","◉"};
        for(int i=0;i<labels.length;i++){
            final String target=labels[i];LinearLayout item=column();item.setGravity(Gravity.CENTER);
            TextView icon=text(icons[i],21,page.equals(target)?GREEN:MUTED,true);icon.setGravity(Gravity.CENTER);
            TextView label=text(target.equals("Accueil")?tr("Accueil","Home","Fandraisana"):target.equals("Journal")?tr("Journal","Journal","Diary"):target.equals("Ajouter")?tr("Ajouter","Add","Hampiditra"):target.equals("Analyses")?tr("Analyses","Analytics","Fanadihadiana"):tr("Portefeuille","Wallet","Kaonty"),9,page.equals(target)?GREEN:MUTED,true);label.setGravity(Gravity.CENTER);
            item.addView(icon);item.addView(label);item.setOnClickListener(v->{page=target;render();});
            nav.addView(item,new LinearLayout.LayoutParams(0,-1,1));
        }
    }
    private void header(String eyebrow,String title,String subtitle){
        LinearLayout top=row();TextView e=text(eyebrow.toUpperCase(Locale.ROOT),10,GREEN,true);e.setLetterSpacing(.15f);top.addView(e,new LinearLayout.LayoutParams(0,-2,1));
        TextView gear=text("⚙",23,WHITE,true);gear.setGravity(Gravity.CENTER);gear.setOnClickListener(v->{page="Paramètres";render();});top.addView(gear);content.addView(top);
        section(content,title,subtitle);
    }
    private void home(){
        header("TRADER'S DIARY  /  BBMA",tr("Bonjour, trader","Hello, trader","Manao ahoana, trader"),tr("Reste concentré sur ton processus.","Stay focused on your process.","Mifantoha amin’ny dingana arahinao."));
        LinearLayout balance=card(content);balance.setBackground(shape(HERO,16,CARD_STROKE));
        balance.addView(text(tr("RÉSUMÉ DE TON JOURNAL","JOURNAL SUMMARY","FAMINTINANA NY DIARY"),10,HERO_TEXT,true));
        TextView total=text(String.valueOf(trades.size()),32,WHITE,true);pad(total,0,8,0,0);balance.addView(total);
        balance.addView(text(tr("Trades enregistrés","Trades recorded","Trades voatahiry"),12,MUTED,false));
        LinearLayout stats=row();stats.setPadding(0,dp(15),0,0);
        stat(stats,tr("GAGNANTS","WINS","FANDRESENA"),String.valueOf(countWins()),GREEN);stat(stats,tr("PERDANTS","LOSSES","FAHAresena"),String.valueOf(countLosses()),RED);stat(stats,tr("RÈGLES","RULES","FITSIPIKA"),String.valueOf(ruleCount()),BLUE);balance.addView(stats);
        addSessionTicker();
        section(content,tr("Accès rapide","Quick access","Fidirana haingana"),tr("Enregistre chaque décision, pas seulement le résultat.","Record every decision, not just the result.","Raketo ny fanapahan-kevitra rehetra."));
        TextView add=button("+  "+tr("NOUVEAU TRADE","NEW TRADE","TRADE VAOVAO"),0xFF176B62);LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-1,-2);bp.topMargin=dp(12);content.addView(add,bp);add.setOnClickListener(v->{page="Ajouter";render();});
        LinearLayout recent=card(content);recent.addView(text(tr("DERNIERS TRADES","RECENT TRADES","TRADES FARANY"),11,BLUE,true));
        if(trades.isEmpty())recent.addView(text(tr("Aucun trade pour le moment. Ton historique apparaîtra ici.","No trades yet. Your history will appear here.","Tsy mbola misy trade. Hiseho eto ny tantaranao."),13,MUTED,false));
        else for(int i=Math.max(0,trades.size()-3);i<trades.size();i++)tradeLine(recent,trades.get(i));
        LinearLayout bb=card(content);bb.addView(text(tr("CHECKLIST BBMA","BBMA CHECKLIST","LISITRA BBMA"),14,WHITE,true));bb.addView(text("HTF : CSM · CSD · CSA\nTF1 : CSM · CSD · MID BB\nTF2 : ExtA · ExtB · AdvE · Magic E\nTF3 : MLV · Flat BB\n"+tr("Stochastic : surachat · survente · divergence","Stochastic: overbought · oversold · divergence","Stochastic: overbought · oversold · divergence"),12,MUTED,false));
    }
    private void addSessionTicker(){
        LinearLayout line=row();
        line.setGravity(Gravity.CENTER_VERTICAL);
        pad(line,0,dp(12),0,dp(10));
        TextView dot=text("●",9,GREEN,true);
        dot.setGravity(Gravity.CENTER);
        line.addView(dot);
        TextView label=text(tr("MARCHÉ","MARKET","TSENA"),9,MUTED,true);
        label.setLetterSpacing(.12f);
        LinearLayout.LayoutParams labelLp=new LinearLayout.LayoutParams(-2,-2);
        labelLp.leftMargin=dp(7);
        line.addView(label,labelLp);
        sessionTicker=text("",11,GREEN,true);
        sessionTicker.setGravity(Gravity.CENTER_VERTICAL);
        sessionTicker.setSingleLine(false);
        sessionTicker.setMaxLines(2);
        LinearLayout.LayoutParams statusLp=new LinearLayout.LayoutParams(0,-2,1);
        statusLp.leftMargin=dp(10);
        line.addView(sessionTicker,statusLp);
        content.addView(line);
        sessionTicker.setText(buildSessionStatus());
        sessionHandler.postDelayed(sessionTick,1000);
    }
    private static class SessionInfo {
        String name;
        long target;
        boolean active;
        SessionInfo(String n,long t,boolean a){name=n;target=t;active=a;}
    }
    private SessionInfo getSession(String name,String zone,int openHour,int closeHour,long now){
        TimeZone tz=TimeZone.getTimeZone(zone);
        GregorianCalendar local=new GregorianCalendar(tz,Locale.US);
        local.setTimeInMillis(now);
        int minute=local.get(GregorianCalendar.HOUR_OF_DAY)*60+local.get(GregorianCalendar.MINUTE);
        int open=openHour*60, close=closeHour*60;
        boolean active=minute>=open && minute<close;
        GregorianCalendar target=(GregorianCalendar)local.clone();
        target.set(GregorianCalendar.SECOND,0);
        target.set(GregorianCalendar.MILLISECOND,0);
        if(active){
            target.set(GregorianCalendar.HOUR_OF_DAY,closeHour);
            target.set(GregorianCalendar.MINUTE,0);
        }else{
            if(minute>=close)target.add(GregorianCalendar.DAY_OF_MONTH,1);
            target.set(GregorianCalendar.HOUR_OF_DAY,openHour);
            target.set(GregorianCalendar.MINUTE,0);
        }
        return new SessionInfo(name,target.getTimeInMillis(),active);
    }
    private String countdown(long millis){
        long seconds=Math.max(0,millis/1000);
        long hours=seconds/3600, minutes=(seconds%3600)/60, secs=seconds%60;
        return String.format(Locale.US,"%02d:%02d:%02d",hours,minutes,secs);
    }
    private String buildSessionStatus(){
        long now=System.currentTimeMillis();
        SessionInfo[] sessions={
            getSession("SYDNEY","Australia/Sydney",8,17,now),
            getSession("TOKYO","Asia/Tokyo",9,18,now),
            getSession("LONDON","Europe/London",8,17,now),
            getSession("NEW YORK","America/New_York",8,17,now)
        };
        StringBuilder active=new StringBuilder();
        SessionInfo next=null;
        for(SessionInfo s:sessions){
            if(s.active){
                if(active.length()>0)active.append("  ·  ");
                active.append(s.name).append("  ").append(countdown(s.target-now));
            }else if(next==null || s.target<next.target)next=s;
        }
        if(active.length()>0)return tr("OUVERT  ·  ","OPEN  ·  ","MISOKATRA  ·  ")+active.toString();
        if(next==null)return tr("Aucune session","No session","Tsy misy session");
        return tr("PROCHAINE  ·  ","NEXT  ·  ","MANARAKA  ·  ")+next.name+"  "+countdown(next.target-now);
    }
    private void stat(LinearLayout parent,String name,String value,int color){
        LinearLayout box=column();box.addView(text(value,22,color,true));box.addView(text(name,9,MUTED,true));parent.addView(box,new LinearLayout.LayoutParams(0,-2,1));
    }
    private void journal(){
        header(tr("HISTORIQUE","HISTORY","TANTARA"),tr("Journal des trades","Trade journal","Diary-n’ny trade"),tr("Tous tes trades, au même endroit.","All your trades in one place.","Ny trade rehetra amin’ny toerana iray."));
        if(trades.isEmpty()){LinearLayout c=card(content);c.addView(text(tr("Ton journal est vide","Your journal is empty","Mbola foana ny diary"),16,WHITE,true));c.addView(text(tr("Appuie sur Ajouter pour enregistrer ton premier trade.","Tap Add to record your first trade.","Tsindrio Hampiditra handraketana trade voalohany."),13,MUTED,false));}
        for(int i=trades.size()-1;i>=0;i--)tradeLine(card(content),trades.get(i));
    }
    private void tradeLine(LinearLayout parent,JSONObject o){
        LinearLayout r=row();TextView left=text(o.optString("symbol",tr("Actif","Asset","Fananana"))+"  ·  "+o.optString("date",""),14,WHITE,true);
        r.addView(left,new LinearLayout.LayoutParams(0,-2,1));
        String rawResult=o.optString("result","En attente");String result=rawResult.equals("Gagnant")||rawResult.equals("Win")||rawResult.equals("Fandresena")?tr("Gagnant","Win","Fandresena"):rawResult.equals("Perdant")||rawResult.equals("Loss")||rawResult.equals("Faharesena")?tr("Perdant","Loss","Faharesena"):rawResult.equals("Break-even")?"Break-even":tr("En attente","Pending","Miandry");TextView right=text(result,12,(rawResult.equals("Gagnant")||rawResult.equals("Win")||rawResult.equals("Fandresena"))?GREEN:(rawResult.equals("Perdant")||rawResult.equals("Loss")||rawResult.equals("Faharesena"))?RED:MUTED,true);r.addView(right);
        parent.addView(r);TextView detail=text((o.optString("direction","").equals("Achat")||o.optString("direction","").equals("Buy")||o.optString("direction","").equals("Mividy")?tr("Achat","Buy","Mividy"):o.optString("direction","").equals("Vente")||o.optString("direction","").equals("Sell")||o.optString("direction","").equals("Mivarotra")?tr("Vente","Sell","Mivarotra"):o.optString("direction",""))+"  |  "+tr("Entrée","Entry","Fidirana")+" "+o.optString("entry","—")+"  |  TP "+o.optString("tp","—")+"  |  SL "+o.optString("sl","—"),11,MUTED,false);pad(detail,0,6,0,0);parent.addView(detail);
    }
    private EditText addField(LinearLayout box,String label,String hint,int type){
        TextView l=text(label,11,MUTED,true);pad(l,0,12,0,5);box.addView(l);EditText e=field(hint,type);box.addView(e,new LinearLayout.LayoutParams(-1,dp(46)));return e;
    }
    private void addTrade(){
        header(tr("NOUVELLE ENTRÉE","NEW ENTRY","FAMPIDIRANA VAOVAO"),tr("Ajouter un trade","Add a trade","Hampiditra trade"),tr("Prends le temps de documenter ton setup.","Take time to document your setup.","Raketo tsara ny setup-nao."));
        LinearLayout form=card(content);
        EditText date=addField(form,tr("DATE","DATE","DATY"),tr("AAAA-MM-JJ  (ex. 2026-12-02)","YYYY-MM-DD (e.g. 2026-12-02)","YYYY-MM-DD (oh: 2026-12-02)"),InputType.TYPE_CLASS_DATETIME);
        date.setText(new SimpleDateFormat("yyyy-MM-dd",Locale.getDefault()).format(new Date()));
        EditText symbol=addField(form,tr("PAIRE / ACTIF","PAIR / ASSET","PAIR / FANANANA"),"EURUSD, XAUUSD, NAS100…",InputType.TYPE_CLASS_TEXT);
        TextView dl=text(tr("DIRECTION","DIRECTION","LALANA"),11,MUTED,true);pad(dl,0,12,0,5);form.addView(dl);
        Spinner direction=spinner(new String[]{tr("Achat","Buy","Mividy"),tr("Vente","Sell","Mivarotra")});form.addView(direction);
        EditText entry=addField(form,tr("ENTRÉE","ENTRY","FIDIRANA"),tr("Prix d'entrée","Entry price","Vidin'ny fidirana"),InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL|InputType.TYPE_NUMBER_FLAG_SIGNED);
        EditText tp=addField(form,tr("TAKE PROFIT","TAKE PROFIT","TAKE PROFIT"),"TP",InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL|InputType.TYPE_NUMBER_FLAG_SIGNED);
        EditText sl=addField(form,tr("STOP LOSS","STOP LOSS","STOP LOSS"),"SL",InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL|InputType.TYPE_NUMBER_FLAG_SIGNED);
        TextView sess=text(tr("SESSION","SESSION","FOTOANA"),11,MUTED,true);pad(sess,0,12,0,5);form.addView(sess);Spinner session=spinner(new String[]{tr("Asiatique","Asian","Azia"),"London","New York",tr("Autre","Other","Hafa")});form.addView(session);
        TextView result=text(tr("RÉSULTAT","RESULT","VOKATRA"),11,MUTED,true);pad(result,0,12,0,5);form.addView(result);Spinner outcome=spinner(new String[]{tr("En attente","Pending","Miandry"),tr("Gagnant","Win","Fandresena"),tr("Perdant","Loss","Faharesena"),"Break-even"});form.addView(outcome);
        EditText before=addField(form,tr("ÉTAT D'ESPRIT AVANT","MINDSET BEFORE","TOE-TSAINA TALOHAN'NY"),tr("Calme, stressé, impatient…","Calm, stressed, impatient…","Tony, mitebiteby, maika…"),InputType.TYPE_CLASS_TEXT);
        EditText after=addField(form,tr("ÉTAT D'ESPRIT APRÈS","MINDSET AFTER","TOE-TSAINA AORIAN'NY"),tr("Serein, frustré, satisfait…","Calm, frustrated, satisfied…","Tony, kivy, afa-po…"),InputType.TYPE_CLASS_TEXT);
        TextView check=text(tr("ANALYSE BBMA","BBMA ANALYSIS","FANDINIHANA BBMA"),14,WHITE,true);pad(check,0,18,0,4);form.addView(check);
        String[] checklist={"HTF — CSM","HTF — CSD","HTF — CSA","TF1 — CSM","TF1 — CSD","TF1 — MID BB","TF2 — ExtA","TF2 — ExtB","TF2 — AdvE","TF2 — Magic E","TF3 — MLV","TF3 — Flat BB","Stochastic — Survente","Stochastic — Surachat","Stochastic — Divergence"};
        ArrayList<CheckBox> checks=new ArrayList<>();
        for(String s:checklist){CheckBox cb=new CheckBox(this);cb.setText(s);cb.setTextColor(MUTED);cb.setTextSize(12);checks.add(cb);form.addView(cb);}
        EditText note=addField(form,tr("NOTES / RESPECT DES RÈGLES","NOTES / RULES FOLLOWED","FANAMARIHANA / FANARAHANA FITSIPIKA"),tr("Setup, confirmation, erreurs…","Setup, confirmation, mistakes…","Setup, fanamafisana, hadisoana…"),InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        EditText beforeShot=addField(form,tr("SCREENSHOT AVANT (LIEN DRIVE)","BEFORE SCREENSHOT (DRIVE LINK)","SARY ALOHAN'NY (ROHY DRIVE)"),tr("Coller le lien Google Drive","Paste Google Drive link","Apetaho ny rohy Google Drive"),InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_URI);
        EditText afterShot=addField(form,tr("SCREENSHOT APRÈS (LIEN DRIVE)","AFTER SCREENSHOT (DRIVE LINK)","SARY AORIAN'NY (ROHY DRIVE)"),tr("Coller le lien Google Drive","Paste Google Drive link","Apetaho ny rohy Google Drive"),InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_URI);
        TextView save=button(tr("ENREGISTRER LE TRADE","SAVE TRADE","TEHIRIZO NY TRADE"),0xFF176B62);LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(-1,dp(50));sp.topMargin=dp(20);form.addView(save,sp);
        save.setOnClickListener(v->{
            if(symbol.getText().toString().trim().isEmpty()){symbol.setError(tr("Indique la paire ou l'actif","Enter a pair or asset","Ampidiro ny pair na fananana"));return;}
            try{
                JSONObject o=new JSONObject();o.put("date",date.getText().toString());o.put("symbol",symbol.getText().toString());o.put("direction",direction.getSelectedItem().toString());o.put("entry",entry.getText().toString());o.put("tp",tp.getText().toString());o.put("sl",sl.getText().toString());o.put("session",session.getSelectedItem().toString());o.put("result",outcome.getSelectedItem().toString());o.put("before",before.getText().toString());o.put("after",after.getText().toString());o.put("notes",note.getText().toString());o.put("shotBefore",beforeShot.getText().toString());o.put("shotAfter",afterShot.getText().toString());
                JSONArray arr=new JSONArray();for(CheckBox cb:checks)if(cb.isChecked())arr.put(cb.getText().toString());o.put("bbma",arr);
                trades.add(o);saveTrades();page="Journal";render();Toast.makeText(this,tr("Trade enregistré","Trade saved","Voatahiry ny trade"),Toast.LENGTH_SHORT).show();
            }catch(Exception ex){Toast.makeText(this,tr("Erreur d'enregistrement","Save error","Nisy hadisoana tamin'ny fitahirizana"),Toast.LENGTH_SHORT).show();}
        });
    }
    private Spinner spinner(String[] items){
        Spinner s=new Spinner(this);ArrayAdapter<String>a=new ArrayAdapter<String>(this,android.R.layout.simple_spinner_item,items){@Override public View getView(int p,View c,android.view.ViewGroup g){TextView t=(TextView)super.getView(p,c,g);t.setTextColor(WHITE);t.setTextSize(13);return t;}@Override public View getDropDownView(int p,View c,android.view.ViewGroup g){TextView t=(TextView)super.getDropDownView(p,c,g);t.setTextColor(WHITE);t.setBackgroundColor(PANEL);t.setPadding(dp(12),dp(12),dp(12),dp(12));return t;}};a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);s.setAdapter(a);s.setBackground(shape(PANEL2,10,0xFF2A3D49));return s;
    }
    private void analytics(){
        header(tr("PERFORMANCE","PERFORMANCE","FAHOMBIAZANA"),tr("Analyses","Analytics","Fanadihadiana"),tr("Observe tes habitudes et ta discipline.","Track your habits and discipline.","Araho ny fahazarana sy ny fitsipikao."));
        LinearLayout c=card(content);c.addView(text(tr("STATISTIQUES DU JOURNAL","JOURNAL STATISTICS","STATISTIKA DIARY"),11,BLUE,true));
        LinearLayout stats=row();stat(stats,tr("TOTAL","TOTAL","TOTAL"),String.valueOf(trades.size()),WHITE);stat(stats,tr("GAGNANTS","WINS","FANDRESENA"),String.valueOf(countWins()),GREEN);stat(stats,tr("PERDANTS","LOSSES","FAHAResena"),String.valueOf(countLosses()),RED);c.addView(stats);
        LinearLayout rules=card(content);rules.addView(text(tr("DISCIPLINE","DISCIPLINE","FIFEHEZANA"),14,WHITE,true));rules.addView(text(tr(ruleCount()+" trades avec règle respectée renseignée sur "+trades.size()+".",ruleCount()+" trades with discipline notes out of "+trades.size()+".",ruleCount()+" trade misy fanamarihana fitsipika amin’ny "+trades.size()+"."),13,MUTED,false));
        LinearLayout psych=card(content);psych.addView(text(tr("PSYCHOLOGIE","PSYCHOLOGY","SAINA"),14,WHITE,true));psych.addView(text(tr("Renseigne ton état d'esprit avant et après chaque trade pour repérer les habitudes qui influencent tes décisions.","Record your mindset before and after each trade to identify habits that affect your decisions.","Soraty ny toe-tsainao alohan’ny sy aorian’ny trade mba hahitana ny fahazarana misy fiantraikany."),12,MUTED,false));
        LinearLayout cal=card(content);cal.addView(text(tr("CALENDRIER","CALENDAR","KALANDRIE"),14,WHITE,true));cal.addView(text(tr("Les dates de tes trades sont conservées dans le journal. Une vue calendrier détaillée sera ajoutée dans une prochaine étape.","Trade dates are saved in the journal. A detailed calendar view will be added later.","Voatahiry ao amin’ny diary ny datin’ny trade. Hampiana ny kalandrie amin’ny dingana manaraka."),12,MUTED,false));
    }
    private void loadAccounts(){try{JSONArray a=new JSONArray(prefs.getString("accounts","[]"));for(int i=0;i<a.length();i++)accounts.add(a.getJSONObject(i));selectedAccount=prefs.getString("selected_account","");}catch(Exception ignored){}if(accounts.isEmpty()){try{JSONObject a=new JSONObject();a.put("id","main");a.put("name","Compte principal");a.put("currency","USD");a.put("balance",0.0);a.put("initialBalance",0.0);a.put("tradingPL",0.0);a.put("transactions",new JSONArray());accounts.add(a);selectedAccount="main";saveAccounts();}catch(Exception ignored){}}if(selectedAccount.isEmpty())selectedAccount=accounts.get(0).optString("id");}
    private void saveAccounts(){JSONArray a=new JSONArray();for(JSONObject o:accounts)a.put(o);prefs.edit().putString("accounts",a.toString()).putString("selected_account",selectedAccount).apply();}
    private JSONObject activeAccount(){for(JSONObject a:accounts)if(a.optString("id").equals(selectedAccount))return a;return accounts.isEmpty()?null:accounts.get(0);}
    private double deposits(JSONObject a){double n=0;JSONArray x=a.optJSONArray("transactions");if(x!=null)for(int i=0;i<x.length();i++){JSONObject t=x.optJSONObject(i);if(t!=null&&t.optString("type").equals("Dépôt"))n+=t.optDouble("amount");}return n;}
    private double withdrawals(JSONObject a){double n=0;JSONArray x=a.optJSONArray("transactions");if(x!=null)for(int i=0;i<x.length();i++){JSONObject t=x.optJSONObject(i);if(t!=null&&t.optString("type").equals("Retrait"))n+=t.optDouble("amount");}return n;}
    private double initialCapital(JSONObject a){return a.has("initialBalance")?a.optDouble("initialBalance"):a.optDouble("balance")+withdrawals(a)-deposits(a)-a.optDouble("tradingPL");}
    private double currentBalance(JSONObject a){return initialCapital(a)+deposits(a)-withdrawals(a)+a.optDouble("tradingPL");}
    private String money(double amount,String currency){return String.format(Locale.US,"%,.2f %s",amount,currency);}
    private LinearLayout walletCard(String title){
        LinearLayout c=column();c.setBackground(shape(PANEL,20,0));pad(c,18,18,18,18);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(12);content.addView(c,lp);
        c.addView(text(title,11,MUTED,true));return c;
    }
    private EditText walletField(LinearLayout parent,String label,String value,int type){
        TextView l=text(label,12,MUTED,false);pad(l,0,14,0,5);parent.addView(l);
        EditText e=field("",type);e.setText(value);parent.addView(e,new LinearLayout.LayoutParams(-1,dp(54)));return e;
    }
    private void portfolio(){
        content.setPadding(dp(18),dp(18),dp(18),dp(24));
        LinearLayout brandRow=row();TextView brand=text("TRADER'S DIARY",11,GREEN,true);brand.setLetterSpacing(.20f);brandRow.addView(brand,new LinearLayout.LayoutParams(0,-2,1));TextView gear=text("⚙",23,WHITE,true);gear.setGravity(Gravity.CENTER);gear.setOnClickListener(v->{page="Paramètres";render();});brandRow.addView(gear);content.addView(brandRow);
        section(content,tr("Portefeuille","Wallet","Kaonty"),tr("Gère ton capital de trading.","Manage your trading capital.","Tantano ny renivolanao."));
        TextView accountsTitle=text(tr("COMPTES DE TRADING","TRADING ACCOUNTS","KAONTY FAMPIASANA"),11,MUTED,true);pad(accountsTitle,0,dp(24),0,dp(4));content.addView(accountsTitle);
        JSONObject active=activeAccount();
        for(JSONObject a:accounts){
            boolean selected=a.optString("id").equals(selectedAccount);
            LinearLayout account=column();account.setBackground(shape(selected?WALLET_ACTIVE:PANEL,18,selected?0:CARD_STROKE));pad(account,18,16,18,16);
            LinearLayout.LayoutParams ap=new LinearLayout.LayoutParams(-1,-2);ap.topMargin=dp(12);content.addView(account,ap);
            LinearLayout r=row();TextView nm=text(a.optString("name"),15,WHITE,true);r.addView(nm,new LinearLayout.LayoutParams(0,-2,1));
            if(selected)r.addView(text("ACTIVE",11,GREEN,true));
            account.addView(r);TextView bal=text(money(currentBalance(a),a.optString("currency","USD")),13,MUTED,false);pad(bal,0,dp(8),0,0);account.addView(bal);
            account.setOnClickListener(v->{selectedAccount=a.optString("id");saveAccounts();render();});
        }
        if(active!=null){
            String currency=active.optString("currency","USD");
            TextView balTitle=text(tr("SOLDE DU COMPTE","ACCOUNT BALANCE","SISA KAONTY"),11,MUTED,true);pad(balTitle,0,dp(24),0,dp(4));content.addView(balTitle);
            FrameLayout main=premiumBalanceCard(active,currency);
            LinearLayout.LayoutParams premiumLp=new LinearLayout.LayoutParams(-1,dp(226));premiumLp.topMargin=dp(12);content.addView(main,premiumLp);
            LinearLayout grid1=row();LinearLayout grid2=row();
            walletMetric(grid1,tr("DÉPÔTS","DEPOSITS","PETRA-BOLA"),money(deposits(active),currency),GREEN);
            walletMetric(grid1,tr("RETRAITS","WITHDRAWALS","FISINTONANA"),money(withdrawals(active),currency),RED);
            walletMetric(grid2,"TRADING P/L",money(active.optDouble("tradingPL"),currency),GREEN);
            walletMetric(grid2,tr("CAPITAL INITIAL","INITIAL CAPITAL","RENIVOLA VOALOHANY"),money(initialCapital(active),currency),WHITE);
            content.addView(grid1);content.addView(grid2);
            TextView settingsTitle=text(tr("PARAMÈTRES DU COMPTE","ACCOUNT SETTINGS","FANDAMINANA KAONTY"),11,MUTED,true);pad(settingsTitle,0,dp(26),0,dp(4));content.addView(settingsTitle);
            LinearLayout settings=column();
            EditText editName=walletField(settings,tr("Nom du compte","Account name","Anaran-kaonty"),active.optString("name"),InputType.TYPE_CLASS_TEXT);
            EditText editInitial=walletField(settings,tr("Solde initial","Initial balance","Renivola voalohany"),String.format(Locale.US,"%.2f",initialCapital(active)),InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL);
            EditText editCurrency=walletField(settings,tr("Devise (USD, EUR…)","Currency (USD, EUR…)","Vola (USD, EUR…)"),currency,InputType.TYPE_CLASS_TEXT);
            content.addView(settings);
            TextView save=button(tr("ENREGISTRER LE COMPTE","SAVE ACCOUNT","TEHIRIZO NY KAONTY"),GREEN);save.setTextColor(0xFF071A19);
            LinearLayout.LayoutParams sv=new LinearLayout.LayoutParams(-1,dp(56));sv.topMargin=dp(16);content.addView(save,sv);
            save.setOnClickListener(v->{try{String n=editName.getText().toString().trim(),cur=editCurrency.getText().toString().trim().toUpperCase(Locale.ROOT);double initial=Double.parseDouble(editInitial.getText().toString().trim());if(n.isEmpty()||cur.isEmpty()||initial<0)throw new Exception();active.put("name",n);active.put("currency",cur);active.put("initialBalance",initial);saveAccounts();render();Toast.makeText(this,tr("Compte enregistré","Account saved","Kaonty voatahiry"),Toast.LENGTH_SHORT).show();}catch(Exception ex){Toast.makeText(this,tr("Vérifie les informations","Check the account details","Jereo ny angona"),Toast.LENGTH_SHORT).show();}});
        }
        TextView createTitle=text(tr("CRÉER UN AUTRE COMPTE","CREATE ANOTHER ACCOUNT","MAMORONA KAONTY HAFA"),11,MUTED,true);pad(createTitle,0,dp(26),0,dp(4));content.addView(createTitle);
        TextView hint=text(tr("Garde tes anciens trades en sécurité et démarre un compte séparé.","Keep old trades safe and start a separate account.","Tehirizo ny trade taloha ary manomboha kaonty misaraka."),12,MUTED,false);pad(hint,0,dp(14),0,dp(4));content.addView(hint);
        LinearLayout create=column();
        EditText newName=walletField(create,tr("Nom du nouveau compte","New account name","Anaran-kaonty vaovao"),"",InputType.TYPE_CLASS_TEXT);
        EditText newInitial=walletField(create,tr("Solde de départ","Starting balance","Renivola fanombohana"),"",InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL);
        EditText newCurrency=walletField(create,tr("Devise","Currency","Vola"),"USD",InputType.TYPE_CLASS_TEXT);
        content.addView(create);
        TextView createBtn=button(tr("CRÉER UN COMPTE","CREATE ACCOUNT","MAMORONA KAONTY"),GREEN);createBtn.setTextColor(0xFF071A19);
        LinearLayout.LayoutParams cb=new LinearLayout.LayoutParams(-1,dp(56));cb.topMargin=dp(16);content.addView(createBtn,cb);
        createBtn.setOnClickListener(v->{try{String n=newName.getText().toString().trim(),cur=newCurrency.getText().toString().trim().toUpperCase(Locale.ROOT);double initial=Double.parseDouble(newInitial.getText().toString().trim());if(n.isEmpty()||cur.isEmpty()||initial<0)throw new Exception();JSONObject a=new JSONObject();a.put("id",UUID.randomUUID().toString());a.put("name",n);a.put("currency",cur);a.put("initialBalance",initial);a.put("balance",initial);a.put("tradingPL",0);a.put("transactions",new JSONArray());accounts.add(a);selectedAccount=a.optString("id");saveAccounts();render();Toast.makeText(this,tr("Nouveau compte créé","New account created","Kaonty vaovao noforonina"),Toast.LENGTH_SHORT).show();}catch(Exception ex){Toast.makeText(this,tr("Remplis correctement les champs","Please complete all fields correctly","Fenoy tsara ny saha"),Toast.LENGTH_SHORT).show();}});
    }
    private FrameLayout premiumBalanceCard(JSONObject account,String currency){
        FrameLayout frame=new FrameLayout(this);
        GradientDrawable premium=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xFF243B52,0xFF111E31,0xFF080F1B});
        premium.setCornerRadius(dp(24));premium.setStroke(dp(1),0xFF52677A);frame.setBackground(premium);
        frame.setClipToOutline(true);
        TextView glow=text("◉",112,0x225CC9C0,true);glow.setGravity(Gravity.CENTER);FrameLayout.LayoutParams gp=new FrameLayout.LayoutParams(dp(150),dp(150),Gravity.RIGHT|Gravity.TOP);gp.rightMargin=dp(-24);gp.topMargin=dp(-28);frame.addView(glow,gp);
        LinearLayout body=column();pad(body,22,18,22,16);frame.addView(body,new FrameLayout.LayoutParams(-1,-1));
        LinearLayout top=row();TextView brand=text("TRADER'S DIARY",11,0xFFE5EDF5,true);brand.setLetterSpacing(.16f);top.addView(brand,new LinearLayout.LayoutParams(0,-2,1));TextView mark=text("VISA",23,0xFFEAF2FF,true);mark.setTypeface(android.graphics.Typeface.create("sans-serif-black",android.graphics.Typeface.BOLD_ITALIC));top.addView(mark);body.addView(top);
        LinearLayout chipRow=row();chipRow.setGravity(Gravity.CENTER_VERTICAL);LinearLayout chip=new LinearLayout(this);chip.setBackground(shape(0xFFC7B58A,7,0xFFE8D9B4));chip.setOrientation(LinearLayout.VERTICAL);chip.setGravity(Gravity.CENTER);pad(chip,0,0,0,0);
        android.graphics.drawable.GradientDrawable chipFill=new android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.TL_BR,new int[]{0xFFE8D6A9,0xFF9E895C});chipFill.setCornerRadius(dp(7));chip.setBackground(chipFill);
        android.widget.FrameLayout chipFrame=new FrameLayout(this);chipFrame.addView(chip,new FrameLayout.LayoutParams(dp(42),dp(31)));
        android.view.View h=new android.view.View(this);h.setBackground(shape(0x66816F4A,1,0));FrameLayout.LayoutParams hp=new FrameLayout.LayoutParams(dp(34),dp(1),Gravity.CENTER);chipFrame.addView(h,hp);
        android.view.View vline=new android.view.View(this);vline.setBackground(shape(0x66816F4A,1,0));FrameLayout.LayoutParams vp=new FrameLayout.LayoutParams(dp(1),dp(25),Gravity.CENTER);chipFrame.addView(vline,vp);
        chipRow.addView(chipFrame);TextView contact=text(")))",17,0xFFB8C7D6,true);pad(contact,12,0,0,0);chipRow.addView(contact);body.addView(chipRow,new LinearLayout.LayoutParams(-1,dp(48)));
        String id=account.optString("id","0000").replaceAll("[^A-Za-z0-9]","");String last=id.length()>4?id.substring(id.length()-4):String.format(Locale.US,"%4s",id).replace(' ','0');
        TextView number=text("••••   ••••   ••••   "+last,14,0xFFD5DFEA,true);number.setLetterSpacing(.10f);pad(number,0,dp(5),0,dp(4));body.addView(number);
        TextView label=text(tr("SOLDE DISPONIBLE","AVAILABLE BALANCE","SISA AZO AMPIASAINA"),9,0xFF9FB1C3,true);pad(label,0,dp(2),0,0);body.addView(label);
        TextView amount=text(money(currentBalance(account),currency),27,0xFFFFFFFF,true);amount.setMaxLines(1);amount.setTextSize(27);amount.setLetterSpacing(-.02f);pad(amount,0,dp(1),0,0);body.addView(amount);
        LinearLayout bottom=row();bottom.setGravity(Gravity.CENTER_VERTICAL);TextView owner=text(account.optString("name","TRADING ACCOUNT").toUpperCase(Locale.ROOT),9,0xFFB7C5D3,true);owner.setMaxLines(1);owner.setEllipsize(android.text.TextUtils.TruncateAt.END);bottom.addView(owner,new LinearLayout.LayoutParams(0,-2,1));TextView type=text("PREMIUM",8,0xFFD8C69D,true);type.setLetterSpacing(.18f);bottom.addView(type);body.addView(bottom,new LinearLayout.LayoutParams(-1,0,1));
        return frame;
    }
    private void walletMetric(LinearLayout parent,String label,String value,int color){
        LinearLayout box=column();box.setBackground(shape(WALLET_PANEL,20,0));pad(box,14,18,10,18);
        TextView l=text(label,10,MUTED,true);box.addView(l);TextView v=text(value,20,color,true);pad(v,0,dp(18),0,0);box.addView(v);
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);p.setMargins(dp(0),dp(12),dp(8),0);parent.addView(box,p);
    }
    private void addAccountDialog(){
        LinearLayout box=column();EditText name=field(tr("Nom du compte (ex. FTMO, réel, démo)","Account name (e.g. FTMO, live, demo)","Anaran-kaonty (oh: FTMO, réel, démo)"),InputType.TYPE_CLASS_TEXT);EditText currency=field(tr("Devise (USD, EUR, MGA…)","Currency (USD, EUR, MGA…)","Vola (USD, EUR, MGA…)"),InputType.TYPE_CLASS_TEXT);EditText balance=field(tr("Solde initial","Initial balance","Renivola voalohany"),InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL);box.addView(name);box.addView(currency);box.addView(balance);
        new android.app.AlertDialog.Builder(this).setTitle(tr("Nouveau compte","New account","Kaonty vaovao")).setView(box).setNegativeButton(tr("Annuler","Cancel","Aoka ihany"),null).setPositiveButton(tr("Créer","Create","Mamorona"),(d,w)->{try{if(name.getText().toString().trim().isEmpty())return;JSONObject a=new JSONObject();a.put("id",UUID.randomUUID().toString());a.put("name",name.getText().toString().trim());a.put("currency",currency.getText().toString().trim().isEmpty()?"USD":currency.getText().toString().trim().toUpperCase(Locale.ROOT));a.put("balance",Double.parseDouble(balance.getText().toString().isEmpty()?"0":balance.getText().toString()));a.put("initialBalance",a.optDouble("balance"));a.put("tradingPL",0.0);a.put("transactions",new JSONArray());accounts.add(a);selectedAccount=a.optString("id");saveAccounts();render();}catch(Exception ex){Toast.makeText(this,tr("Solde invalide","Invalid balance","Tsy mety ny renivola"),Toast.LENGTH_SHORT).show();}}).show();
    }
    private void transactionDialog(boolean deposit){
        JSONObject a=activeAccount();if(a==null)return;EditText amount=field(tr("Montant","Amount","Vola"),InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL);EditText note=field(tr("Note (facultatif)","Note (optional)","Fanamarihana (tsy voatery)"),InputType.TYPE_CLASS_TEXT);LinearLayout box=column();box.addView(amount);box.addView(note);
        new android.app.AlertDialog.Builder(this).setTitle(deposit?tr("Ajouter un dépôt","Add deposit","Hanampy petra-bola"):tr("Effectuer un retrait","Make a withdrawal","Haka vola")).setView(box).setNegativeButton(tr("Annuler","Cancel","Aoka ihany"),null).setPositiveButton(tr("Valider","Confirm","Hamarino"),(d,w)->{try{double value=Double.parseDouble(amount.getText().toString());if(value<=0)throw new Exception();double old=a.optDouble("balance");if(!deposit&&value>old){Toast.makeText(this,tr("Solde insuffisant","Insufficient balance","Tsy ampy ny vola"),Toast.LENGTH_LONG).show();return;}a.put("balance",old+(deposit?value:-value));if(!a.has("initialBalance"))a.put("initialBalance",old);JSONArray arr=a.optJSONArray("transactions");if(arr==null)arr=new JSONArray();JSONObject t=new JSONObject();t.put("type",deposit?"Dépôt":"Retrait");t.put("amount",value);t.put("date",new SimpleDateFormat("yyyy-MM-dd HH:mm",Locale.getDefault()).format(new Date()));t.put("note",note.getText().toString());arr.put(t);a.put("transactions",arr);saveAccounts();render();}catch(Exception ex){Toast.makeText(this,tr("Montant invalide","Invalid amount","Tsy mety ny vola"),Toast.LENGTH_SHORT).show();}}).show();
    }
    private void settings(){
        header(tr("PERSONNALISATION","PERSONALIZATION","FANARAHANA"),tr("Paramètres","Settings","Fikirana"),tr("Adapte l'application à tes préférences.","Customize the app to your preferences.","Amboary araka ny safidinao ny rindranasa."));
        LinearLayout theme=card(content);theme.addView(text(tr("THÈME DE L'APPLICATION","APP THEME","LOHAHEVITRA"),13,WHITE,true));Spinner themes=spinner(new String[]{tr("Sombre","Dark","Maizina"),tr("Clair","Light","Mazava")});themes.setSelection(prefs.getString("theme","Dark").equals("Light")?1:0);theme.addView(themes);themes.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){public void onNothingSelected(android.widget.AdapterView<?> p){}public void onItemSelected(android.widget.AdapterView<?> p,View v,int pos,long id){String value=pos==1?"Light":"Dark";if(!prefs.getString("theme","Dark").equals(value)){prefs.edit().putString("theme",value).apply();applyTheme();getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(NAV_BG);if(root!=null)root.setBackgroundColor(BG);if(nav!=null)nav.setBackgroundColor(NAV_BG);render();}}});
        LinearLayout language=card(content);language.addView(text(tr("LANGUE / LANGUAGE","LANGUAGE","TENY"),13,WHITE,true));language.addView(text(tr("Choisir la langue de l’application","Choose app language","Safidio ny teny ampiasaina"),12,MUTED,false));Spinner langs=spinner(new String[]{"Français","English","Malagasy"});String current=lang();langs.setSelection(current.equals("English")?1:current.equals("Malagasy")?2:0);language.addView(langs,new LinearLayout.LayoutParams(-1,dp(52)));langs.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){public void onNothingSelected(android.widget.AdapterView<?> p){}public void onItemSelected(android.widget.AdapterView<?> p,View v,int pos,long id){String value=pos==1?"English":pos==2?"Malagasy":"Français";if(!lang().equals(value)){prefs.edit().putString("language",value).apply();render();}}});
        LinearLayout data=card(content);data.addView(text(tr("DONNÉES ET SAUVEGARDE","DATA & BACKUP","ANGONA SY TAHIRY"),13,WHITE,true));data.addView(text(tr("Exporte ou restaure tous tes trades, comptes et préférences dans un fichier JSON. Choisis Google Drive dans le sélecteur Android pour conserver une copie en ligne.","Export or restore all your trades, accounts and preferences as a JSON file. Choose Google Drive in the Android file picker to keep an online copy.","Avoahy na avereno ny trades, kaonty ary safidy ao anaty rakitra JSON. Safidio ny Google Drive ao amin'ny fisafidianana rakitra Android mba hitahirizana azy an-tserasera."),12,MUTED,false));
        TextView export=button(tr("EXPORTER EN JSON","EXPORT JSON","AVOAKA JSON"),GREEN);export.setTextColor(0xFF071A19);LinearLayout.LayoutParams ep=new LinearLayout.LayoutParams(-1,dp(50));ep.topMargin=dp(14);data.addView(export,ep);export.setOnClickListener(v->exportJson());
        TextView imp=button(tr("IMPORTER UN JSON","IMPORT JSON","HAMPIDITRA JSON"),0xFF263F50);LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(-1,dp(50));ip.topMargin=dp(10);data.addView(imp,ip);imp.setOnClickListener(v->importJson());
        LinearLayout info=card(content);info.addView(text(tr("STOCKAGE LOCAL","LOCAL STORAGE","FITAHIRIZANA AN-TOERANA"),13,WHITE,true));info.addView(text(tr("Les données restent enregistrées sur cet appareil. Fais régulièrement une sauvegarde JSON dans Google Drive pour éviter toute perte.","Your data stays on this device. Regularly save a JSON backup to Google Drive to avoid losing it.","Mijanona ato amin'ity finday ity ny angona. Manaova tahiry JSON ao amin'ny Google Drive matetika mba tsy ho very."),12,MUTED,false));
    }
    private JSONObject createBackup() throws Exception {
        JSONObject backup=new JSONObject();backup.put("app","TradersDiary");backup.put("formatVersion",1);backup.put("createdAt",new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssZ",Locale.US).format(new Date()));
        JSONArray tradeArray=new JSONArray();for(JSONObject trade:trades)tradeArray.put(new JSONObject(trade.toString()));
        JSONArray accountArray=new JSONArray();for(JSONObject account:accounts)accountArray.put(new JSONObject(account.toString()));
        backup.put("trades",tradeArray);backup.put("accounts",accountArray);backup.put("selectedAccount",selectedAccount);
        JSONObject settings=new JSONObject();settings.put("theme",prefs.getString("theme","Dark"));settings.put("language",prefs.getString("language","Français"));backup.put("settings",settings);return backup;
    }
    private void exportJson(){
        try{Intent intent=new Intent(Intent.ACTION_CREATE_DOCUMENT);intent.addCategory(Intent.CATEGORY_OPENABLE);intent.setType("application/json");intent.putExtra(Intent.EXTRA_TITLE,"traders-diary-backup-"+new SimpleDateFormat("yyyyMMdd-HHmm",Locale.US).format(new Date())+".json");startActivityForResult(intent,REQUEST_EXPORT_JSON);}
        catch(Exception e){Toast.makeText(this,tr("Impossible d'ouvrir le sélecteur de fichiers","Could not open the file picker","Tsy afaka nanokatra fisafidianana rakitra"),Toast.LENGTH_LONG).show();}
    }
    private void importJson(){
        try{Intent intent=new Intent(Intent.ACTION_OPEN_DOCUMENT);intent.addCategory(Intent.CATEGORY_OPENABLE);intent.setType("application/json");startActivityForResult(intent,REQUEST_IMPORT_JSON);}
        catch(Exception e){Toast.makeText(this,tr("Impossible d'ouvrir le sélecteur de fichiers","Could not open the file picker","Tsy afaka nanokatra fisafidianana rakitra"),Toast.LENGTH_LONG).show();}
    }
    @Override protected void onActivityResult(int requestCode,int resultCode,Intent data){
        super.onActivityResult(requestCode,resultCode,data);if(resultCode!=RESULT_OK||data==null||data.getData()==null)return;Uri uri=data.getData();
        if(requestCode==REQUEST_EXPORT_JSON){try(OutputStream out=getContentResolver().openOutputStream(uri)){if(out==null)throw new Exception("No output stream");out.write(createBackup().toString(2).getBytes(StandardCharsets.UTF_8));out.flush();Toast.makeText(this,tr("Sauvegarde JSON exportée","JSON backup exported","Voatahiry JSON nalaina"),Toast.LENGTH_LONG).show();}catch(Exception e){Toast.makeText(this,tr("Échec de l'exportation","Export failed","Tsy nahomby ny famoahana"),Toast.LENGTH_LONG).show();}}
        else if(requestCode==REQUEST_IMPORT_JSON){try(InputStream in=getContentResolver().openInputStream(uri)){if(in==null)throw new Exception("No input stream");java.io.ByteArrayOutputStream buffer=new java.io.ByteArrayOutputStream();byte[] chunk=new byte[8192];int n;while((n=in.read(chunk))!=-1)buffer.write(chunk,0,n);JSONObject backup=new JSONObject(new String(buffer.toByteArray(),StandardCharsets.UTF_8));JSONArray importedTrades=backup.optJSONArray("trades"),importedAccounts=backup.optJSONArray("accounts");if(!"TradersDiary".equals(backup.optString("app"))||backup.optInt("formatVersion")!=1||importedTrades==null||importedAccounts==null||importedAccounts.length()==0)throw new Exception("Invalid backup");for(int i=0;i<importedTrades.length();i++)if(importedTrades.optJSONObject(i)==null)throw new Exception("Invalid trade");for(int i=0;i<importedAccounts.length();i++)if(importedAccounts.optJSONObject(i)==null)throw new Exception("Invalid account");new android.app.AlertDialog.Builder(this).setTitle(tr("Restaurer cette sauvegarde ?","Restore this backup?","Avereno ity tahiry ity?")).setMessage(tr("Les données actuelles (trades et comptes) seront remplacées par celles du fichier. Cette action ne peut pas être annulée.","Current data (trades and accounts) will be replaced by the file contents. This cannot be undone.","Hosoloina amin'ny ao anaty rakitra ny angona ankehitriny (trade sy kaonty). Tsy azo averina ity hetsika ity.")).setNegativeButton(tr("Annuler","Cancel","Aoka ihany"),null).setPositiveButton(tr("Restaurer","Restore","Avereno"),(dialog,which)->{try{trades.clear();for(int i=0;i<importedTrades.length();i++){JSONObject item=importedTrades.optJSONObject(i);if(item==null)throw new Exception("Invalid trade");trades.add(new JSONObject(item.toString()));}accounts.clear();for(int i=0;i<importedAccounts.length();i++){JSONObject item=importedAccounts.optJSONObject(i);if(item==null)throw new Exception("Invalid account");accounts.add(new JSONObject(item.toString()));}if(accounts.isEmpty())throw new Exception("No accounts");selectedAccount=backup.optString("selectedAccount",accounts.get(0).optString("id"));boolean found=false;for(JSONObject account:accounts)if(account.optString("id").equals(selectedAccount))found=true;if(!found)selectedAccount=accounts.get(0).optString("id");JSONObject settings=backup.optJSONObject("settings");SharedPreferences.Editor editor=prefs.edit().putString("trades",toArray(trades).toString()).putString("accounts",toArray(accounts).toString()).putString("selected_account",selectedAccount);if(settings!=null){editor.putString("theme",settings.optString("theme","Dark"));editor.putString("language",settings.optString("language","Français"));}editor.apply();applyTheme();getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(NAV_BG);render();Toast.makeText(this,tr("Sauvegarde restaurée","Backup restored","Naverina ny tahiry"),Toast.LENGTH_LONG).show();}catch(Exception ex){Toast.makeText(this,tr("La sauvegarde est invalide","The backup is invalid","Tsy mety ilay tahiry"),Toast.LENGTH_LONG).show();}}).show();}catch(Exception e){Toast.makeText(this,tr("Fichier JSON invalide ou illisible","Invalid or unreadable JSON file","Tsy mety na tsy azo vakina ilay rakitra JSON"),Toast.LENGTH_LONG).show();}}
    }
    private JSONArray toArray(ArrayList<JSONObject> items){JSONArray array=new JSONArray();for(JSONObject item:items)array.put(item);return array;}
    private void more(){
        header("ESPACE PERSONNEL","Plus","Outils et préférences.");
        TextView analyticsButton=button("◫  "+tr("ANALYSES & PERFORMANCE","ANALYTICS & PERFORMANCE","FANDINIHANA"),0xFF263F50);content.addView(analyticsButton);analyticsButton.setOnClickListener(v->{page="Analyses";render();});
        TextView settingsButton=button("⚙  "+tr("PARAMÈTRES","SETTINGS","FIKIRANA"),0xFF263F50);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(12);content.addView(settingsButton,p);settingsButton.setOnClickListener(v->{page="Paramètres";render();});
        TextView walletButton=button("◈  "+tr("MON PORTEFEUILLE","MY WALLET","KAONTIKO"),0xFF263F50);LinearLayout.LayoutParams q=new LinearLayout.LayoutParams(-1,-2);q.topMargin=dp(12);content.addView(walletButton,q);walletButton.setOnClickListener(v->{page="Portefeuille";render();});
    }
    private int countWins(){int n=0;for(JSONObject o:trades)if(o.optString("result").equals("Gagnant"))n++;return n;}
    private int countLosses(){int n=0;for(JSONObject o:trades)if(o.optString("result").equals("Perdant"))n++;return n;}
    private int ruleCount(){int n=0;for(JSONObject o:trades)if(!o.optString("notes").isEmpty())n++;return n;}
    private void loadTrades(){try{JSONArray a=new JSONArray(prefs.getString("trades","[]"));for(int i=0;i<a.length();i++)trades.add(a.getJSONObject(i));}catch(Exception ignored){}}
    private void saveTrades(){JSONArray a=new JSONArray();for(JSONObject o:trades)a.put(o);prefs.edit().putString("trades",a.toString()).apply();}

    // Animated brand intro: kept independent from the app interface.
    private final class SplashView extends View {
        private final Bitmap logo; private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG), logoPaint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG); private final RectF logoRect=new RectF(); private final float density=getResources().getDisplayMetrics().density; private ValueAnimator animator; private float progress=0f;
        SplashView(){super(MainActivity.this);setLayerType(View.LAYER_TYPE_SOFTWARE,null);logo=BitmapFactory.decodeResource(getResources(),R.drawable.traders_diary_logo);setBackgroundColor(BG);animator=ValueAnimator.ofFloat(0f,1f);animator.setDuration(2600);animator.setRepeatCount(ValueAnimator.INFINITE);animator.setInterpolator(new LinearInterpolator());animator.addUpdateListener(a->{progress=(float)a.getAnimatedValue();invalidate();});animator.start();}
        void stopAnimation(){if(animator!=null){animator.cancel();animator=null;}}
        private float d(float v){return v*density;}
        @Override protected void onDraw(Canvas c){super.onDraw(c);float w=getWidth(),h=getHeight();if(w<=0||h<=0)return;
            p.setShader(new LinearGradient(0,0,w*.75f,h,0xFF17232B,BG,Shader.TileMode.CLAMP));c.drawRect(0,0,w,h,p);p.setShader(null);
            p.setColor(0x182E4655);Path panel=new Path();panel.moveTo(0,0);panel.lineTo(w*.43f,0);panel.lineTo(0,h*.36f);panel.close();c.drawPath(panel,p);p.setColor(0x102B3E4B);panel.reset();panel.moveTo(w,h);panel.lineTo(w*.58f,h);panel.lineTo(w,h*.70f);panel.close();c.drawPath(panel,p);
            p.setStrokeWidth(d(1));for(int i=-2;i<7;i++){float x=i*w*.23f+progress*w*.12f;p.setColor(0x243B5968);c.drawLine(x,0,x-h*.48f,h,p);}p.setColor(0x182D4552);c.drawLine(0,h*.38f,w,h*.38f,p);c.drawLine(0,h*.62f,w,h*.62f,p);
            p.setColor(0x172F4853);for(int i=1;i<5;i++){float y=h*(.36f+i*.055f);c.drawLine(w*.10f,y,w*.90f,y,p);}for(int i=1;i<7;i++){float x=w*(.12f+i*.12f);c.drawLine(x,h*.36f,x,h*.64f,p);}
            float[] heights={.12f,.18f,.15f,.23f,.20f,.27f,.24f,.31f,.28f,.35f,.32f};for(int i=0;i<heights.length;i++){float x=w*(.17f+i*.066f),base=h*.60f,top=base-h*heights[i];p.setColor(i%3==0?0x163A6872:0x163D4B5A);p.setStrokeWidth(d(1.2f));c.drawLine(x,top-d(12),x,base+d(10),p);p.setColor(0x1E51616D);c.drawRoundRect(x-d(4),top,x+d(4),base-d(5),d(3),d(3),p);}
            for(int i=0;i<3;i++){float shift=(progress+i*.34f)%1f,x=shift*(w+h*.55f)-h*.25f;p.setShader(new LinearGradient(x,0,x-h*.18f,h*.30f,new int[]{0x00000000,0x183E6070,0x00000000},null,Shader.TileMode.CLAMP));c.drawRect(x-h*.10f,0,x+h*.10f,h*.72f,p);p.setShader(null);}
            if(logo!=null){float side=Math.min(w*.88f,h*.48f),left=(w-side)/2f,top=(h-side)/2f;logoRect.set(left,top,left+side,top+side);c.drawBitmap(logo,null,logoRect,logoPaint);}
            float center=w*(.12f+progress*.76f),y=h*.565f;p.setShader(new LinearGradient(center-w*.18f,y,center+w*.18f,y,new int[]{0x00000000,0x334A9CCB,0xDDF0FAFF,0x334A9CCB,0x00000000},new float[]{0f,.35f,.5f,.65f,1f},Shader.TileMode.CLAMP));c.drawRect(center-w*.20f,y-d(1),center+w*.20f,y+d(1),p);p.setShader(null);p.setColor(0x884ABCEB);p.setShadowLayer(d(13),0,0,0xFF4ABCEB);c.drawCircle(center,y,d(2.2f),p);p.clearShadowLayer();
            float pulse=(float)(.55f+.45f*Math.sin(progress*Math.PI*2));triangle(c,w*.88f,h*.375f,d(8),true,(int)(pulse*210));triangle(c,w*.12f,h*.625f,d(8),false,(int)(pulse*210));
        }
        private void triangle(Canvas c,float x,float y,float s,boolean up,int alpha){Path t=new Path();if(up){t.moveTo(x,y-s);t.lineTo(x-s,y+s);t.lineTo(x+s,y+s);}else{t.moveTo(x,y+s);t.lineTo(x-s,y-s);t.lineTo(x+s,y-s);}t.close();int color=up?0xFF1FE0A4:0xFFFF484E;p.setColor((Math.max(0,Math.min(255,alpha))<<24)|(color&0xFFFFFF));p.setShadowLayer(d(9),0,0,color);c.drawPath(t,p);p.clearShadowLayer();}
    }
}