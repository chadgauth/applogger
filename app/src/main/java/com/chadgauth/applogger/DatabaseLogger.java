package com.chadgauth.applogger;

import android.database.sqlite.SQLiteDatabase;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public class DatabaseLogger {
    
    private static LogManager logManager;
    
    public static void hookDatabaseOperations(XC_LoadPackage.LoadPackageParam lpparam, LogManager manager) {
        logManager = manager;
        
        hookSQLiteDatabase();
    }
    
    private static void hookSQLiteDatabase() {
        try {
            // Hook execSQL for execute statements (INSERT, UPDATE, DELETE, CREATE, etc.)
            XposedHelpers.findAndHookMethod(SQLiteDatabase.class, "execSQL", String.class, new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) throws Throwable {
                    if (logManager == null || !logManager.isLogging()) return;
                    
                    String sql = (String) param.args[0];
                    logManager.log("DATABASE", "execSQL: " + sql);
                }
            });
            
            // Hook rawQuery for SELECT statements
            XposedHelpers.findAndHookMethod(SQLiteDatabase.class, "rawQuery", String.class, String[].class, new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) throws Throwable {
                    if (logManager == null || !logManager.isLogging()) return;
                    
                    String sql = (String) param.args[0];
                    String[] selectionArgs = (String[]) param.args[1];
                    
                    StringBuilder sb = new StringBuilder();
                    sb.append("rawQuery: ").append(sql);
                    if (selectionArgs != null && selectionArgs.length > 0) {
                        sb.append(" | Args: [");
                        for (int i = 0; i < selectionArgs.length; i++) {
                            if (i > 0) sb.append(", ");
                            sb.append(selectionArgs[i]);
                        }
                        sb.append("]");
                    }
                    
                    logManager.log("DATABASE", sb.toString());
                }
            });
            
            // Hook insert operations
            XposedHelpers.findAndHookMethod(SQLiteDatabase.class, "insert", 
                String.class, String.class, android.content.ContentValues.class, new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) throws Throwable {
                    if (logManager == null || !logManager.isLogging()) return;
                    
                    String table = (String) param.args[0];
                    android.content.ContentValues values = (android.content.ContentValues) param.args[2];
                    
                    logManager.log("DATABASE", "INSERT into " + table + " | Values: " + values.toString());
                }
            });
            
            // Hook update operations
            XposedHelpers.findAndHookMethod(SQLiteDatabase.class, "update", 
                String.class, android.content.ContentValues.class, String.class, String[].class, new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) throws Throwable {
                    if (logManager == null || !logManager.isLogging()) return;
                    
                    String table = (String) param.args[0];
                    android.content.ContentValues values = (android.content.ContentValues) param.args[1];
                    String whereClause = (String) param.args[2];
                    
                    logManager.log("DATABASE", "UPDATE " + table + " | Set: " + values.toString() + " | Where: " + whereClause);
                }
            });
            
            // Hook delete operations
            XposedHelpers.findAndHookMethod(SQLiteDatabase.class, "delete", 
                String.class, String.class, String[].class, new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) throws Throwable {
                    if (logManager == null || !logManager.isLogging()) return;
                    
                    String table = (String) param.args[0];
                    String whereClause = (String) param.args[1];
                    
                    logManager.log("DATABASE", "DELETE from " + table + " | Where: " + whereClause);
                }
            });
            
            XposedBridge.log("AppLogger: Successfully hooked SQLite database operations");
            
        } catch (Throwable t) {
            XposedBridge.log("AppLogger: Failed to hook database: " + t.getMessage());
        }
    }
}
