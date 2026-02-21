package com.chadgauth.applogger;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.Set;

public class MethodLogger {
    
    private static LogManager logManager;
    private static final Set<String> hookedClasses = new HashSet<>();
    
    public static void hookMethodCalls(XC_LoadPackage.LoadPackageParam lpparam, LogManager manager) {
        logManager = manager;
        
        // Hook specific common classes
        hookCommonClasses(lpparam);
    }
    
    private static void hookCommonClasses(XC_LoadPackage.LoadPackageParam lpparam) {
        // Hook app's main package classes
        String packageName = lpparam.packageName;
        
        // This is a simplified version - in practice, you'd want to hook specific classes
        // based on user selection or scan the app's classes
        
        try {
            // Example: Hook all public methods of classes in the main package
            // This is very aggressive and will generate lots of logs
            
            XposedBridge.log("AppLogger: Method hooking ready for " + packageName);
            
            // Hook Activity methods as an example
            hookClassMethods("android.app.Activity", lpparam);
            hookClassMethods("android.app.Fragment", lpparam);
            
        } catch (Throwable t) {
            XposedBridge.log("AppLogger: Failed to setup method hooks: " + t.getMessage());
        }
    }
    
    private static void hookClassMethods(String className, XC_LoadPackage.LoadPackageParam lpparam) {
        if (hookedClasses.contains(className)) {
            return;
        }
        
        try {
            Class<?> clazz = XposedHelpers.findClass(className, lpparam.classLoader);
            Method[] methods = clazz.getDeclaredMethods();
            
            for (Method method : methods) {
                // Skip private methods and common noisy methods
                if (java.lang.reflect.Modifier.isPrivate(method.getModifiers())) {
                    continue;
                }
                
                String methodName = method.getName();
                if (methodName.equals("toString") || methodName.equals("hashCode") || 
                    methodName.equals("equals") || methodName.startsWith("get") || 
                    methodName.startsWith("set")) {
                    continue;
                }
                
                try {
                    XposedBridge.hookMethod(method, new XC_MethodHook() {
                        @Override
                        protected void beforeHookedMethod(MethodHookParam param) throws Throwable {
                            if (logManager != null && logManager.isLogging()) {
                                logManager.logMethod(
                                    param.thisObject.getClass().getName(),
                                    method.getName(),
                                    param.args
                                );
                            }
                        }
                    });
                } catch (Throwable t) {
                    // Method hooking failed, skip it
                }
            }
            
            hookedClasses.add(className);
            
        } catch (Throwable t) {
            XposedBridge.log("AppLogger: Failed to hook class " + className + ": " + t.getMessage());
        }
    }
    
    public static void hookSpecificClass(String className, XC_LoadPackage.LoadPackageParam lpparam) {
        hookClassMethods(className, lpparam);
    }
}
