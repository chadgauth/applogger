package com.chadgauth.applogger;

import android.view.View;
import android.widget.TextView;
import android.widget.EditText;
import android.widget.Button;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public class UILogger {
    
    private static LogManager logManager;
    
    public static void hookUIInteractions(XC_LoadPackage.LoadPackageParam lpparam, LogManager manager) {
        logManager = manager;
        
        // Hook View.OnClickListener
        hookClicks();
        
        // Hook OnClickListener.onClick() directly
        hookOnClickListener(lpparam);
        
        // Hook text input
        hookTextInput();
    }
    
    private static void hookClicks() {
        try {
            XposedHelpers.findAndHookMethod(View.class, "performClick", new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) throws Throwable {
                    if (logManager == null || !logManager.isLogging()) return;
                    
                    View view = (View) param.thisObject;
                    String viewInfo = getViewInfo(view);
                    
                    logManager.logUI("CLICK", viewInfo, null);
                }
            });
     
    
    private static void hookOnClickListener(XC_LoadPackage.LoadPackageParam lpparam) {
        try {
            XposedHelpers.findAndHookMethod(View.OnClickListener.class, "onClick", View.class, new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) throws Throwable {
                    if (logManager == null || !logManager.isLogging()) return;
                    
                    View view = (View) param.args[0];
                    String viewInfo = getViewInfo(view);
                    String listenerClass = param.thisObject.getClass().getName();
                    
                    logManager.logUI("ONCLICK", viewInfo, "Listener: " + listenerClass);
                }
            });
        } catch (Throwable t) {
            XposedBridge.log("AppLogger: Failed to hook OnClickListener: " + t.getMessage());
        }
    }   } catch (Throwable t) {
            XposedBridge.log("AppLogger: Failed to hook clicks: " + t.getMessage());
        }
    }
    
    private static void hookTextInput() {
        try {
            XposedHelpers.findAndHookMethod(TextView.class, "setText", CharSequence.class, 
                TextView.BufferType.class, boolean.class, int.class, new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) throws Throwable {
                    if (logManager == null || !logManager.isLogging()) return;
                    
                    TextView textView = (TextView) param.thisObject;
                    CharSequence text = (CharSequence) param.args[0];
                    
                    if (textView instanceof EditText && text != null) {
                        String viewInfo = getViewInfo(textView);
                        String textStr = text.toString();
                        if (textStr.length() > 50) {
                            textStr = textStr.substring(0, 50) + "...";
                        }
                        logManager.logUI("TEXT_INPUT", viewInfo, "\"" + textStr + "\"");
                    }
                }
            });
        } catch (Throwable t) {
            XposedBridge.log("AppLogger: Failed to hook text input: " + t.getMessage());
        }
    }
    
    private static String getViewInfo(View view) {
        StringBuilder info = new StringBuilder();
        info.append(view.getClass().getSimpleName());
        
        int id = view.getId();
        if (id != View.NO_ID) {
            try {
                String idName = view.getResources().getResourceEntryName(id);
                info.append("#").append(idName);
            } catch (Exception e) {
                info.append("#").append(Integer.toHexString(id));
            }
        }
        
        if (view instanceof TextView) {
            CharSequence text = ((TextView) view).getText();
            if (text != null && text.length() > 0) {
                String textStr = text.toString();
                if (textStr.length() > 30) {
                    textStr = textStr.substring(0, 30) + "...";
                }
                info.append(" [").append(textStr).append("]");
            }
        }
        
        if (view instanceof Button) {
            info.insert(0, "Button:");
        }
        
        return info.toString();
    }
}
