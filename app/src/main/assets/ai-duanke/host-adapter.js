/* 宿主适配层 —— 唯一平台分叉点（SPEC §6.3）
 * android: window.JKJBridge.getPayload() 同步取 payload，回传走桥的 6 个方法；
 * js     : 由宿主 iframe 调 JKJAI.open(payload) 注入，回传走 parent.postMessage。
 * 除本文件外，app.js 的云调用/审核/重试/渲染代码不得出现平台分支。 */
(function (global) {
  'use strict';

  var bridge = (typeof global.JKJBridge !== 'undefined' && global.JKJBridge &&
    typeof global.JKJBridge.getPayload === 'function') ? global.JKJBridge : null;
  var kind = bridge ? 'android' : 'js';

  var state = 'idle';                 // idle|login|loading|streaming|done|error
  var listeners = {};                 // event -> [fn]
  var pendingPayload = null;
  var payloadHandler = null;
  var closed = false;

  function safe(fn) { try { fn(); } catch (e) {} }

  function dispatch(event, payload) {
    var arr = (listeners[event] || []).slice();
    for (var i = 0; i < arr.length; i++) {
      safe(function () { arr[i](payload); });
    }
  }

  // 统一出口：两端事件形状一致 { source:'jkj-ai', type, payload }
  function emit(type, payload) {
    if (closed && type !== 'close') return;
    if (kind === 'android') {
      // 六个桥方法：getPayload/onState/onResult/onToast/copyToClipboard/onClose
      safe(function () {
        if (type === 'result') bridge.onResult(JSON.stringify(payload));
        else if (type === 'close') bridge.onClose();
        else if (type === 'toast') bridge.onToast(payload.level, payload.message);
        else bridge.onState(type === 'state' ? payload : type); // error 也报状态
      });
    } else if (global.parent && global.parent.postMessage) {
      safe(function () {
        global.parent.postMessage({ source: 'jkj-ai', type: type, payload: payload }, '*');
      });
    }
    dispatch(type, payload);
  }

  function setState(next) {
    state = next;
    emit('state', next);
  }

  function deliver(payload, autoStart) {
    pendingPayload = payload;
    if (payloadHandler) safe(function () { payloadHandler(payload, autoStart); });
  }

  // 复制兜底：js 走 execCommand；android 走原生桥（file:// 下 clipboard API 不可靠）
  function clipboardFallback(text) {
    if (kind === 'android') {
      try { return !!bridge.copyToClipboard(text); } catch (e) { return false; }
    }
    try {
      var ta = document.createElement('textarea');
      ta.value = text;
      ta.setAttribute('readonly', '');
      ta.style.position = 'fixed';
      ta.style.top = '0';
      ta.style.left = '-9999px';
      ta.style.opacity = '0';
      document.body.appendChild(ta);
      ta.focus(); ta.select();
      try { ta.setSelectionRange(0, text.length); } catch (e) {}
      var ok = document.execCommand('copy');
      document.body.removeChild(ta);
      return !!ok;
    } catch (e) { return false; }
  }

  var api = {
    kind: kind,

    // 宿主注入 payload（js 端唯一入口；android 端由适配器自取）
    open: function (payload, opts) {
      var autoStart = !(opts && opts.autoStart === false);
      deliver(payload, autoStart);
    },

    // 关闭：通知宿主拆面板；宿主随后负责销毁 iframe / WebView
    close: function () {
      closed = true;
      emit('close', null);
    },

    on: function (event, handler) {
      (listeners[event] = listeners[event] || []).push(handler);
      return function () {
        var arr = listeners[event] || [];
        var i = arr.indexOf(handler);
        if (i >= 0) arr.splice(i, 1);
      };
    },

    getState: function () { return state; },
    getPayload: function () { return pendingPayload; },
    setState: setState,
    emit: emit,

    // app.js 在初始化完成后注册；android 端此时补投已取到的 payload
    onPayload: function (handler) {
      payloadHandler = handler;
      if (kind === 'android' && pendingPayload !== null && !closed) {
        safe(function () { handler(pendingPayload, true); });
      }
    },

    clipboardFallback: clipboardFallback
  };

  if (bridge) {
    // payload 只在初始化时同步拉取一次，登录流程不得清空
    try { pendingPayload = JSON.parse(bridge.getPayload()); }
    catch (e) { pendingPayload = null; }
  }

  global.JKJAI = api;
})(window);
