// Google rotates its signing keys. Cache only public keys from its fixed JWKS endpoint.
let keys = [], refreshAt = 0;
async function signingKey(kid) {
  if (Date.now() >= refreshAt) {
    const response = await fetch('https://www.googleapis.com/oauth2/v3/certs');
    if (!response.ok) throw new Error('Google keys unavailable');
    keys = (await response.json()).keys;
    const ttl = Number(response.headers.get('cache-control')?.match(/max-age=(\d+)/)?.[1] || 300);
    refreshAt = Date.now() + Math.min(3600, ttl) * 1000;
  }
  return keys.find(k => k.kid === kid && k.kty === 'RSA' && k.use === 'sig');
}

function decode(value) {
  const bytes = atob(value.replace(/-/g, '+').replace(/_/g, '/'));
  return Uint8Array.from(bytes, c => c.charCodeAt(0));
}
const parse = value => JSON.parse(new TextDecoder().decode(decode(value)));

export async function verifyGoogleId(token, audience, nonce) {
  if (!audience || !nonce || typeof token !== 'string' || token.length > 8192) return null;
  const parts = token.split('.');
  if (parts.length !== 3) return null;
  try {
    const [header, payload, signature] = parts;
    const { kid, alg } = parse(header);
    if (!kid || alg !== 'RS256') return null;
    const jwk = await signingKey(kid);
    if (!jwk) return null;
    const algorithm = { name: 'RSASSA-PKCS1-v1_5', hash: 'SHA-256' };
    const key = await crypto.subtle.importKey('jwk', jwk, algorithm, false, ['verify']);
    const data = new TextEncoder().encode(header + '.' + payload);
    if (!await crypto.subtle.verify(algorithm, key, decode(signature), data)) return null;
    const c = parse(payload), now = Date.now() / 1000;
    if (!['accounts.google.com','https://accounts.google.com'].includes(c.iss)
        || c.aud !== audience || c.nonce !== nonce || !Number.isFinite(c.exp) || c.exp <= now
        || !Number.isFinite(c.iat) || c.iat > now + 60 || c.iat < now - 600
        || typeof c.sub !== 'string' || !c.sub || c.sub.length > 255
        || c.email_verified !== true || typeof c.email !== 'string' || !c.email.includes('@')) return null;
    return { sub: c.sub, email: c.email.toLowerCase() };
  } catch { return null; }
}
