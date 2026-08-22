package com.virus.main;

import java.awt.AWTException;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.GraphicsDevice;
import java.awt.GraphicsEnvironment;
import java.awt.Rectangle;
import java.awt.Robot;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.concurrent.CountDownLatch;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;

import javafx.application.Platform;
import javafx.embed.swing.JFXPanel;
import javafx.embed.swing.SwingFXUtils;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import javafx.scene.media.MediaView;

public class VideoPlayer {

    // =========================================================
    // CONFIGURATION
    // =========================================================

    /*
     * Height of the fake taskbar area.
     */
    private static final double FAKE_TASKBAR_HEIGHT = 40;

    /*
     * Interval used by the always-on-top enforcer.
     */
    private static final long ALWAYS_ON_TOP_INTERVAL = 300;

    // =========================================================
    // SWING / JAVAFX
    // =========================================================

    private JFrame frame;

    private JFXPanel jfxPanel;

    private Scene scene;

    private StackPane root;

    private Pane popupContainer;

    /*
     * Screenshot background.
     */
    private ImageView backgroundView;

    private GraphicsDevice graphicsDevice;

    private MediaPlayer mediaPlayer;

    private MediaView mediaView;

    // =========================================================
    // ALWAYS ON TOP ENFORCER
    // =========================================================

    private volatile boolean alwaysOnTopEnforcerRunning = false;

    private Thread alwaysOnTopEnforcerThread;

    // =========================================================
    // STATE
    // =========================================================

    private volatile boolean playlistRunning = false;

    private int currentVideoIndex = 0;

    /*
     * Every start receives a new session ID.
     * Old callbacks from previous sessions are ignored.
     */
    private volatile long sessionId = 0;

    // =========================================================
    // VIDEOS
    // =========================================================

    private final List<String> videos = Arrays.asList(

        "Videos/1.mp4",
        "Videos/2.mp4",
        "Videos/3.mp4",
        "Videos/4.mp4",
        "Videos/5.mp4",
        "Videos/6.mp4",
        "Videos/7.mp4"

    );

    // =========================================================
    // POPUP IMAGES
    // =========================================================

    private final List<String> popupImages = Arrays.asList(

        "Images/1.png",
        "Images/2.png",
        "Images/3.jpg",
        "Images/4.jpg",
        "Images/5.jpg",
        "Images/6.jpg",
        "Images/7.png",
        "Images/8.png"

    );

    private final Random random = new Random();

    /*
     * 6 -> 5 -> 4 -> 3 -> 2 -> 1 -> 6...
     */
    private int popupBatchSize = 6;

    private boolean popupSequenceStarted = false;

    // =========================================================
    // START
    // =========================================================

    public synchronized void start() {

        if (playlistRunning) {

            System.out.println(
                "Playlist is already running."
            );

            return;
        }

        System.out.println();
        System.out.println(
            "================================"
        );
        System.out.println(
            "STARTING VIDEO PLAYER"
        );
        System.out.println(
            "================================"
        );

        // =====================================================
        // CAPTURE SCREEN BEFORE VIDEO WINDOW APPEARS
        // =====================================================

        BufferedImage screenshot =
            captureCurrentScreen();

        // =====================================================
        // START NEW SESSION
        // =====================================================

        playlistRunning = true;

        currentVideoIndex = 0;

        sessionId++;

        long mySession = sessionId;

        popupSequenceStarted = false;

        popupBatchSize = 6;

        // =====================================================
        // CREATE WINDOW ONLY ONCE
        // =====================================================

        ensureWindowCreated();

        // =====================================================
        // PREPARE JAVAFX SCENE
        // =====================================================

        CountDownLatch fxReady =
            new CountDownLatch(1);

        Platform.runLater(() -> {

            try {

                if (!playlistRunning ||
                    mySession != sessionId) {

                    return;
                }

                prepareScene(
                    screenshot
                );

            } catch (Exception e) {

                System.err.println(
                    "ERROR PREPARING JAVAFX:"
                );

                e.printStackTrace();

            } finally {

                fxReady.countDown();
            }

        });

        try {

            fxReady.await();

        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();

            return;
        }

        // =====================================================
        // DISABLE WINDOWS SHORTCUTS
        // =====================================================

        AccessibilityManager
            .disableAccessibilityShortcuts();

        WindowsKeyboardBlocker.start();

        // =====================================================
        // SHOW VIDEO WINDOW
        // =====================================================

        CountDownLatch swingReady =
            new CountDownLatch(1);

        SwingUtilities.invokeLater(() -> {

            try {

                if (!playlistRunning ||
                    mySession != sessionId) {

                    return;
                }

                showFullscreenWindow();

            } finally {

                swingReady.countDown();
            }

        });

        try {

            swingReady.await();

        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();

            return;
        }

        // =====================================================
        // START ALWAYS ON TOP ENFORCER
        // =====================================================

        startAlwaysOnTopEnforcer(
            mySession
        );

        // =====================================================
        // START VIDEO
        // =====================================================

        CountDownLatch videoStarted =
            new CountDownLatch(1);

        Platform.runLater(() -> {

            try {

                if (!playlistRunning ||
                    mySession != sessionId) {

                    return;
                }

                playNextVideo(
                    mySession
                );

                schedulePopupSequence(
                    mySession
                );

            } catch (Exception e) {

                System.err.println(
                    "ERROR STARTING VIDEO:"
                );

                e.printStackTrace();

            } finally {

                videoStarted.countDown();
            }

        });

        try {

            videoStarted.await();

        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();
        }

        System.out.println(
            "Video player started."
        );
    }

