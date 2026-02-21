package com.chadgauth.applogger;

import android.os.Bundle;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public class FragmentLogger {
    
    private static LogManager logManager;
    
    public static void hookFragmentLifecycle(XC_LoadPackage.LoadPackageParam lpparam, LogManager manager) {
        logManager = manager;
        
        // Hook androidx.fragment.app.Fragment
        hookAndroidXFragments(lpparam);
        
        // Hook old android.app.Fragment (deprecated but still used)
        hookLegacyFragments(lpparam);
    }
    
    private static void hookAndroidXFragments(XC_LoadPackage.LoadPackageParam lpparam) {
        try {
            Class<?> fragmentClass = XposedHelpers.findClass("androidx.fragment.app.Fragment", lpparam.classLoader);
            
            // onCreateView - when fragment UI is created
            XposedHelpers.findAndHookMethod(fragmentClass, "onCreateView", 
                android.view.LayoutInflater.class, android.view.ViewGroup.class, Bundle.class, 
                new XC_MethodHook() {
                    @Override
                    protected void afterHookedMethod(MethodHookParam param) throws Throwable {
                        if (logManager != null) {
                            Object fragment = param.thisObject;
                            String fragmentName = fragment.getClass().getSimpleName();
                            logManager.log("FRAGMENT", "Fragment View Created: " + fragmentName);
                        }
                    }
                });
            
            // onResume - when fragment becomes visible/active
            XposedHelpers.findAndHookMethod(fragmentClass, "onResume", new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) throws Throwable {
                    if (logManager != null) {
                        Object fragment = param.thisObject;
                        String fragmentName = fragment.getClass().getSimpleName();
                        logManager.log("FRAGMENT", "Fragment Resumed (visible): " + fragmentName);
                    }
                }
            });
            
            // onPause - when fragment becomes hidden
            XposedHelpers.findAndHookMethod(fragmentClass, "onPause", new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) throws Throwable {
                    if (logManager != null) {
                        Object fragment = param.thisObject;
                        String fragmentName = fragment.getClass().getSimpleName();
                        logManager.log("FRAGMENT", "Fragment Paused (hidden): " + fragmentName);
                    }
                }
            });
            
            XposedBridge.log("AppLogger: Successfully hooked AndroidX Fragments");
            
        } catch (Throwable t) {
            // AndroidX fragments not available in this app
            XposedBridge.log("AppLogger: AndroidX Fragments not found: " + t.getMessage());
        }
    }
    
    private static void hookLegacyFragments(XC_LoadPackage.LoadPackageParam lpparam) {
        try {
            Class<?> fragmentClass = XposedHelpers.findClass("android.app.Fragment", lpparam.classLoader);
            
            XposedHelpers.findAndHookMethod(fragmentClass, "onResume", new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) throws Throwable {
                    if (logManager != null) {
                        Object fragment = param.thisObject;
                        String fragmentName = fragment.getClass().getSimpleName();
                        logManager.log("FRAGMENT", "Legacy Fragment Resumed: " + fragmentName);
                    }
                }
            });
            
            XposedBridge.log("AppLogger: Successfully hooked Legacy Fragments");
            
        } catch (Throwable t) {
            // Legacy fragments not used
            XposedBridge.log("AppLogger: Legacy Fragments not found: " + t.getMessage());
        }
    }
}
