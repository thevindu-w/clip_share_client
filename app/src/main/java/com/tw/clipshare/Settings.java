/*
 * MIT License
 *
 * Copyright (c) 2022-2026 H. Thevindu J. Wijesekera
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */

package com.tw.clipshare;

import android.util.Base64;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatDelegate;
import java.io.*;
import java.util.*;
import java.util.stream.Collectors;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

public class Settings implements Serializable {

  private static final Object LOCK = new Object();
  private static final Object LOAD_LOCK = new Object();

  private static volatile boolean isSettingsLoaded = false;
  private static volatile Settings INSTANCE = null;
  private final List<String> trustedList;
  private final List<String> autoSendTrustedList;
  private final List<Host> savedServersList;
  private final Map<String, String> serverNameMap;
  private boolean secure;
  private byte[] caCert;
  private byte[] cert;
  private char[] passwd;
  private String caCN;
  private String cn;
  private int port;
  private int portSecure;
  private int portUDP;
  private boolean autoSendText;
  private boolean autoSendFiles;
  private boolean vibrate;
  private boolean scanIPv6;
  private boolean scanTCP;
  private boolean autoScan;
  private boolean scanNames;
  private boolean closeIfIdle;
  private int autoCloseDelay;
  private boolean saveServers;
  private boolean udpServerEnabled;
  private boolean serverGetEnabled;
  private int serverPort;
  private int serverPortSecure;
  private int serverPortUDP;
  private String serverName;
  @AppCompatDelegate.NightMode private int nightMode;

  private Settings() {
    this.secure = false;
    this.trustedList = new ArrayList<>(1);
    this.caCert = null;
    this.cert = null;
    this.passwd = null;
    this.cn = null;
    this.caCN = null;
    this.port = 4337;
    this.portSecure = 4338;
    this.portUDP = 4337;
    this.autoSendText = false;
    this.autoSendFiles = false;
    this.autoSendTrustedList = new ArrayList<>(1);
    this.savedServersList = new ArrayList<>(1);
    this.serverNameMap = new HashMap<>(2);
    this.vibrate = true;
    this.scanIPv6 = false;
    this.scanTCP = false;
    this.autoScan = false;
    this.scanNames = true;
    this.closeIfIdle = true;
    this.autoCloseDelay = 120;
    this.saveServers = true;
    this.udpServerEnabled = true;
    this.serverGetEnabled = false;
    this.serverPort = 4337;
    this.serverPortSecure = 4338;
    this.serverPortUDP = 4337;
    this.serverName = "";
    this.nightMode = AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM;
  }

  private static <T> ArrayList<T> objectToArrayList(Object listO, Class<T> clazz) {
    try {
      ArrayList<T> list = null;
      if (listO instanceof JSONArray jsonArray) {
        int len = jsonArray.length();
        list = new ArrayList<>(len);
        for (int i = 0; i < len; i++) {
          Object elem = jsonArray.get(i);
          String val = "";
          String name = null;
          if (elem instanceof String) {
            val = (String) elem;
          } else if (clazz == Host.class && elem instanceof JSONObject obj) {
            name = obj.optString("name", "");
            val = obj.getString("address");
            if (!Utils.isValidHostName(name)) name = null;
          }
          if (val.isEmpty() || val.length() > 256) continue;
          T item;
          if (clazz == Host.class) {
            item = clazz.cast(new Host(val, name));
          } else {
            item = clazz.cast(val);
          }
          list.add(item);
        }
      }
      if (list != null && !list.isEmpty()) {
        return list;
      }
    } catch (Exception ignored) {
    }
    return null;
  }

  private static boolean extractBool(JSONObject map, String key) throws JSONException {
    Object value = map.get(key);
    if (value instanceof Boolean) {
      return (Boolean) value;
    }
    throw new JSONException(key);
  }

  private static int extractPort(JSONObject map, String key) throws JSONException {
    Object value = map.get(key);
    if (value instanceof Integer) {
      int port = (Integer) value;
      if (0 < port && port < 65536) return port;
    }
    throw new JSONException(key);
  }

