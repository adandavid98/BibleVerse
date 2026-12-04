export default async function handler(req, res) {
  // Configuración de CORS
  res.setHeader('Access-Control-Allow-Credentials', 'true');
  res.setHeader('Access-Control-Allow-Origin', '*');
  res.setHeader('Access-Control-Allow-Methods', 'GET,OPTIONS,POST');
  res.setHeader(
    'Access-Control-Allow-Headers',
    'X-CSRF-Token, X-Requested-With, Accept, Accept-Version, Content-Length, Content-MD5, Content-Type, Date, X-Api-Version'
  );

  if (req.method === 'OPTIONS') {
    return res.status(200).end();
  }

  if (req.method !== 'POST') {
    return res.status(405).json({ error: 'Method not allowed' });
  }

  const apiKey = process.env.GEMINI_API_KEY;
  if (!apiKey) {
    return res.status(400).json({
      error: 'GEMINI_API_KEY no configurada en las Variables de Entorno de Vercel.',
      code: 'API_KEY_MISSING'
    });
  }

  const { contents, systemInstruction, generationConfig, stream } = req.body || {};
  if (!contents) {
    return res.status(400).json({ error: 'Cuerpo de petición incompleto (requiere contents).' });
  }

  const models = [
    'gemini-3.1-flash-lite-preview',
    'gemini-3-flash-preview',
    'gemini-4-hydrogen',
    'gemini-3.1-flash-lite',
    'gemini-3.5-flash',
    'gemini-3.8-flash',
    'gemini-flash-latest',
    'gemini-3.5-flash-lite',
    'gemini-flash-lite-latest'
  ];

  let lastError = null;

  for (const model of models) {
    try {
      const endpoint = stream ? 'streamGenerateContent?alt=sse' : 'generateContent';
      const url = `https://generativelanguage.googleapis.com/v1beta/models/${model}:${endpoint}&key=${apiKey}`.replace('generateContent&', 'generateContent?');
      const modelGenCfg = Object.assign({}, generationConfig || { temperature: 0.4, maxOutputTokens: 1200 });
      if (model.includes('gemini-4-hydrogen') || model.includes('gemini-3.8-flash')) {
        modelGenCfg.thinkingConfig = { thinkingLevel: 'low' };
        if ((modelGenCfg.maxOutputTokens || 0) < 4096) {
          modelGenCfg.maxOutputTokens = 4096;
        }
      } else if (
        model.includes('gemini-3-flash') ||
        model.includes('gemini-3.1-flash-lite') ||
        (model.includes('gemini-3.5-flash') && !model.includes('lite'))
      ) {
        modelGenCfg.thinkingConfig = { thinkingBudget: 0 };
      }
      const payload = {
        contents,
        generationConfig: modelGenCfg
      };

      if (systemInstruction) {
        payload.systemInstruction = { parts: [{ text: systemInstruction }] };
      }

      const response = await fetch(url, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(payload)
      });

      if (response.ok) {
        if (stream && response.body) {
          res.setHeader('Content-Type', 'text/event-stream; charset=utf-8');
          res.setHeader('Cache-Control', 'no-cache, no-transform');
          const reader = response.body.getReader();
          const decoder = new TextDecoder();
          while (true) {
            const { done, value } = await reader.read();
            if (done) break;
            res.write(decoder.decode(value, { stream: true }));
          }
          const remaining = decoder.decode();
          if (remaining) res.write(remaining);
          return res.end();
        }
        const data = await response.json();
        const text = data?.candidates?.[0]?.content?.parts?.[0]?.text;
        if (text && text.trim().length > 0) {
          return res.status(200).json({
            text: text.trim(),
            model,
            source: 'IA Gemini (Vercel API)'
          });
        }
      } else {
        const errorData = await response.text();
        lastError = `Status ${response.status}: ${errorData}`;
      }
    } catch (err) {
      lastError = err.message || err.toString();
    }
  }

  return res.status(502).json({
    error: 'No se pudo obtener respuesta de Gemini.',
    details: lastError
  });
}
