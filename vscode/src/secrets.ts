import * as path from 'path';

const SECRET_NAMES = new Set([
  '.env',
  '.env.local',
  '.env.development',
  '.env.production',
  'credentials.json',
  'gcp-oauth.keys.json',
  'keystore.jks',
  'keystore.p12',
  'id_rsa',
  'id_dsa',
  'id_ecdsa',
  'id_ed25519'
]);

const SECRET_PREFIXES = ['.env.', 'credentials', 'id_rsa', 'id_ed25519'];
const SECRET_SUFFIXES = ['.pem', '.p12', '.jks', '.key', '.pfx'];

/**
 * Returns true when a workspace-relative path looks like a secret file.
 *
 * @param relative path using `/` separators
 */
export function isSecretPath(relative: string): boolean {
  const base = path.posix.basename(relative).toLowerCase();
  if (SECRET_NAMES.has(base)) {
    return true;
  }
  if (SECRET_PREFIXES.some((prefix) => base.startsWith(prefix))) {
    return true;
  }
  return SECRET_SUFFIXES.some((suffix) => base.endsWith(suffix));
}

/**
 * Very small .gitignore matcher: blank lines and comments are ignored,
 * a trailing slash means a directory, and `*` matches within one segment.
 *
 * @param relative path using `/` separators
 * @param gitignoreContents raw .gitignore text
 */
export function isGitIgnored(relative: string, gitignoreContents: string): boolean {
  const lines = gitignoreContents.split(/\r?\n/);
  for (const raw of lines) {
    const line = raw.trim();
    if (!line || line.startsWith('#')) {
      continue;
    }
    const directoryOnly = line.endsWith('/');
    const pattern = directoryOnly ? line.slice(0, -1) : line;
    if (matchesGitignore(relative, pattern, directoryOnly)) {
      return true;
    }
  }
  return false;
}

function matchesGitignore(relative: string, pattern: string, directoryOnly: boolean): boolean {
  const normalized = pattern.replace(/^\//, '');
  if (directoryOnly) {
    return relative === normalized || relative.startsWith(`${normalized}/`)
      || relative.split('/').includes(normalized);
  }
  if (!normalized.includes('*') && !normalized.includes('/')) {
    return relative === normalized || relative.endsWith(`/${normalized}`)
      || relative.split('/').includes(normalized);
  }
  const escaped = normalized
    .replace(/[.+^${}()|[\]\\]/g, '\\$&')
    .replace(/\*\*/g, '::GLOBSTAR::')
    .replace(/\*/g, '[^/]*')
    .replace(/::GLOBSTAR::/g, '.*');
  return new RegExp(`(?:^|/)${escaped}$`).test(relative);
}
