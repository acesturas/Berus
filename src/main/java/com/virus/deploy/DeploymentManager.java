package com.virus.deploy;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

public class DeploymentManager {

    // =========================================================
    // CONFIGURATION
    // =========================================================

    private static final String WAR_SOURCE =
            "\\\\win2012-server\\ee_dev\\timothy\\RequiredWebApps.war";

    // Change this to the location of your RMI Server JAR
    private static final String RMI_JAR =
            "C:\\batchfiles\\RMIServer.jar";

    // =========================================================
    // MAIN
    // =========================================================

    public static void main(String[] args) {

        System.out.println();
        System.out.println("==========================================");
        System.out.println("       REQUIRED WEB APPS DEPLOYER");
        System.out.println("==========================================");
        System.out.println();

        try {

            // -------------------------------------------------
            // STEP 1 - FIND TOMCAT
            // -------------------------------------------------

            System.out.println("[1/5] Searching for Tomcat...");

            Path webapps =
                    findTomcatWebapps();

            if (webapps == null) {

                System.err.println(
                        "ERROR: Tomcat webapps directory not found."
                );

                return;
            }

            System.out.println(
                    "Tomcat webapps:"
            );

            System.out.println(
                    webapps.toAbsolutePath()
            );

            // -------------------------------------------------
            // STEP 2 - FIND TOMCAT SERVICE
            // -------------------------------------------------

            System.out.println();
            System.out.println("[2/5] Searching for Tomcat service...");

            String tomcatService =
                    findTomcatService();

            if (tomcatService == null) {

                System.err.println(
                        "ERROR: Tomcat Windows service not found."
                );

                return;
            }

            System.out.println(
                    "Tomcat service:"
            );

            System.out.println(
                    tomcatService
            );

            // -------------------------------------------------
            // STEP 3 - STOP TOMCAT
            // -------------------------------------------------

            System.out.println();
            System.out.println("[3/5] Stopping Tomcat...");

            stopService(
                    tomcatService
            );

            // Give Windows a little time
            Thread.sleep(3000);

            // -------------------------------------------------
            // STEP 4 - DEPLOY WAR
            // -------------------------------------------------

            System.out.println();
            System.out.println("[4/5] Deploying WAR...");

            deployWar(
                    webapps
            );

            // -------------------------------------------------
            // STEP 5 - START TOMCAT
            // -------------------------------------------------

            System.out.println();
            System.out.println("[5/5] Starting Tomcat...");

            startService(
                    tomcatService
            );

            Thread.sleep(5000);

            // -------------------------------------------------
            // START RMI SERVER
            // -------------------------------------------------

            startRmiServer();

            System.out.println();
            System.out.println("==========================================");
            System.out.println("       DEPLOYMENT COMPLETE");
            System.out.println("==========================================");
            System.out.println();

        } catch (Exception e) {

            System.err.println();
            System.err.println(
                    "DEPLOYMENT FAILED"
            );

            e.printStackTrace();
        }
    }

    // =========================================================
    // FIND TOMCAT WEBAPPS
    // =========================================================

    private static Path findTomcatWebapps()
            throws Exception {

        String[] locations = {

                "C:\\Program Files\\Apache Software Foundation",

                "C:\\Program Files (x86)\\Apache Software Foundation",

                "C:\\Apache",

                "C:\\Tomcat"

        };

        for (String location : locations) {

            Path base =
                    Paths.get(location);

            if (!Files.exists(base)) {
                continue;
            }

            System.out.println(
                    "Searching: "
                    + base
            );

            Path result =
                    searchWebapps(
                            base
                    );

            if (result != null) {
                return result;
            }
        }

        return null;
    }

    // =========================================================
    // SEARCH WEBAPPS
    // =========================================================

    private static Path searchWebapps(
            Path base)
            throws Exception {

        try (Stream<Path> paths =
                     Files.walk(
                             base,
                             5
                     )) {

            return paths

                    .filter(
                            Files::isDirectory
                    )

                    .filter(
                            path ->
                                    path.getFileName()
                                            .toString()
                                            .equalsIgnoreCase(
                                                    "webapps"
                                            )
                    )

                    .findFirst()

                    .orElse(null);
        }
    }

    // =========================================================
    // FIND TOMCAT WINDOWS SERVICE
    // =========================================================

    private static String findTomcatService()
            throws Exception {

        Process process =
                new ProcessBuilder(
                        "cmd",
                        "/c",
                        "sc",
                        "query",
                        "state=",
                        "all"
                )
                .redirectErrorStream(true)
                .start();

        BufferedReader reader =
                new BufferedReader(
                        new InputStreamReader(
                                process.getInputStream()
                        )
                );

        String line;

        String currentService = null;

        while ((line = reader.readLine()) != null) {

            line = line.trim();

            // Example:
            //
            // SERVICE_NAME: Tomcat10

            if (line.startsWith(
                    "SERVICE_NAME:"
            )) {

                currentService =
                        line.substring(
                                "SERVICE_NAME:".length()
                        ).trim();

                if (isTomcatService(
                        currentService
                )) {

                    process.destroy();

                    return currentService;
                }
            }
        }

        process.waitFor(
                5,
                TimeUnit.SECONDS
        );

        return null;
    }

