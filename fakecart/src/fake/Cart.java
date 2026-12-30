package fake;
import android.app.Activity; import android.os.Bundle; import android.widget.*;
/** Test stand-in for a delivery app cart. Never install it on a phone that has the real Blinkit. */
public class Cart extends Activity {
  LinearLayout list;
  void item(String s){ LinearLayout r=new LinearLayout(this); TextView t=new TextView(this); t.setText(s); t.setTextSize(20);
    Button b=new Button(this); b.setText("Remove"); b.setOnClickListener(v->list.removeView(r));
    r.addView(t,new LinearLayout.LayoutParams(0,-2,1)); r.addView(b); list.addView(r);}
  protected void onCreate(Bundle x){ super.onCreate(x); LinearLayout p=new LinearLayout(this); p.setOrientation(1);
    list=new LinearLayout(this); list.setOrientation(1); ScrollView s=new ScrollView(this); s.addView(list);
    boolean sw=getIntent().getBooleanExtra("swiggy",false);
    String items=getIntent().getStringExtra("items"); for(String i:(items==null?"Milk":items).split(";")) item(i);
    TextView l=new TextView(this); l.setText(sw?"COMPLETE YOUR MEAL":"You may also like"); list.addView(l); TextView k=new TextView(this); k.setText("Oreo Family Pack"); list.addView(k);
    TextView b=new TextView(this); b.setText(sw?"SAVINGS":"Bill details"); list.addView(b);
    p.addView(s,new LinearLayout.LayoutParams(-1,0,1)); Button pay=new Button(this); pay.setText(sw?"Pay \u20b9100":"Place order");
    pay.setOnClickListener(v->android.util.Log.i("FAKECART","PAID")); p.addView(pay); setContentView(p);} }
