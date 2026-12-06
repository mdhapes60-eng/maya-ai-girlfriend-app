package com.nayem.mayaai;
import android.app.Service; import android.content.Intent; import android.graphics.*; import android.graphics.drawable.GradientDrawable;
import android.os.*; import android.view.*; import android.widget.TextView;
public class FloatingBubbleService extends Service {
    public static FloatingBubbleService instance;
    private WindowManager wm; private TextView bubble; private WindowManager.LayoutParams params; private GradientDrawable bg;
    @Override public IBinder onBind(Intent i) { return null; }
    @Override public void onCreate() {
        super.onCreate(); instance = this; wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        bubble = new TextView(this); bubble.setText("🔮"); bubble.setTextSize(26); bubble.setGravity(Gravity.CENTER);
        bg = new GradientDrawable(); bg.setShape(GradientDrawable.OVAL);
        bg.setColor(Color.parseColor("#EC4899")); bg.setStroke(6, Color.parseColor("#A78BFA")); bubble.setBackground(bg);
        int type = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY : WindowManager.LayoutParams.TYPE_PHONE;
        params = new WindowManager.LayoutParams(155, 155, type, WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT);
        params.gravity = Gravity.TOP | Gravity.START; params.x = 40; params.y = 280;
        bubble.setOnTouchListener(new View.OnTouchListener() {
            int initX, initY; float touchX, touchY;
            @Override public boolean onTouch(View v, MotionEvent e) {
                if (e.getAction() == MotionEvent.ACTION_DOWN) { initX = params.x; initY = params.y; touchX = e.getRawX(); touchY = e.getRawY(); return true; }
                if (e.getAction() == MotionEvent.ACTION_MOVE) { params.x = initX + (int)(e.getRawX() - touchX); params.y = initY + (int)(e.getRawY() - touchY); wm.updateViewLayout(bubble, params); return true; }
                if (e.getAction() == MotionEvent.ACTION_UP && Math.abs(e.getRawX() - touchX) < 12 && Math.abs(e.getRawY() - touchY) < 12) {
                    Intent i = new Intent(FloatingBubbleService.this, MainActivity.class); i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP); startActivity(i); return true;
                } return false;
            }
        }); wm.addView(bubble, params);
    }
    public void setOrbColor(String mode) {
        if (bg == null || bubble == null) return;
        bubble.post(() -> {
            if ("listening".equals(mode)) { bg.setColor(Color.parseColor("#10B981")); bg.setStroke(6, Color.WHITE); }
            else if ("speaking".equals(mode)) { bg.setColor(Color.parseColor("#EC4899")); bg.setStroke(6, Color.YELLOW); }
            else { bg.setColor(Color.parseColor("#8B5CF6")); bg.setStroke(5, Color.WHITE); }
        });
    }
    @Override public void onDestroy() { super.onDestroy(); instance = null; if (bubble != null && wm != null) wm.removeView(bubble); }
}