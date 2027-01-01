package rikka.shizuku.server.util;

import android.util.Log;

import java.io.IOException;
import java.util.Locale;
import java.util.logging.FileHandler;
import java.util.logging.SimpleFormatter;

public class Logger {

    public interface EventDispatcher {
        void dispatch(int priority, String tag, String message, Throwable throwable);
    }

    private static volatile EventDispatcher sEventDispatcher;

    public static void setEventDispatcher(EventDispatcher dispatcher) {
        sEventDispatcher = dispatcher;
    }

    private final String tag;
    private final java.util.logging.Logger LOGGER;

    public Logger(String tag) {
        this.tag = tag;
        this.LOGGER = null;
    }

    public Logger(String tag, String file) {
        this.tag = tag;
        this.LOGGER = java.util.logging.Logger.getLogger(tag);
        try {
            FileHandler fh = new FileHandler(file, true);
            fh.setFormatter(new SimpleFormatter());
            LOGGER.addHandler(fh);
        } catch (IOException e) {
            Log.e(tag, "Failed to initialize file logger", e);
        }
    }

    public boolean isLoggable(String tag, int level) {
        return true;
    }

    public void v(String msg) {
        if (isLoggable(tag, Log.VERBOSE)) {
            println(Log.VERBOSE, msg);
        }
    }

    public void v(String fmt, Object... args) {
        if (isLoggable(tag, Log.VERBOSE)) {
            println(Log.VERBOSE, String.format(Locale.ENGLISH, fmt, args));
        }
    }

    public void v(String msg, Throwable tr) {
        if (isLoggable(tag, Log.VERBOSE)) {
            println(Log.VERBOSE, msg + '\n' + Log.getStackTraceString(tr));
        }
    }

    public void d(String msg) {
        if (isLoggable(tag, Log.DEBUG)) {
            println(Log.DEBUG, msg);
        }
    }

    public void d(String fmt, Object... args) {
        if (isLoggable(tag, Log.DEBUG)) {
            println(Log.DEBUG, String.format(Locale.ENGLISH, fmt, args));
        }
    }

    public void d(String msg, Throwable tr) {
        if (isLoggable(tag, Log.DEBUG)) {
            println(Log.DEBUG, msg + '\n' + Log.getStackTraceString(tr));
        }
    }

    public void i(String msg) {
        if (isLoggable(tag, Log.INFO)) {
            println(Log.INFO, msg);
        }
    }

    public void i(String fmt, Object... args) {
        if (isLoggable(tag, Log.INFO)) {
            println(Log.INFO, String.format(Locale.ENGLISH, fmt, args));
        }
    }

    public void i(String msg, Throwable tr) {
        if (isLoggable(tag, Log.INFO)) {
            println(Log.INFO, msg + '\n' + Log.getStackTraceString(tr));
        }
    }

    public void w(String msg) {
        if (isLoggable(tag, Log.WARN)) {
            println(Log.WARN, msg);
        }
    }

    public void w(String fmt, Object... args) {
        if (isLoggable(tag, Log.WARN)) {
            println(Log.WARN, String.format(Locale.ENGLISH, fmt, args));
        }
    }

    public void w(Throwable tr, String fmt, Object... args) {
        if (isLoggable(tag, Log.WARN)) {
            println(Log.WARN, String.format(Locale.ENGLISH, fmt, args) + '\n' + Log.getStackTraceString(tr));
        }
    }

    public void w(String msg, Throwable tr) {
        if (isLoggable(tag, Log.WARN)) {
            println(Log.WARN, msg + '\n' + Log.getStackTraceString(tr));
        }
    }

    public void e(String msg) {
        if (isLoggable(tag, Log.ERROR)) {
            println(Log.ERROR, msg);
            dispatchEvent(Log.ERROR, msg, null);
        }
    }

    public void e(String fmt, Object... args) {
        if (isLoggable(tag, Log.ERROR)) {
            String msg = String.format(Locale.ENGLISH, fmt, args);
            println(Log.ERROR, msg);
            dispatchEvent(Log.ERROR, msg, null);
        }
    }

    public void e(String msg, Throwable tr) {
        if (isLoggable(tag, Log.ERROR)) {
            println(Log.ERROR, msg + '\n' + Log.getStackTraceString(tr));
            dispatchEvent(Log.ERROR, msg, tr);
        }
    }

    public void e(Throwable tr, String fmt, Object... args) {
        if (isLoggable(tag, Log.ERROR)) {
            String msg = String.format(Locale.ENGLISH, fmt, args);
            println(Log.ERROR, msg + '\n' + Log.getStackTraceString(tr));
            dispatchEvent(Log.ERROR, msg, tr);
        }
    }

    private void dispatchEvent(int priority, String msg, Throwable tr) {
        EventDispatcher dispatcher = sEventDispatcher;
        if (dispatcher != null && priority >= Log.ERROR) {
            dispatcher.dispatch(priority, tag, msg, tr);
        }
    }

    public int println(int priority, String msg) {
        if (LOGGER != null) {
            LOGGER.info(msg);
        }
        return Log.println(priority, tag, msg);
    }
}
