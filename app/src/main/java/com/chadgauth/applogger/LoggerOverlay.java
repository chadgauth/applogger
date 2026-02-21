package com.chadgauth.applogger;

import android.content.Context;
import android.graphics.PixelFormat;
import android.graphics.Color;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public class LoggerOverlay {
    
    private final Context context;
    private final LogManager logManager;
    private final WindowManager windowManager;
    private View floatingView;
    private boolean isExpanded = false;
    private boolean isLogging = false;
    private TextView statusText;
    private TextView countText;
    private Handler updateHandler;
    
    public LoggerOverlay(Context context, LogManager logManager) {
        this.context = context;
        this.logManager = logManager;
        this.windowManager = (WindowManager) context.getSystemService(Context.WINDOW_SERVICE);
        this.updateHandler = new Handler(Looper.getMainLooper());
        createFloatingView();
    }
    
    private void createFloatingView() {
        WindowManager.LayoutParams params = new WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        );
        
        params.gravity = Gravity.TOP | Gravity.END;
        params.x = 20;
        params.y = 100;
        
        floatingView = createView();
        floatingView.setLayoutParams(params);
        
        // Make draggable
        makeDraggable(floatingView, params);
    }
    
    private View createView() {
        LinearLayout container = new LinearLayout(context);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setBackgroundColor(Color.parseColor("#E0000000"));
        container.setPadding(16, 16, 16, 16);
        
        // Toggle button (always visible)
        Button toggleBtn = new Button(context);
        toggleBtn.setText("📝");
        toggleBtn.setTextSize(24);
        toggleBtn.setBackgroundColor(Color.parseColor("#4CAF50"));
        toggleBtn.setTextColor(Color.WHITE);
        toggleBtn.setOnClickListener(v -> toggleExpanded());
        container.addView(toggleBtn, new LinearLayout.LayoutParams(120, 120));
        
        // Expanded controls (hidden by default)
        LinearLayout expandedPanel = new LinearLayout(context);
        expandedPanel.setOrientation(LinearLayout.VERTICAL);
        expandedPanel.setVisibility(View.GONE);
        expandedPanel.setPadding(0, 16, 0, 0);
        
        // Status text
        statusText = new TextView(context);
        statusText.setText("⏸️ Ready");
        statusText.setTextColor(Color.WHITE);
        statusText.setTextSize(14);
        expandedPanel.addView(statusText);
        
        // Count text
        countText = new TextView(context);
        countText.setText("0 entries");
        countText.setTextColor(Color.parseColor("#AAAAAA"));
        countText.setTextSize(12);
        expandedPanel.addView(countText);
        
        // Start/Stop button
        Button startStopBtn = new Button(context);
        startStopBtn.setText("Start Logging");
        startStopBtn.setBackgroundColor(Color.parseColor("#2196F3"));
        startStopBtn.setTextColor(Color.WHITE);
        startStopBtn.setOnClickListener(v -> toggleLogging(startStopBtn));
        expandedPanel.addView(startStopBtn, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        
        // Export button
        Button exportBtn = new Button(context);
        exportBtn.setText("Export");
        exportBtn.setBackgroundColor(Color.parseColor("#FF9800"));
        exportBtn.setTextColor(Color.WHITE);
        exportBtn.setOnClickListener(v -> exportLogs());
        expandedPanel.addView(exportBtn, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        
        // Clear button
        Button clearBtn = new Button(context);
        clearBtn.setText("Clear");
        clearBtn.setBackgroundColor(Color.parseColor("#F44336"));
        clearBtn.setTextColor(Color.WHITE);
        clearBtn.setOnClickListener(v -> clearLogs());
        expandedPanel.addView(clearBtn, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        
        container.addView(expandedPanel);
        container.setTag(expandedPanel);
        
        return container;
    }
    
    private void toggleExpanded() {
        isExpanded = !isExpanded;
        View expandedPanel = (View) floatingView.getTag();
        expandedPanel.setVisibility(isExpanded ? View.VISIBLE : View.GONE);
    }
    
    private void toggleLogging(Button btn) {
        isLogging = !isLogging;
        
        if (isLogging) {
            logManager.startLogging();
            btn.setText("Stop Logging");
            btn.setBackgroundColor(Color.parseColor("#F44336"));
            statusText.setText("🔴 Recording");
            startUpdateTimer();
        } else {
            logManager.stopLogging();
            btn.setText("Start Logging");
            btn.setBackgroundColor(Color.parseColor("#2196F3"));
            statusText.setText("⏸️ Stopped");
            stopUpdateTimer();
            
            // Auto-export and clear
            if (logManager.getLogCount() > 3) { // Only export if there's actual data beyond system messages
                String path = logManager.exportLogs();
                if (path != null) {
                    Toast.makeText(context, "Auto-exported to:\n" + path, Toast.LENGTH_LONG).show();
                    logManager.clear();
                    updateCount();
                }
            }
        }
    }
    
    private void exportLogs() {
        String path = logManager.exportLogs();
        if (path != null) {
            Toast.makeText(context, "Exported to:\n" + path, Toast.LENGTH_LONG).show();
        } else {
            Toast.makeText(context, "Export failed", Toast.LENGTH_SHORT).show();
        }
    }
    
    private void clearLogs() {
        logManager.clear();
        updateCount();
        Toast.makeText(context, "Logs cleared", Toast.LENGTH_SHORT).show();
    }
    
    private void startUpdateTimer() {
        updateHandler.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (isLogging) {
                    updateCount();
                    updateHandler.postDelayed(this, 500);
                }
            }
        }, 500);
    }
    
    private void stopUpdateTimer() {
        updateHandler.removeCallbacksAndMessages(null);
        updateCount();
    }
    
    private void updateCount() {
        countText.setText(logManager.getLogCount() + " entries");
    }
    
    private void makeDraggable(View view, WindowManager.LayoutParams params) {
        view.setOnTouchListener(new View.OnTouchListener() {
            private int initialX, initialY;
            private float initialTouchX, initialTouchY;
            
            @Override
            public boolean onTouch(View v, MotionEvent event) {
                switch (event.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        initialX = params.x;
                        initialY = params.y;
                        initialTouchX = event.getRawX();
                        initialTouchY = event.getRawY();
                        return false;
                        
                    case MotionEvent.ACTION_MOVE:
                        params.x = initialX + (int) (initialTouchX - event.getRawX());
                        params.y = initialY + (int) (event.getRawY() - initialTouchY);
                        windowManager.updateViewLayout(floatingView, params);
                        return false;
                }
                return false;
            }
        });
    }
    
    public void show() {
        try {
            if (floatingView.getWindowToken() == null && floatingView.getParent() == null) {
                windowManager.addView(floatingView, floatingView.getLayoutParams());
            }
        } catch (Exception e) {
            // Overlay permission not granted
        }
    }
    
    public void hide() {
        try {
            if (floatingView.getWindowToken() != null && floatingView.getParent() != null) {
                windowManager.removeView(floatingView);
            }
        } catch (Exception e) {
            // Already removed
        }
    }
}
