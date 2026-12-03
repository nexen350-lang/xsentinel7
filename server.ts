import express from 'express';
import multer from 'multer';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { createServer as createViteServer } from 'vite';

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);

const VT_BASE = 'https://www.virustotal.com/api/v3';
const PORT = Number(process.env.PORT) || 3000;
const isProd = process.env.NODE_ENV === 'production';

const upload = multer({
  storage: multer.memoryStorage(),
  limits: {
    fileSize: 650 * 1024 * 1024, // VirusTotal max upload size (650 MB)
  },
});

function getApiKey(req: express.Request): string | null {
  const raw = req.header('x-apikey');
  const trimmed = typeof raw === 'string' ? raw.trim() : '';
  return trimmed.length > 0 ? trimmed : null;
}

async function forwardVtJson(
  res: express.Response,
  upstream: globalThis.Response
): Promise<void> {
  const retryAfter = upstream.headers.get('retry-after');
  if (retryAfter) {
    res.setHeader('Retry-After', retryAfter);
  }
  const text = await upstream.text();
  res.status(upstream.status);
  const contentType = upstream.headers.get('content-type');
  if (contentType) {
    res.setHeader('Content-Type', contentType);
  } else {
    res.setHeader('Content-Type', 'application/json');
  }
  res.send(text);
}

async function startServer() {
  const app = express();
  app.use(express.json({ limit: '2mb' }));
  app.use(express.urlencoded({ extended: true }));

  app.get('/api/health', (_req, res) => {
    res.json({ ok: true, service: 'veto-proxy' });
  });

  // Lookup file report by hash (SHA-256 / SHA-1 / MD5)
  app.get('/api/vt/files/:hash', async (req, res) => {
    const apiKey = getApiKey(req);
    if (!apiKey) {
      res.status(401).json({ error: { message: 'Missing x-apikey header' } });
      return;
    }
    const hash = encodeURIComponent(req.params.hash);
    try {
      const upstream = await fetch(`${VT_BASE}/files/${hash}`, {
        headers: { 'x-apikey': apiKey, Accept: 'application/json' },
      });
      await forwardVtJson(res, upstream);
    } catch (err) {
      res.status(502).json({
        error: {
          message: err instanceof Error ? err.message : 'Failed to reach VirusTotal',
        },
      });
    }
  });

  // Lookup URL report by base64url ID
  app.get('/api/vt/urls/:id', async (req, res) => {
    const apiKey = getApiKey(req);
    if (!apiKey) {
      res.status(401).json({ error: { message: 'Missing x-apikey header' } });
      return;
    }
    const id = encodeURIComponent(req.params.id);
    try {
      const upstream = await fetch(`${VT_BASE}/urls/${id}`, {
        headers: { 'x-apikey': apiKey, Accept: 'application/json' },
      });
      await forwardVtJson(res, upstream);
    } catch (err) {
      res.status(502).json({
        error: {
          message: err instanceof Error ? err.message : 'Failed to reach VirusTotal',
        },
      });
    }
  });

  // Submit URL for analysis
  app.post('/api/vt/urls', async (req, res) => {
    const apiKey = getApiKey(req);
    if (!apiKey) {
      res.status(401).json({ error: { message: 'Missing x-apikey header' } });
      return;
    }
    const targetUrl = typeof req.body?.url === 'string' ? req.body.url.trim() : '';
    if (!targetUrl) {
      res.status(400).json({ error: { message: 'URL is required' } });
      return;
    }
    try {
      const body = new URLSearchParams();
      body.set('url', targetUrl);
      const upstream = await fetch(`${VT_BASE}/urls`, {
        method: 'POST',
        headers: {
          'x-apikey': apiKey,
          Accept: 'application/json',
          'Content-Type': 'application/x-www-form-urlencoded',
        },
        body: body.toString(),
      });
      await forwardVtJson(res, upstream);
    } catch (err) {
      res.status(502).json({
        error: {
          message: err instanceof Error ? err.message : 'Failed to submit URL to VirusTotal',
        },
      });
    }
  });

  // Poll analysis status
  app.get('/api/vt/analyses/:id', async (req, res) => {
    const apiKey = getApiKey(req);
    if (!apiKey) {
      res.status(401).json({ error: { message: 'Missing x-apikey header' } });
      return;
    }
    const id = encodeURIComponent(req.params.id);
    try {
      const upstream = await fetch(`${VT_BASE}/analyses/${id}`, {
        headers: { 'x-apikey': apiKey, Accept: 'application/json' },
      });
      await forwardVtJson(res, upstream);
    } catch (err) {
      res.status(502).json({
        error: {
          message: err instanceof Error ? err.message : 'Failed to check analysis status',
        },
      });
    }
  });

  // Upload file (handles standard <= 32MB and large-file > 32MB upload_url flow)
  app.post('/api/vt/files/upload', upload.single('file'), async (req, res) => {
    const apiKey = getApiKey(req);
    if (!apiKey) {
      res.status(401).json({ error: { message: 'Missing x-apikey header' } });
      return;
    }
    if (!req.file) {
      res.status(400).json({ error: { message: 'No file provided' } });
      return;
    }

    try {
      const largeThreshold = 32 * 1024 * 1024;
      let targetEndpoint = `${VT_BASE}/files`;

      if (req.file.size > largeThreshold) {
        const uploadUrlResp = await fetch(`${VT_BASE}/files/upload_url`, {
          headers: { 'x-apikey': apiKey, Accept: 'application/json' },
        });
        if (!uploadUrlResp.ok) {
          await forwardVtJson(res, uploadUrlResp);
          return;
        }
        const uploadUrlJson = (await uploadUrlResp.json()) as { data?: string };
        if (!uploadUrlJson.data) {
          res.status(502).json({ error: { message: 'Missing large-file upload URL from VirusTotal' } });
          return;
        }
        targetEndpoint = uploadUrlJson.data;
      }

      const form = new FormData();
      const uint8 = new Uint8Array(req.file.buffer);
      const blob = new Blob([uint8], {
        type: req.file.mimetype || 'application/octet-stream',
      });
      form.append('file', blob, req.file.originalname || 'file.bin');

      const upstream = await fetch(targetEndpoint, {
        method: 'POST',
        headers: {
          'x-apikey': apiKey,
          Accept: 'application/json',
        },
        body: form,
      });

      await forwardVtJson(res, upstream);
    } catch (err) {
      res.status(502).json({
        error: {
          message: err instanceof Error ? err.message : 'File upload failed',
        },
      });
    }
  });

  if (isProd) {
    const distDir = path.join(__dirname, 'dist');
    app.use(express.static(distDir));
    app.get('*', (_req, res) => {
      res.sendFile(path.join(distDir, 'index.html'));
    });
  } else {
    const vite = await createViteServer({
      server: {
        middlewareMode: true,
        hmr: false,
      },
      appType: 'spa',
    });
    app.use(vite.middlewares);
  }

  app.listen(PORT, '0.0.0.0', () => {
    console.log(`Veto server running on http://0.0.0.0:${PORT}`);
  });
}

startServer().catch((err) => {
  console.error('Failed to start server:', err);
  process.exit(1);
});