    // =========================================================
    // CAPTURE CURRENT SCREEN
    // =========================================================

    private BufferedImage captureCurrentScreen() {

        try {

            System.out.println(
                "Capturing current desktop screenshot..."
            );

            Rectangle screenBounds =
                GraphicsEnvironment
                    .getLocalGraphicsEnvironment()
                    .getDefaultScreenDevice()
                    .getDefaultConfiguration()
                    .getBounds();

            Robot robot =
                new Robot();

            BufferedImage screenshot =
                robot.createScreenCapture(
                    screenBounds
                );

            System.out.println(
                "Desktop screenshot captured."
            );

            return screenshot;

        } catch (AWTException e) {

            System.err.println(
                "Failed to capture desktop screenshot."
            );

            e.printStackTrace();

            return null;
        }
    }

    // =========================================================
    // CREATE WINDOW ONLY ONCE
    // =========================================================

    private void ensureWindowCreated() {

        if (frame != null &&
            jfxPanel != null) {

            return;
        }

        CountDownLatch latch =
            new CountDownLatch(1);

        Runnable task = () -> {

            try {

                System.out.println(
                    "Creating video window..."
                );

                frame =
                    new JFrame(
                        "Video Kiosk"
                    );

                /*
                 * Hide the application from the normal
                 * Windows taskbar.
                 */
                frame.setType(
                    java.awt.Window.Type.UTILITY
                );

                frame.setDefaultCloseOperation(
                    JFrame.DO_NOTHING_ON_CLOSE
                );

                frame.setUndecorated(
                    true
                );

                frame.setAlwaysOnTop(
                    true
                );

                frame.setLayout(
                    new BorderLayout()
                );

                frame.setBackground(
                    Color.BLACK
                );

                jfxPanel =
                    new JFXPanel();

                frame.add(
                    jfxPanel,
                    BorderLayout.CENTER
                );

                graphicsDevice =
                    GraphicsEnvironment
                        .getLocalGraphicsEnvironment()
                        .getDefaultScreenDevice();

                System.out.println(
                    "JFXPanel created."
                );

            } catch (Exception e) {

                e.printStackTrace();

            } finally {

                latch.countDown();
            }

        };

        if (SwingUtilities.isEventDispatchThread()) {

            task.run();

        } else {

            SwingUtilities.invokeLater(
                task
            );
        }

        try {

            latch.await();

        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();
        }
    }

    // =========================================================
    // SHOW FULLSCREEN WINDOW
    // =========================================================

    private void showFullscreenWindow() {

        if (frame == null ||
            graphicsDevice == null) {

            return;
        }

        try {

            System.out.println(
                "Showing fullscreen window..."
            );

            frame.setAlwaysOnTop(
                true
            );

            if (graphicsDevice
                    .getFullScreenWindow()
                    != frame) {

                graphicsDevice.setFullScreenWindow(
                    frame
                );
            }

            frame.setVisible(
                true
            );

            frame.setAlwaysOnTop(
                true
            );

            frame.toFront();

            frame.requestFocus();

            frame.revalidate();

            frame.repaint();

            System.out.println(
                "Fullscreen window shown."
            );

        } catch (Exception e) {

            System.err.println(
                "Error showing fullscreen window:"
            );

            e.printStackTrace();
        }
    }

