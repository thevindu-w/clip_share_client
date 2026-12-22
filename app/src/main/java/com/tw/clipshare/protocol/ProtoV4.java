/*
 * MIT License
 *
 * Copyright (c) 2026 H. Thevindu J. Wijesekera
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

package com.tw.clipshare.protocol;

import com.tw.clipshare.netConnection.SocketConnection;
import com.tw.clipshare.platformUtils.AndroidUtils;
import com.tw.clipshare.platformUtils.StatusNotifier;
import java.util.Map;

public class ProtoV4 extends Proto {

  ProtoV4(SocketConnection socketConnection, AndroidUtils utils, StatusNotifier notifier) {
    super(4, socketConnection, utils, notifier);
  }

  @Override
  public boolean getText() {
    return this.protoMethods.v4_getText();
  }

  @Override
  public boolean sendText(String text) {
    return this.protoMethods.v4_sendText(text);
  }

  @Override
  public boolean getFile() {
    return this.protoMethods.v4_getFiles();
  }

  @Override
  public boolean sendFile() {
    return this.protoMethods.v4_sendFiles();
  }

  @Override
  public boolean getImage() {
    return this.protoMethods.v4_getImage();
  }

  @Override
  public boolean getCopiedImage() {
    return this.protoMethods.v4_getCopiedImage();
  }

  @Override
  public boolean getScreenshot(int display) {
    return this.protoMethods.v4_getScreenshot(display);
  }

  public boolean getAny() {
    return this.protoMethods.v4_getAny();
  }

  @Override
  public String checkInfo() {
    return this.protoMethods.v1_checkInfo();
  }

  public Map<String, String> getAllInfo() {
    return this.protoMethods.v4_getAllInfo();
  }
}
