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

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.database.Cursor;
import android.graphics.Rect;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.DocumentsContract;
import android.provider.OpenableColumns;
import android.text.method.ScrollingMovementMethod;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.IdRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.appcompat.widget.SwitchCompat;
import androidx.core.content.ContextCompat;
import com.tw.clipshare.netConnection.SecureConnection;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

public class SettingsActivity extends AppCompatActivity {
  private static final List<Integer> THEMES =
      List.of(
          AppCompatDelegate.MODE_NIGHT_NO,
          AppCompatDelegate.MODE_NIGHT_YES,
          AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
  private SwitchCompat secureSwitch;
  private Intent intent;
  private AtomicInteger idTLS;
  private AtomicInteger idAutoSend;
  private AtomicInteger idSavedServer;
  private LinearLayout trustList;
  private LinearLayout autoSendTrustList;
  private LinearLayout savedServersList;
  private EditText editPass;
  private TextView cnTxt;
  private TextView caCnTxt;
  private EditText editPort;
  private EditText editPortSecure;
  private EditText editPortUDP;
  private SwitchCompat autoSendTextSwitch;
  private SwitchCompat autoSendFileSwitch;
  private SwitchCompat vibrateSwitch;
  private SwitchCompat scanIPv6Switch;
  private SwitchCompat scanTCPSwitch;
  private SwitchCompat autoScanSwitch;
  private SwitchCompat scanNamesSwitch;
  private SwitchCompat autoCloseSwitch;
  private EditText editAutoCloseDelay;
  private LinearLayout layoutAutoCloseDelay;
  private SwitchCompat saveAddressesSwitch;
  private SwitchCompat udpServerSwitch;
  private SwitchCompat serverGetSwitch;
  private EditText editServerPort;
  private EditText editServerPortSecure;
  private EditText editServerPortUDP;
  private EditText editServerName;
  private Spinner dropdownNightMode;
  private Settings settings;
  private Runnable pendingTask = null;
  private final ActivityResultLauncher<Intent> clientActivityLauncher =
      registerForActivityResult(
          new ActivityResultContracts.StartActivityForResult(),
          result -> {
            if (result.getResultCode() != Activity.RESULT_OK) return;
            try {
              Intent intent1 = result.getData();
              Cursor cursor = getCursorFromIntentUri(intent1);
              String sizeStr = cursor.getString(cursor.getColumnIndexOrThrow(OpenableColumns.SIZE));
              int size = Integer.parseInt(sizeStr);
              cursor.close();
              InputStream fileInputStream = getContentResolver().openInputStream(intent1.getData());
              char[] passwd = editPass.getText().toString().toCharArray();
              Settings st = Settings.getInstance();
              String cn = st.setCertPass(passwd, fileInputStream, size);
              if (cn != null) {
                SecureConnection.resetSSLContext();
                cnTxt.setText(cn);
              } else {
                Toast.makeText(
                        SettingsActivity.this, R.string.invalid_client_cert, Toast.LENGTH_SHORT)
                    .show();
              }
            } catch (Exception ignored) {
            }
          });
  private final ActivityResultLauncher<Intent> caActivityLauncher =
      registerForActivityResult(
          new ActivityResultContracts.StartActivityForResult(),
          result -> {
            if (result.getResultCode() != Activity.RESULT_OK) return;
            try {
              Intent intent1 = result.getData();
              Cursor cursor = getCursorFromIntentUri(intent1);
              String sizeStr = cursor.getString(cursor.getColumnIndexOrThrow(OpenableColumns.SIZE));
              int size = Integer.parseInt(sizeStr);
              cursor.close();
              if (size > 65536) throw new RuntimeException();
              InputStream fileInputStream = getContentResolver().openInputStream(intent1.getData());
              Settings st = Settings.getInstance();
              String CA_CN = st.setCACert(fileInputStream, size);
              if (CA_CN != null) {
                SecureConnection.resetSSLContext();
                caCnTxt.setText(CA_CN);
              } else {
                Toast.makeText(SettingsActivity.this, R.string.invalid_ca_cert, Toast.LENGTH_SHORT)
                    .show();
              }
            } catch (Exception ignored) {
            }
          });
  private final ActivityResultLauncher<Intent> exportActivityLauncher =
      registerForActivityResult(
          new ActivityResultContracts.StartActivityForResult(),
          result -> {
            try {
              if (result.getResultCode() != Activity.RESULT_OK) {
                runOnUiThread(
                    () ->
                        Toast.makeText(
                                SettingsActivity.this,
                                R.string.no_file_selected,
                                Toast.LENGTH_SHORT)
                            .show());
                return;
              }
              Intent intent1 = result.getData();
              if (intent1 == null) throw new RuntimeException();
              Uri uri = intent1.getData();
              if (uri == null) throw new RuntimeException();
              String jsonStr = settings.toString();
              try (OutputStream fileOutputStream = getContentResolver().openOutputStream(uri)) {
                fileOutputStream.write(jsonStr.getBytes(StandardCharsets.UTF_8));
              }
              runOnUiThread(
                  () ->
                      Toast.makeText(
                              SettingsActivity.this, R.string.exported_settings, Toast.LENGTH_SHORT)
                          .show());
            } catch (Exception ignored) {
              runOnUiThread(
                  () ->
                      Toast.makeText(
                              SettingsActivity.this, R.string.error_occurred, Toast.LENGTH_SHORT)
                          .show());
            }
          });
  private final ActivityResultLauncher<Intent> importActivityLauncher =
      registerForActivityResult(
          new ActivityResultContracts.StartActivityForResult(),
          result -> {
            try {
              if (result.getResultCode() != Activity.RESULT_OK) {
                runOnUiThread(
                    () ->
                        Toast.makeText(
                                SettingsActivity.this,
                                R.string.no_file_selected,
                                Toast.LENGTH_SHORT)
                            .show());
                return;
              }
              Intent intent1 = result.getData();
              Cursor cursor = getCursorFromIntentUri(intent1);
              String sizeStr = cursor.getString(cursor.getColumnIndexOrThrow(OpenableColumns.SIZE));
              int size = Integer.parseInt(sizeStr);
              cursor.close();
              if (size > 262144) throw new RuntimeException();
              try (InputStream stream = getContentResolver().openInputStream(intent1.getData())) {
                byte[] data = new byte[size];
                if (stream.read(data) < size) throw new RuntimeException();
                String jsonStr = new String(data, StandardCharsets.UTF_8);
                loadSettingsAndUpdateUI(jsonStr);
              }
              runOnUiThread(
                  () ->
                      Toast.makeText(
                              SettingsActivity.this, R.string.imported_settings, Toast.LENGTH_SHORT)
                          .show());
            } catch (Exception ignored) {
              runOnUiThread(
                  () ->
                      Toast.makeText(
                              SettingsActivity.this, R.string.error_occurred, Toast.LENGTH_SHORT)
                          .show());
            }
          });
  private final ActivityResultLauncher<Intent> serverOverlayLauncher =
      registerForActivityResult(
          new ActivityResultContracts.StartActivityForResult(),
          result -> startService(ServerService.class));
  private final ActivityResultLauncher<Intent> bgServiceOverlayLauncher =
      registerForActivityResult(
          new ActivityResultContracts.StartActivityForResult(),
          result -> startService(BackgroundService.class));
  ActivityResultLauncher<String> permissionLauncher =
      registerForActivityResult(
          new ActivityResultContracts.RequestPermission(),
          result -> {
            Runnable task = pendingTask;
            this.pendingTask = null;
            if (task != null) task.run();
          });

  private void loadSettingsAndUpdateUI(String jsonStr) {
    Settings.loadInstance(jsonStr);
    editPort.setText(String.valueOf(settings.getPort()));
    editPortSecure.setText(String.valueOf(settings.getPortSecure()));
    editPortUDP.setText(String.valueOf(settings.getPortUDP()));
    String caCertCN1 = settings.getCACertCN();
    if (caCertCN1 != null) this.caCnTxt.setText(caCertCN1);
    String certCN1 = settings.getCertCN();
    if (certCN1 != null) this.cnTxt.setText(certCN1);
    List<String> servers1 = settings.getTrustedList();
    trustList.removeAllViews();
    for (String server : servers1) {
      addRowToTrustList(false, server);
    }
    this.secureSwitch.setChecked(settings.getSecure());
    autoSendTextSwitch.setChecked(settings.getAutoSendText());
    autoSendFileSwitch.setChecked(settings.getAutoSendFiles());
    List<String> autoSendServers = settings.getAutoSendTrustedList();
    autoSendTrustList.removeAllViews();
    for (String server : autoSendServers) {
      addRowToAutoSendTrustList(false, server);
    }
    vibrateSwitch.setChecked(settings.getVibrate());
    scanIPv6Switch.setChecked(settings.getScanIPv6());
    scanTCPSwitch.setChecked(settings.getScanTCP());
    autoScanSwitch.setChecked(settings.getAutoScan());
    scanNamesSwitch.setChecked(settings.getScanNames());
    boolean autoClose = settings.getCloseIfIdle();
    autoCloseSwitch.setChecked(autoClose);
    editAutoCloseDelay.setText(String.valueOf(settings.getAutoCloseDelay()));
    layoutAutoCloseDelay.setVisibility(autoClose ? View.VISIBLE : View.GONE);
    saveAddressesSwitch.setChecked(settings.getSaveServers());
    List<Host> savedServers = settings.getSavedServersList();
    savedServersList.removeAllViews();
    for (Host server : savedServers) {
      addRowToSavedServersList(false, server);
    }
    udpServerSwitch.setChecked(settings.getUDPServerEnabled());
    serverGetSwitch.setChecked(settings.getServerGetEnabled());
    editServerPort.setText(String.valueOf(settings.getServerPort()));
    editServerPortSecure.setText(String.valueOf(settings.getServerPortSecure()));
    editServerPortUDP.setText(String.valueOf(settings.getServerPortUDP()));
    editServerName.setText(settings.getServerName());
    dropdownNightMode.setSelection(THEMES.indexOf(settings.getNightMode()));
  }

  private Cursor getCursorFromIntentUri(Intent intent) {
    if (intent == null) throw new RuntimeException();
    Uri uri = intent.getData();
    if (uri == null) throw new RuntimeException();
    Cursor cursor = getContentResolver().query(uri, null, null, null, null);
    if (cursor.getCount() <= 0) {
      cursor.close();
      throw new RuntimeException();
    }
    cursor.moveToFirst();
    return cursor;
  }

  private void addRowToTrustList(boolean addToList, String name) {
    try {
      View trustServer = View.inflate(getApplicationContext(), R.layout.list_element, null);
      ImageButton delBtn = trustServer.findViewById(R.id.delBtn);
      TextView cnTxt = trustServer.findViewById(R.id.viewAddr);
      EditText cnEdit = trustServer.findViewById(R.id.editAddr);
      trustServer.setId(idTLS.getAndIncrement());
      Settings st = Settings.getInstance();
      List<String> servers = st.getTrustedList();
      cnTxt.setText(name != null ? name : getString(R.string.server_name));
      if (addToList) servers.add(cnTxt.getText().toString());
      trustList.addView(trustServer, 0);
      cnTxt.setTextColor(caCnTxt.getTextColors());
      cnEdit.setTextColor(caCnTxt.getTextColors());
      delBtn.setOnClickListener(
          view1 -> {
            try {
              if (servers.remove(cnTxt.getText().toString())) {
                trustList.removeView(trustServer);
              }
              if (servers.isEmpty()) {
                st.setSecure(false);
                SettingsActivity.this.secureSwitch.setChecked(false);
              }
            } catch (Exception ignored) {
            }
          });
      cnTxt.setOnClickListener(
          view1 -> {
            cnEdit.setText(cnTxt.getText());
            cnTxt.setVisibility(View.GONE);
            cnEdit.setVisibility(View.VISIBLE);
            cnEdit.requestFocus();
          });
      cnEdit.setOnFocusChangeListener(
          (view1, hasFocus) -> {
            if (!hasFocus) {
              CharSequence oldText = cnTxt.getText();
              CharSequence newText = cnEdit.getText();
              if (newText.length() > 0) cnTxt.setText(newText);
              cnEdit.setVisibility(View.GONE);
              cnTxt.setVisibility(View.VISIBLE);
              if (newText.length() > 0 && servers.remove(oldText.toString()))
                servers.add(newText.toString());
            }
          });
    } catch (Exception ignored) {
    }
  }

  private void addRowToAutoSendTrustList(boolean addToList, String address) {
    try {
      View trustServer = View.inflate(getApplicationContext(), R.layout.list_element, null);
      ImageButton delBtn = trustServer.findViewById(R.id.delBtn);
      TextView addressTxt = trustServer.findViewById(R.id.viewAddr);
      EditText addressEdit = trustServer.findViewById(R.id.editAddr);
      trustServer.setId(idAutoSend.getAndIncrement());
      Settings st = Settings.getInstance();
      List<String> servers = st.getAutoSendTrustedList();
      addressTxt.setText(Utils.isValidIP(address) ? address : "*");
      if (addToList) servers.add(addressTxt.getText().toString());
      autoSendTrustList.addView(trustServer, 0);
      addressTxt.setTextColor(caCnTxt.getTextColors());
      addressEdit.setTextColor(caCnTxt.getTextColors());
      delBtn.setOnClickListener(
          view1 -> {
            try {
              if (servers.remove(addressTxt.getText().toString())) {
                autoSendTrustList.removeView(trustServer);
              }
            } catch (Exception ignored) {
            }
          });
      addressTxt.setOnClickListener(
          view1 -> {
            addressEdit.setText(addressTxt.getText());
            addressTxt.setVisibility(View.GONE);
            addressEdit.setVisibility(View.VISIBLE);
            addressEdit.requestFocus();
          });
      addressEdit.setOnFocusChangeListener(
          (view1, hasFocus) -> {
            if (!hasFocus) {
              CharSequence oldText = addressTxt.getText();
              String newText = addressEdit.getText().toString();
              boolean isValid = "*".equals(newText) || Utils.isValidIP(newText);
              if (isValid) addressTxt.setText(newText);
              else
                Toast.makeText(SettingsActivity.this, R.string.invalid_address, Toast.LENGTH_SHORT)
                    .show();
              addressEdit.setVisibility(View.GONE);
              addressTxt.setVisibility(View.VISIBLE);
              if (isValid && servers.remove(oldText.toString())) servers.add(newText);
            }
          });
    } catch (Exception ignored) {
    }
  }

  private void addRowToSavedServersList(boolean addToList, Host host) {
    try {
      String address = host.address;
      if (address == null) address = "0.0.0.0";
      else if (!Utils.isValidIP(address)) return;
      View savedServer = View.inflate(getApplicationContext(), R.layout.list_element, null);
      LinearLayout nameLayout = savedServer.findViewById(R.id.layoutName);
      nameLayout.setVisibility(View.VISIBLE);
      ImageButton delBtn = savedServer.findViewById(R.id.delBtn);
      TextView addressTxt = savedServer.findViewById(R.id.viewAddr);
      EditText addressEdit = savedServer.findViewById(R.id.editAddr);
      TextView nameTxt = nameLayout.findViewById(R.id.viewName);
      EditText nameEdit = nameLayout.findViewById(R.id.editName);
      savedServer.setId(idSavedServer.getAndIncrement());
      Settings st = Settings.getInstance();
      List<Host> servers = st.getSavedServersList();
      addressTxt.setGravity(Gravity.CENTER_VERTICAL | Gravity.END);
      addressTxt.setText(address);
      nameTxt.setText(host.name != null ? host.name : getString(R.string.unknown));
      if (addToList) servers.add(new Host(address, host.name));
      savedServersList.addView(savedServer, 0);
      ColorStateList textColor = caCnTxt.getTextColors();
      addressTxt.setTextColor(textColor);
      addressEdit.setTextColor(textColor);
      nameTxt.setTextColor(textColor);
      nameEdit.setTextColor(textColor);
      delBtn.setOnClickListener(
          view -> {
            try {
              if (servers.remove(new Host(addressTxt.getText().toString()))) {
                savedServersList.removeView(savedServer);
              }
            } catch (Exception ignored) {
            }
          });
      addressTxt.setOnClickListener(
          view -> {
            addressEdit.setText(addressTxt.getText());
            addressTxt.setVisibility(View.GONE);
            addressEdit.setVisibility(View.VISIBLE);
            addressEdit.requestFocus();
          });
      addressEdit.setOnFocusChangeListener(
          (view, hasFocus) -> {
            if (!hasFocus) {
              CharSequence oldText = addressTxt.getText();
              String newText = addressEdit.getText().toString();
              boolean isValid = Utils.isValidIP(newText);
              if (isValid) addressTxt.setText(newText);
              else
                Toast.makeText(SettingsActivity.this, R.string.invalid_address, Toast.LENGTH_SHORT)
                    .show();
              addressEdit.setVisibility(View.GONE);
              addressTxt.setVisibility(View.VISIBLE);
              if (isValid && servers.remove(new Host(oldText.toString())))
                servers.add(new Host(newText));
            }
          });
      nameTxt.setOnClickListener(
          view -> {
            String name = nameTxt.getText().toString();
            nameEdit.setText(getString(R.string.unknown).equals(name) ? "" : name);
            nameTxt.setVisibility(View.GONE);
            nameEdit.setVisibility(View.VISIBLE);
            nameEdit.requestFocus();
          });
      nameEdit.setOnFocusChangeListener(
          (view, hasFocus) -> {
            if (!hasFocus) {
              String newText = nameEdit.getText().toString();
              boolean isValid = Utils.isValidHostName(newText);
              if (isValid) {
                nameTxt.setText(newText);
                String addr = addressTxt.getText().toString();
                servers.stream()
                    .filter(h -> addr.equals(h.address))
                    .findFirst()
                    .ifPresent(value -> value.name = newText);
              } else
                Toast.makeText(SettingsActivity.this, R.string.invalid_name, Toast.LENGTH_SHORT)
                    .show();
              nameEdit.setVisibility(View.GONE);
              nameTxt.setVisibility(View.VISIBLE);
            }
          });
    } catch (Exception ignored) {
    }
  }

  private void toggleLayout(ImageButton btn, LinearLayout layout) {
    Object tag = btn.getTag();
    if (tag instanceof Boolean && (Boolean) tag) {
      btn.setTag(false);
      layout.setVisibility(View.GONE);
      btn.setImageResource(android.R.drawable.arrow_down_float);
    } else {
      btn.setTag(true);
      layout.setVisibility(View.VISIBLE);
      btn.setImageResource(android.R.drawable.arrow_up_float);
    }
  }

  private void expandBlock(@IdRes int layoutId, @IdRes int buttonId) {
    LinearLayout layout = findViewById(layoutId);
    layout.setVisibility(View.GONE);
    ImageButton expandButton = findViewById(buttonId);
    expandButton.setImageResource(android.R.drawable.arrow_down_float);
    expandButton.setTag(false);
    expandButton.setOnClickListener(view -> toggleLayout((ImageButton) view, layout));
  }

  @Override
  public boolean onCreateOptionsMenu(Menu menu) {
    MenuInflater inflater = getMenuInflater();
    inflater.inflate(R.menu.settings_action_bar, menu);
    try {
      Context context = getApplicationContext();
      PackageInfo info = context.getPackageManager().getPackageInfo(context.getPackageName(), 0);
      menu.findItem(R.id.lbl_version).setTitle("v" + info.versionName);
    } catch (Exception ignored) {
    }
    return true;
  }

  @Override
  public boolean onOptionsItemSelected(MenuItem item) {
    try {
      int itemID = item.getItemId();
      if (itemID == R.id.action_info) {
        Intent intent =
            new Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://github.com/thevindu-w/clip_share_client#settings"));
        startActivity(intent);
      }
    } catch (Exception ignored) {
    }
    return true;
  }

  @Override
  protected void onCreate(Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);
    setContentView(R.layout.settings_activity);
    try {
      this.settings = Settings.getInstance();
    } catch (InterruptedException e) {
      throw new RuntimeException(e);
    }
    this.intent = getIntent();
    this.idTLS = new AtomicInteger(10000);
    this.idAutoSend = new AtomicInteger(20000);
    this.idSavedServer = new AtomicInteger(30000);
    this.trustList = findViewById(R.id.trustedList);
    this.autoSendTrustList = findViewById(R.id.autoSendTrustedList);
    this.savedServersList = findViewById(R.id.savedServersList);
    this.secureSwitch = findViewById(R.id.secureSwitch);
    this.editPass = findViewById(R.id.editCertPass);
    this.caCnTxt = findViewById(R.id.txtCACertName);
    this.cnTxt = findViewById(R.id.txtCertName);
    this.editPort = findViewById(R.id.editPort);
    this.editPortSecure = findViewById(R.id.editPortSecure);
    this.editPortUDP = findViewById(R.id.editPortUDP);
    this.autoSendTextSwitch = findViewById(R.id.autoSendTextSwitch);
    this.autoSendFileSwitch = findViewById(R.id.autoSendFileSwitch);
    this.vibrateSwitch = findViewById(R.id.vibrateSwitch);
    this.scanIPv6Switch = findViewById(R.id.scanIPv6Switch);
    this.scanTCPSwitch = findViewById(R.id.scanTCPSwitch);
    this.autoScanSwitch = findViewById(R.id.autoScanSwitch);
    this.scanNamesSwitch = findViewById(R.id.scanNamesSwitch);
    this.autoCloseSwitch = findViewById(R.id.autoCloseSwitch);
    this.editAutoCloseDelay = findViewById(R.id.editAutoCloseDelay);
    this.layoutAutoCloseDelay = findViewById(R.id.layoutAutoCloseDelay);
    this.saveAddressesSwitch = findViewById(R.id.saveAddressesSwitch);
    this.udpServerSwitch = findViewById(R.id.udpServerSwitch);
    this.serverGetSwitch = findViewById(R.id.serverGetSwitch);
    this.editServerPort = findViewById(R.id.editServerPort);
    this.editServerPortSecure = findViewById(R.id.editServerPortSecure);
    this.editServerPortUDP = findViewById(R.id.editServerPortUDP);
    this.editServerName = findViewById(R.id.editServerName);
    this.dropdownNightMode = findViewById(R.id.nightModeSpinner);

    expandBlock(R.id.autoSendLayout, R.id.expandAutoSendBtn);
    expandBlock(R.id.savedAddressLayout, R.id.expandSavedAddressBtn);
    expandBlock(R.id.secureModeLayout, R.id.expandSecureModeBtn);
    expandBlock(R.id.otherSettingsLayout, R.id.expandOtherSettingsBtn);
    expandBlock(R.id.serverModeLayout, R.id.expandServerModeBtn);

    this.secureSwitch.setOnClickListener(
        view -> {
          if (!SettingsActivity.this.secureSwitch.isChecked()) {
            settings.setSecure(false);
            return;
          }
          if (settings.getCACertCN() == null) {
            Toast.makeText(SettingsActivity.this, R.string.no_ca_cert, Toast.LENGTH_SHORT).show();
            SettingsActivity.this.secureSwitch.setChecked(false);
            settings.setSecure(false);
            return;
          }
          if (settings.getCertCN() == null) {
            Toast.makeText(SettingsActivity.this, R.string.no_client_key, Toast.LENGTH_SHORT)
                .show();
            SettingsActivity.this.secureSwitch.setChecked(false);
            settings.setSecure(false);
            return;
          }
          if (settings.getTrustedList().isEmpty()) {
            Toast.makeText(SettingsActivity.this, R.string.no_trusted_servers, Toast.LENGTH_SHORT)
                .show();
            SettingsActivity.this.secureSwitch.setChecked(false);
            settings.setSecure(false);
            return;
          }
          settings.setSecure(secureSwitch.isChecked());
        });
    this.secureSwitch.setChecked(settings.getSecure());

    View.OnFocusChangeListener portChangeListener =
        (view, focus) -> {
          try {
            if (focus) return;
            EditText editor = (EditText) view;
            String portStr = editor.getText().toString();
            int port = Integer.parseInt(portStr);
            if (port <= 0 || 65536 <= port) {
              if (editPort.equals(view)) port = settings.getPort();
              else if (editPortSecure.equals(view)) port = settings.getPortSecure();
              else if (editPortUDP.equals(view)) port = settings.getPortUDP();
              else if (editServerPort.equals(view)) port = settings.getServerPort();
              else if (editServerPortSecure.equals(view)) port = settings.getServerPortSecure();
              else if (editServerPortUDP.equals(view)) port = settings.getServerPortUDP();
              else port = 0;
              if (port > 0) editor.setText(String.valueOf(port));
              Toast.makeText(SettingsActivity.this, R.string.invalid_port, Toast.LENGTH_SHORT)
                  .show();
              return;
            }
            if (editPort.equals(view)) settings.setPort(port);
            else if (editPortSecure.equals(view)) settings.setPortSecure(port);
            else if (editPortUDP.equals(view)) settings.setPortUDP(port);
            else if (editServerPort.equals(view)) settings.setServerPort(port);
            else if (editServerPortSecure.equals(view)) settings.setServerPortSecure(port);
            else if (editServerPortUDP.equals(view)) settings.setServerPortUDP(port);
          } catch (Exception ignored) {
            Toast.makeText(SettingsActivity.this, R.string.error_occurred, Toast.LENGTH_SHORT)
                .show();
          }
        };
    editPort.setOnFocusChangeListener(portChangeListener);
    editPortSecure.setOnFocusChangeListener(portChangeListener);
    editPortUDP.setOnFocusChangeListener(portChangeListener);

    editPort.setText(String.valueOf(settings.getPort()));
    editPortSecure.setText(String.valueOf(settings.getPortSecure()));
    editPortUDP.setText(String.valueOf(settings.getPortUDP()));
    this.caCnTxt.setMovementMethod(new ScrollingMovementMethod());
    this.caCnTxt.setHorizontallyScrolling(true);
    String caCertCN = settings.getCACertCN();
    if (caCertCN != null) this.caCnTxt.setText(caCertCN);

    this.cnTxt.setMovementMethod(new ScrollingMovementMethod());
    this.cnTxt.setHorizontallyScrolling(true);
    String certCN = settings.getCertCN();
    if (certCN != null) this.cnTxt.setText(certCN);

    for (String server : settings.getTrustedList()) {
      addRowToTrustList(false, server);
    }

    for (String server : settings.getAutoSendTrustedList()) {
      addRowToAutoSendTrustList(false, server);
    }

    for (Host server : settings.getSavedServersList()) {
      addRowToSavedServersList(false, server);
    }

    autoSendTextSwitch.setOnClickListener(
        view -> settings.setAutoSendText(autoSendTextSwitch.isChecked()));
    autoSendTextSwitch.setChecked(settings.getAutoSendText());

    autoSendFileSwitch.setOnClickListener(
        view -> settings.setAutoSendFiles(autoSendFileSwitch.isChecked()));
    autoSendFileSwitch.setChecked(settings.getAutoSendFiles());

    ImageButton addAutoSendServerBtn = findViewById(R.id.addAutoSendServerBtn);
    addAutoSendServerBtn.setOnClickListener(view -> addRowToAutoSendTrustList(true, null));

    vibrateSwitch.setOnClickListener(view -> settings.setVibrate(vibrateSwitch.isChecked()));
    vibrateSwitch.setChecked(settings.getVibrate());

    scanIPv6Switch.setOnClickListener(view -> settings.setScanIPv6(scanIPv6Switch.isChecked()));
    scanIPv6Switch.setChecked(settings.getScanIPv6());

    scanTCPSwitch.setOnClickListener(view -> settings.setScanTCP(scanTCPSwitch.isChecked()));
    scanTCPSwitch.setChecked(settings.getScanTCP());

    autoScanSwitch.setOnClickListener(view -> settings.setAutoScan(autoScanSwitch.isChecked()));
    autoScanSwitch.setChecked(settings.getAutoScan());

    scanNamesSwitch.setOnClickListener(view -> settings.setScanNames(scanNamesSwitch.isChecked()));
    scanNamesSwitch.setChecked(settings.getScanNames());

    autoCloseSwitch.setOnClickListener(
        view -> {
          boolean autoClose = autoCloseSwitch.isChecked();
          settings.setCloseIfIdle(autoClose);
          if (autoClose) {
            layoutAutoCloseDelay.setVisibility(View.VISIBLE);
          } else {
            layoutAutoCloseDelay.setVisibility(View.GONE);
          }
        });
    autoCloseSwitch.setChecked(settings.getCloseIfIdle());

    if (!settings.getCloseIfIdle()) {
      layoutAutoCloseDelay.setVisibility(View.GONE);
    } else {
      layoutAutoCloseDelay.setVisibility(View.VISIBLE);
    }

    editAutoCloseDelay.setOnFocusChangeListener(
        (view, focus) -> {
          try {
            if (focus) return;
            String delayStr = ((EditText) view).getText().toString();
            int delay = Integer.parseInt(delayStr);
            if (delay <= 0 || 10000 <= delay) {
              ((EditText) view).setText(settings.getAutoCloseDelay());
              Toast.makeText(SettingsActivity.this, R.string.invalid_delay, Toast.LENGTH_SHORT)
                  .show();
              return;
            }
            settings.setAutoCloseDelay(delay);
          } catch (Exception ignored) {
            Toast.makeText(SettingsActivity.this, R.string.error_occurred, Toast.LENGTH_SHORT)
                .show();
          }
        });
    editAutoCloseDelay.setText(String.valueOf(settings.getAutoCloseDelay()));

    saveAddressesSwitch.setOnClickListener(
        view -> settings.setSaveServers(saveAddressesSwitch.isChecked()));
    saveAddressesSwitch.setChecked(settings.getSaveServers());

    ImageButton addSavedServerBtn = findViewById(R.id.addSavedServerBtn);
    addSavedServerBtn.setOnClickListener(view -> addRowToSavedServersList(true, new Host(null)));

    ImageButton addTrustedCNBtn = findViewById(R.id.addTrustedServerBtn);
    addTrustedCNBtn.setOnClickListener(view -> addRowToTrustList(true, null));

    Button caBrowseBtn = findViewById(R.id.btnImportCACert);
    caBrowseBtn.setOnClickListener(
        view -> {
          Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
          intent.setType("*/*");
          String[] mimeTypes = {
            "application/x-x509-ca-cert",
            "application/x-pem-file",
            "application/pkix-cert+pem",
            "application/pkix-cert"
          };
          intent.putExtra(Intent.EXTRA_MIME_TYPES, mimeTypes);
          intent.addCategory(Intent.CATEGORY_OPENABLE);
          caActivityLauncher.launch(intent);
        });

    Button clientBrowseBtn = findViewById(R.id.btnImportCert);
    clientBrowseBtn.setOnClickListener(
        view -> {
          Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
          intent.setType("application/x-pkcs12");
          intent.addCategory(Intent.CATEGORY_OPENABLE);
          clientActivityLauncher.launch(intent);
        });

    udpServerSwitch.setOnClickListener(
        view -> settings.setUDPServerEnabled(udpServerSwitch.isChecked()));
    udpServerSwitch.setChecked(settings.getUDPServerEnabled());

    serverGetSwitch.setOnClickListener(
        view -> settings.setServerGetEnabled(serverGetSwitch.isChecked()));
    serverGetSwitch.setChecked(settings.getServerGetEnabled());

    editServerPort.setOnFocusChangeListener(portChangeListener);
    editServerPortSecure.setOnFocusChangeListener(portChangeListener);
    editServerPortUDP.setOnFocusChangeListener(portChangeListener);
    editServerName.setOnFocusChangeListener(
        (view, hasFocus) -> {
          if (!hasFocus) {
            String newName = editServerName.getText().toString();
            settings.setServerName(newName);
            String name = settings.getServerName();
            if (!newName.equals(name)) {
              Toast.makeText(SettingsActivity.this, R.string.invalid_name, Toast.LENGTH_SHORT)
                  .show();
              editServerName.setText(name);
            }
          }
        });

    editServerPort.setText(String.valueOf(settings.getServerPort()));
    editServerPortSecure.setText(String.valueOf(settings.getServerPortSecure()));
    editServerPortUDP.setText(String.valueOf(settings.getServerPortUDP()));
    editServerName.setText(settings.getServerName());

    dropdownNightMode.setOnItemSelectedListener(
        new AdapterView.OnItemSelectedListener() {
          @Override
          public void onItemSelected(AdapterView<?> adapterView, View view, int ind, long l) {
            settings.setNightMode(THEMES.get(ind));
          }

          @Override
          public void onNothingSelected(AdapterView<?> ignored) {}
        });
    ArrayAdapter<CharSequence> adapter =
        ArrayAdapter.createFromResource(
            this, R.array.themes_array, android.R.layout.simple_spinner_item);
    adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
    dropdownNightMode.setAdapter(adapter);
    dropdownNightMode.setSelection(THEMES.indexOf(settings.getNightMode()));

    getOnBackPressedDispatcher()
        .addCallback(
            new OnBackPressedCallback(true) {
              @Override
              public void handleOnBackPressed() {
                try {
                  SharedPreferences sharedPref =
                      getApplicationContext()
                          .getSharedPreferences(
                              ClipShareActivity.PREFERENCES, Context.MODE_PRIVATE);
                  SharedPreferences.Editor editor = sharedPref.edit();
                  editor.putString("settings", settings.toString());
                  editor.apply();
                } catch (Exception ignored) {
                }
                if (SettingsActivity.this.intent != null) {
                  SettingsActivity.this.setResult(Activity.RESULT_OK, intent);
                }
                SettingsActivity.this.finish();
                if (AppCompatDelegate.getDefaultNightMode() != settings.getNightMode())
                  AppCompatDelegate.setDefaultNightMode(settings.getNightMode());
              }
            });

    Button exportBtn = findViewById(R.id.btnExport);
    exportBtn.setOnClickListener(
        view -> {
          try {
            Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("application/json");
            intent.putExtra(Intent.EXTRA_TITLE, "ClipShare_settings.json");
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
              Uri pickerInitialUri =
                  Uri.fromFile(
                      Environment.getExternalStoragePublicDirectory(
                          Environment.DIRECTORY_DOCUMENTS));
              intent.putExtra(DocumentsContract.EXTRA_INITIAL_URI, pickerInitialUri);
            }
            exportActivityLauncher.launch(intent);
          } catch (Exception ignored) {
          }
        });