    // =========================================================
    // ALWAYS ON TOP ENFORCER
    // =========================================================

    private synchronized void startAlwaysOnTopEnforcer(
            long mySession) {

        stopAlwaysOnTopEnforcer();

        alwaysOnTopEnforcerRunning = true;

        alwaysOnTopEnforcerThread =
            new Thread(() -> {

                System.out.println(
                    "Always-on-top enforcer started."
                );

                while (
                    alwaysOnTopEnforcerRunning &&
                    playlistRunning &&
                    mySession == sessionId
                ) {

                    try {

                        SwingUtilities.invokeLater(() -> {

                            if (
                                !alwaysOnTopEnforcerRunning ||
                                !playlistRunning ||
                                mySession != sessionId ||
                                frame == null
                            ) {

                                return;
                            }

                            try {

                                /*
                                 * Reapply always-on-top.
                                 */
                                if (!frame.isAlwaysOnTop()) {

                                    frame.setAlwaysOnTop(
                                        true
                                    );
                                }

                                /*
                                 * Bring the window to the front.
                                 */
                                frame.toFront();

                                /*
                                 * Try to keep focus.
                                 */
                                frame.requestFocus();

                            } catch (Exception ignored) {

                            }

                        });

                        Thread.sleep(
                            ALWAYS_ON_TOP_INTERVAL
                        );

                    } catch (InterruptedException e) {

                        Thread.currentThread()
                            .interrupt();

                        break;
                    }
                }

                System.out.println(
                    "Always-on-top enforcer stopped."
                );

            });

        alwaysOnTopEnforcerThread.setDaemon(
            true
        );

        alwaysOnTopEnforcerThread.setName(
            "Always-On-Top-Enforcer"
        );

        alwaysOnTopEnforcerThread.start();
    }

    // =========================================================
    // STOP ALWAYS ON TOP ENFORCER
    // =========================================================

    private synchronized void stopAlwaysOnTopEnforcer() {

        alwaysOnTopEnforcerRunning = false;

        if (alwaysOnTopEnforcerThread != null) {

            try {

                alwaysOnTopEnforcerThread.interrupt();

            } catch (Exception ignored) {

            }

            alwaysOnTopEnforcerThread = null;
        }
    }

    // =========================================================
    // PREPARE JAVAFX SCENE
    // =========================================================

    private void prepareScene(
            BufferedImage screenshot) {

        if (root == null) {

            root =
                new StackPane();

            root.setStyle(
                "-fx-background-color: black;"
            );

            // =================================================
            // BACKGROUND SCREENSHOT
            // =================================================

            backgroundView =
                new ImageView();

            backgroundView.setPreserveRatio(
                false
            );

            backgroundView.setMouseTransparent(
                true
            );

            backgroundView
                .fitWidthProperty()
                .bind(
                    root.widthProperty()
                );

            backgroundView
                .fitHeightProperty()
                .bind(
                    root.heightProperty()
                );

            // =================================================
            // POPUP CONTAINER
            // =================================================

            popupContainer =
                new Pane();

            popupContainer.setVisible(
                false
            );

            popupContainer.setPickOnBounds(
                false
            );

            // =================================================
            // ROOT LAYERS
            // =================================================

            root.getChildren().add(
                backgroundView
            );

            root.getChildren().add(
                popupContainer
            );

            scene =
                new Scene(
                    root
                );

            scene.setFill(
                javafx.scene.paint.Color.BLACK
            );

            jfxPanel.setScene(
                scene
            );

            System.out.println(
                "JavaFX scene created."
            );

        } else {

            root.getChildren().clear();

            if (popupContainer != null) {

                popupContainer
                    .getChildren()
                    .clear();

                popupContainer.setVisible(
                    false
                );
            }

            root.setStyle(
                "-fx-background-color: black;"
            );

            if (backgroundView != null) {

                root.getChildren().add(
                    backgroundView
                );
            }

            if (popupContainer != null) {

                root.getChildren().add(
                    popupContainer
                );
            }

            System.out.println(
                "Existing JavaFX scene reused."
            );
        }

        // =====================================================
        // SET SCREENSHOT AS BACKGROUND
        // =====================================================

        if (screenshot != null &&
            backgroundView != null) {

            Image fxImage =
                SwingFXUtils.toFXImage(
                    screenshot,
                    null
                );

            backgroundView.setImage(
                fxImage
            );

            backgroundView.setVisible(
                true
            );

            System.out.println(
                "Screenshot set as background."
            );
        }

        root.requestLayout();
    }

