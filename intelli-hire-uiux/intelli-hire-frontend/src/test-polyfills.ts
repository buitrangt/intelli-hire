// sockjs-client (interview WebSocket) expects Node's `global`; the app sets it in index.html and main.ts, tests need it too.
(window as unknown as { global: Window }).global = window;
