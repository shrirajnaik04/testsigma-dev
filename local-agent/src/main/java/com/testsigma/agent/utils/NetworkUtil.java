/*
 * Copyright (C) 2024 Testsigma Technologies Inc.
 * All rights reserved.
 */

package com.testsigma.agent.utils;

import lombok.extern.log4j.Log4j2;

import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.util.Enumeration;

/**
 * Utility class for network-related operations.
 */
@Log4j2
public class NetworkUtil {

  /**
   * Get the current IP address of the machine.
   * Attempts to get a non-loopback, non-link-local address.
   */
  public static String getCurrentIpAddress() {
    try {
      Enumeration<NetworkInterface> networkInterfaces = NetworkInterface.getNetworkInterfaces();
      while (networkInterfaces.hasMoreElements()) {
        NetworkInterface networkInterface = networkInterfaces.nextElement();

        // Skip loopback and down interfaces
        if (networkInterface.isLoopback() || !networkInterface.isUp()) {
          continue;
        }

        Enumeration<InetAddress> addresses = networkInterface.getInetAddresses();
        while (addresses.hasMoreElements()) {
          InetAddress address = addresses.nextElement();

          // Skip loopback and link-local addresses, prefer IPv4
          if (!address.isLoopbackAddress() &&
              !address.isLinkLocalAddress() &&
              address.getHostAddress().contains(".")) {
            return address.getHostAddress();
          }
        }
      }
    } catch (SocketException e) {
      log.error("Error getting IP address: {}", e.getMessage());
    }

    // Fallback to localhost
    try {
      return InetAddress.getLocalHost().getHostAddress();
    } catch (Exception e) {
      return "127.0.0.1";
    }
  }

  /**
   * Check if a port is available on the local machine.
   */
  public static boolean isPortAvailable(int port) {
    try (java.net.ServerSocket socket = new java.net.ServerSocket(port)) {
      socket.setReuseAddress(true);
      return true;
    } catch (Exception e) {
      return false;
    }
  }
}