    // =========================================================
    // EXTRACT VIDEO
    // =========================================================

    private Path extractVideo(
            String resourcePath)
            throws Exception {

        InputStream inputStream =
            VideoPlayer.class
                .getClassLoader()
                .getResourceAsStream(
                    resourcePath
                );

        if (inputStream == null) {

            throw new RuntimeException(
                "Video not found inside JAR: "
                    + resourcePath
            );
        }

        String fileName =
            Path.of(
                resourcePath
            )
            .getFileName()
            .toString();

        Path tempDirectory =
            Files.createTempDirectory(
                "berus-videos-"
            );

        Path extractedFile =
            tempDirectory.resolve(
                fileName
            );

        try (
            InputStream input =
                inputStream
        ) {

            Files.copy(
                input,
                extractedFile,
                StandardCopyOption.REPLACE_EXISTING
            );
        }

        System.out.println(
            "Video extracted: "
                + extractedFile
        );

        return extractedFile;
    }

    // =========================================================
    // PLAY VIDEO
    // =========================================================

    private void playNextVideo(
            long mySession) {

        if (!playlistRunning ||
            mySession != sessionId) {

            return;
        }

        if (videos.isEmpty()) {

            System.err.println(
                "No videos configured."
            );

            return;
        }

        String videoPath =
            videos.get(
                currentVideoIndex
            );

        System.out.println();
        System.out.println(
            "================================"
        );
        System.out.println(
            "Playing video "
                + (currentVideoIndex + 1)
                + " of "
                + videos.size()
        );
        System.out.println(
            "Resource: "
                + videoPath
        );
        System.out.println(
            "Session: "
                + mySession
        );
        System.out.println(
            "================================"
        );

        try {

            // =================================================
            // CLEAN PREVIOUS PLAYER
            // =================================================

            if (mediaPlayer != null) {

                try {

                    mediaPlayer.stop();

                } catch (Exception ignored) {

                }

                try {

                    mediaPlayer.dispose();

                } catch (Exception ignored) {

                }

                mediaPlayer = null;
            }

            if (mediaView != null) {

                try {

                    mediaView.setMediaPlayer(
                        null
                    );

                } catch (Exception ignored) {

                }

                mediaView = null;
            }

            // =================================================
            // EXTRACT VIDEO
            // =================================================

            Path videoFile =
                extractVideo(
                    videoPath
                );

            // =================================================
            // CREATE MEDIA
            // =================================================

            Media media =
                new Media(
                    videoFile
                        .toUri()
                        .toString()
                );

            MediaPlayer player =
                new MediaPlayer(
                    media
                );

            mediaPlayer = player;

            // =================================================
            // CREATE MEDIA VIEW
            // =================================================

            MediaView view =
                new MediaView(
                    player
                );

            view.setPreserveRatio(
                false
            );

            view
                .fitWidthProperty()
                .bind(
                    root.widthProperty()
                );

            /*
             * Leave the bottom area visible
             * for the fake taskbar.
             */
            view
                .fitHeightProperty()
                .bind(
                    root.heightProperty()
                        .subtract(
                            FAKE_TASKBAR_HEIGHT
                        )
                );

            /*
             * Position video at the top.
             */
            StackPane.setAlignment(
                view,
                Pos.TOP_CENTER
            );

            mediaView = view;

            // =================================================
            // REBUILD LAYERS
            // =================================================

            root.getChildren().clear();

            /*
             * Layer 1:
             * Screenshot background.
             */
            if (backgroundView != null) {

                root.getChildren().add(
                    backgroundView
                );
            }

            /*
             * Layer 2:
             * Video.
             */
            root.getChildren().add(
                mediaView
            );

            /*
             * Layer 3:
             * Popups.
             */
            if (popupContainer != null) {

                root.getChildren().add(
                    popupContainer
                );
            }

            root.requestLayout();

            // =================================================
            // READY
            // =================================================

            player.setOnReady(() -> {

                if (!playlistRunning ||
                    mySession != sessionId ||
                    mediaPlayer != player) {

                    return;
                }

                System.out.println(
                    "Video ready."
                );

                System.out.println(
                    "Duration: "
                        + player.getTotalDuration()
                );

                player.play();
            });

            // =================================================
            // PLAYING
            // =================================================

            player.setOnPlaying(() -> {

                if (!playlistRunning ||
                    mySession != sessionId) {

                    return;
                }

                System.out.println(
                    "Video playing."
                );
            });

            // =================================================
            // ERROR
            // =================================================

            player.setOnError(() -> {

                if (mySession != sessionId) {

                    return;
                }

                System.err.println(
                    "MEDIA PLAYER ERROR:"
                );

                System.err.println(
                    player.getError()
                );

                if (playlistRunning &&
                    mediaPlayer == player) {

                    playFollowingVideo(
                        mySession
                    );
                }
            });

            // =================================================
            // END OF VIDEO
            // =================================================

            player.setOnEndOfMedia(() -> {

                if (!playlistRunning ||
                    mySession != sessionId ||
                    mediaPlayer != player) {

                    return;
                }

                System.out.println(
                    "Video finished."
                );

                try {

                    player.stop();

                } catch (Exception ignored) {

                }

                try {

                    player.dispose();

                } catch (Exception ignored) {

                }

                if (mediaPlayer == player) {

                    mediaPlayer = null;
                }

                playFollowingVideo(
                    mySession
                );
            });

        } catch (Exception e) {

            System.err.println(
                "Error playing video:"
            );

            e.printStackTrace();

            if (playlistRunning &&
                mySession == sessionId) {

                playFollowingVideo(
                    mySession
                );
            }
        }
    }