  private static Settings fromString(String s) throws JSONException {
    JSONObject map = new JSONObject(s);

    Settings settings = new Settings();

    // Set trustedList
    try {
      ArrayList<String> trustedList = objectToArrayList(map.get("trustedList"), String.class);
      if (trustedList != null) {
        settings.trustedList.clear();
        settings.trustedList.addAll(trustedList);
      }
    } catch (Exception ignored) {
    }

    // Set autoSendTrustedList
    try {
      ArrayList<String> autoSendTrustedList =
          objectToArrayList(map.get("autoSendTrustedList"), String.class);
      if (autoSendTrustedList != null) {
        settings.autoSendTrustedList.clear();
        settings.autoSendTrustedList.addAll(autoSendTrustedList);
      }
    } catch (Exception ignored) {
    }

    // Set savedServersList
    try {
      ArrayList<Host> savedServersList = objectToArrayList(map.get("savedServersList"), Host.class);
      if (savedServersList != null) {
        settings.savedServersList.clear();
        settings.savedServersList.addAll(savedServersList);
        settings.savedServersList.remove(new Host("0.0.0.0"));
      }
      settings.savedServersList.stream()
          .filter(h -> h.name != null && !h.name.isEmpty())
          .forEach(server -> settings.serverNameMap.put(server.address, server.name));
    } catch (Exception ignored) {
    }

    // Set caCert
    try {
      Object attributeO = map.get("caCert");
      if (attributeO instanceof String value) {
        if (!value.isEmpty() && value.length() < 32768)
          settings.caCert = Base64.decode(value, Base64.DEFAULT);
      }
    } catch (Exception ignored) {
    }

    // Set cert
    try {
      Object attributeO = map.get("cert");
      if (attributeO instanceof String value) {
        if (!value.isEmpty() && value.length() < 32768)
          settings.cert = Base64.decode(value, Base64.DEFAULT);
      }
    } catch (Exception ignored) {
    }

    // Set passwd
    try {
      Object attributeO = map.get("passwd");
      if (attributeO instanceof String pwStr) {
        if (!pwStr.isEmpty() && pwStr.length() < 256) settings.passwd = pwStr.toCharArray();
      }
    } catch (Exception ignored) {
    }

    // Set caCN
    try {
      Object attributeO = map.get("caCN");
      if (attributeO instanceof String value) {
        if (!value.isEmpty() && value.length() < 256) settings.caCN = value;
      }
    } catch (Exception ignored) {
    }

    // Set cn
    try {
      Object attributeO = map.get("cn");
      if (attributeO instanceof String value) {
        if (!value.isEmpty() && value.length() < 256) settings.cn = value;
      }
    } catch (Exception ignored) {
    }

    // Set secure
    try {
      settings.secure = extractBool(map, "secure");
    } catch (Exception ignored) {
    }

    // Set port
    try {
      settings.port = extractPort(map, "port");
    } catch (Exception ignored) {
    }

    // Set portSecure
    try {
      settings.portSecure = extractPort(map, "portSecure");
    } catch (Exception ignored) {
    }

    // Set portUDP
    try {
      settings.portUDP = extractPort(map, "portUDP");
    } catch (Exception ignored) {
    }

    // Set autoSendText
    try {
      settings.autoSendText = extractBool(map, "autoSendText");
    } catch (Exception ignored) {
    }

    // Set autoSendFiles
    try {
      settings.autoSendFiles = extractBool(map, "autoSendFiles");
    } catch (Exception ignored) {
    }

    // Set vibrate
    try {
      settings.vibrate = extractBool(map, "vibrate");
    } catch (Exception ignored) {
    }

    // Set scanIPv6
    try {
      settings.scanIPv6 = extractBool(map, "scanIPv6");
    } catch (Exception ignored) {
    }

    // Set scanTCP
    try {
      settings.scanTCP = extractBool(map, "scanTCP");
    } catch (Exception ignored) {
    }

    // Set autoScan
    try {
      settings.autoScan = extractBool(map, "autoScan");
    } catch (Exception ignored) {
    }

    // Set scanNames
    try {
      settings.scanNames = extractBool(map, "scanNames");
    } catch (Exception ignored) {
    }

    // Set closeIfIdle
    try {
      settings.closeIfIdle = extractBool(map, "closeIfIdle");
    } catch (Exception ignored) {
    }

    // Set autoCloseDelay
    try {
      Object attributeO = map.get("autoCloseDelay");
      if (attributeO instanceof Integer) {
        int value = (Integer) attributeO;
        if (0 < value && value < 10000) settings.autoCloseDelay = value;
      }
    } catch (Exception ignored) {
    }

    // Set saveServers
    try {
      settings.saveServers = extractBool(map, "saveServers");
    } catch (Exception ignored) {
    }

    // Set udpServerEnabled
    try {
      settings.udpServerEnabled = extractBool(map, "udpServerEnabled");
    } catch (Exception ignored) {
    }

    // Set serverGetEnabled
    try {
      settings.serverGetEnabled = extractBool(map, "serverGetEnabled");
    } catch (Exception ignored) {
    }

    // Set serverPort
    try {
      settings.serverPort = extractPort(map, "serverPort");
    } catch (Exception ignored) {
    }

    // Set serverPortSecure
    try {
      settings.serverPortSecure = extractPort(map, "serverPortSecure");
    } catch (Exception ignored) {
    }

    // Set serverPortUDP
    try {
      settings.serverPortUDP = extractPort(map, "serverPortUDP");
    } catch (Exception ignored) {
    }

    // Set serverName
    try {
      Object attributeO = map.get("serverName");
      if (attributeO instanceof String value) {
        if (isValidServerName(value)) settings.serverName = value;
      }
    } catch (Exception ignored) {
    }

    // Set nightMode
    try {
      Object value = map.get("nightMode");
      if (value instanceof Integer) {
        int mode = (Integer) value;
        if (mode == AppCompatDelegate.MODE_NIGHT_YES
            || mode == AppCompatDelegate.MODE_NIGHT_NO
            || mode == AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM) settings.nightMode = mode;
      }
    } catch (Exception ignored) {
    }

    return settings;
  }

