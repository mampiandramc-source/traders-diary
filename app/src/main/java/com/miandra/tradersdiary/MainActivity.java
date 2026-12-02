package com.miandra.tradersdiary;

import android.app.Activity;
import android.animation.ValueAnimator;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.content.SharedPreferences;
import android.view.*;
import android.view.animation.LinearInterpolator;
import android.widget.*;
import android.text.InputType;
import org.json.JSONArray;
import org.json.JSONObject;
import java.text.SimpleDateFormat;
import java.util.*;

public class MainActivity extends Activity {
    private static int BG=0xFF0A1116, PANEL=0xFF121E26, PANEL2=0xFF182630, WHITE=0xFFEAF0F4, MUTED=0xFF8FA1AD, BLUE=0xFF5C9CCB, GREEN=0xFF20D6A0, RED=0xFFFF626A;
    private SplashView splash;
    private LinearLayout root, content, nav;
    private SharedPreferences prefs;
    private String page="Accueil";
    private final ArrayList<JSONObject> trades=new ArrayList<>();
    private final ArrayList<JSONObject> accounts=new ArrayList<>();
    private String selectedAccount="";

    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        getWindow().setStatusBarColor(BG); getWindow().setNavigationBarColor(BG);
        prefs=getSharedPreferences("traders_diary",MODE_PRIVATE); applyTheme(); loadTrades(); loadAccounts();
        splash=new SplashView(); setContentView(splash);
        splash.postDelayed(()->{splash.stopAnimation(); showApp();},4000);
    }
    @Override protected void onDestroy(){if(splash!=null)splash.stopAnimation();super.onDestroy();}
    private void applyTheme(){
        boolean light=prefs!=null && prefs.getString("theme","Dark").equals("Light");
        if(light){BG=0xFFF1F4F6;PANEL=0xFFFFFFFF;PANEL2=0xFFE8EEF2;WHITE=0xFF17232B;MUTED=0xFF60717C;BLUE=0xFF286B9A;GREEN=0xFF087F62;RED=0xFFD64B55;}
        else{BG=0xFF0A1116;PANEL=0xFF121E26;PANEL2=0xFF182630;WHITE=0xFFEAF0F4;MUTED=0xFF8FA1AD;BLUE=0xFF5C9CCB;GREEN=0xFF20D6A0;RED=0xFFFF626A;}
    }
    private String lang(){return prefs==null?"Français":prefs.getString("language","Français");}
    private String tr(String fr,String en,String mg){if(lang().equals("English"))return en;if(lang().equals("Malagasy"))return mg;return fr;}
    private int dp(float v){return (int)(v*getResources().getDisplayMetrics().density);}
    private void showApp(){
        root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setBackgroundColor(BG);
        content=new LinearLayout(this);content.setOrientation(LinearLayout.VERTICAL);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.addView(content,new ScrollView.LayoutParams(-1,-2));
        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        nav=new LinearLayout(this);nav.setOrientation(LinearLayout.HORIZONTAL);nav.setBackgroundColor(0xFF101A21);nav.setPadding(dp(5),dp(8),dp(5),dp(8));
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
        LinearLayout c=column();c.setBackground(shape(PANEL,16,0xFF233541));pad(c,16,14,16,14);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(12);parent.addView(c,lp);return c;
    }
    private TextView button(String label,int color){
        TextView b=text(label,14,WHITE,true);b.setGravity(Gravity.CENTER);pad(b,14,13,14,13);b.setBackground(shape(color,12,0));return b;
    }
    private EditText field(String hint,int type){
        EditText e=new EditText(this);e.setSingleLine(true);e.setTextSize(14);e.setTextColor(WHITE);e.setHintTextColor(0xFF71838F);e.setHint(hint);e.setInputType(type);e.setBackground(shape(PANEL2,10,0xFF2A3D49));pad(e,12,8,12,8);return e;
    }
    private void render(){
        content.removeAllViews();content.setPadding(dp(18),dp(8),dp(18),dp(20));
        if(page.equals("Accueil"))home();else if(page.equals("Journal"))journal();else if(page.equals("Ajouter"))addTrade();else if(page.equals("Portefeuille"))portfolio();else if(page.equals("Paramètres"))settings();else if(page.equals("Analyses"))analytics();else more();
        nav.removeAllViews();
        String[] labels={"Accueil","Journal","Ajouter","Portefeuille","Plus"};
        String[] icons={"⌂","▤","+","◈","•••"};
        for(int i=0;i<labels.length;i++){
            final String target=labels[i];LinearLayout item=column();item.setGravity(Gravity.CENTER);
            TextView icon=text(icons[i],21,page.equals(target)?GREEN:MUTED,true);icon.setGravity(Gravity.CENTER);
            TextView label=text(target.equals("Accueil")?tr("Accueil","Home","Fandraisana"):target.equals("Journal")?tr("Journal","Journal","Diary"):target.equals("Ajouter")?tr("Ajouter","Add","Hampiditra"):target.equals("Portefeuille")?tr("Portefeuille","Wallet","Kaonty"):tr("Plus","More","Bebe kokoa"),9,page.equals(target)?GREEN:MUTED,true);label.setGravity(Gravity.CENTER);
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
        header("TRADER'S DIARY  /  BBMA","Bonjour, trader","Reste concentré sur ton processus.");
        LinearLayout balance=card(content);balance.setBackground(shape(0xFF172B38,16,0xFF29485B));
        balance.addView(text("RÉSUMÉ DE TON JOURNAL",10,0xFFA9C2D2,true));
        TextView total=text(String.valueOf(trades.size()),32,WHITE,true);pad(total,0,8,0,0);balance.addView(total);
        balance.addView(text("Trades enregistrés",12,MUTED,false));
        LinearLayout stats=row();stats.setPadding(0,dp(15),0,0);
        stat(stats,"GAGNANTS",String.valueOf(countWins()),GREEN);stat(stats,"PERDANTS",String.valueOf(countLosses()),RED);stat(stats,"RÈGLES",String.valueOf(ruleCount()),BLUE);balance.addView(stats);
        section(content,"Accès rapide","Enregistre chaque décision, pas seulement le résultat.");
        TextView add=button("+  NOUVEAU TRADE",0xFF176B62);LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-1,-2);bp.topMargin=dp(12);content.addView(add,bp);add.setOnClickListener(v->{page="Ajouter";render();});
        LinearLayout recent=card(content);recent.addView(text("DERNIERS TRADES",11,BLUE,true));
        if(trades.isEmpty())recent.addView(text("Aucun trade pour le moment. Ton historique apparaîtra ici.",13,MUTED,false));
        else for(int i=Math.max(0,trades.size()-3);i<trades.size();i++)tradeLine(recent,trades.get(i));
        LinearLayout bb=card(content);bb.addView(text("CHECKLIST BBMA",14,WHITE,true));bb.addView(text("HTF : CSM · CSD · CSA\nTF1 : CSM · CSD · MID BB\nTF2 : ExtA · ExtB · AdvE · Magic E\nTF3 : MLV · Flat BB\nStochastic : surachat · survente · divergence",12,MUTED,false));
    }
    private void stat(LinearLayout parent,String name,String value,int color){
        LinearLayout box=column();box.addView(text(value,22,color,true));box.addView(text(name,9,MUTED,true));parent.addView(box,new LinearLayout.LayoutParams(0,-2,1));
    }
    private void journal(){
        header("HISTORIQUE","Journal des trades","Tous tes trades, au même endroit.");
        if(trades.isEmpty()){LinearLayout c=card(content);c.addView(text("Ton journal est vide",16,WHITE,true));c.addView(text("Appuie sur Ajouter pour enregistrer ton premier trade.",13,MUTED,false));}
        for(int i=trades.size()-1;i>=0;i--)tradeLine(card(content),trades.get(i));
    }
    private void tradeLine(LinearLayout parent,JSONObject o){
        LinearLayout r=row();TextView left=text(o.optString("symbol","Actif")+"  ·  "+o.optString("date",""),14,WHITE,true);
        r.addView(left,new LinearLayout.LayoutParams(0,-2,1));
        String result=o.optString("result","En attente");TextView right=text(result,12,result.equals("Gagnant")?GREEN:result.equals("Perdant")?RED:MUTED,true);r.addView(right);
        parent.addView(r);TextView detail=text(o.optString("direction","") +"  |  Entrée "+o.optString("entry","—")+"  |  TP "+o.optString("tp","—")+"  |  SL "+o.optString("sl","—"),11,MUTED,false);pad(detail,0,6,0,0);parent.addView(detail);
    }
    private EditText addField(LinearLayout box,String label,String hint,int type){
        TextView l=text(label,11,MUTED,true);pad(l,0,12,0,5);box.addView(l);EditText e=field(hint,type);box.addView(e,new LinearLayout.LayoutParams(-1,dp(46)));return e;
    }
    private void addTrade(){
        header("NOUVELLE ENTRÉE","Ajouter un trade","Prends le temps de documenter ton setup.");
        LinearLayout form=card(content);
        EditText date=addField(form,"DATE","AAAA-MM-JJ  (ex. 2026-12-02)",InputType.TYPE_CLASS_DATETIME);
        date.setText(new SimpleDateFormat("yyyy-MM-dd",Locale.getDefault()).format(new Date()));
        EditText symbol=addField(form,"PAIRE / ACTIF","EURUSD, XAUUSD, NAS100…",InputType.TYPE_CLASS_TEXT);
        TextView dl=text("DIRECTION",11,MUTED,true);pad(dl,0,12,0,5);form.addView(dl);
        Spinner direction=spinner(new String[]{"Achat / Buy","Vente / Sell"});form.addView(direction);
        EditText entry=addField(form,"ENTRY","Prix d'entrée",InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL|InputType.TYPE_NUMBER_FLAG_SIGNED);
        EditText tp=addField(form,"TAKE PROFIT","TP",InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL|InputType.TYPE_NUMBER_FLAG_SIGNED);
        EditText sl=addField(form,"STOP LOSS","SL",InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL|InputType.TYPE_NUMBER_FLAG_SIGNED);
        TextView sess=text("SESSION",11,MUTED,true);pad(sess,0,12,0,5);form.addView(sess);Spinner session=spinner(new String[]{"Asiatique","Londres","New York","Autre"});form.addView(session);
        TextView result=text("RÉSULTAT",11,MUTED,true);pad(result,0,12,0,5);form.addView(result);Spinner outcome=spinner(new String[]{"En attente","Gagnant","Perdant","Break-even"});form.addView(outcome);
        EditText before=addField(form,"ÉTAT D'ESPRIT AVANT","Calme, stressé, impatient…",InputType.TYPE_CLASS_TEXT);
        EditText after=addField(form,"ÉTAT D'ESPRIT APRÈS","Serein, frustré, satisfait…",InputType.TYPE_CLASS_TEXT);
        TextView check=text("ANALYSE BBMA",14,WHITE,true);pad(check,0,18,0,4);form.addView(check);
        String[] checklist={"HTF — CSM","HTF — CSD","HTF — CSA","TF1 — CSM","TF1 — CSD","TF1 — MID BB","TF2 — ExtA","TF2 — ExtB","TF2 — AdvE","TF2 — Magic E","TF3 — MLV","TF3 — Flat BB","Stochastic — Survente","Stochastic — Surachat","Stochastic — Divergence"};
        ArrayList<CheckBox> checks=new ArrayList<>();
        for(String s:checklist){CheckBox cb=new CheckBox(this);cb.setText(s);cb.setTextColor(MUTED);cb.setTextSize(12);checks.add(cb);form.addView(cb);}
        EditText note=addField(form,"NOTES / RESPECT DES RÈGLES","Setup, confirmation, erreurs…",InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        EditText beforeShot=addField(form,"SCREENSHOT AVANT (LIEN DRIVE)","Coller le lien Google Drive",InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_URI);
        EditText afterShot=addField(form,"SCREENSHOT APRÈS (LIEN DRIVE)","Coller le lien Google Drive",InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_URI);
        TextView save=button("ENREGISTRER LE TRADE",0xFF176B62);LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(-1,dp(50));sp.topMargin=dp(20);form.addView(save,sp);
        save.setOnClickListener(v->{
            if(symbol.getText().toString().trim().isEmpty()){symbol.setError("Indique la paire ou l'actif");return;}
            try{
                JSONObject o=new JSONObject();o.put("date",date.getText().toString());o.put("symbol",symbol.getText().toString());o.put("direction",direction.getSelectedItem().toString());o.put("entry",entry.getText().toString());o.put("tp",tp.getText().toString());o.put("sl",sl.getText().toString());o.put("session",session.getSelectedItem().toString());o.put("result",outcome.getSelectedItem().toString());o.put("before",before.getText().toString());o.put("after",after.getText().toString());o.put("notes",note.getText().toString());o.put("shotBefore",beforeShot.getText().toString());o.put("shotAfter",afterShot.getText().toString());
                JSONArray arr=new JSONArray();for(CheckBox cb:checks)if(cb.isChecked())arr.put(cb.getText().toString());o.put("bbma",arr);
                trades.add(o);saveTrades();page="Journal";render();Toast.makeText(this,"Trade enregistré",Toast.LENGTH_SHORT).show();
            }catch(Exception ex){Toast.makeText(this,"Erreur d'enregistrement",Toast.LENGTH_SHORT).show();}
        });
    }
    private Spinner spinner(String[] items){
        Spinner s=new Spinner(this);ArrayAdapter<String>a=new ArrayAdapter<String>(this,android.R.layout.simple_spinner_item,items){@Override public View getView(int p,View c,android.view.ViewGroup g){TextView t=(TextView)super.getView(p,c,g);t.setTextColor(WHITE);t.setTextSize(13);return t;}@Override public View getDropDownView(int p,View c,android.view.ViewGroup g){TextView t=(TextView)super.getDropDownView(p,c,g);t.setTextColor(WHITE);t.setBackgroundColor(PANEL);t.setPadding(dp(12),dp(12),dp(12),dp(12));return t;}};a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);s.setAdapter(a);s.setBackground(shape(PANEL2,10,0xFF2A3D49));return s;
    }
    private void analytics(){
        header("PERFORMANCE","Analyses","Observe tes habitudes et ta discipline.");
        LinearLayout c=card(content);c.addView(text("STATISTIQUES DU JOURNAL",11,BLUE,true));
        LinearLayout stats=row();stat(stats,"TOTAL",String.valueOf(trades.size()),WHITE);stat(stats,"GAGNANTS",String.valueOf(countWins()),GREEN);stat(stats,"PERDANTS",String.valueOf(countLosses()),RED);c.addView(stats);
        LinearLayout rules=card(content);rules.addView(text("DISCIPLINE",14,WHITE,true));rules.addView(text(ruleCount()+" trades avec règle respectée renseignée sur "+trades.size()+".",13,MUTED,false));
        LinearLayout psych=card(content);psych.addView(text("PSYCHOLOGIE",14,WHITE,true));psych.addView(text("Renseigne ton état d'esprit avant et après chaque trade pour repérer les habitudes qui influencent tes décisions.",12,MUTED,false));
        LinearLayout cal=card(content);cal.addView(text("CALENDRIER",14,WHITE,true));cal.addView(text("Les dates de tes trades sont conservées dans le journal. Une vue calendrier détaillée sera ajoutée dans une prochaine étape.",12,MUTED,false));
    }
    private void loadAccounts(){try{JSONArray a=new JSONArray(prefs.getString("accounts","[]"));for(int i=0;i<a.length();i++)accounts.add(a.getJSONObject(i));selectedAccount=prefs.getString("selected_account","");}catch(Exception ignored){}if(accounts.isEmpty()){try{JSONObject a=new JSONObject();a.put("id","main");a.put("name","Compte principal");a.put("currency","USD");a.put("balance",0.0);a.put("transactions",new JSONArray());accounts.add(a);selectedAccount="main";saveAccounts();}catch(Exception ignored){}}if(selectedAccount.isEmpty())selectedAccount=accounts.get(0).optString("id");}
    private void saveAccounts(){JSONArray a=new JSONArray();for(JSONObject o:accounts)a.put(o);prefs.edit().putString("accounts",a.toString()).putString("selected_account",selectedAccount).apply();}
    private JSONObject activeAccount(){for(JSONObject a:accounts)if(a.optString("id").equals(selectedAccount))return a;return accounts.isEmpty()?null:accounts.get(0);}
    private void portfolio(){
        header("GESTION DES COMPTES","Portefeuille","Soldes, dépôts et retraits de tes comptes.");
        JSONObject active=activeAccount();
        if(active!=null){LinearLayout c=card(content);c.setBackground(shape(0xFF172B38,16,0xFF29485B));c.addView(text("COMPTE ACTIF · "+active.optString("name"),11,0xFFA9C2D2,true));TextView bal=text(String.format(Locale.US,"%,.2f %s",active.optDouble("balance"),active.optString("currency","USD")),28,WHITE,true);pad(bal,0,9,0,4);c.addView(bal);c.addView(text("Solde actuel",12,MUTED,false));
            LinearLayout actions=row();TextView dep=button("+ Dépôt",0xFF176B62),wit=button("− Retrait",0xFF713C45);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);p.rightMargin=dp(6);actions.addView(dep,p);LinearLayout.LayoutParams p2=new LinearLayout.LayoutParams(0,-2,1);p2.leftMargin=dp(6);actions.addView(wit,p2);c.addView(actions);dep.setOnClickListener(v->transactionDialog(true));wit.setOnClickListener(v->transactionDialog(false));}
        section(content,"Mes comptes","Sélectionne un compte ou ajoute-en un autre.");
        for(JSONObject a:accounts){LinearLayout c=card(content);LinearLayout r=row();TextView name=text(a.optString("name"),15,WHITE,true);r.addView(name,new LinearLayout.LayoutParams(0,-2,1));TextView amount=text(String.format(Locale.US,"%.2f %s",a.optDouble("balance"),a.optString("currency")),13,a.optString("id").equals(selectedAccount)?GREEN:MUTED,true);r.addView(amount);c.addView(r);TextView choose=button(a.optString("id").equals(selectedAccount)?"COMPTE SÉLECTIONNÉ":"UTILISER CE COMPTE",a.optString("id").equals(selectedAccount)?0xFF176B62:0xFF263946);LinearLayout.LayoutParams q=new LinearLayout.LayoutParams(-1,-2);q.topMargin=dp(10);c.addView(choose,q);choose.setOnClickListener(v->{selectedAccount=a.optString("id");saveAccounts();render();});}
        TextView add=button("+ AJOUTER UN COMPTE",0xFF263F50);LinearLayout.LayoutParams ap=new LinearLayout.LayoutParams(-1,-2);ap.topMargin=dp(14);content.addView(add,ap);add.setOnClickListener(v->addAccountDialog());
        if(active!=null){LinearLayout history=card(content);history.addView(text("DERNIÈRES OPÉRATIONS",12,BLUE,true));JSONArray arr=active.optJSONArray("transactions");if(arr==null||arr.length()==0)history.addView(text("Aucune opération enregistrée.",12,MUTED,false));else for(int i=arr.length()-1;i>=Math.max(0,arr.length()-8);i--){JSONObject t=arr.optJSONObject(i);history.addView(text(t.optString("type")+" · "+t.optString("date")+" · "+String.format(Locale.US,"%.2f %s",t.optDouble("amount"),active.optString("currency")),12,t.optString("type").equals("Dépôt")?GREEN:RED,false));}}
    }
    private void addAccountDialog(){
        LinearLayout box=column();EditText name=field("Nom du compte (ex. FTMO, réel, démo)",InputType.TYPE_CLASS_TEXT);EditText currency=field("Devise (USD, EUR, MGA…)",InputType.TYPE_CLASS_TEXT);EditText balance=field("Solde initial",InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL);box.addView(name);box.addView(currency);box.addView(balance);
        new android.app.AlertDialog.Builder(this).setTitle("Nouveau compte").setView(box).setNegativeButton("Annuler",null).setPositiveButton("Créer",(d,w)->{try{if(name.getText().toString().trim().isEmpty())return;JSONObject a=new JSONObject();a.put("id",UUID.randomUUID().toString());a.put("name",name.getText().toString().trim());a.put("currency",currency.getText().toString().trim().isEmpty()?"USD":currency.getText().toString().trim().toUpperCase(Locale.ROOT));a.put("balance",Double.parseDouble(balance.getText().toString().isEmpty()?"0":balance.getText().toString()));a.put("transactions",new JSONArray());accounts.add(a);selectedAccount=a.optString("id");saveAccounts();render();}catch(Exception ex){Toast.makeText(this,"Solde invalide",Toast.LENGTH_SHORT).show();}}).show();
    }
    private void transactionDialog(boolean deposit){
        JSONObject a=activeAccount();if(a==null)return;EditText amount=field("Montant",InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL);EditText note=field("Note (facultatif)",InputType.TYPE_CLASS_TEXT);LinearLayout box=column();box.addView(amount);box.addView(note);
        new android.app.AlertDialog.Builder(this).setTitle(deposit?"Ajouter un dépôt":"Effectuer un retrait").setView(box).setNegativeButton("Annuler",null).setPositiveButton("Valider",(d,w)->{try{double value=Double.parseDouble(amount.getText().toString());if(value<=0)throw new Exception();double old=a.optDouble("balance");if(!deposit&&value>old){Toast.makeText(this,"Solde insuffisant",Toast.LENGTH_LONG).show();return;}a.put("balance",old+(deposit?value:-value));JSONArray arr=a.optJSONArray("transactions");if(arr==null)arr=new JSONArray();JSONObject t=new JSONObject();t.put("type",deposit?"Dépôt":"Retrait");t.put("amount",value);t.put("date",new SimpleDateFormat("yyyy-MM-dd HH:mm",Locale.getDefault()).format(new Date()));t.put("note",note.getText().toString());arr.put(t);a.put("transactions",arr);saveAccounts();render();}catch(Exception ex){Toast.makeText(this,"Montant invalide",Toast.LENGTH_SHORT).show();}}).show();
    }
    private void settings(){
        header("PERSONNALISATION","Paramètres","Adapte l'application à tes préférences.");
        LinearLayout theme=card(content);theme.addView(text("THÈME DE L'APPLICATION",13,WHITE,true));Spinner themes=spinner(new String[]{"Dark","Light"});themes.setSelection(prefs.getString("theme","Dark").equals("Light")?1:0);theme.addView(themes);themes.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){public void onNothingSelected(android.widget.AdapterView<?> p){}public void onItemSelected(android.widget.AdapterView<?> p,View v,int pos,long id){String value=pos==1?"Light":"Dark";if(!prefs.getString("theme","Dark").equals(value)){prefs.edit().putString("theme",value).apply();applyTheme();getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);render();}}});
        LinearLayout language=card(content);language.addView(text("LANGUE / LANGUAGE",13,WHITE,true));Spinner langs=spinner(new String[]{"Français","English","Malagasy"});String current=lang();langs.setSelection(current.equals("English")?1:current.equals("Malagasy")?2:0);langs.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){public void onNothingSelected(android.widget.AdapterView<?> p){}public void onItemSelected(android.widget.AdapterView<?> p,View v,int pos,long id){String value=pos==1?"English":pos==2?"Malagasy":"Français";if(!lang().equals(value)){prefs.edit().putString("language",value).apply();render();}}});
        LinearLayout info=card(content);info.addView(text("STOCKAGE",13,WHITE,true));info.addView(text("Trades et portefeuilles sont sauvegardés localement sur cet appareil.",12,MUTED,false));
    }
    private void more(){
        header("ESPACE PERSONNEL","Plus","Outils et préférences.");
        TextView analyticsButton=button("◫  ANALYSES & PERFORMANCE",0xFF263F50);content.addView(analyticsButton);analyticsButton.setOnClickListener(v->{page="Analyses";render();});
        TextView settingsButton=button("⚙  PARAMÈTRES",0xFF263F50);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(12);content.addView(settingsButton,p);settingsButton.setOnClickListener(v->{page="Paramètres";render();});
        TextView walletButton=button("◈  MON PORTEFEUILLE",0xFF263F50);LinearLayout.LayoutParams q=new LinearLayout.LayoutParams(-1,-2);q.topMargin=dp(12);content.addView(walletButton,q);walletButton.setOnClickListener(v->{page="Portefeuille";render();});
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