    Button importBtn = findViewById(R.id.btnImport);
    importBtn.setOnClickListener(
        view -> {
          try {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("*/*");
            String[] mimeTypes = {"application/json", "application/octet-stream"};
            intent.putExtra(Intent.EXTRA_MIME_TYPES, mimeTypes);
            importActivityLauncher.launch(intent);
          } catch (Exception ignored) {
          }
        });

    Button resetBtn = findViewById(R.id.btnReset);
    resetBtn.setOnClickListener(
        view -> {
          try {
            LayoutInflater inflater = (LayoutInflater) getSystemService(LAYOUT_INFLATER_SERVICE);
            View popupView =
                inflater.inflate(R.layout.popup_reset, findViewById(R.id.settings_layout), false);
            final PopupWindow popupWindow =
                new PopupWindow(
                    popupView,
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    true);
            popupWindow.showAtLocation(view, Gravity.CENTER, 0, 0);

            popupView
                .findViewById(R.id.btnResetConfirm)
                .setOnClickListener(
                    v -> {
                      try {
                        loadSettingsAndUpdateUI("{}");
                        popupWindow.dismiss();
                      } catch (Exception ignored) {
                      }
                    });

            popupView.findViewById(R.id.popup_bg).setOnClickListener(v -> {});
            popupView.findViewById(R.id.btnCancel).setOnClickListener(v -> popupWindow.dismiss());
            popupView.setOnClickListener(v -> popupWindow.dismiss());
          } catch (Exception ignored) {
          }
        });