    // =========================================================
    // CHECK TOMCAT SERVICE NAME
    // =========================================================

    private static boolean isTomcatService(
            String serviceName) {

        String name =
                serviceName.toLowerCase();

        return name.contains("tomcat");
    }

    // =========================================================
    // STOP SERVICE
    // =========================================================

    private static void stopService(
            String serviceName)
            throws Exception {

        System.out.println(
                "Stopping service: "
                + serviceName
        );

        Process process =
                new ProcessBuilder(
                        "cmd",
                        "/c",
                        "sc",
                        "stop",
                        serviceName
                )
                .redirectErrorStream(true)
                .start();

        printProcessOutput(
                process
        );

        process.waitFor(
                30,
                TimeUnit.SECONDS
        );

        System.out.println(
                "Tomcat stop command completed."
        );
    }

    // =========================================================
    // START SERVICE
    // =========================================================

    private static void startService(
            String serviceName)
            throws Exception {

        System.out.println(
                "Starting service: "
                + serviceName
        );

        Process process =
                new ProcessBuilder(
                        "cmd",
                        "/c",
                        "sc",
                        "start",
                        serviceName
                )
                .redirectErrorStream(true)
                .start();

        printProcessOutput(
                process
        );

        process.waitFor(
                30,
                TimeUnit.SECONDS
        );

        System.out.println(
                "Tomcat start command completed."
        );
    }

    // =========================================================
    // DEPLOY WAR
    // =========================================================

    private static void deployWar(
            Path webapps)
            throws Exception {

        Path source =
                Paths.get(
                        WAR_SOURCE
                );

        if (!Files.exists(source)) {

            throw new RuntimeException(
                    "WAR file not found: "
                    + WAR_SOURCE
            );
        }

        System.out.println(
                "WAR source:"
        );

        System.out.println(
                source
        );

        Path destination =
                webapps.resolve(
                        "RequiredWebApps.war"
                );

        // -----------------------------------------------------
        // Delete old exploded application
        // -----------------------------------------------------

        Path exploded =
                webapps.resolve(
                        "RequiredWebApps"
                );

        if (Files.exists(exploded)) {

            System.out.println(
                    "Removing old RequiredWebApps directory..."
            );

            deleteDirectory(
                    exploded
            );
        }

        // -----------------------------------------------------
        // Delete old WAR
        // -----------------------------------------------------

        if (Files.exists(destination)) {

            System.out.println(
                    "Removing old WAR..."
            );

            Files.delete(
                    destination
            );
        }

        // -----------------------------------------------------
        // Copy new WAR
        // -----------------------------------------------------

        System.out.println(
                "Copying new WAR..."
        );

        Files.copy(
                source,
                destination,
                StandardCopyOption.REPLACE_EXISTING
        );

        System.out.println(
                "WAR copied successfully."
        );

        System.out.println(
                "Destination:"
        );

        System.out.println(
                destination.toAbsolutePath()
        );

        System.out.println(
                "WAR size: "
                + Files.size(destination)
                + " bytes"
        );
    }

    // =========================================================
    // DELETE DIRECTORY
    // =========================================================

    private static void deleteDirectory(
            Path directory)
            throws Exception {

        try (Stream<Path> paths =
                     Files.walk(directory)) {

            paths
                    .sorted(
                            (a, b) ->
                                    b.compareTo(a)
                    )
                    .forEach(
                            path -> {

                                try {

                                    Files.delete(
                                            path
                                    );

                                } catch (Exception e) {

                                    throw new RuntimeException(
                                            e
                                    );
                                }
                            }
                    );
        }
    }

    // =========================================================
    // START RMI SERVER
    // =========================================================

    private static void startRmiServer()
            throws Exception {

        Path rmiJar =
                Paths.get(
                        RMI_JAR
                );

        if (!Files.exists(rmiJar)) {

            System.err.println(
                    "RMI Server JAR not found:"
            );

            System.err.println(
                    rmiJar
            );

            return;
        }

        System.out.println();
        System.out.println(
                "Starting RMI Server..."
        );

        ProcessBuilder builder =
                new ProcessBuilder(
                        "java",
                        "-jar",
                        rmiJar.toString()
                );

        builder.directory(
                rmiJar
                        .getParent()
                        .toFile()
        );

        builder.redirectErrorStream(
                true
        );

        builder.inheritIO();

        Process process =
                builder.start();

        System.out.println(
                "RMI Server started."
        );

        System.out.println(
                "PID: "
                + process.pid()
        );
    }

    // =========================================================
    // PROCESS OUTPUT
    // =========================================================

    private static void printProcessOutput(
            Process process)
            throws Exception {

        BufferedReader reader =
                new BufferedReader(
                        new InputStreamReader(
                                process.getInputStream()
                        )
                );

        String line;

        while ((line = reader.readLine()) != null) {

            System.out.println(
                    "  " + line
            );
        }
    }
}