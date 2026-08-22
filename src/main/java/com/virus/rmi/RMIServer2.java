package com.virus.rmi;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.util.Enumeration;

public class RMIServer2 {

    private static final int RMI_PORT = 1100;
    private static final String SERVICE_NAME = "PlayVideoService";

    public static void main(String[] args) {

        try {

            String userId = System.getProperty("user.name");
            String ip = getLocalIp();

            // IMPORTANT: Set this BEFORE creating/exporting RMI objects
            System.setProperty(
                "java.rmi.server.hostname",
                ip
            );

            System.out.println("================================");
            System.out.println("RMI SERVER STARTING");
            System.out.println("================================");
            System.out.println("Windows User : " + userId);
            System.out.println("IP           : " + ip);
            System.out.println("Port         : " + RMI_PORT);
            System.out.println("Service      : " + SERVICE_NAME);
            System.out.println(
                "RMI URL      : rmi://" +
                ip +
                ":" +
                RMI_PORT +
                "/" +
                SERVICE_NAME
            );
            System.out.println("================================");

            // Create RMI Registry
            Registry registry =
                LocateRegistry.createRegistry(
                    RMI_PORT
                );

            // Create service
            PlayVideoImpl service =
                new PlayVideoImpl();

            // Register service
            registry.rebind(
                SERVICE_NAME,
                service
            );

            System.out.println(
                "RMI Server running successfully!"
            );

            System.out.println(
                "Waiting for remote commands..."
            );

            System.out.println("================================");

        } catch (Exception e) {

            System.err.println(
                "FAILED TO START RMI SERVER"
            );

            e.printStackTrace();
        }
    }

    private static String getLocalIp()
            throws Exception {

        Enumeration<NetworkInterface> interfaces =
            NetworkInterface.getNetworkInterfaces();

        while (interfaces.hasMoreElements()) {

            NetworkInterface ni =
                interfaces.nextElement();

            if (!ni.isUp() ||
                ni.isLoopback() ||
                ni.isVirtual()) {

                continue;
            }

            String interfaceName =
                ni.getDisplayName();

            // Skip VirtualBox
            if (interfaceName
                    .toLowerCase()
                    .contains("virtualbox")) {

                continue;
            }

            // Skip Wi-Fi Direct
            if (interfaceName
                    .toLowerCase()
                    .contains("wi-fi direct")) {

                continue;
            }

            Enumeration<InetAddress> addresses =
                ni.getInetAddresses();

            while (addresses.hasMoreElements()) {

                InetAddress addr =
                    addresses.nextElement();

                if (addr instanceof Inet4Address &&
                    !addr.isLoopbackAddress()) {

                    String ip =
                        addr.getHostAddress();

                    // Skip Windows Mobile Hotspot
                    if (ip.startsWith("192.168.137.")) {
                        continue;
                    }

                    System.out.println(
                        "Selected Network Interface: "
                        + interfaceName
                    );

                    System.out.println(
                        "Selected IP: "
                        + ip
                    );

                    return ip;
                }
            }
        }

        throw new RuntimeException(
            "No valid IPv4 address found."
        );
    }
}