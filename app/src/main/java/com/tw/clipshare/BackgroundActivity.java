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

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.view.WindowManager;
import com.tw.clipshare.platformUtils.AndroidUtils;
import com.tw.clipshare.protocol.Proto;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class BackgroundActivity extends Activity {
  private static boolean isServer = false;
  private boolean fromIntent;

  public static synchronized void setIsServer(boolean isServer) {
    BackgroundActivity.isServer = isServer;
  }

  @Override
  protected void onCreate(Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);
    try {
      Intent intent = getIntent();
      if (intent != null) handleIntent(intent);
      setContentView(R.layout.activity_invisible);
      WindowManager.LayoutParams params = getWindow().getAttributes();
      params.width = 1;
      params.height = 1;
      params.dimAmount = 0;
      params.flags =
          WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
              | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL;
      if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q)
        params.flags |= WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
      getWindow().setAttributes(params);
      if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) execute();
    } catch (Exception ignored) {
    }
  }

  @Override
  public void onNewIntent(Intent intent) {
    super.onNewIntent(intent);
    handleIntent(intent);
  }

  private void handleIntent(Intent intent) {
    this.fromIntent = true;
    ExecutorService executor = Executors.newSingleThreadExecutor();
    executor.submit(
        () -> {
          Context context = getApplicationContext();
          AndroidUtils utils = new AndroidUtils(context, BackgroundActivity.this);
          try {
            SharedPreferences sharedPref =
                context.getSharedPreferences(ClipShareActivity.PREFERENCES, Context.MODE_PRIVATE);
            Settings.loadInstance(sharedPref.getString("settings", null));
            String type = intent.getType();
            if (type != null) {
              if (type.startsWith("text/")) {
                String text = intent.getStringExtra(Intent.EXTRA_TEXT);
                if (text == null) return;
                Settings st = Settings.getInstance();
                List<Host> servers = st.getSavedServersList();
                if (servers == null || servers.isEmpty()) {
                  utils.showToast("No servers");
                  return;
                }
                String address = servers.get(0).address;
                if (!st.getAutoSendText(address)) {
                  utils.showToast("Auto-send not enabled for the server");
                  return;
                }
                Proto proto = Utils.getProtoWrapper(address, utils);
                if (proto == null) {
                  utils.showToast("Couldn't connect");
                  return;
                }
                boolean status = proto.sendText(text);
                proto.close();
                if (status) utils.showToast("Sent text");
                else utils.showToast("Sending failed");
              }
            }
          } catch (Exception ignored) {
            utils.showToast("Sending failed");
          } finally {
            finish();
          }
        });
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA) executor.close();
  }

  @Override
  public void onWindowFocusChanged(boolean hasFocus) {
    super.onWindowFocusChanged(hasFocus);
    if (!hasFocus || Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return;
    execute();
  }

  private void execute() {
    if (fromIntent) return;
    AndroidUtils utils = new AndroidUtils(getApplicationContext(), this);
    if (isServer) ServerService.doUIOperation(utils);
    else BackgroundService.doUIOperation(utils);
    this.finish();
  }
}
