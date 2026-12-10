#!/usr/bin/env node
/**
 * Zero-dependency pre-commit / CI secret leak scanner.
 *
 * Mirrors the rule set of the in-app Kotlin scanner
 * (app/src/main/java/com/omniai/studio/git/SecretLeakScanner.kt) so a leaked
 * token fails the build instead of relying on someone noticing an in-app warning.
 *
 * Usage:
 *   node scripts/secret-scan.mjs [paths...]   (defaults to the current directory)
 *
 * Exit code 0 = clean, 1 = potential secret found.
 */
import fs from 'node:fs';
import path from 'node:path';

const SKIP_DIRS = new Set(['.git', 'node_modules', 'build', 'dist', '.gradle', '.idea', '__pycache__']);
const BINARY_EXTENSIONS = new Set([
  'png', 'jpg', 'jpeg', 'webp', 'gif', 'ico', 'mp4', 'mp3', 'm4a', 'wav',
  'zip', 'apk', 'jar', 'jks', 'keystore', 'so', 'ttf', 'otf', 'pdf'
]);
const MAX_FILE_BYTES = 1024 * 1024;

const PLACEHOLDER_HINTS = [
  'YOUR_', 'REPLACE_ME', 'EXAMPLE', 'DUMMY', 'PLACEHOLDER', 'CHANGEME', '<YOUR', 'XXXX', '00000000'
];

const RULES = [
  { name: 'Private Key Material', severity: 'CRITICAL', regex: /-----BEGIN\s+(?:RSA|EC|OPENSSH|DSA|PGP)?\s*PRIVATE KEY-----/ },
  { name: 'GitHub Personal Access Token', severity: 'CRITICAL', regex: /\b(ghp_[A-Za-z0-9]{30,}|github_pat_[A-Za-z0-9_]{30,}|gho_[A-Za-z0-9]{30,})\b/ },
  { name: 'Google / Gemini API Key', severity: 'CRITICAL', regex: /\bAIza[0-9A-Za-z\-_]{35}\b/ },
  { name: 'OpenAI / Anthropic Secret Key', severity: 'CRITICAL', regex: /\b(sk-(?:proj-|ant-api\d+-)?[A-Za-z0-9\-_]{24,})\b/ },
  { name: 'Hugging Face Access Token', severity: 'CRITICAL', regex: /\bhf_[A-Za-z0-9]{24,}\b/ },
  { name: 'Groq API Key', severity: 'CRITICAL', regex: /\bgsk_[A-Za-z0-9]{24,}\b/ },
  { name: 'AWS Access Key ID', severity: 'CRITICAL', regex: /\bAKIA[0-9A-Z]{16}\b/ },
  { name: 'Telegram Bot Token', severity: 'HIGH', regex: /\b\d{8,10}:[A-Za-z0-9_-]{35}\b/ },
  { name: 'JWT / Supabase Service Role Token', severity: 'HIGH', regex: /\beyJhbGciOi[A-Za-z0-9_\-]{12,}\.[A-Za-z0-9_\-]{16,}\.[A-Za-z0-9_\-]{16,}\b/ },
  {
    name: 'Hardcoded Secret Assignment',
    severity: 'MEDIUM',
    // Value must look random (contain a digit or be at least 32 chars) to avoid
    // flagging constants such as KEY_NAME = "some_preference_key".
    regex: /\b(?:api_key|client_secret|refresh_token|access_token|private_key|db_password|keystore_pass)\s*[:=]\s*["'](?=[A-Za-z0-9_\-./+=]{16,}["'])(?=[A-Za-z0-9_\-./+=]*\d|[A-Za-z0-9_\-./+=]{32,})[A-Za-z0-9_\-./+=]+["']/i
  }
];

function maskValue(raw) {
  const clean = raw.trim();
  if (clean.length <= 8) return '••••••••';
  return `${clean.slice(0, 4)}••••${clean.slice(-4)}`;
}

function collectFiles(target, out) {
  const stat = fs.statSync(target);
  if (stat.isDirectory()) {
    for (const entry of fs.readdirSync(target, { withFileTypes: true })) {
      if (entry.isDirectory()) {
        if (SKIP_DIRS.has(entry.name)) continue;
        collectFiles(path.join(target, entry.name), out);
      } else if (entry.isFile()) {
        out.push(path.join(target, entry.name));
      }
    }
  } else if (stat.isFile()) {
    out.push(target);
  }
}

function scanFile(filePath, findings) {
  const ext = path.extname(filePath).slice(1).toLowerCase();
  if (BINARY_EXTENSIONS.has(ext)) return;
  const stat = fs.statSync(filePath);
  if (stat.size > MAX_FILE_BYTES) return;

  let text;
  try {
    text = fs.readFileSync(filePath, 'utf8');
  } catch {
    return;
  }
  if (text.includes('\u0000')) return;

  const lines = text.split('\n');
  for (let i = 0; i < lines.length; i++) {
    const line = lines[i];
    if (line.length > 4096) continue;
    const upperLine = line.toUpperCase();
    if (PLACEHOLDER_HINTS.some((hint) => upperLine.includes(hint))) continue;

    for (const rule of RULES) {
      const match = rule.regex.exec(line);
      if (match) {
        findings.push({
          filePath,
          lineNumber: i + 1,
          ruleName: rule.name,
          severity: rule.severity,
          maskedSnippet: maskValue(match[0])
        });
        break;
      }
    }
  }
}

const targets = process.argv.slice(2);
const scanTargets = targets.length > 0 ? targets : ['.'];
const files = [];
for (const target of scanTargets) {
  if (fs.existsSync(target)) collectFiles(target, files);
}

const findings = [];
for (const file of files) scanFile(file, findings);

if (findings.length === 0) {
  console.log(`Secret scan passed: ${files.length} file(s) scanned, no leaks detected.`);
  process.exit(0);
}

console.error(`Secret scan FAILED: ${findings.length} potential leak(s) detected.\n`);
for (const finding of findings) {
  console.error(`[${finding.severity}] ${finding.ruleName}`);
  console.error(`  ${finding.filePath}:${finding.lineNumber} -> ${finding.maskedSnippet}`);
}
console.error('\nRemove or move the secret into an untracked local file, then retry.');
process.exit(1);
