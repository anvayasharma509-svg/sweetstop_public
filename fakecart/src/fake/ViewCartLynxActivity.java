package fake;
import android.app.Activity; import android.graphics.BitmapFactory; import android.os.Bundle; import android.view.*; import android.widget.ImageView;
/** Test stand-in for a cart that gives other apps no text: just a picture, with a pay button at the bottom right. */
public class ViewCartLynxActivity extends Activity {
  protected void onCreate(Bundle b){ super.onCreate(b);
    getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN, WindowManager.LayoutParams.FLAG_FULLSCREEN);
    ImageView v=new ImageView(this); v.setScaleType(ImageView.ScaleType.FIT_XY);
    v.setImageBitmap(BitmapFactory.decodeFile(getFilesDir()+"/"+getIntent().getStringExtra("pic")));
    v.setOnTouchListener((x,e)->{ if(e.getAction()==0 && e.getY()>x.getHeight()*0.88) android.util.Log.i("FAKECART","PAID"); return true;});
    setContentView(v); } }