  @NonNull
  @Override
  public String toString() {
    return this.toString(true);
  }

  @NonNull
  public String toString(boolean includePassword) {
    HashMap<String, Object> map = new HashMap<>(32);
    try {
      this.savedServersList.remove(new Host("0.0.0.0"));
      if (this.caCert != null)
        map.put("caCert", Base64.encodeToString(this.caCert, Base64.DEFAULT));
      if (this.cert != null) map.put("cert", Base64.encodeToString(this.cert, Base64.DEFAULT));
      if (includePassword && this.passwd != null) map.put("passwd", new String(this.passwd));
      map.put("caCN", this.caCN);
      map.put("cn", this.cn);
      map.put("trustedList", this.trustedList);
      map.put("secure", this.secure);
      map.put("port", this.port);
      map.put("portSecure", this.portSecure);
      map.put("portUDP", this.portUDP);
      map.put("autoSendText", this.autoSendText);
      map.put("autoSendFiles", this.autoSendFiles);
      map.put("autoSendTrustedList", this.autoSendTrustedList);
      map.put("vibrate", this.vibrate);
      map.put("scanIPv6", this.scanIPv6);
      map.put("scanTCP", this.scanTCP);
      map.put("autoScan", this.autoScan);
      map.put("scanNames", this.scanNames);
      map.put("closeIfIdle", this.closeIfIdle);
      map.put("autoCloseDelay", this.autoCloseDelay);
      map.put(
          "savedServersList",
          this.savedServersList.stream().map(Host::toMap).collect(Collectors.toList()));
      map.put("saveServers", this.saveServers);
      map.put("udpServerEnabled", this.udpServerEnabled);
      map.put("serverGetEnabled", this.serverGetEnabled);
      map.put("serverPort", this.serverPort);
      map.put("serverPortSecure", this.serverPortSecure);
      map.put("serverPortUDP", this.serverPortUDP);
      map.put("serverName", this.serverName);
      map.put("nightMode", this.nightMode);
    } catch (Exception ignored) {
    }

    JSONObject jsonObject = new JSONObject(map);
    return jsonObject.toString();
  }