    // =========================================================
    // PLAY FOLLOWING VIDEO
    // =========================================================

    private void playFollowingVideo(
            long mySession) {

        if (!playlistRunning ||
            mySession != sessionId) {

            return;
        }

        currentVideoIndex++;

        if (currentVideoIndex >=
            videos.size()) {

            currentVideoIndex = 0;

            System.out.println(
                "Playlist completed."
            );
        }

        playNextVideo(
            mySession
        );
    }

    // =========================================================
    // INITIAL POPUP TIMER
    // =========================================================

    private void schedulePopupSequence(
            long mySession) {

        if (!playlistRunning ||
            popupSequenceStarted) {

            return;
        }

        popupSequenceStarted = true;

        System.out.println(
            "First popup batch in 3 seconds."
        );

        Thread thread =
            new Thread(() -> {

                try {

                    Thread.sleep(
                        3000
                    );

                } catch (InterruptedException e) {

                    Thread.currentThread()
                        .interrupt();

                    return;
                }

                if (!playlistRunning ||
                    mySession != sessionId) {

                    return;
                }

                Platform.runLater(() -> {

                    if (!playlistRunning ||
                        mySession != sessionId) {

                        return;
                    }

                    showNextPopupBatch(
                        mySession
                    );
                });

            });

        thread.setDaemon(
            true
        );

        thread.setName(
            "Popup-Initial-Timer"
        );

        thread.start();
    }

    // =========================================================
    // SHOW POPUP BATCH
    // =========================================================

    private void showNextPopupBatch(
            long mySession) {

        if (!playlistRunning ||
            mySession != sessionId) {

            return;
        }

        System.out.println(
            "Adding "
                + popupBatchSize
                + " popup images."
        );

        for (
            int i = 0;
            i < popupBatchSize;
            i++
        ) {

            String imageResource =
                popupImages.get(
                    random.nextInt(
                        popupImages.size()
                    )
                );

            createPopupImage(
                imageResource
            );
        }

        /*
         * 6 -> 5 -> 4 -> 3 -> 2 -> 1 -> 6
         */
        popupBatchSize--;

        if (popupBatchSize <= 0) {

            popupBatchSize = 6;
        }

        popupContainer.setVisible(
            true
        );

        scheduleNextPopupBatch(
            mySession
        );
    }

    // =========================================================
    // NEXT POPUP TIMER
    // =========================================================

