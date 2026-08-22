package com.virus.main;

import com.sun.jna.Pointer;
import com.sun.jna.platform.win32.Kernel32;
import com.sun.jna.platform.win32.User32;
import com.sun.jna.platform.win32.WinDef.HMODULE;
import com.sun.jna.platform.win32.WinDef.LPARAM;
import com.sun.jna.platform.win32.WinDef.LRESULT;
import com.sun.jna.platform.win32.WinDef.WPARAM;
import com.sun.jna.platform.win32.WinUser;

public class WindowsKeyboardBlocker {

    private static final int WH_KEYBOARD_LL = 13;

    private static final int WM_KEYDOWN = 0x0100;
    private static final int WM_KEYUP = 0x0101;
    private static final int WM_SYSKEYDOWN = 0x0104;
    private static final int WM_SYSKEYUP = 0x0105;
    private static final int WM_QUIT = 0x0012;

    private static final int VK_1 = 0x31;
    private static final int VK_2 = 0x32;
    private static final int VK_3 = 0x33;
    private static final int VK_6 = 0x36;

    private static final int VK_TAB = 0x09;
    private static final int VK_F4 = 0x73;

    private static final int VK_LWIN = 0x5B;
    private static final int VK_RWIN = 0x5C;

    private static final int VK_LALT = 0xA4;
    private static final int VK_RALT = 0xA5;

    private static WinUser.HHOOK hook;
    private static WinUser.LowLevelKeyboardProc callback;

    private static volatile boolean running = false;

    private static volatile boolean altPressed = false;
    private static volatile boolean winPressed = false;

    private static int exitSequencePosition = 0;

    private static Thread hookThread;

    // Windows thread ID of the keyboard hook thread
    private static volatile int hookThreadId = 0;

    // =========================================================
    // START
    // =========================================================

    public static synchronized void start() {

        if (running) {
            System.out.println(
                "Windows keyboard blocker is already running."
            );
            return;
        }

        running = true;
        hookThreadId = 0;

        hookThread = new Thread(() -> {

            // -------------------------------------------------
            // Get Windows thread ID
            // -------------------------------------------------

            hookThreadId =
                Kernel32.INSTANCE.GetCurrentThreadId();

            System.out.println(
                "Keyboard hook thread ID: "
                + hookThreadId
            );

            // -------------------------------------------------
            // Keyboard callback
            // -------------------------------------------------

            callback =
                new WinUser.LowLevelKeyboardProc() {

                    @Override
                    public LRESULT callback(
                            int nCode,
                            WPARAM wParam,
                            WinUser.KBDLLHOOKSTRUCT info) {

                        if (nCode < 0) {

                            return callNext(
                                nCode,
                                wParam,
                                info
                            );
                        }

                        int key =
                            info.vkCode;

                        int message =
                            wParam.intValue();

                        boolean keyDown =
                            message == WM_KEYDOWN ||
                            message == WM_SYSKEYDOWN;

                        boolean keyUp =
                            message == WM_KEYUP ||
                            message == WM_SYSKEYUP;

                        // -------------------------------------
                        // Track ALT
                        // -------------------------------------

                        if (key == VK_LALT ||
                            key == VK_RALT) {

                            if (keyDown) {
                                altPressed = true;
                            }

                            if (keyUp) {

                                altPressed = false;

                                exitSequencePosition = 0;
                            }
                        }

                        // -------------------------------------
                        // Emergency exit:
                        //
                        // ALT + 2 + 3 + 1 + 6
                        // -------------------------------------

                        if (altPressed && keyDown) {

                            if (isNextExitKey(key)) {

                                exitSequencePosition++;

                                System.out.println(
                                    "Exit sequence: "
                                    + exitSequencePosition
                                    + "/4"
                                );

                                if (
                                    exitSequencePosition == 4
                                ) {

                                    System.out.println(
                                        "ALT+2316 detected."
                                    );

                                    new Thread(
                                        () -> System.exit(0),
                                        "KioskExit"
                                    ).start();

                                    return new LRESULT(1);
                                }

                            } else if (
                                key != VK_LALT &&
                                key != VK_RALT
                            ) {

                                exitSequencePosition = 0;
                            }
                        }

                        // -------------------------------------
                        // Track Windows key
                        // -------------------------------------

                        if (key == VK_LWIN ||
                            key == VK_RWIN) {

                            if (keyDown) {
                                winPressed = true;
                            }

                            if (keyUp) {
                                winPressed = false;
                            }
                        }

                        // -------------------------------------
                        // Block ALT + TAB
                        // -------------------------------------

                        if (altPressed &&
                            key == VK_TAB) {

                            System.out.println(
                                "Blocked ALT+TAB"
                            );

                            return new LRESULT(1);
                        }

                        // -------------------------------------
                        // Block WIN + TAB
                        // -------------------------------------

                        if (winPressed &&
                            key == VK_TAB) {

                            System.out.println(
                                "Blocked WIN+TAB"
                            );

                            return new LRESULT(1);
                        }

                        // -------------------------------------
                        // Block ALT + F4
                        // -------------------------------------

                        if (altPressed &&
                            key == VK_F4) {

                            System.out.println(
                                "Blocked ALT+F4"
                            );

                            return new LRESULT(1);
                        }

                        // -------------------------------------
                        // Block Windows key
                        // -------------------------------------

                        if (key == VK_LWIN ||
                            key == VK_RWIN) {

                            System.out.println(
                                "Blocked Windows key"
                            );

                            return new LRESULT(1);
                        }

                        // -------------------------------------
                        // Allow everything else
                        // -------------------------------------

                        return callNext(
                            nCode,
                            wParam,
                            info
                        );
                    }
                };

            // -------------------------------------------------
            // Install hook
            // -------------------------------------------------

            hook =
                User32.INSTANCE.SetWindowsHookEx(
                    WH_KEYBOARD_LL,
                    callback,
                    (HMODULE) null,
                    0
                );

            if (hook == null) {

                System.err.println(
                    "Failed to install keyboard hook."
                );

                running = false;
                hookThreadId = 0;

                return;
            }

            System.out.println(
                "Windows keyboard blocker started."
            );

            // -------------------------------------------------
            // Windows message loop
            // -------------------------------------------------

            WinUser.MSG msg =
                new WinUser.MSG();

            while (running) {

                int result =
                    User32.INSTANCE.GetMessage(
                        msg,
                        null,
                        0,
                        0
                    );

                if (result <= 0) {
                    break;
                }

                User32.INSTANCE.TranslateMessage(msg);

                User32.INSTANCE.DispatchMessage(msg);
            }

            // -------------------------------------------------
            // Remove keyboard hook
            // -------------------------------------------------

            if (hook != null) {

                User32.INSTANCE.UnhookWindowsHookEx(
                    hook
                );

                hook = null;
            }

            // -------------------------------------------------
            // Reset state
            // -------------------------------------------------

            callback = null;

            altPressed = false;
            winPressed = false;

            exitSequencePosition = 0;

            hookThreadId = 0;

            System.out.println(
                "Windows keyboard blocker stopped."
            );

        }, "WindowsKeyboardHook");

        hookThread.setDaemon(true);

        hookThread.start();
    }