  public static void loadInstance(String data) {
    if (isSettingsLoaded) return;
    if (Settings.INSTANCE == null) {
      synchronized (Settings.LOCK) {
        if (Settings.INSTANCE == null) {
          Settings.INSTANCE = new Settings();
        }
      }
    }
    if (data != null) {
      try {
        Settings strSet = fromString(data);
        INSTANCE.caCert = strSet.caCert;
        INSTANCE.caCN = strSet.caCN;
        INSTANCE.cert = strSet.cert;
        INSTANCE.passwd = strSet.passwd;
        INSTANCE.cn = strSet.cn;
        INSTANCE.trustedList.clear();
        INSTANCE.trustedList.addAll(strSet.trustedList);
        INSTANCE.secure = strSet.secure;
        INSTANCE.port = strSet.port;
        INSTANCE.portSecure = strSet.portSecure;
        INSTANCE.portUDP = strSet.portUDP;
        INSTANCE.autoSendText = strSet.autoSendText;
        INSTANCE.autoSendFiles = strSet.autoSendFiles;
        INSTANCE.autoSendTrustedList.clear();
        INSTANCE.autoSendTrustedList.addAll(strSet.autoSendTrustedList);
        INSTANCE.vibrate = strSet.vibrate;
        INSTANCE.scanIPv6 = strSet.scanIPv6;
        INSTANCE.scanTCP = strSet.scanTCP;
        INSTANCE.autoScan = strSet.autoScan;
        INSTANCE.scanNames = strSet.scanNames;
        INSTANCE.closeIfIdle = strSet.closeIfIdle;
        INSTANCE.autoCloseDelay = strSet.autoCloseDelay;
        INSTANCE.savedServersList.clear();
        INSTANCE.savedServersList.addAll(strSet.savedServersList);
        INSTANCE.savedServersList.remove(new Host("0.0.0.0"));
        INSTANCE.serverNameMap.clear();
        INSTANCE.serverNameMap.putAll(strSet.serverNameMap);
        INSTANCE.saveServers = strSet.saveServers;
        INSTANCE.udpServerEnabled = strSet.udpServerEnabled;
        INSTANCE.serverGetEnabled = strSet.serverGetEnabled;
        INSTANCE.serverPort = strSet.serverPort;
        INSTANCE.serverPortSecure = strSet.serverPortSecure;
        INSTANCE.serverPortUDP = strSet.serverPortUDP;
        INSTANCE.serverName = strSet.serverName;
        INSTANCE.nightMode = strSet.nightMode;
      } catch (Exception ignored) {
      }
    }
    synchronized (LOAD_LOCK) {
      isSettingsLoaded = true;
      LOAD_LOCK.notifyAll();
    }
  }

  public static Settings getInstance() throws InterruptedException {
    if (!isSettingsLoaded) {
      synchronized (LOAD_LOCK) {
        if (!isSettingsLoaded) LOAD_LOCK.wait();
      }
    }
    return INSTANCE;
  }

  private static boolean isValidServerName(String name) {
    if (name == null || name.isEmpty()) return true;
    if (name.length() >= 256) return false;
    for (char c : name.toCharArray()) {
      if (c == '=' || c < ' ' || c > '~') {
        return false;
      }
    }
    return true;
  }

  public static boolean isIsSettingsLoaded() {
    return isSettingsLoaded;
  }

  public List<String> getTrustedList() {
    return this.trustedList;
  }

  public boolean getSecure() {
    return secure;
  }

  public InputStream getCACertInputStream() {
    return new ByteArrayInputStream(this.caCert);
  }

  public InputStream getCertInputStream() {
    return new ByteArrayInputStream(this.cert);
  }

  public char[] getPasswd() {
    return passwd == null ? null : passwd.clone();
  }

  public String getCACertCN() {
    return this.caCN;
  }

  public String getCertCN() {
    return this.cn;
  }

  public int getPort() {
    return port;
  }

  public int getPortSecure() {
    return portSecure;
  }

  public int getPortUDP() {
    return portUDP;
  }

  public boolean getAutoSendText() {
    return autoSendText;
  }

  public boolean getAutoSendText(String address) {
    return autoSendText
        && (autoSendTrustedList.contains(address) || autoSendTrustedList.contains("*"));
  }

  public boolean getAutoSendFiles() {
    return autoSendFiles;
  }

  public boolean getAutoSendFiles(String address) {
    return autoSendFiles
        && (autoSendTrustedList.contains(address) || autoSendTrustedList.contains("*"));
  }

  public List<String> getAutoSendTrustedList() {
    return this.autoSendTrustedList;
  }

  public boolean getVibrate() {
    return vibrate;
  }

  public boolean getScanIPv6() {
    return scanIPv6;
  }

  public boolean getScanTCP() {
    return scanTCP;
  }

  public boolean getAutoScan() {
    return autoScan;
  }

  public boolean getScanNames() {
    return scanNames;
  }

  public boolean getCloseIfIdle() {
    return closeIfIdle;
  }

