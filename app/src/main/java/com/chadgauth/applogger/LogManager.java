package com.chadgauth.applogger;

import android.content.Context;
import android.os.Environment;
import android.util.Log;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ConcurrentLinkedQueue;

public class LogManager {
    
    private static final String TAG = "AppLogger";
    private final Context context;
    private final String packageName;
    private boolean isLogging = false;
    private final ConcurrentLinkedQueue<LogEntry> logQueue;
    private final SimpleDateFormat dateFormat;
    private long sessionStart;
    
    public LogManager(Context context, String packageName) {
        this.context = context;
        this.packageName = packageName;
        this.logQueue = new ConcurrentLinkedQueue<>();
        this.dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US);
    }
    
    public void startLogging() {
        isLogging = true;
        sessionStart = System.currentTimeMillis();
        log("SYSTEM", "=== Logging Started ===");
        log("SYSTEM", "Package: " + packageName);
        log("SYSTEM", "Time: " + dateFormat.format(new Date()));
    }
    
    public void stopLogging() {
        if (isLogging) {
            long duration = System.currentTimeMillis() - sessionStart;
            log("SYSTEM", "=== Logging Stopped ===");
            log("SYSTEM", "Duration: " + (duration / 1000.0) + " seconds");
            log("SYSTEM", "Total entries: " + logQueue.size());
        }
        isLogging = false;
    }
    
    public boolean isLogging() {
        return isLogging;
    }
    
    public void log(String category, String message) {
        if (!isLogging && !category.equals("SYSTEM")) {
            return;
        }
        
        LogEntry entry = new LogEntry(
            System.currentTimeMillis(),
            category,
            Thread.currentThread().getName(),
            message
        );
        
        logQueue.offer(entry);
        Log.d(TAG, "[" + category + "] " + message);
    }
    
    public void logMethod(String className, String methodName, Object[] args) {
        if (!isLogging) return;
        
        StringBuilder sb = new StringBuilder();
        sb.append(className).append(".").append(methodName).append("(");
        
        if (args != null && args.length > 0) {
            for (int i = 0; i < args.length; i++) {
                if (i > 0) sb.append(", ");
                if (args[i] == null) {
                    sb.append("null");
                } else {
                    String argStr = args[i].toString();
                    if (argStr.length() > 100) {
                        argStr = argStr.substring(0, 100) + "...";
                    }
                    sb.append(argStr);
                }
            }
        }
        sb.append(")");
        
        log("METHOD", sb.toString());
    }
    
    public void logNetwork(String method, String url, String requestBody, String response, long duration) {
        if (!isLogging) return;
        
        StringBuilder sb = new StringBuilder();
        sb.append(method).append(" ").append(url);
        sb.append(" [").append(duration).append("ms]");
        
        if (requestBody != null && !requestBody.isEmpty()) {
            sb.append("\n  Request: ").append(requestBody.length() > 200 ? requestBody.substring(0, 200) + "..." : requestBody);
        }
        
        if (response != null && !response.isEmpty()) {
            sb.append("\n  Response: ").append(response.length() > 200 ? response.substring(0, 200) + "..." : response);
        }
        
        log("NETWORK", sb.toString());
    }
    
    public void logUI(String eventType, String viewInfo, String details) {
        if (!isLogging) return;
        
        StringBuilder sb = new StringBuilder();
        sb.append(eventType).append(" → ").append(viewInfo);
        if (details != null && !details.isEmpty()) {
            sb.append(" | ").append(details);
        }
        
        log("UI", sb.toString());
    }
    
    public void clear() {
        logQueue.clear();
        log("SYSTEM", "Log cleared");
    }
    
    public String exportLogs() {
        try {
            File downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
            String filename = "applogger_" + packageName + "_" + System.currentTimeMillis() + ".txt";
            File logFile = new File(downloadsDir, filename);
            
            FileWriter writer = new FileWriter(logFile);
            writer.write("AppLogger Report\n");
            writer.write("Package: " + packageName + "\n");
            writer.write("Generated: " + dateFormat.format(new Date()) + "\n");
            writer.write("Total Entries: " + logQueue.size() + "\n");
            writer.write("=".repeat(80) + "\n\n");
            
            for (LogEntry entry : logQueue) {
                writer.write(String.format("[%s] [%s] [%s]\n%s\n\n",
                    dateFormat.format(new Date(entry.timestamp)),
                    entry.category,
                    entry.thread,
                    entry.message
                ));
            }
            
            writer.close();
            log("SYSTEM", "Log exported to: " + logFile.getAbsolutePath());
            return logFile.getAbsolutePath();
            
        } catch (IOException e) {
            Log.e(TAG, "Failed to export logs", e);
            return null;
        }
    }
    
    public int getLogCount() {
        return logQueue.size();
    }
    
    private static class LogEntry {
        final long timestamp;
        final String category;
        final String thread;
        final String message;
        
        LogEntry(long timestamp, String category, String thread, String message) {
            this.timestamp = timestamp;
            this.category = category;
            this.thread = thread;
            this.message = message;
        }
    }
}
