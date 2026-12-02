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
    private String periodFilter="All time";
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
        prefs=getSharedPreferences("traders_diary",MODE_PRIVATE); periodFilter=prefs.getString("analytics_period","All time"); applyTheme(); loadTrades(); loadAccounts();
        splash=new SplashView(); setContentView(splash);
        splash.postDelayed(()->{splash.stopAnimation(); showApp();},4000);
    }
    @Override protected void onDestroy(){if(splash!=null)splash.stopAnimation();super.onDestroy();}
    private void applyTheme(){
        boolean light=prefs!=null && prefs.getString("theme","Dark").equals("Light");
        if(light){BG=0xFFF1F4F6;PANEL=0xFFFFFFFF;PANEL2=0xFFE8EEF2;WHITE=0xFF17232B;MUTED=0xFF60717C;BLUE=0xFF286B9A;GREEN=0xFF087F62;RED=0xFFD64B55;NAV_BG=0xFFE5EBEF;HERO=0xFFDCEBE8;HERO_TEXT=0xFF315D56;CARD_STROKE=0xFFD5DEE4;WALLET_PANEL=0xFFE7EDF5;WALLET_ACTIVE=0xFFDCEFEA;}
        else{BG=0xFF0A1116;PANEL=0xFF121E26;PANEL2=0xFF182630;WHITE=0xFFEAF0F4;MUTED=0xFF8FA1AD;BLUE=0xFF5C9CCB;GREEN=0xFF20D6A0;RED=0xFFFF626A;NAV_BG=0xFF101A21;HERO=0xFF172B38;HERO_TEXT=0xFFA9C2D2;CARD_STROKE=0xFF233541;WALLET_PANEL=0xFF171E30;WALLET_ACTIVE=0xFF102A29;}
    }
    private String lang(){return prefs==null?"English":prefs.getString("language","English");}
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
        addSessionTicker();
        LinearLayout balance=card(content);balance.setBackground(shape(HERO,16,CARD_STROKE));
        balance.addView(text(tr("RÉSUMÉ DE TON JOURNAL","JOURNAL SUMMARY","FAMINTINANA NY DIARY"),10,HERO_TEXT,true));
        ArrayList<JSONObject> visible=currentTrades();\n        TextView total=text(String.valueOf(visible.size()),32,WHITE,true);pad(total,0,8,0,0);balance.addView(total);
        balance.addView(text(tr("Trades enregistrés","Trades recorded","Trades voatahiry"),12,MUTED,false));
        LinearLayout stats=row();stats.setPadding(0,dp(15),0,0);
        stat(stats,tr("GAGNANTS","WINS","FANDRESENA"),String.valueOf(countWins()),GREEN);stat(stats,tr("PERDANTS","LOSSES","FAHAresena"),String.valueOf(countLosses()),RED);stat(stats,tr("RÈGLES","RULES","FITSIPIKA"),String.valueOf(ruleCount()),BLUE);balance.addView(stats);
        section(content,tr("Accès rapide","Quick access","Fidirana haingana"),tr("Enregistre chaque décision, pas seulement le résultat.","Record every decision, not just the result.","Raketo ny fanapahan-kevitra rehetra."));
        TextView add=button("+  "+tr("NOUVEAU TRADE","NEW TRADE","TRADE VAOVAO"),0xFF176B62);LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-1,-2);bp.topMargin=dp(12);content.addView(add,bp);add.setOnClickListener(v->{page="Ajouter";render();});
        LinearLayout recent=card(content);recent.addView(text(tr("DERNIERS TRADES","RECENT TRADES","TRADES FARANY"),11,BLUE,true));
        if(trades.isEmpty())recent.addView(text(tr("Aucun trade pour le moment. Ton historique apparaîtra ici.","No trades yet. Your history will appear here.","Tsy mbola misy trade. Hiseho eto ny tantaranao."),13,MUTED,false));
        else for(int i=Math.max(0,visible.size()-3);i<visible.size();i++)tradeLine(recent,visible.get(i));
        LinearLayout bb=card(content);bb.addView(text(tr("CHECKLIST BBMA","BBMA CHECKLIST","LISITRA BBMA"),14,WHITE,true));bb.addView(text("HTF : CSM · CSD · CSA\nTF1 : CSM · CSD · MID BB\nTF2 : ExtA · ExtB · AdvE · Magic E\nTF3 : MLV · Flat BB\n"+tr("Stochastic : surachat · survente · divergence","Stochastic: overbought · oversold · divergence","Stochastic: overbought · oversold · divergence"),12,MUTED,false));
    }
    private void addSessionTicker(){
        LinearLayout line=row();
        line.setGravity(Gravity.CENTER_VERTICAL);
        pad(line,0,dp(12),0,dp(10));
        TextView dot=text("●",9,GREEN,true);
        dot.setGravity(Gravity.CENTER);
        line.addView(dot);
        TextView label=text(tr("SESSION ACTIVE","ACTIVE SESSION","SESSION MISOKATRA"),9,MUTED,true);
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
        if(active.length()>0)return active.toString();
        if(next==null)return tr("Aucune session","No session","Tsy misy session");
        return tr("PROCHAINE  ·  ","NEXT  ·  ","MANARAKA  ·  ")+next.name+"  "+countdown(next.target-now);
    }
    private void stat(LinearLayout parent,String name,String value,int color){
        LinearLayout box=column();box.addView(text(value,22,color,true));box.addView(text(name,9,MUTED,true));parent.addView(box,new LinearLayout.LayoutParams(0,-2,1));
    }

    private void addPeriodFilter(LinearLayout parent){
        LinearLayout box=card(parent);
        box.addView(text(tr("PÉRIODE D’ANALYSE","ANALYSIS PERIOD","FOTOANA DADINIHANA"),10,MUTED,true));
        String[] options={tr("Tout l’historique","All time","Tantara rehetra"),tr("Aujourd’hui","Today","Androany"),tr("Cette semaine","This week","Amin’ity herinandro ity"),tr("Ce mois","This month","Amin’ity volana ity"),tr("3 derniers mois","Last 3 months","3 volana farany")};
        String[] keys={"All time","Today","This week","This month","Last 3 months"};
        int selected=0;for(int i=0;i<keys.length;i++)if(keys[i].equals(periodFilter))selected=i;
        Spinner filter=spinner(options);filter.setSelection(selected);box.addView(filter,new LinearLayout.LayoutParams(-1,dp(48)));
        filter.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){
            public void onNothingSelected(android.widget.AdapterView<?> p){}
            public void onItemSelected(android.widget.AdapterView<?> p,View v,int pos,long id){
                String value=keys[pos];if(!periodFilter.equals(value)){periodFilter=value;prefs.edit().putString("analytics_period",value).apply();render();}
            }
        });
    }
    private ArrayList<JSONObject> currentTrades(){
        ArrayList<JSONObject> out=new ArrayList<>();Calendar now=Calendar.getInstance();Calendar start=(Calendar)now.clone();
        if(periodFilter.equals("Today")){start.set(Calendar.HOUR_OF_DAY,0);start.set(Calendar.MINUTE,0);start.set(Calendar.SECOND,0);start.set(Calendar.MILLISECOND,0);}
        else if(periodFilter.equals("This week")){start.set(Calendar.DAY_OF_WEEK,start.getFirstDayOfWeek());start.set(Calendar.HOUR_OF_DAY,0);start.set(Calendar.MINUTE,0);start.set(Calendar.SECOND,0);start.set(Calendar.MILLISECOND,0);}
        else if(periodFilter.equals("This month")){start.set(Calendar.DAY_OF_MONTH,1);start.set(Calendar.HOUR_OF_DAY,0);start.set(Calendar.MINUTE,0);start.set(Calendar.SECOND,0);start.set(Calendar.MILLISECOND,0);}
        else if(periodFilter.equals("Last 3 months")){start.add(Calendar.MONTH,-3);start.set(Calendar.HOUR_OF_DAY,0);start.set(Calendar.MINUTE,0);start.set(Calendar.SECOND,0);start.set(Calendar.MILLISECOND,0);}
        for(JSONObject o:trades){
            if(periodFilter.equals("All time")){out.add(o);continue;}
            try{Date d=new SimpleDateFormat("yyyy-MM-dd",Locale.US).parse(o.optString("date",""));if(d!=null&&d.getTime()>=start.getTimeInMillis()&&d.getTime()<=now.getTimeInMillis())out.add(o);}catch(Exception ignored){}
        }
        return out;
    }
    private void addStreakAndDiscipline(LinearLayout parent,ArrayList<JSONObject> list){
        ArrayList<JSONObject> chronological=new ArrayList<>(list);
        Collections.sort(chronological,(a,b)->a.optString("date","").compareTo(b.optString("date","")));
        int winRun=0,lossRun=0,longestWin=0,longestLoss=0,current=0;String currentType="";
        for(JSONObject o:chronological){
            String type=isWin(o)?"W":isLoss(o)?"L":"";
            if(type.isEmpty()){winRun=0;lossRun=0;current=0;currentType="";continue;}
            if(type.equals("W")){winRun++;lossRun=0;longestWin=Math.max(longestWin,winRun);}
            else{lossRun++;winRun=0;longestLoss=Math.max(longestLoss,lossRun);}
            current=type.equals("W")?winRun:lossRun;currentType=type;
        }
        LinearLayout streak=card(parent);
        streak.addView(text(tr("SÉRIES DE TRADES","TRADING STREAKS","ANDIAN’NY TRADE"),11,MUTED,true));
        LinearLayout sr=row();sr.setPadding(0,dp(12),0,dp(4));
        sr.addView(rrMetric(tr("PLUS LONGUE SÉRIE WIN","LONGEST WIN STREAK","ANDIAN’NY WIN LAVA INDRINDRA"),String.valueOf(longestWin),GREEN),new LinearLayout.LayoutParams(0,-2,1));
        sr.addView(rrMetric(tr("PLUS LONGUE SÉRIE LOSS","LONGEST LOSS STREAK","ANDIAN’NY LOSS LAVA INDRINDRA"),String.valueOf(longestLoss),RED),new LinearLayout.LayoutParams(0,-2,1));
        sr.addView(rrMetric(tr("SÉRIE ACTUELLE","CURRENT STREAK","ANDIANY ANKEHITRINY"),current==0?"—":current+" "+(currentType.equals("W")?"W":"L"),currentType.equals("W")?GREEN:currentType.equals("L")?RED:MUTED),new LinearLayout.LayoutParams(0,-2,1));
        streak.addView(sr);
        LinearLayout discipline=card(parent);
        discipline.addView(text(tr("DISCIPLINE & RESPECT DU PLAN","DISCIPLINE & PLAN ADHERENCE","FANARAHANA NY DRAFITRA"),11,MUTED,true));
        int compliant=0,nonCompliant=0,compliantWins=0,nonCompliantWins=0;
        for(JSONObject o:list){if(!o.has("rulesRespected"))continue;if(o.optBoolean("rulesRespected")){compliant++;if(isWin(o))compliantWins++;}else{nonCompliant++;if(isWin(o))nonCompliantWins++;}}
        int known=compliant+nonCompliant;
        LinearLayout ds=row();ds.setPadding(0,dp(12),0,dp(5));
        ds.addView(rrMetric(tr("RÈGLES RESPECTÉES","RULES RESPECTED","FITSIPIKA NOHajaina"),compliant+" / "+known, GREEN),new LinearLayout.LayoutParams(0,-2,1));
        ds.addView(rrMetric(tr("NON RESPECTÉES","NOT RESPECTED","TSY NOHAJAINA"),String.valueOf(nonCompliant),RED),new LinearLayout.LayoutParams(0,-2,1));
        ds.addView(rrMetric(tr("TAUX DE RESPECT","ADHERENCE RATE","TAHAM-PANARAHANA"),known==0?"—":String.format(Locale.US,"%.1f%%",compliant*100.0/known),BLUE),new LinearLayout.LayoutParams(0,-2,1));
        discipline.addView(ds);
        LinearLayout wr=row();wr.setPadding(0,dp(8),0,0);
        wr.addView(rrMetric(tr("WIN RATE AVEC RÈGLES","WIN RATE WHEN FOLLOWED","WIN RATE REHEFA NOHajaina"),compliant==0?"—":String.format(Locale.US,"%.1f%%",compliantWins*100.0/compliant),GREEN),new LinearLayout.LayoutParams(0,-2,1));
        wr.addView(rrMetric(tr("WIN RATE SANS RÈGLES","WIN RATE WHEN BROKEN","WIN RATE REHEFA TSY NOHajaina"),nonCompliant==0?"—":String.format(Locale.US,"%.1f%%",nonCompliantWins*100.0/nonCompliant),RED),new LinearLayout.LayoutParams(0,-2,1));
        discipline.addView(wr);
        TextView note=text(tr("Les anciens trades sans réponse sur le respect des règles sont exclus de ces statistiques.","Older trades without a saved rule-adherence answer are excluded from these statistics.","Tsy tafiditra ny trade taloha tsy manana valiny momba ny fanarahana fitsipika."),9,MUTED,false);pad(note,0,dp(8),0,0);discipline.addView(note);
    }

    private void journal(){
        header(tr("HISTORIQUE","HISTORY","TANTARA"),tr("Journal des trades","Trade journal","Diary-n’ny trade"),tr("Tous tes trades, au même endroit.","All your trades in one place.","Ny trade rehetra amin’ny toerana iray."));
        addPeriodFilter(content);
        ArrayList<JSONObject> visible=currentTrades();
        if(visible.isEmpty()){LinearLayout c=card(content);c.addView(text(tr("Aucun trade pour cette période","No trades in this period","Tsy misy trade amin’ity fe-potoana ity"),16,WHITE,true));c.addView(text(tr("Modifie le filtre ou ajoute un trade.","Change the filter or add a trade.","Ovay ny sivana na ampio trade."),13,MUTED,false));}
        for(int i=visible.size()-1;i>=0;i--)tradeLine(card(content),visible.get(i));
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
        EditText pnl=addField(form,tr("P&L RÉALISÉ (USD)","REALIZED P&L (USD)","P&L TENA (USD)"),tr("Ex. 120.50 ou -45.00","e.g. 120.50 or -45.00","Ohatra 120.50 na -45.00"),InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL|InputType.TYPE_NUMBER_FLAG_SIGNED);
        TextView sess=text(tr("SESSION","SESSION","FOTOANA"),11,MUTED,true);pad(sess,0,12,0,5);form.addView(sess);Spinner session=spinner(new String[]{tr("Asiatique","Asian","Azia"),"London","New York",tr("Autre","Other","Hafa")});form.addView(session);
        TextView result=text(tr("RÉSULTAT","RESULT","VOKATRA"),11,MUTED,true);pad(result,0,12,0,5);form.addView(result);Spinner outcome=spinner(new String[]{tr("En attente","Pending","Miandry"),tr("Gagnant","Win","Fandresena"),tr("Perdant","Loss","Faharesena"),"Break-even"});form.addView(outcome);
        EditText before=addField(form,tr("ÉTAT D'ESPRIT AVANT","MINDSET BEFORE","TOE-TSAINA TALOHAN'NY"),tr("Calme, stressé, impatient…","Calm, stressed, impatient…","Tony, mitebiteby, maika…"),InputType.TYPE_CLASS_TEXT);
        EditText after=addField(form,tr("ÉTAT D'ESPRIT APRÈS","MINDSET AFTER","TOE-TSAINA AORIAN'NY"),tr("Serein, frustré, satisfait…","Calm, frustrated, satisfied…","Tony, kivy, afa-po…"),InputType.TYPE_CLASS_TEXT);
        TextView check=text(tr("ANALYSE BBMA","BBMA ANALYSIS","FANDINIHANA BBMA"),14,WHITE,true);pad(check,0,18,0,4);form.addView(check);
        String[] checklist={"HTF — CSM","HTF — CSD","HTF — CSA","TF1 — CSM","TF1 — CSD","TF1 — MID BB","TF2 — ExtA","TF2 — ExtB","TF2 — AdvE","TF2 — Magic E","TF3 — MLV","TF3 — Flat BB","Stochastic — Survente","Stochastic — Surachat","Stochastic — Divergence"};
        ArrayList<CheckBox> checks=new ArrayList<>();
        for(String s:checklist){CheckBox cb=new CheckBox(this);cb.setText(s);cb.setTextColor(MUTED);cb.setTextSize(12);checks.add(cb);form.addView(cb);}
        CheckBox rulesRespected=new CheckBox(this);rulesRespected.setText(tr("Règles du plan respectées","Trading plan rules respected","Nohajaina ny fitsipika"));rulesRespected.setTextColor(WHITE);rulesRespected.setTextSize(13);pad(rulesRespected,0,dp(12),0,0);form.addView(rulesRespected);
        EditText note=addField(form,tr("NOTES / RESPECT DES RÈGLES","NOTES / RULES FOLLOWED","FANAMARIHANA / FANARAHANA FITSIPIKA"),tr("Setup, confirmation, erreurs…","Setup, confirmation, mistakes…","Setup, fanamafisana, hadisoana…"),InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        EditText beforeShot=addField(form,tr("SCREENSHOT AVANT (LIEN DRIVE)","BEFORE SCREENSHOT (DRIVE LINK)","SARY ALOHAN'NY (ROHY DRIVE)"),tr("Coller le lien Google Drive","Paste Google Drive link","Apetaho ny rohy Google Drive"),InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_URI);
        EditText afterShot=addField(form,tr("SCREENSHOT APRÈS (LIEN DRIVE)","AFTER SCREENSHOT (DRIVE LINK)","SARY AORIAN'NY (ROHY DRIVE)"),tr("Coller le lien Google Drive","Paste Google Drive link","Apetaho ny rohy Google Drive"),InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_URI);
        TextView save=button(tr("ENREGISTRER LE TRADE","SAVE TRADE","TEHIRIZO NY TRADE"),0xFF176B62);LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(-1,dp(50));sp.topMargin=dp(20);form.addView(save,sp);
        save.setOnClickListener(v->{
            if(symbol.getText().toString().trim().isEmpty()){symbol.setError(tr("Indique la paire ou l'actif","Enter a pair or asset","Ampidiro ny pair na fananana"));return;}
            try{
                JSONObject o=new JSONObject();o.put("date",date.getText().toString());o.put("symbol",symbol.getText().toString());o.put("direction",direction.getSelectedItem().toString());o.put("entry",entry.getText().toString());o.put("tp",tp.getText().toString());o.put("sl",sl.getText().toString());o.put("pnl",parseNum(pnl.getText().toString()));o.put("session",session.getSelectedItem().toString());o.put("result",outcome.getSelectedItem().toString());o.put("before",before.getText().toString());o.put("after",after.getText().toString());o.put("notes",note.getText().toString());o.put("rulesRespected",rulesRespected.isChecked());o.put("shotBefore",beforeShot.getText().toString());o.put("shotAfter",afterShot.getText().toString());
                JSONArray arr=new JSONArray();for(CheckBox cb:checks)if(cb.isChecked())arr.put(cb.getText().toString());o.put("bbma",arr);
                trades.add(o);saveTrades();page="Journal";render();Toast.makeText(this,tr("Trade enregistré","Trade saved","Voatahiry ny trade"),Toast.LENGTH_SHORT).show();
            }catch(Exception ex){Toast.makeText(this,tr("Erreur d'enregistrement","Save error","Nisy hadisoana tamin'ny fitahirizana"),Toast.LENGTH_SHORT).show();}
        });
    }
    private Spinner spinner(String[] items){
        Spinner s=new Spinner(this);ArrayAdapter<String>a=new ArrayAdapter<String>(this,android.R.layout.simple_spinner_item,items){@Override public View getView(int p,View c,android.view.ViewGroup g){TextView t=(TextView)super.getView(p,c,g);t.setTextColor(WHITE);t.setTextSize(13);return t;}@Override public View getDropDownView(int p,View c,android.view.ViewGroup g){TextView t=(TextView)super.getDropDownView(p,c,g);t.setTextColor(WHITE);t.setBackgroundColor(PANEL);t.setPadding(dp(12),dp(12),dp(12),dp(12));return t;}};a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);s.setAdapter(a);s.setBackground(shape(PANEL2,10,0xFF2A3D49));return s;
    }
    private Calendar analyticsMonth = Calendar.getInstance();
    private void analytics(){
        content.setPadding(dp(16),dp(12),dp(16),dp(24));
        LinearLayout top=row();
        TextView title=text(tr("ANALYSES","ANALYTICS","FANDINIHANA"),20,WHITE,true);top.addView(title,new LinearLayout.LayoutParams(0,-2,1));
        TextView gear=text("⚙",22,WHITE,true);gear.setOnClickListener(v->{page="Paramètres";render();});top.addView(gear);
        content.addView(top);
        TextView subtitle=text(tr("Performance réelle de ton journal","Real performance from your journal","Ny vokatra tena izy ao amin'ny diary"),11,MUTED,false);pad(subtitle,0,dp(4),0,dp(10));content.addView(subtitle);

        int closed=0,wins=0,losses=0,breakEvens=0,opens=0;double total=0,grossWin=0,grossLoss=0,avgWin=0,avgLoss=0;
        double maxEquity=0,drawdown=0,equity=0;ArrayList<JSONObject> sorted=currentTrades();
        Collections.sort(sorted,(x,y)->x.optString("date","").compareTo(y.optString("date","")));
        for(JSONObject o:sorted){
            if(isWin(o)){wins++;closed++;double p=tradePnl(o);total+=p;grossWin+=Math.max(0,p);avgWin+=p;}
            else if(isLoss(o)){losses++;closed++;double p=tradePnl(o);total+=p;grossLoss+=Math.abs(Math.min(0,p));avgLoss+=Math.abs(p);}
            else if(isBE(o)){breakEvens++;closed++;}
            else if(isOpen(o))opens++;
        }
        if(wins>0)avgWin/=wins;if(losses>0)avgLoss/=losses;
        for(JSONObject o:sorted)if(isWin(o)||isLoss(o)){equity+=tradePnl(o);maxEquity=Math.max(maxEquity,equity);drawdown=Math.max(drawdown,maxEquity-equity);}
        double winRate=closed==0?0:(wins*100.0/closed),expectancy=closed==0?0:total/closed;
        double factor=grossLoss==0?(grossWin>0?grossWin:0):grossWin/grossLoss;
        double avgRR=averageRR(sorted,false),winRR=averageRR(sorted,true),lossRR=averageRR(sorted,false,true);

        LinearLayout equityCard=card(content);
        LinearLayout er=row();er.addView(text(tr("COURBE DE CAPITAL","EQUITY CURVE","TETIK’NY KAPITALY"),11,MUTED,true),new LinearLayout.LayoutParams(0,-2,1));
        TextView equityValue=text(moneySigned(total),17,total>=0?GREEN:RED,true);er.addView(equityValue);equityCard.addView(er);
        EquityCurveView curve=new EquityCurveView(sorted);LinearLayout.LayoutParams curveLp=new LinearLayout.LayoutParams(-1,dp(155));curveLp.topMargin=dp(12);equityCard.addView(curve,curveLp);
        LinearLayout dates=row();dates.addView(text(sorted.isEmpty()?"—":sorted.get(0).optString("date",""),9,MUTED,false),new LinearLayout.LayoutParams(0,-2,1));
        TextView mid=text(closed+" "+tr("trades clôturés","closed trades","trade vita"),9,MUTED,true);mid.setGravity(Gravity.CENTER);dates.addView(mid,new LinearLayout.LayoutParams(0,-2,1));
        TextView end=text(sorted.isEmpty()?"—":sorted.get(sorted.size()-1).optString("date",""),9,MUTED,false);end.setGravity(Gravity.RIGHT);dates.addView(end,new LinearLayout.LayoutParams(0,-2,1));equityCard.addView(dates);

        LinearLayout tabs=row();tabs.setBackground(shape(PANEL2,12,0));pad(tabs,4,4,4,4);
        TextView overview=text(tr("VUE D’ENSEMBLE","OVERVIEW","TOPIMASO"),11,0xFF071A19,true);overview.setGravity(Gravity.CENTER);overview.setSingleLine(true);overview.setIncludeFontPadding(false);overview.setBackground(shape(GREEN,10,0));
        TextView breakdown=text(tr("DÉTAIL","BREAKDOWN","ANTSIPIRIANY"),11,MUTED,true);breakdown.setGravity(Gravity.CENTER);breakdown.setSingleLine(true);breakdown.setIncludeFontPadding(false);breakdown.setBackground(shape(PANEL2,10,0));
        tabs.addView(overview,new LinearLayout.LayoutParams(0,dp(44),1));tabs.addView(breakdown,new LinearLayout.LayoutParams(0,dp(44),1));LinearLayout.LayoutParams tl=new LinearLayout.LayoutParams(-1,-2);tl.topMargin=dp(12);content.addView(tabs,tl);
        overview.setOnClickListener(v->{overview.setBackground(shape(GREEN,10,0));overview.setTextColor(0xFF071A19);breakdown.setBackground(shape(PANEL2,10,0));breakdown.setTextColor(MUTED);});
        breakdown.setOnClickListener(v->{overview.setBackground(shape(PANEL2,10,0));overview.setTextColor(MUTED);breakdown.setBackground(shape(GREEN,10,0));breakdown.setTextColor(0xFF071A19);});

        LinearLayout overviewPanel=column();
        LinearLayout overviewCard=card(overviewPanel);
        overviewCard.addView(text(tr("RÉSULTATS DES TRADES","TRADE OUTCOME OVERVIEW","VOKATRY NY TRADE"),11,MUTED,true));
        LinearLayout circles=row();circles.setGravity(Gravity.CENTER);circles.setPadding(0,dp(18),0,dp(8));
        circles.addView(new OutcomeCircleView("WIN",wins,closed,0xFF20D6A0),new LinearLayout.LayoutParams(0,dp(112),1));
        circles.addView(new OutcomeCircleView("LOSS",losses,closed,0xFFFF626A),new LinearLayout.LayoutParams(0,dp(112),1));
        circles.addView(new OutcomeCircleView("BREAK EVEN",breakEvens,closed,0xFF5C9CCB),new LinearLayout.LayoutParams(0,dp(112),1));
        overviewCard.addView(circles);
        TextView totalResolved=text(closed+" "+tr("trades clôturés","closed trades","trade vita")+"  ·  "+opens+" "+tr("en cours","open","mbola misokatra"),10,MUTED,false);
        totalResolved.setGravity(Gravity.CENTER);pad(totalResolved,0,dp(5),0,dp(2));overviewCard.addView(totalResolved);
        LinearLayout overviewStats=row();overviewStats.setPadding(0,dp(14),0,0);
        stat(overviewStats,"WIN RATE",String.format(Locale.US,"%.1f%%",winRate),GREEN);
        stat(overviewStats,"TOTAL P&L",moneySigned(total),total>=0?GREEN:RED);
        stat(overviewStats,"EXPECTANCY",moneySigned(expectancy),expectancy>=0?GREEN:RED);
        overviewCard.addView(overviewStats);

        LinearLayout breakdownPanel=column();
        LinearLayout analysis=card(breakdownPanel);
        analysis.addView(text(tr("DÉTAIL DES PERFORMANCES","PERFORMANCE BREAKDOWN","ANTSIPIRIAN’NY VOKATRA"),11,MUTED,true));
        LinearLayout stats=row();stat(stats,tr("GAINS","WINS","FANDRESENA"),String.valueOf(wins),GREEN);stat(stats,tr("PERTES","LOSSES","FAHAResena"),String.valueOf(losses),RED);stat(stats,"BE",String.valueOf(breakEvens),BLUE);stat(stats,tr("EN COURS","OPEN","MISOKATRA"),String.valueOf(opens),MUTED);analysis.addView(stats);
        int decisive=wins+losses;
        
        LinearLayout rr=row();rr.setPadding(0,dp(16),0,dp(8));
        rr.addView(rrMetric(tr("R:R MOYEN","AVG R:R","R:R SALAN’ISA"),ratio(avgRR),WHITE),new LinearLayout.LayoutParams(0,-2,1));
        rr.addView(rrMetric(tr("WIN R:R","WIN R:R","WIN R:R"),ratio(winRR),GREEN),new LinearLayout.LayoutParams(0,-2,1));
        rr.addView(rrMetric(tr("LOSS R:R","LOSS R:R","LOSS R:R"),ratio(lossRR),RED),new LinearLayout.LayoutParams(0,-2,1));
        analysis.addView(rr);
        LinearLayout beRow=row();beRow.setPadding(0,dp(8),0,dp(4));
        beRow.addView(rrMetric("BREAK EVEN RATE",String.format(Locale.US,"%.1f%%",closed==0?0:breakEvens*100.0/closed),BLUE),new LinearLayout.LayoutParams(0,-2,1));
        analysis.addView(beRow);
        LinearLayout extra1=row();extra1.setPadding(0,dp(12),0,dp(4));
        extra1.addView(rrMetric("AVG WIN",moneySigned(avgWin),GREEN),new LinearLayout.LayoutParams(0,-2,1));
        extra1.addView(rrMetric(tr("PERTE MOYENNE","AVG LOSS","FATIANTOKA SALAN’ISA"),moneySigned(avgLoss),RED),new LinearLayout.LayoutParams(0,-2,1));
        extra1.addView(rrMetric(tr("ESPÉRANCE","EXPECTANCY","TOMBANA"),moneySigned(expectancy),expectancy>=0?GREEN:RED),new LinearLayout.LayoutParams(0,-2,1));
        analysis.addView(extra1);
        LinearLayout extra2=row();extra2.setPadding(0,dp(8),0,0);
        extra2.addView(rrMetric("PROFIT FACTOR",String.format(Locale.US,"%.2f",factor),factor>=1?GREEN:RED),new LinearLayout.LayoutParams(0,-2,1));
        extra2.addView(rrMetric(tr("P&L TOTAL","TOTAL P&L","P&L TOTAL"),moneySigned(total),total>=0?GREEN:RED),new LinearLayout.LayoutParams(0,-2,1));
        analysis.addView(extra2);
        double bestTrade=Double.NEGATIVE_INFINITY,worstTrade=Double.POSITIVE_INFINITY;
        boolean hasBest=false,hasWorst=false;
        for(JSONObject o:sorted){
            if(isWin(o)||isLoss(o)){
                double value=tradePnl(o);
                if(!hasBest||value>bestTrade){bestTrade=value;hasBest=true;}
                if(!hasWorst||value<worstTrade){worstTrade=value;hasWorst=true;}
            }
        }
        LinearLayout extremes=row();extremes.setPadding(0,dp(12),0,dp(2));
        extremes.addView(rrMetric(tr("MEILLEUR TRADE","BEST TRADE","VAROTRA TSARA INDRINDRA"),hasBest?moneySigned(bestTrade):"—",GREEN),new LinearLayout.LayoutParams(0,-2,1));
        extremes.addView(rrMetric(tr("PIRE TRADE","WORST TRADE","VAROTRA RATSY INDRINDRA"),hasWorst?moneySigned(worstTrade):"—",RED),new LinearLayout.LayoutParams(0,-2,1));
        analysis.addView(extremes);

        LinearLayout direction=card(breakdownPanel);direction.addView(text(tr("ACHAT VS VENTE","LONG VS SHORT","MIVIDY VS MIVAROTRA"),11,MUTED,true));
        LinearLayout tableHead=row();tableHead.addView(tableCell("DIRECTION",1));tableHead.addView(tableCell("TRADES",1));tableHead.addView(tableCell("WIN %",1));tableHead.addView(tableCell("AVG R:R",1));tableHead.addView(tableCell("P&L",1));direction.addView(tableHead);
        addDirectionRow(direction,true,sorted);addDirectionRow(direction,false,sorted);
        addStreakAndDiscipline(breakdownPanel,sorted);

        addGroupedBreakdown(breakdownPanel,"BY ASSET","symbol");
        addGroupedBreakdown(breakdownPanel,"BY SESSION","session");

        overviewPanel.setVisibility(View.VISIBLE);breakdownPanel.setVisibility(View.GONE);
        content.addView(overviewPanel);content.addView(breakdownPanel);
        overview.setOnClickListener(v->{overview.setBackground(shape(GREEN,10,0));overview.setTextColor(0xFF071A19);breakdown.setBackground(shape(PANEL2,10,0));breakdown.setTextColor(MUTED);overviewPanel.setVisibility(View.VISIBLE);breakdownPanel.setVisibility(View.GONE);});
        breakdown.setOnClickListener(v->{overview.setBackground(shape(PANEL2,10,0));overview.setTextColor(MUTED);breakdown.setBackground(shape(GREEN,10,0));breakdown.setTextColor(0xFF071A19);overviewPanel.setVisibility(View.GONE);breakdownPanel.setVisibility(View.VISIBLE);});

        LinearLayout calendar=card(content);
        LinearLayout ch=row();ch.addView(text(tr("CALENDRIER P&L","P&L CALENDAR","KALENDRIE P&L"),11,MUTED,true),new LinearLayout.LayoutParams(0,-2,1));
        TextView prev=text("‹",26,WHITE,true);prev.setGravity(Gravity.CENTER);prev.setIncludeFontPadding(false);prev.setBackground(shape(PANEL2,10,CARD_STROKE));prev.setClickable(true);prev.setFocusable(true);ch.addView(prev,new LinearLayout.LayoutParams(dp(42),dp(42)));
        TextView month=text(new SimpleDateFormat("MMM yyyy",Locale.US).format(analyticsMonth.getTime()).toUpperCase(Locale.US),11,WHITE,true);month.setGravity(Gravity.CENTER);pad(month,8,0,8,0);ch.addView(month,new LinearLayout.LayoutParams(-2,dp(42)));
        TextView next=text("›",26,WHITE,true);next.setGravity(Gravity.CENTER);next.setIncludeFontPadding(false);next.setBackground(shape(PANEL2,10,CARD_STROKE));next.setClickable(true);next.setFocusable(true);ch.addView(next,new LinearLayout.LayoutParams(dp(42),dp(42)));calendar.addView(ch);
        prev.setOnClickListener(v->{analyticsMonth.add(Calendar.MONTH,-1);analyticsMonth.set(Calendar.DAY_OF_MONTH,1);render();});
        next.setOnClickListener(v->{analyticsMonth.add(Calendar.MONTH,1);analyticsMonth.set(Calendar.DAY_OF_MONTH,1);render();});
        LinearLayout dayNames=row();String[] days={"MON","TUE","WED","THU","FRI","SAT","SUN"};for(String d:days){TextView t=text(d,8,MUTED,true);t.setGravity(Gravity.CENTER);dayNames.addView(t,new LinearLayout.LayoutParams(0,dp(25),1));}TextView weekHead=text("WEEK",8,MUTED,true);weekHead.setGravity(Gravity.CENTER);dayNames.addView(weekHead,new LinearLayout.LayoutParams(dp(42),dp(25)));calendar.addView(dayNames);
        Calendar first=(Calendar)analyticsMonth.clone();first.set(Calendar.DAY_OF_MONTH,1);int offset=(first.get(Calendar.DAY_OF_WEEK)+5)%7;int count=first.getActualMaximum(Calendar.DAY_OF_MONTH);int weeks=(offset+count+6)/7;
        HashMap<Integer,Double> daily=new HashMap<>();for(JSONObject o:sorted){if(!isWin(o)&&!isLoss(o))continue;try{Calendar d=Calendar.getInstance();d.setTime(new SimpleDateFormat("yyyy-MM-dd",Locale.US).parse(o.optString("date")));if(d.get(Calendar.YEAR)==analyticsMonth.get(Calendar.YEAR)&&d.get(Calendar.MONTH)==analyticsMonth.get(Calendar.MONTH)){int day=d.get(Calendar.DAY_OF_MONTH);daily.put(day,daily.getOrDefault(day,0.0)+tradePnl(o));}}catch(Exception ignored){}}
        for(int w=0;w<weeks;w++){
            LinearLayout week=row();double weekTotal=0;
            for(int col=0;col<7;col++){int day=w*7+col-offset+1;LinearLayout cell=column();cell.setGravity(Gravity.CENTER);cell.setBackground(shape(PANEL2,6,CARD_STROKE));LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(0,dp(49),1);cp.setMargins(dp(1),dp(2),dp(1),dp(2));
                if(day>0&&day<=count){TextView num=text(String.valueOf(day),9,WHITE,true);TextView pnl=text("",7,MUTED,true);if(daily.containsKey(day)){double value=daily.get(day);weekTotal+=value;pnl.setText(moneyCompact(value));pnl.setTextColor(value>0?GREEN:value<0?RED:MUTED);cell.setBackground(shape(value>0?0x2632D583:value<0?0x26F04438:PANEL2,6,0));}cell.addView(num);cell.addView(pnl);}week.addView(cell,cp);}
            TextView weekPnl=text(moneyCompact(weekTotal),8,weekTotal>0?GREEN:weekTotal<0?RED:MUTED,true);weekPnl.setGravity(Gravity.CENTER);week.addView(weekPnl,new LinearLayout.LayoutParams(dp(42),dp(49)));
            calendar.addView(week);
        }
        TextView note=text(tr("Les montants P&L sont saisis dans chaque trade. Les trades existants sans P&L restent à 0.","P&L amounts are entered on each trade. Existing trades without P&L remain at 0.","Ampidirina isaky ny trade ny P&L. 0 ny trade taloha tsy misy P&L."),10,MUTED,false);pad(note,0,dp(10),0,0);calendar.addView(note);
    }
    private void addGroupedBreakdown(LinearLayout parent,String title,String field){
        TreeMap<String,ArrayList<JSONObject>> groups=new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for(JSONObject o:currentTrades()){
            String name=o.optString(field,"").trim();
            if(name.isEmpty())name=tr("Non renseigné","Unspecified","Tsy voafaritra");
            ArrayList<JSONObject> list=groups.get(name);if(list==null){list=new ArrayList<>();groups.put(name,list);}list.add(o);
        }
        LinearLayout box=card(parent);box.addView(text(title,11,MUTED,true));
        if(groups.isEmpty()){box.addView(text(tr("Aucune donnée disponible","No data available","Tsy misy angona"),11,MUTED,false));return;}
        LinearLayout head=row();
        String[] headers={field.equals("symbol")?"ASSET":"SESSION","TRADES","WIN %","LOSS %","AVG R:R","P&L"};
        float[] weights={1.45f,.75f,.85f,.85f,.95f,1.0f};
        for(int i=0;i<headers.length;i++){TextView t=tableCell(headers[i],1);head.addView(t,new LinearLayout.LayoutParams(0,-2,weights[i]));}
        box.addView(head);
        for(Map.Entry<String,ArrayList<JSONObject>> entry:groups.entrySet()){
            ArrayList<JSONObject> list=entry.getValue();int w=0,l=0,be=0,opened=0;double pnl=0,rrTotal=0;int rrCount=0;
            for(JSONObject o:list){
                if(isWin(o)){w++;pnl+=tradePnl(o);}
                else if(isLoss(o)){l++;pnl+=tradePnl(o);}
                else if(isBE(o))be++;else if(isOpen(o))opened++;
                if(isWin(o)||isLoss(o)){double r=rrOf(o);if(r>0){rrTotal+=r;rrCount++;}}
            }
            int decided=w+l;String[] values={entry.getKey(),String.valueOf(list.size()),decided==0?"—":String.format(Locale.US,"%.1f",w*100.0/decided),decided==0?"—":String.format(Locale.US,"%.1f",l*100.0/decided),rrCount==0?"—":String.format(Locale.US,"1:%.2f",rrTotal/rrCount),moneyCompact(pnl)};
            LinearLayout line=row();
            for(int i=0;i<values.length;i++){
                int color=i==2?GREEN:i==3?RED:i==5?(pnl>=0?GREEN:RED):WHITE;
                TextView t=text(values[i],8,color,i==0||i==5);t.setGravity(i==0?Gravity.CENTER_VERTICAL:Gravity.CENTER);t.setSingleLine(true);t.setEllipsize(android.text.TextUtils.TruncateAt.END);t.setPadding(dp(1),dp(10),dp(1),dp(10));
                line.addView(t,new LinearLayout.LayoutParams(0,-2,weights[i]));
            }
            box.addView(line);
        }
    }
    private boolean isBE(JSONObject o){String r=o.optString("result","");return r.equalsIgnoreCase("Break-even")||r.equalsIgnoreCase("Break even")||r.equalsIgnoreCase("BE")||r.equalsIgnoreCase("Équilibre")||r.equalsIgnoreCase("Breakeven");}
    private class OutcomeCircleView extends View{
        private final String label;private final int count,total,color;private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        OutcomeCircleView(String label,int count,int total,int color){super(MainActivity.this);this.label=label;this.count=count;this.total=total;this.color=color;}
        @Override protected void onDraw(Canvas canvas){super.onDraw(canvas);float w=getWidth(),h=getHeight();float cx=w/2f,cy=dp(43),radius=dp(31);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(dp(6));p.setStrokeCap(Paint.Cap.ROUND);p.setColor(PANEL2);canvas.drawCircle(cx,cy,radius,p);float pct=total==0?0:count*100f/total;p.setColor(color);canvas.drawArc(cx-radius,cy-radius,cx+radius,cy+radius,-90,pct*3.6f,false,p);p.setStyle(Paint.Style.FILL);p.setColor(WHITE);p.setTextAlign(Paint.Align.CENTER);p.setTypeface(Typeface.create(Typeface.DEFAULT,Typeface.BOLD));p.setTextSize(dp(15));canvas.drawText(String.format(Locale.US,"%.0f%%",pct),cx,cy+dp(5),p);p.setColor(MUTED);p.setTextSize(dp(9));canvas.drawText(label,cx,dp(91),p);p.setColor(color);p.setTextSize(dp(10));canvas.drawText(String.valueOf(count),cx,dp(106),p);}
    }
    private boolean isWin(JSONObject o){String r=o.optString("result","");return r.equalsIgnoreCase("Gagnant")||r.equalsIgnoreCase("Win")||r.equalsIgnoreCase("Fandresena");}
    private boolean isLoss(JSONObject o){String r=o.optString("result","");return r.equalsIgnoreCase("Perdant")||r.equalsIgnoreCase("Loss")||r.equalsIgnoreCase("Faharesena");}
    private boolean isOpen(JSONObject o){String r=o.optString("result","");return r.equalsIgnoreCase("En attente")||r.equalsIgnoreCase("Pending")||r.equalsIgnoreCase("Miandry");}
    private double tradePnl(JSONObject o){return o.optDouble("pnl",0.0);}
    private String moneySigned(double v){return (v>0?"+":v<0?"-":"")+String.format(Locale.US,"$%.2f",Math.abs(v));}
    private String moneyCompact(double v){return (v>0?"+":v<0?"-":"")+String.format(Locale.US,"$%.0f",Math.abs(v));}
    private String ratio(double v){return v>0?String.format(Locale.US,"1:%.2f",v):"—";}
    private double rrOf(JSONObject o){double entry=parseNum(o.optString("entry")),tp=parseNum(o.optString("tp")),sl=parseNum(o.optString("sl"));double risk=Math.abs(entry-sl),reward=Math.abs(tp-entry);return risk>0?reward/risk:0;}
    private double parseNum(String s){try{return Double.parseDouble(s.replace(",","."));}catch(Exception e){return 0;}}
    private double averageRR(ArrayList<JSONObject> list,boolean onlyWins){return averageRR(list,onlyWins,false);}
    private double averageRR(ArrayList<JSONObject> list,boolean onlyWins,boolean onlyLosses){double sum=0;int n=0;for(JSONObject o:list){if(onlyWins&&!isWin(o))continue;if(onlyLosses&&!isLoss(o))continue;if(!onlyWins&&!onlyLosses&&!isWin(o)&&!isLoss(o))continue;double r=rrOf(o);if(r>0){sum+=r;n++;}}return n==0?0:sum/n;}
    private void metricTile(LinearLayout parent,String label,String value,int color){LinearLayout box=column();box.setBackground(shape(PANEL,12,CARD_STROKE));pad(box,11,12,8,12);TextView v=text(value,17,color,true);v.setSingleLine(true);v.setTextSize(16);box.addView(v);TextView l=text(label,8,MUTED,true);l.setMaxLines(2);pad(l,0,dp(4),0,0);box.addView(l);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);p.setMargins(dp(2),dp(5),dp(2),dp(5));parent.addView(box,p);}
    private LinearLayout rrMetric(String label,String value,int color){LinearLayout b=column();b.addView(text(label,8,MUTED,true));TextView v=text(value,12,color,true);pad(v,0,dp(4),0,0);b.addView(v);return b;}
    private TextView tableCell(String value,int weight){TextView t=text(value,8,MUTED,true);t.setGravity(Gravity.CENTER);t.setPadding(dp(1),dp(10),dp(1),dp(10));return t;}
    private void addDirectionRow(LinearLayout parent,boolean isLong,ArrayList<JSONObject> source){int n=0,w=0;double pnl=0,rr=0;int rrN=0;for(JSONObject o:source){String d=o.optString("direction","");boolean match=isLong?(d.equalsIgnoreCase("Achat")||d.equalsIgnoreCase("Buy")||d.equalsIgnoreCase("Mividy")):(d.equalsIgnoreCase("Vente")||d.equalsIgnoreCase("Sell")||d.equalsIgnoreCase("Mivarotra"));if(!match)continue;n++;if(isWin(o)){w++;pnl+=tradePnl(o);}else if(isLoss(o))pnl+=tradePnl(o);double r=rrOf(o);if(r>0){rr+=r;rrN++;}}
        LinearLayout r=row();String[] vals={(isLong?"↑ Long":"↓ Short"),String.valueOf(n),n==0?"—":String.format(Locale.US,"%.1f%%",100.0*w/n),rrN==0?"—":String.format(Locale.US,"1:%.2f",rr/rrN),moneySigned(pnl)};for(int i=0;i<vals.length;i++){TextView t=text(vals[i],9,i==4?(pnl>=0?GREEN:RED):WHITE,i==0||i==4);t.setGravity(Gravity.CENTER);t.setPadding(dp(1),dp(12),dp(1),dp(12));r.addView(t,new LinearLayout.LayoutParams(0,-2,1));}parent.addView(r);}
    private class EquityCurveView extends View{
        private final ArrayList<Double> values=new ArrayList<>();private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        EquityCurveView(ArrayList<JSONObject> list){super(MainActivity.this);double sum=0;values.add(0.0);for(JSONObject o:list)if(isWin(o)||isLoss(o)){sum+=tradePnl(o);values.add(sum);}}
        @Override protected void onDraw(Canvas canvas){super.onDraw(canvas);float w=getWidth(),h=getHeight();if(w<=0||h<=0)return;paint.setColor(0xFF46535D);paint.setStrokeWidth(dp(1));for(int i=0;i<3;i++){float y=dp(10)+(h-dp(20))*i/2f;canvas.drawLine(dp(36),y,w,y,paint);}paint.setTextSize(dp(9));paint.setColor(MUTED);canvas.drawText(moneyCompact(values.isEmpty()?0:Collections.max(values)),dp(1),dp(14),paint);canvas.drawText("$0",dp(12),h-dp(4),paint);
            if(values.size()<2)return;double min=Math.min(0,Collections.min(values)),max=Math.max(1,Collections.max(values));Path path=new Path();float left=dp(42),right=w-dp(5),top=dp(18),bottom=h-dp(8);for(int i=0;i<values.size();i++){float x=left+(right-left)*i/(values.size()-1);float y=bottom-(float)((values.get(i)-min)/(max-min))*(bottom-top);if(i==0)path.moveTo(x,y);else path.lineTo(x,y);}paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(dp(2));paint.setColor(GREEN);canvas.drawPath(path,paint);paint.setStyle(Paint.Style.FILL);Path area=new Path(path);area.lineTo(right,bottom);area.lineTo(left,bottom);area.close();paint.setShader(new LinearGradient(0,top,0,bottom,0x5532D583,0x0032D583,Shader.TileMode.CLAMP));canvas.drawPath(area,paint);paint.setShader(null);}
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
        JSONObject settings=new JSONObject();settings.put("theme",prefs.getString("theme","Dark"));settings.put("language",prefs.getString("language","English"));backup.put("settings",settings);return backup;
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
        else if(requestCode==REQUEST_IMPORT_JSON){try(InputStream in=getContentResolver().openInputStream(uri)){if(in==null)throw new Exception("No input stream");java.io.ByteArrayOutputStream buffer=new java.io.ByteArrayOutputStream();byte[] chunk=new byte[8192];int n;while((n=in.read(chunk))!=-1)buffer.write(chunk,0,n);JSONObject backup=new JSONObject(new String(buffer.toByteArray(),StandardCharsets.UTF_8));JSONArray importedTrades=backup.optJSONArray("trades"),importedAccounts=backup.optJSONArray("accounts");if(!"TradersDiary".equals(backup.optString("app"))||backup.optInt("formatVersion")!=1||importedTrades==null||importedAccounts==null||importedAccounts.length()==0)throw new Exception("Invalid backup");for(int i=0;i<importedTrades.length();i++)if(importedTrades.optJSONObject(i)==null)throw new Exception("Invalid trade");for(int i=0;i<importedAccounts.length();i++)if(importedAccounts.optJSONObject(i)==null)throw new Exception("Invalid account");new android.app.AlertDialog.Builder(this).setTitle(tr("Restaurer cette sauvegarde ?","Restore this backup?","Avereno ity tahiry ity?")).setMessage(tr("Les données actuelles (trades et comptes) seront remplacées par celles du fichier. Cette action ne peut pas être annulée.","Current data (trades and accounts) will be replaced by the file contents. This cannot be undone.","Hosoloina amin'ny ao anaty rakitra ny angona ankehitriny (trade sy kaonty). Tsy azo averina ity hetsika ity.")).setNegativeButton(tr("Annuler","Cancel","Aoka ihany"),null).setPositiveButton(tr("Restaurer","Restore","Avereno"),(dialog,which)->{try{trades.clear();for(int i=0;i<importedTrades.length();i++){JSONObject item=importedTrades.optJSONObject(i);if(item==null)throw new Exception("Invalid trade");trades.add(new JSONObject(item.toString()));}accounts.clear();for(int i=0;i<importedAccounts.length();i++){JSONObject item=importedAccounts.optJSONObject(i);if(item==null)throw new Exception("Invalid account");accounts.add(new JSONObject(item.toString()));}if(accounts.isEmpty())throw new Exception("No accounts");selectedAccount=backup.optString("selectedAccount",accounts.get(0).optString("id"));boolean found=false;for(JSONObject account:accounts)if(account.optString("id").equals(selectedAccount))found=true;if(!found)selectedAccount=accounts.get(0).optString("id");JSONObject settings=backup.optJSONObject("settings");SharedPreferences.Editor editor=prefs.edit().putString("trades",toArray(trades).toString()).putString("accounts",toArray(accounts).toString()).putString("selected_account",selectedAccount);if(settings!=null){editor.putString("theme",settings.optString("theme","Dark"));editor.putString("language",settings.optString("language","English"));}editor.apply();applyTheme();getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(NAV_BG);render();Toast.makeText(this,tr("Sauvegarde restaurée","Backup restored","Naverina ny tahiry"),Toast.LENGTH_LONG).show();}catch(Exception ex){Toast.makeText(this,tr("La sauvegarde est invalide","The backup is invalid","Tsy mety ilay tahiry"),Toast.LENGTH_LONG).show();}}).show();}catch(Exception e){Toast.makeText(this,tr("Fichier JSON invalide ou illisible","Invalid or unreadable JSON file","Tsy mety na tsy azo vakina ilay rakitra JSON"),Toast.LENGTH_LONG).show();}}
    }
    private JSONArray toArray(ArrayList<JSONObject> items){JSONArray array=new JSONArray();for(JSONObject item:items)array.put(item);return array;}
    private void more(){
        header("ESPACE PERSONNEL","Plus","Outils et préférences.");
        TextView analyticsButton=button("◫  "+tr("ANALYSES & PERFORMANCE","ANALYTICS & PERFORMANCE","FANDINIHANA"),0xFF263F50);content.addView(analyticsButton);analyticsButton.setOnClickListener(v->{page="Analyses";render();});
        TextView settingsButton=button("⚙  "+tr("PARAMÈTRES","SETTINGS","FIKIRANA"),0xFF263F50);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(12);content.addView(settingsButton,p);settingsButton.setOnClickListener(v->{page="Paramètres";render();});
        TextView walletButton=button("◈  "+tr("MON PORTEFEUILLE","MY WALLET","KAONTIKO"),0xFF263F50);LinearLayout.LayoutParams q=new LinearLayout.LayoutParams(-1,-2);q.topMargin=dp(12);content.addView(walletButton,q);walletButton.setOnClickListener(v->{page="Portefeuille";render();});
    }
    private int countWins(){int n=0;for(JSONObject o:currentTrades())if(o.optString("result").equals("Gagnant"))n++;return n;}
    private int countLosses(){int n=0;for(JSONObject o:currentTrades())if(o.optString("result").equals("Perdant"))n++;return n;}
    private int ruleCount(){int n=0;for(JSONObject o:currentTrades())if(o.has("rulesRespected")&&o.optBoolean("rulesRespected"))n++;return n;}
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