    private void scheduleNextPopupBatch(
            long mySession) {

        Thread thread =
            new Thread(() -> {

                try {

                    Thread.sleep(
                        1000
                    );

                } catch (InterruptedException e) {

                    Thread.currentThread()
                        .interrupt();

                    return;
                }

                if (!playlistRunning ||
                    mySession != sessionId) {

                    return;
                }

                Platform.runLater(() -> {

                    if (!playlistRunning ||
                        mySession != sessionId) {

                        return;
                    }

                    showNextPopupBatch(
                        mySession
                    );
                });

            });

        thread.setDaemon(
            true
        );

        thread.setName(
            "Popup-Batch-Timer"
        );

        thread.start();
    }

    // =========================================================
    // CREATE POPUP IMAGE
    // =========================================================

    private void createPopupImage(
            String imageResource) {

        try {

            InputStream inputStream =
                VideoPlayer.class
                    .getClassLoader()
                    .getResourceAsStream(
                        imageResource
                    );

            if (inputStream == null) {

                System.err.println(
                    "Popup image not found: "
                        + imageResource
                );

                return;
            }

            Image image;

            try (
                InputStream input =
                    inputStream
            ) {

                image =
                    new Image(
                        input
                    );
            }

            if (image.isError()) {

                System.err.println(
                    "Failed to load popup image: "
                        + imageResource
                );

                return;
            }

            // =================================================
            // SCREEN SIZE
            // =================================================

            double screenWidth =
                root.getWidth();

            double screenHeight =
                root.getHeight()
                    - FAKE_TASKBAR_HEIGHT;

            if (screenWidth <= 0) {

                screenWidth = 1920;
            }

            if (screenHeight <= 0) {

                screenHeight =
                    1080 - FAKE_TASKBAR_HEIGHT;
            }

            double cardWidth =
                screenWidth * 0.25;

            double cardHeight =
                screenHeight * 0.25;

            // =================================================
            // CARD
            // =================================================

            StackPane card =
                new StackPane();

            card.setAlignment(
                Pos.CENTER
            );

            card.setPrefSize(
                cardWidth,
                cardHeight
            );

            card.setMinSize(
                cardWidth,
                cardHeight
            );

            card.setMaxSize(
                cardWidth,
                cardHeight
            );

            // =================================================
            // IMAGE
            // =================================================

            ImageView imageView =
                new ImageView(
                    image
                );

            imageView.setPreserveRatio(
                true
            );

            imageView.setMouseTransparent(
                true
            );

            imageView.setFitWidth(
                cardWidth
            );

            imageView.setFitHeight(
                cardHeight
            );

            card.getChildren().add(
                imageView
            );

            // =================================================
            // CLOSE BUTTON
            // =================================================

            Button closeButton =
                new Button(
                    "✕"
                );

            closeButton.setStyle(

                "-fx-font-size: 18px;" +
                "-fx-font-weight: bold;" +
                "-fx-text-fill: white;" +
                "-fx-background-color: rgba(0,0,0,0.80);" +
                "-fx-background-radius: 50%;" +
                "-fx-border-radius: 50%;" +
                "-fx-min-width: 42px;" +
                "-fx-min-height: 42px;" +
                "-fx-max-width: 42px;" +
                "-fx-max-height: 42px;" +
                "-fx-padding: 0;" +
                "-fx-cursor: hand;"

            );

            StackPane.setAlignment(
                closeButton,
                Pos.TOP_RIGHT
            );

            StackPane.setMargin(
                closeButton,
                new Insets(
                    10,
                    10,
                    0,
                    0
                )
            );

            closeButton.setOnAction(
                event -> {

                    popupContainer
                        .getChildren()
                        .remove(
                            card
                        );

                    System.out.println(
                        "Closed popup image: "
                            + imageResource
                    );
                }
            );

            card.getChildren().add(
                closeButton
            );

            // =================================================
            // RANDOM POSITION
            // =================================================

            double maxX =
                Math.max(
                    0,
                    screenWidth - cardWidth
                );

            double maxY =
                Math.max(
                    0,
                    screenHeight - cardHeight
                );

            double x =
                random.nextDouble()
                    * maxX;

            double y =
                random.nextDouble()
                    * maxY;

            card.setLayoutX(
                x
            );

            card.setLayoutY(
                y
            );

            popupContainer
                .getChildren()
                .add(
                    card
                );

            popupContainer.setVisible(
                true
            );

            System.out.println(
                "Image added: "
                    + imageResource
                    + " | X="
                    + (int) x
                    + " | Y="
                    + (int) y
            );

        } catch (Exception e) {

            System.err.println(
                "Error creating popup image:"
            );

            e.printStackTrace();
        }
    }

