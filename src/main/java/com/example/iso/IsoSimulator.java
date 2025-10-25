package com.example.iso;

import org.jpos.iso.ISOMsg;
import org.jpos.iso.packager.GenericPackager;
import org.jpos.iso.packager.ISO87APackager;

import java.io.*;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Arrays;

/**
 * Simple ISO8583 Simulator using jPOS
 * Listens on TCP port 5000 and echoes ISO messages with MTI 0210 and field 39=00.
 */
public class IsoSimulator {

    public static void main(String[] args) {


        try {
            GenericPackager packager = new GenericPackager("src/main/resources/basic_iso8583.xml");

            InetAddress bindAddr = InetAddress.getByName("10.148.173.204");
            ServerSocket server = new ServerSocket(5000, 50, bindAddr);
            System.out.println("✅ ISO Simulator started on " + bindAddr.getHostAddress() + ":5000...");

            while (true) {
                Socket client = server.accept();
                System.out.println("💡 Client connected: " + client.getInetAddress());

                new Thread(() -> handleClient(client)).start();
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

//private static void handleClient(Socket client) {
//    try (Socket socket = client;
//         InputStream in = socket.getInputStream();
//         OutputStream out = socket.getOutputStream()) {
//
//        byte[] buf = new byte[2048];
//        int len = in.read(buf);
//        if (len <= 0) return;
//
//        byte[] isoBytes = Arrays.copyOf(buf, len);
//
//        ISOMsg req = new ISOMsg();
//        req.setPackager(new ISO87APackager());
//        req.unpack(isoBytes);
//
//        System.out.println("\n--- 📩 Received ISO8583 Message ---");
//        req.dump(System.out, "");
//        System.out.println("----------------------------------");
//
//        // Build response
//        ISOMsg resp = (ISOMsg) req.clone();
//        resp.setMTI("0210");
//        resp.set(39, "00"); // Approved
//
//        byte[] respBytes = resp.pack();
//        out.write(respBytes);
//        out.flush();
//
//        System.out.println("\n--- 📤 Sent ISO8583 Response ---");
//        resp.dump(System.out, "");
//        System.out.println("----------------------------------");
//
//    } catch (Exception e) {
//        System.err.println("❌ Error handling client: " + e.getMessage());
//        e.printStackTrace();
//    }
//}


    private static void handleClient(Socket client) {
        try (Socket socket = client;
             InputStream in = socket.getInputStream();
             OutputStream out = socket.getOutputStream()) {

            byte[] buf = new byte[2048];
            int len = in.read(buf);
            if (len <= 0) return;

            byte[] isoBytes = Arrays.copyOf(buf, len);

            ISOMsg req = new ISOMsg();
            req.setPackager(new ISO87APackager());
            req.unpack(isoBytes);

            System.out.println("\n--- 📩 Received ISO8583 Message ---");
            req.dump(System.out, "");
            System.out.println("----------------------------------");

            // Read transaction amount from field 4
            String amountStr = req.hasField(4) ? req.getString(4) : "0";
            long amount = Long.parseLong(amountStr); // amount in cents

            // Build response
            ISOMsg resp = (ISOMsg) req.clone();
            resp.setMTI("0210");

            if (amount > 50000_00L) { // for example, amounts > 50,000.00 decline
                resp.set(39, "54"); // 51 = Insufficient Funds
            } else {
                resp.set(39, "00"); // 00 = Approved
            }

            byte[] respBytes = resp.pack();
            out.write(respBytes);
            out.flush();

            System.out.println("\n--- 📤 Sent ISO8583 Response ---");
            resp.dump(System.out, "");
            System.out.println("----------------------------------");

        } catch (Exception e) {
            System.err.println("❌ Error handling client: " + e.getMessage());
            e.printStackTrace();
        }
    }

}
