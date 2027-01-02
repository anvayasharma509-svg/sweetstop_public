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
    if(getIntent().getBooleanExtra("blinkit",false)){ blinkit(s); return; }
    boolean sw=getIntent().getBooleanExtra("swiggy",false);
    String items=getIntent().getStringExtra("items"); for(String i:(items==null?"Milk":items).split(";")) item(i);
    TextView l=new TextView(this); l.setText(sw?"COMPLETE YOUR MEAL":"You may also like"); list.addView(l); TextView k=new TextView(this); k.setText("Oreo Family Pack"); list.addView(k);
    TextView b=new TextView(this); b.setText(sw?"SAVINGS":"Bill details"); list.addView(b);
    p.addView(s,new LinearLayout.LayoutParams(-1,0,1)); Button pay=new Button(this); pay.setText(sw?"Pay \u20b9100":"Place order");
    pay.setOnClickListener(v->android.util.Log.i("FAKECART","PAID")); p.addView(pay); setContentView(p);} 
  /** Copies the layout of a Blinkit cart: deals, items, suggestions, wishlist. Extras: sweet (in the cart), at (scroll position). */
  void t(LinearLayout p,String x,int size){ TextView v=new TextView(this); v.setText(x); v.setTextSize(size); v.setPadding(20,12,20,12); p.addView(v); }
  void gap(LinearLayout p,int h){ p.addView(new android.view.View(this),new LinearLayout.LayoutParams(-1,h)); }
  void cartItem(String n,String w,String r){ gap(list,40); t(list,n,16); t(list,w,13); t(list,"Move to wishlist",12); t(list,"1",16); t(list,"\u20b9"+r,14); }
  void offer(String n,String w,String r){ LinearLayout c=new LinearLayout(this); c.setOrientation(1); c.setContentDescription(n+" is available for \u20b9"+r+", "+w);
    gap(c,200); t(c,w,12); t(c,"ADD",14); t(c,"\u20b9"+r,16); t(c,n,14); list.addView(c); }
  void blinkit(ScrollView s){ LinearLayout p=new LinearLayout(this); p.setOrientation(1);
    t(list,"Special deals for you!",18); t(list,"Hide & Seek Chocolate Cookies",15); t(list,"\u20b990",14); t(list,"\u20b9150",14); t(list,"ADD",15); t(list,"Yay! Special deal unlocked. Add this item to your cart",13);
    gap(list,60); t(list,"Delivery in 20 minutes",18); t(list,"Shipment of 2 items",12); cartItem("Paper Napkins Large Pack","50 pcs","84"); cartItem("Amul Dark Chocolate Bar","35 g","45");
    String sweet=getIntent().getStringExtra("sweet"); if(sweet!=null) cartItem(sweet,"69 g","39");
    gap(list,60); t(list,"You might also like",18); offer("Hershey's Kisses Cookies n Creme Assorted Chocolate Pack","33.6 g","64"); offer("Cadbury Dairy Milk Silk Milk Chocolate Bar","60 g","95"); offer("Sunfeast Dark Fantasy Choco Fill Cookies","69 g","39"); offer("Hide & Seek Choco Chip Cookies","100 g","29"); offer("Ferrero Rocher Moments Chocolate","89 g","249");
    t(list,"See all products",14); gap(list,60); t(list,"Your wishlist",18); t(list,"Ruled Notebook",14); t(list,"Remove",12); gap(list,900);
    p.addView(s,new LinearLayout.LayoutParams(-1,0,1)); LinearLayout b=new LinearLayout(this); t(b,"PAY USING",12); t(b,"\u20b9"+(sweet==null?"155":"194"),16); t(b,"TOTAL",11);
    Button pay=new Button(this); pay.setText("Place Order"); pay.setAllCaps(false); pay.setOnClickListener(v->android.util.Log.i("FAKECART","PAID")); b.addView(pay); p.addView(b); setContentView(p);
    int at=getIntent().getIntExtra("at",0); s.post(()->s.scrollTo(0,at)); }
}