    // =========================================================
    // SHUTDOWN
    // =========================================================

    public synchronized void shutdown() {

        System.out.println();
        System.out.println(
            "================================"
        );
        System.out.println(
            "STOPPING VIDEO PLAYER"
        );
        System.out.println(
            "================================"
        );

        // =====================================================
        // STOP ALWAYS ON TOP ENFORCER FIRST
        // =====================================================

        stopAlwaysOnTopEnforcer();

        // =====================================================
        // STOP CURRENT SESSION
        // =====================================================

        playlistRunning = false;

        /*
         * Invalidate old callbacks.
         */
        sessionId++;

        popupSequenceStarted = false;

        popupBatchSize = 6;

        currentVideoIndex = 0;

        // =====================================================
        // RESTORE WINDOWS SHORTCUTS
        // =====================================================

        WindowsKeyboardBlocker.stop();

        AccessibilityManager
            .enableAccessibilityShortcuts();

        // =====================================================
        // JAVAFX CLEANUP
        // =====================================================

        CountDownLatch fxDone =
            new CountDownLatch(1);

        Platform.runLater(() -> {

            try {

                System.out.println(
                    "Cleaning JavaFX..."
                );

                // =================================================
                // STOP MEDIA
                // =================================================

                if (mediaPlayer != null) {

                    try {

                        mediaPlayer.stop();

                    } catch (Exception ignored) {

                    }

                    try {

                        mediaPlayer.dispose();

                    } catch (Exception ignored) {

                    }

                    mediaPlayer = null;
                }

                // =================================================
                // REMOVE MEDIA VIEW
                // =================================================

                if (mediaView != null) {

                    try {

                        mediaView.setMediaPlayer(
                            null
                        );

                    } catch (Exception ignored) {

                    }

                    mediaView = null;
                }

                // =================================================
                // CLEAR POPUPS
                // =================================================

                if (popupContainer != null) {

                    popupContainer
                        .getChildren()
                        .clear();

                    popupContainer.setVisible(
                        false
                    );
                }

                // =================================================
                // RESET ROOT
                // =================================================

                if (root != null) {

                    root.getChildren()
                        .clear();

                    root.setStyle(
                        "-fx-background-color: black;"
                    );

                    if (backgroundView != null) {

                        root.getChildren()
                            .add(
                                backgroundView
                            );
                    }

                    if (popupContainer != null) {

                        root.getChildren()
                            .add(
                                popupContainer
                            );
                    }

                    root.requestLayout();
                }

                System.out.println(
                    "JavaFX cleanup complete."
                );

            } catch (Exception e) {

                e.printStackTrace();

            } finally {

                fxDone.countDown();
            }

        });

        try {

            fxDone.await();

        } catch (InterruptedException e) {

            Thread.currentThread()
                .interrupt();
        }

        // =====================================================
        // HIDE WINDOW
        // =====================================================

        CountDownLatch swingDone =
            new CountDownLatch(1);

        SwingUtilities.invokeLater(() -> {

            try {

                System.out.println(
                    "Hiding video window..."
                );

                /*
                 * Exit fullscreen.
                 */
                if (graphicsDevice != null &&
                    graphicsDevice
                        .getFullScreenWindow()
                        == frame) {

                    graphicsDevice
                        .setFullScreenWindow(
                            null
                        );
                }

                if (frame != null) {

                    frame.setAlwaysOnTop(
                        false
                    );

                    frame.setVisible(
                        false
                    );

                    frame.revalidate();

                    frame.repaint();
                }

                System.out.println(
                    "Video window hidden."
                );

            } catch (Exception e) {

                e.printStackTrace();

            } finally {

                swingDone.countDown();
            }

        });

        try {

            swingDone.await();

        } catch (InterruptedException e) {

            Thread.currentThread()
                .interrupt();
        }

        System.out.println(
            "Video stopped."
        );

        System.out.println(
            "RMI Server is still running."
        );

        System.out.println(
            "Ready for next start."
        );
    }
}