  public int getAutoCloseDelay() {
    return autoCloseDelay;
  }

  public boolean getSaveServers() {
    return saveServers;
  }

  public List<Host> getSavedServersList() {
    return this.savedServersList;
  }

  public boolean getUDPServerEnabled() {
    return udpServerEnabled;
  }

  public boolean getServerGetEnabled() {
    return serverGetEnabled;
  }

  public int getServerPort() {
    return serverPort;
  }

  public int getServerPortSecure() {
    return serverPortSecure;
  }

  public int getServerPortUDP() {
    return serverPortUDP;
  }

  public String getServerName() {
    return this.serverName;
  }

  @AppCompatDelegate.NightMode
  public int getNightMode() {
    return nightMode;
  }

  public String lookupServerName(String address) {
    return serverNameMap.getOrDefault(address, null);
  }

  public void putServerName(String address, String name) {
    if (address == null || address.isEmpty() || name == null || name.isEmpty()) return;
    this.serverNameMap.put(address, name);
  }

  public void setSecure(boolean secure) {
    this.secure = secure;
  }

  public String setCertPass(char[] passwd, InputStream certIn, int certLen) {
    try {
      byte[] buf = new byte[certLen];
      {
        int readLen = 0;
        do {
          int read = certIn.read(buf, readLen, certLen - readLen);
          readLen += read;
        } while (readLen < certLen);
      }
      certIn.close();
      String cn = CertUtils.getCertCN(passwd, new ByteArrayInputStream(buf));
      if (cn == null) return null;
      this.cert = buf;
      this.passwd = passwd;
      this.cn = cn;
      return cn;
    } catch (Exception ignored) {
      return null;
    }
  }

  public String setCACert(InputStream certIn, int certLen) {
    try {
      byte[] buf = new byte[certLen];
      {
        int readLen = 0;
        do {
          int read = certIn.read(buf, readLen, certLen - readLen);
          readLen += read;
        } while (readLen < certLen);
      }
      certIn.close();
      String caCn =
          CertUtils.getCertCN(CertUtils.getX509fromInputStream(new ByteArrayInputStream(buf)));
      if (caCn == null) return null;
      this.caCert = buf;
      this.caCN = caCn;
      return caCn;
    } catch (Exception ignored) {
      return null;
    }
  }

  public void setPort(int port) {
    this.port = port;
  }

  public void setPortUDP(int port) {
    this.portUDP = port;
  }

  public void setPortSecure(int port) {
    this.portSecure = port;
  }

  public void setAutoSendText(boolean autoSendText) {
    this.autoSendText = autoSendText;
  }

  public void setAutoSendFiles(boolean autoSendFiles) {
    this.autoSendFiles = autoSendFiles;
  }

  public void setVibrate(boolean vibrate) {
    this.vibrate = vibrate;
  }

  public void setScanIPv6(boolean scanIPv6) {
    this.scanIPv6 = scanIPv6;
  }

  public void setScanTCP(boolean scanTCP) {
    this.scanTCP = scanTCP;
  }

  public void setAutoScan(boolean autoScan) {
    this.autoScan = autoScan;
  }

  public void setScanNames(boolean scanNames) {
    this.scanNames = scanNames;
  }

  public void setCloseIfIdle(boolean closeIfIdle) {
    this.closeIfIdle = closeIfIdle;
  }

  public void setAutoCloseDelay(int autoCloseDelay) {
    this.autoCloseDelay = autoCloseDelay;
  }

  public void setSaveServers(boolean saveServers) {
    this.saveServers = saveServers;
  }

  public void setUDPServerEnabled(boolean udpServerEnabled) {
    this.udpServerEnabled = udpServerEnabled;
  }

  public void setServerGetEnabled(boolean serverGetEnabled) {
    this.serverGetEnabled = serverGetEnabled;
  }

  public void setServerPort(int port) {
    this.serverPort = port;
  }

  public void setServerPortSecure(int port) {
    this.serverPortSecure = port;
  }

  public void setServerPortUDP(int port) {
    this.serverPortUDP = port;
  }

  public void setServerName(String name) {
    if (isValidServerName(name)) this.serverName = name == null ? "" : name;
  }

  public void setNightMode(@AppCompatDelegate.NightMode int nightMode) {
    this.nightMode = nightMode;
  }
}
