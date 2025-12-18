# Testsigma Legacy Web Extension - Local Setup Guide

This document explains how to set up the Testsigma Legacy Web Extension for local self-hosted development.

## Prerequisites

1. Google Chrome browser
2. Self-hosted Testsigma server running on localhost

## Installation Steps

### 1. Load the Extension as Unpacked

1. Open Chrome and navigate to `chrome://extensions/`
2. Enable **Developer mode** (toggle in top-right corner)
3. Click **Load unpacked**
4. Select the `testsigma-legacy-web-extension` folder
5. Note the Extension ID that appears (e.g., `abcdefghijklmnop...`)

### 2. Verify Extension is Loaded

After loading, you should see:

- Extension name: "Testsigma Recorder (Local)"
- Version: 8.8.1
- Status: Enabled (toggle should be on)

### 3. Grant Permissions

1. Click on the extension in the extensions toolbar
2. Make sure it has permission to access all sites

### 4. Test the Extension

1. Open your Testsigma application (e.g., `http://localhost:4200`)
2. Open Chrome DevTools (F12)
3. Go to the Console tab
4. You should see logs like:
   - `initializing ChromeRecorderService`
   - `[ChromeRecorder] Local development mode - extension install check bypassed`
5. Type this in the console to test extension communication:
   ```javascript
   window.postMessage(
     { from: "testsigma_web", type: "ts_14", content: "Get installed status" },
     "*"
   );
   ```
6. If the extension is working, you should see a response message with type `ts_15`

## Troubleshooting

### Error: "Cannot read properties of undefined (reading 'local')"

This error occurs when Chrome storage API isn't available. This can happen if:

- The extension was reloaded while the page was open
- **Solution**: Refresh the page after reloading the extension

### Error: "Extension context invalidated"

This means the extension was reloaded/updated while the page was running.

- **Solution**: Refresh all tabs where you want to use the extension

### Recorder Widget Doesn't Appear

1. Check if content script is loaded:

   - Open DevTools → Sources → Content scripts
   - Look for files from the Testsigma extension

2. **Enable Iframe Recorder Mode** (RECOMMENDED FIX):

   - The default Picture-in-Picture mode often fails silently
   - Open: `chrome-extension://[YOUR_EXTENSION_ID]/enable-iframe-mode.html`
   - Click "Enable Iframe Mode"
   - Reload both the Testsigma UI and target pages

3. Check for CSP errors:

   - Open DevTools → Console
   - Look for "Content Security Policy" errors

4. Check extension errors:
   - Go to `chrome://extensions/`
   - Click "Errors" under the extension if visible

### "Install Testsigma Extension" Dialog Still Appears

The UI should bypass the install check for localhost. If it still appears:

1. Make sure you're running on `localhost` or `127.0.0.1`
2. Refresh the page after loading the extension
3. Check console for `[ChromeRecorder] Extension installed detected` message

## How Recording Works

1. Click the Record button in the test case editor
2. The UI sends a `ts_1` message with recording configuration
3. The extension content script receives this and:
   - Stores the server URL and auth token
   - Sets `isSameWindow: "SAME_WINDOW"` when source is "OS" (prevents window closing on stop)
   - Opens the recorder widget (iframe mode)
   - Starts capturing events
4. When you interact with the target page, events are captured
5. The extension sends events to the backend API at `{serverUrl}/os_recorder/...`
6. Clicking Stop sends a `ts_16` message to close the recorder

## Stopping Behavior (Fixed)

When you stop the recorder:

| Configuration               | Behavior                                             |
| --------------------------- | ---------------------------------------------------- |
| Source: "OS" or Iframe Mode | Widget iframe is removed, **browser tabs stay open** |
| isSameWindow: "SAME_WINDOW" | Same as above - only detaches, no windows closed     |
| Standard Cloud Mode         | All recorder windows may be closed                   |

**Important**: The fix ensures that when running in self-hosted (OS) mode, stopping the recorder will NOT close your browser tabs.

## Debug Messages

The extension now sends debug messages via `window.postMessage`. To see them:

1. Open DevTools Console (F12)
2. Look for messages with type `ts_debug` and from `testsigma_extension`
3. Key messages to watch for:
   - `isSameWindow setting: {original: "", effective: "SAME_WINDOW", ...}` - Confirms the fix is working
   - `inject() called - isIframeMode: true` - Widget is using iframe mode
   - `LAUNCH message sent` - Recorder launch command processed

## API Endpoints Used

For self-hosted (OS) mode, the extension uses these endpoints:

- Base path: `/os_recorder`
- Test steps: `POST /os_recorder/test_steps`
- Screenshots: `POST /os_recorder/screenshots`
- Elements: `POST /os_recorder/ui_identifiers`

## Extension Architecture

```
manifest.json           - Extension configuration
service-worker-loader.js - Background script loader
assets/
  index.ts-DOs9ye3u.js  - Main background script (service worker)
  index.ts-RXXigeQY.js  - Main content script (runs on pages)
  recorder-BFqrfJHE.js  - Core recorder functionality
  widget-DiOsE0dP.js    - Recorder widget UI
src/pages/
  Widget/               - Recorder widget page
  Popup/                - Extension popup
  Options/              - Extension settings
```

## Modifying the Extension

The extension code is minified/bundled. To modify behavior:

1. **For quick fixes**: Modify the relevant `.js` files directly
2. **For major changes**: You need access to the original source code

## Support

If issues persist:

1. Check Chrome extension errors at `chrome://extensions/`
2. Look at background script logs (click "service worker" link in extensions page)
3. Check content script logs in the page's DevTools console