    Button startServiceBtn = findViewById(R.id.btnStartService);
    startServiceBtn.setOnClickListener(
        view -> requestService(bgServiceOverlayLauncher, BackgroundService.class, true));

    Button startServerBtn = findViewById(R.id.btnStartServer);
    startServerBtn.setOnClickListener(
        view -> {
          ServerService.stopServer();
          requestService(serverOverlayLauncher, ServerService.class, true);
        });
  }

  private void requestService(
      ActivityResultLauncher<Intent> launcher, Class<?> serviceClass, boolean requestPermissions) {
    try {
      if (requestPermissions
          && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
          && ContextCompat.checkSelfPermission(
                  getApplicationContext(), Manifest.permission.POST_NOTIFICATIONS)
              != PackageManager.PERMISSION_GRANTED) {
        this.pendingTask = () -> requestService(launcher, serviceClass, false);
        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
        return;
      }
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
          && !android.provider.Settings.canDrawOverlays(this)) {
        new AlertDialog.Builder(this)
            .setTitle(R.string.permission_needed)
            .setMessage(R.string.overlay_permission_required)
            .setPositiveButton(
                R.string.open_settings,
                (dialog, which) -> {
                  Intent intent =
                      new Intent(
                          android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                          Uri.parse("package:" + getPackageName()));
                  launcher.launch(intent);
                })
            .setNegativeButton(R.string.cancel, (dialog, which) -> dialog.dismiss())
            .create()
            .show();
      } else {
        startService(serviceClass);
      }
    } catch (Exception ignored) {
    }
  }

  private void startService(Class<?> serviceClass) {
    try {
      Intent intent = new Intent(this, serviceClass);
      ContextCompat.startForegroundService(getApplicationContext(), intent);
    } catch (Exception ignored) {
    }
  }

  @Override
  public boolean dispatchTouchEvent(MotionEvent event) {
    if (event.getAction() == MotionEvent.ACTION_DOWN) {
      View v = getCurrentFocus();
      if (v instanceof EditText) {
        Rect outRect = new Rect();
        v.getGlobalVisibleRect(outRect);
        if (!outRect.contains((int) event.getRawX(), (int) event.getRawY())) {
          v.clearFocus();
          InputMethodManager imm =
              (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
          imm.hideSoftInputFromWindow(v.getWindowToken(), 0);
        }
      }
    }
    return super.dispatchTouchEvent(event);
  }
}
