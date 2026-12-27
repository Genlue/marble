import http from 'node:http';
import fs from 'node:fs';
import path from 'node:path';

const logDir = 'build';
fs.mkdirSync(logDir, { recursive: true });

const server = http.createServer((req, res) => {
  const chunks = [];
  req.on('data', (c) => chunks.push(c));
  req.on('end', () => {
    const bodyText = Buffer.concat(chunks).toString('utf8');
    let parsed = null;
    try { parsed = bodyText ? JSON.parse(bodyText) : null; } catch {}
    const record = {
      time: new Date().toISOString(),
      method: req.method,
      url: req.url,
      hasAuth: Boolean(req.headers.authorization),
      reasoning_effort: parsed?.reasoning_effort,
      model: parsed?.model,
      bodyLength: bodyText.length,
    };
    if (req.url.endsWith('/models') && req.method === 'GET') {
      fs.appendFileSync(path.join(logDir, 'mock_api.log'), JSON.stringify(record) + '\n');
      return json(res, 200, { object: 'list', data: [{ id: 'mock-vision-one' }, { id: 'mock-vision-two' }, { id: 'mock-text-only' }] });
    }
    if (req.url.endsWith('/user/balance') && req.method === 'GET') {
      fs.appendFileSync(path.join(logDir, 'mock_api.log'), JSON.stringify(record) + '\n');
      return json(res, 200, {
        is_available: true,
        balance_infos: [{ currency: 'CNY', total_balance: '88.80', granted_balance: '8.80', topped_up_balance: '80.00' }],
      });
    }
    if (req.url.endsWith('/chat/completions') && req.method === 'POST') {
      const messages = Array.isArray(parsed?.messages) ? parsed.messages : [];
      const user = messages.find((m) => m.role === 'user');
      const content = user?.content;
      const imageParts = Array.isArray(content) ? content.filter((p) => p.type === 'image_url').length : 0;
      const textPart = Array.isArray(content)
        ? content.filter((p) => p.type === 'text').map((p) => p.text).join(' ')
        : String(content ?? '');
      record.imageParts = imageParts;
      record.textLength = textPart.length;
      fs.appendFileSync(path.join(logDir, 'mock_api.log'), JSON.stringify(record) + '\n');
      fs.writeFileSync(path.join(logDir, 'mock_last_request.json'), JSON.stringify(parsed, null, 2));
      if ((req.headers.authorization || '') === 'Bearer bad-key') {
        return json(res, 401, { error: { message: 'Authentication Fails, Your api key is invalid', type: 'authentication_error' } });
      }
      const title = imageParts > 0 ? '午后窗边的猫' : '只写下来的几句话';
      return json(res, 200, {
        id: 'mock-' + Date.now(),
        object: 'chat.completion',
        created: Math.floor(Date.now() / 1000),
        model: parsed?.model || 'mock',
        choices: [{ index: 0, message: { role: 'assistant', content: '标题：“' + title + '”。' }, finish_reason: 'stop' }],
        usage: { prompt_tokens: 100, completion_tokens: 10, total_tokens: 110 },
      });
    }
    fs.appendFileSync(path.join(logDir, 'mock_api.log'), JSON.stringify({ ...record, notFound: true }) + '\n');
    json(res, 404, { error: { message: 'not found: ' + req.method + ' ' + req.url } });
  });
});
function json(res, status, obj) {
  res.writeHead(status, { 'Content-Type': 'application/json; charset=utf-8' });
  res.end(JSON.stringify(obj));
}
server.listen(8765, '0.0.0.0', () => console.log('mock title api listening on 8765'));
