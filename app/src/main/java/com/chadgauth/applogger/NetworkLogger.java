package com.chadgauth.applogger;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

public class NetworkLogger {
    
    private static LogManager logManager;
    
    public static void hookNetworkTraffic(XC_LoadPackage.LoadPackageParam lpparam, LogManager manager) {
        logManager = manager;
        
        // Hook HttpURLConnection
        hookHttpURLConnection(lpparam);
        
        // Hook OkHttp if available
        hookOkHttp(lpparam);
    }
    
    private static void hookHttpURLConnection(XC_LoadPackage.LoadPackageParam lpparam) {
        try {
            XposedHelpers.findAndHookMethod(HttpURLConnection.class, "connect", new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) throws Throwable {
                    if (logManager == null || !logManager.isLogging()) return;
                    
                    HttpURLConnection conn = (HttpURLConnection) param.thisObject;
                    URL url = conn.getURL();
                    String method = conn.getRequestMethod();
                    
                    logManager.log("NETWORK", "Connecting: " + method + " " + url.toString());
                }
            });
            
            XposedHelpers.findAndHookMethod(HttpURLConnection.class, "getInputStream", new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) throws Throwable {
                    if (logManager == null || !logManager.isLogging()) return;
                    
                    HttpURLConnection conn = (HttpURLConnection) param.thisObject;
                    InputStream is = (InputStream) param.getResult();
                    
                    // Wrap the input stream to capture response
                    param.setResult(new LoggingInputStream(is, conn, logManager));
                }
            });
            
        } catch (Throwable t) {
            XposedBridge.log("AppLogger: Failed to hook HttpURLConnection: " + t.getMessage());
        }
    }
    
    private static void hookOkHttp(XC_LoadPackage.LoadPackageParam lpparam) {
        try {
            Class<?> okHttpClient = XposedHelpers.findClass("okhttp3.OkHttpClient", lpparam.classLoader);
            Class<?> call = XposedHelpers.findClass("okhttp3.Call", lpparam.classLoader);
            
            XposedHelpers.findAndHookMethod(call, "execute", new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) throws Throwable {
                    if (logManager == null || !logManager.isLogging()) return;
                    
                    Object request = XposedHelpers.callMethod(param.thisObject, "request");
                    Object url = XposedHelpers.callMethod(request, "url");
                    String method = (String) XposedHelpers.callMethod(request, "method");
                    
                    logManager.log("NETWORK", "OkHttp " + method + " " + url.toString());
                }
            });
            
        } catch (Throwable t) {
            // OkHttp not available in this app
        }
    }
    
    private static class LoggingInputStream extends InputStream {
        private final InputStream wrapped;
        private final HttpURLConnection conn;
        private final LogManager manager;
        private final long startTime;
        
        LoggingInputStream(InputStream wrapped, HttpURLConnection conn, LogManager manager) {
            this.wrapped = wrapped;
            this.conn = conn;
            this.manager = manager;
            this.startTime = System.currentTimeMillis();
        }
        
        @Override
        public int read() throws java.io.IOException {
            return wrapped.read();
        }
        
        @Override
        public int read(byte[] b, int off, int len) throws java.io.IOException {
            int result = wrapped.read(b, off, len);
            // Log the response data if needed
            return result;
        }
        
        @Override
        public void close() throws java.io.IOException {
            long duration = System.currentTimeMillis() - startTime;
            try {
                int responseCode = conn.getResponseCode();
                manager.log("NETWORK", "Response: " + responseCode + " (took " + duration + "ms)");
            } catch (Exception e) {
                // Ignore
            }
            wrapped.close();
        }
    }
}
