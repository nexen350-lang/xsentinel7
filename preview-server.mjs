import http from 'node:http';

const PORT = Number(process.env.PORT) || 3000;
const HOST = '0.0.0.0';

const HTML = `<!doctype html>
<html lang="en">
<head>
  <meta charset="utf-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1" />
  <title>Sentinel — Native Android App</title>
  <style>
    * { box-sizing: border-box; margin: 0; padding: 0; }
    body {
      min-height: 100vh;
      background: #000000;
      color: #ffffff;
      font-family: -apple-system, BlinkMacSystemFont, "SF Pro Text", "Segoe UI", Roboto, sans-serif;
      display: flex;
      align-items: center;
      justify-content: center;
      padding: 24px;
    }
    .card {
      max-width: 420px;
      width: 100%;
      padding: 28px 24px;
      border-radius: 26px;
      background: linear-gradient(180deg, rgba(42,42,46,0.74), rgba(21,21,23,0.88));
      border: 1px solid rgba(255,255,255,0.16);
      text-align: center;
    }
    .badge {
      display: inline-flex;
      align-items: center;
      gap: 9px;
      height: 50px;
      padding: 0 18px 0 9px;
      border-radius: 999px;
      background: linear-gradient(180deg, rgba(41,46,56,0.78), rgba(12,14,19,0.9));
      border: 1px solid rgba(255,255,255,0.28);
      box-shadow: -6px -4px 18px rgba(30,136,255,0.24), 6px 4px 18px rgba(250,36,60,0.22);
      margin-bottom: 18px;
      font-size: 15px;
      font-weight: 500;
    }
    .orb {
      width: 32px;
      height: 32px;
      border-radius: 50%;
      background: linear-gradient(135deg, rgba(30,136,255,0.32), rgba(18,21,28,0.8), rgba(250,36,60,0.32));
      border: 1px solid rgba(255,255,255,0.38);
      display: grid;
      place-items: center;
    }
    .star {
      width: 16px;
      height: 16px;
      filter: drop-shadow(-1.5px -1px 4px #1E88FF) drop-shadow(1.5px 1px 4px #FA243C);
    }
    h1 { font-size: 22px; font-weight: 600; margin-bottom: 10px; }
    p { font-size: 14px; line-height: 1.55; color: #8E8E93; }
    code { color: #5BB8FF; font-family: ui-monospace, SFMono-Regular, Menlo, monospace; font-size: 12.5px; }
  </style>
</head>
<body>
  <main class="card">
    <div class="badge" aria-label="Sentinel AI button preview">
      <span class="orb">
        <svg class="star" viewBox="0 0 24 24" aria-hidden="true">
          <defs>
            <linearGradient id="g" x1="0" y1="0" x2="1" y2="1">
              <stop offset="0%" stop-color="#5BB8FF" />
              <stop offset="50%" stop-color="#F6EEFF" />
              <stop offset="100%" stop-color="#FA243C" />
            </linearGradient>
          </defs>
          <path fill="url(#g)" d="M12 2c.6 5.2 4.8 9.4 10 10-5.2.6-9.4 4.8-10 10-.6-5.2-4.8-9.4-10-10 5.2-.6 9.4-4.8 10-10z"/>
        </svg>
      </span>
      <span>Ask AI</span>
    </div>
    <h1>Sentinel</h1>
    <p>
      Native Android app (Kotlin · Jetpack Compose · Gradle).<br />
      Signed debug &amp; release APKs are built automatically via <code>GitHub Actions CI</code>.
    </p>
  </main>
</body>
</html>`;

const server = http.createServer((req, res) => {
  if (req.url === '/healthz') {
    res.writeHead(200, { 'Content-Type': 'application/json' });
    res.end(JSON.stringify({ ok: true, project: 'Sentinel (Android)' }));
    return;
  }
  res.writeHead(200, { 'Content-Type': 'text/html; charset=utf-8' });
  res.end(HTML);
});

server.listen(PORT, HOST, () => {
  console.log(`Sentinel preview status page listening on http://${HOST}:${PORT}`);
});
