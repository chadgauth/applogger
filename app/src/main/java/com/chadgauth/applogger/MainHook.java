package com.chadgauth.applogger;

import android.app.Activity;
import android.app.Application;
import android.content.Context;
import android.os.Bundle;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public class MainHook implements IXposedHookLoadPackage {
    
    private static final String TAG = "AppLogger";
    private static LoggerOverlay overlay;
    private static LogManager logManager;
    
    @Override
    public void handleLoadPackage(final XC_LoadPackage.LoadPackageParam lpparam) throws Throwable {
        
        // Skip system apps and our own module
        if (lpparam.packageName.equals("android") || 
            lpparam.packageName.equals("com.chadgauth.applogger") ||
            lpparam.packageName.startsWith("com.android.") ||
            lpparam.packageName.startsWith("com.google.android.")) {
            return;
        }
        
        XposedBridge.log(TAG + ": Hooking " + lpparam.packageName);
        
        // Hook Application.onCreate to initialize overlay
        XposedHelpers.findAndHookMethod(Application.class, "onCreate", new XC_MethodHook() {
            @Override
            protected void afterHookedMethod(MethodHookParam param) throws Throwable {
                Application app = (Application) param.thisObject;
                
                // Initialize LogManager
                logManager = new LogManager(app, lpparam.packageName);
                
                // Wait for first activity to show overlay
                app.registerActivityLifecycleCallbacks(new Application.ActivityLifecycleCallbacks() {
                    @Override
                    public void onActivityCreated(Activity activity, Bundle savedInstanceState) {
                        if (overlay == null) {
                            overlay = new LoggerOverlay(activity, logManager);
                            overlay.show();
                        }
                    }
                    
                    @Override public void onActivityStarted(Activity activity) {}
                    @Override public void onActivityResumed(Activity activity) {}
                    @Override public void onActivityPaused(Activity activity) {}
                    @Override public void onActivityStopped(Activity activity) {}
                    @Override public void onActivitySaveInstanceState(Activity activity, Bundle outState) {}
                    @Override public void onActivityDestroyed(Activity activity) {}
                });
            }
        });
        
        // Hook Activity lifecycle
        hookActivityLifecycle(lpparam);
        
        // Hook network traffic
        NetworkLogger.hookNetworkTraffic(lpparam, logManager);
        
        // Hook UI interactions
        UILogger.hookUIInteractions(lpparam, logManager);
        
        // Hook Fragments (for tab switches)
        FragmentLogger.hookFragmentLifecycle(lpparam, logManager);
        
        // Hook database operations
        DatabaseLogger.hookDatabaseOperations(lpparam, logManager);
        
        // Hook method calls (selective - only when logging is active)
        MethodLogger.hookMethodCalls(lpparam, logManager);
    }
    
    private void hookActivityLifecycle(XC_LoadPackage.LoadPackageParam lpparam) {
        XposedHelpers.findAndHookMethod(Activity.class, "onCreate", Bundle.class, new XC_MethodHook() {
            @Override
            protected void afterHookedMethod(MethodHookParam param) throws Throwable {
                if (logManager != null && logManager.isLogging()) {
                    Activity activity = (Activity) param.thisObject;
                    logManager.log("LIFECYCLE", "Activity Created: " + activity.getClass().getName());
                }
            }
        });
        
        XposedHelpers.findAndHookMethod(Activity.class, "onResume", new XC_MethodHook() {
            @Override
            protected void afterHookedMethod(MethodHookParam param) throws Throwable {
                if (logManager != null && logManager.isLogging()) {
                    Activity activity = (Activity) param.thisObject;
                    logManager.log("LIFECYCLE", "Activity Resumed: " + activity.getClass().getName());
                }
            }
        });
    }
}
