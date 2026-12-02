package com.momani.smarttransfer.helper;

import android.os.SystemClock;
import android.view.InputDevice;
import android.view.InputEvent;
import android.view.KeyCharacterMap;
import android.view.KeyEvent;

import java.io.ByteArrayOutputStream;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;

/**
 * Runs on the TV through app_process (as the shell user), started by the phone:
 * {@code CLASSPATH=<apk> app_process /system/bin com.momani.smarttransfer.helper.TextInjector <hex>}
 * Types the UTF-8 text given as hex, so Arabic and other characters {@code input text} can't type still arrive.
 */
public final class TextInjector {
    private static final int WAIT_FOR_FINISH = 2;

    public static void main(String[] args) {
        try {
            String text = new String(fromHex(args[0]), StandardCharsets.UTF_8);
            Object[] target = inputManager();
            Method inject = (Method) target[1];
            int i = 0;
            while (i < text.length()) {
                int n = Character.charCount(text.codePointAt(i));
                String ch = text.substring(i, i + n);
                i += n;
                KeyEvent e = new KeyEvent(SystemClock.uptimeMillis(), ch, KeyCharacterMap.VIRTUAL_KEYBOARD, 0);
                e.setSource(InputDevice.SOURCE_KEYBOARD);
                if (!Boolean.TRUE.equals(inject.invoke(target[0], e, WAIT_FOR_FINISH))) {
                    System.out.println("ERR rejected");
                    System.exit(1);
                }
            }
            System.out.println("OK");
        } catch (Throwable t) {
            System.out.println("ERR " + t);
            System.exit(1);
        }
    }

    /** Newer Android moved the shared instance to InputManagerGlobal; try it first. */
    private static Object[] inputManager() throws Exception {
        Exception last = null;
        for (String name : new String[] {"android.hardware.input.InputManagerGlobal", "android.hardware.input.InputManager"}) {
            try {
                Class<?> c = Class.forName(name);
                Object instance = c.getMethod("getInstance").invoke(null);
                Method inject = c.getMethod("injectInputEvent", InputEvent.class, int.class);
                return new Object[] {instance, inject};
            } catch (Exception e) {
                last = e;
            }
        }
        throw last;
    }

    private static byte[] fromHex(String hex) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        for (int i = 0; i + 1 < hex.length(); i += 2) out.write(Integer.parseInt(hex.substring(i, i + 2), 16));
        return out.toByteArray();
    }

    private TextInjector() {}
}