    // =========================================================
    // EXIT SEQUENCE
    // =========================================================

    private static boolean isNextExitKey(int key) {

        switch (exitSequencePosition) {

            case 0:
                return key == VK_2;

            case 1:
                return key == VK_3;

            case 2:
                return key == VK_1;

            case 3:
                return key == VK_6;

            default:
                return false;
        }
    }

    // =========================================================
    // CALL NEXT HOOK
    // =========================================================

    private static LRESULT callNext(
            int nCode,
            WPARAM wParam,
            WinUser.KBDLLHOOKSTRUCT info) {

        Pointer pointer =
            info.getPointer();

        LPARAM lParam =
            new LPARAM(
                Pointer.nativeValue(pointer)
            );

        return User32.INSTANCE.CallNextHookEx(
            hook,
            nCode,
            wParam,
            lParam
        );
    }

    // =========================================================
    // STOP
    // =========================================================

    public static synchronized void stop() {

        if (!running) {

            System.out.println(
                "Windows keyboard blocker is already stopped."
            );

            return;
        }

        System.out.println(
            "Stopping Windows keyboard blocker..."
        );

        // -----------------------------------------------------
        // Tell callback/message loop to stop
        // -----------------------------------------------------

        running = false;

        // -----------------------------------------------------
        // IMPORTANT:
        //
        // GetMessage() blocks until a Windows message arrives.
        //
        // WM_QUIT wakes it up so the hook thread can continue
        // to the cleanup section and call UnhookWindowsHookEx().
        // -----------------------------------------------------

        int threadId =
            hookThreadId;

        if (threadId != 0) {

        	int posted =
        		    User32.INSTANCE.PostThreadMessage(
        		        threadId,
        		        WM_QUIT,
        		        new WPARAM(0),
        		        new LPARAM(0)
        		    );

        		if (posted != 0) {
        		    System.out.println(
        		        "WM_QUIT sent to keyboard hook thread."
        		    );
        		} else {
        		    System.err.println(
        		        "Failed to send WM_QUIT to keyboard hook thread."
        		    );
        		}

        } else {

            System.out.println(
                "Keyboard hook thread ID not available yet."
            );
        }

        // -----------------------------------------------------
        // Reset local state immediately
        // -----------------------------------------------------

        altPressed = false;
        winPressed = false;
        exitSequencePosition = 0;
    }
}