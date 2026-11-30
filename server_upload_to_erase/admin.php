<?php
declare(strict_types=1);

/**
 * AB iPhone Eraser v1.0 - Single-Device, Single-Use OTP Admin Portal
 * Upload to: https://www.aamirbuneri.com/erase/admin.php
 *
 * Every OTP generated here is locked to the customer's exact Hardware ID
 * and expires immediately after a single successful verification.
 */

$isHttps = (!empty($_SERVER['HTTPS']) && $_SERVER['HTTPS'] !== 'off')
    || (($_SERVER['HTTP_X_FORWARDED_PROTO'] ?? '') === 'https');

session_set_cookie_params([
    'lifetime' => 0,
    'path' => '/',
    'secure' => $isHttps,
    'httponly' => true,
    'samesite' => 'Strict',
]);
session_start();

header('X-Content-Type-Options: nosniff');
header('X-Frame-Options: DENY');
header('Referrer-Policy: no-referrer');

const DB_FILE = __DIR__ . '/otp_store.sqlite';

function h(string $value): string {
    return htmlspecialchars($value, ENT_QUOTES | ENT_SUBSTITUTE, 'UTF-8');
}

function openDatabase(): PDO {
    $pdo = new PDO('sqlite:' . DB_FILE);
    $pdo->setAttribute(PDO::ATTR_ERRMODE, PDO::ERRMODE_EXCEPTION);
    $pdo->setAttribute(PDO::ATTR_DEFAULT_FETCH_MODE, PDO::FETCH_ASSOC);
    $pdo->exec('PRAGMA journal_mode = WAL;');
    $pdo->exec('PRAGMA busy_timeout = 5000;');
    $pdo->exec('
        CREATE TABLE IF NOT EXISTS settings (
            key TEXT PRIMARY KEY,
            value TEXT NOT NULL
        );
        CREATE TABLE IF NOT EXISTS otp_codes (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            otp_hash TEXT NOT NULL UNIQUE,
            otp_hint TEXT NOT NULL,
            plan TEXT NOT NULL DEFAULT "PRO",
            note TEXT NOT NULL DEFAULT "",
            bound_device_id TEXT NOT NULL,
            max_uses INTEGER NOT NULL DEFAULT 1,
            use_count INTEGER NOT NULL DEFAULT 0,
            revoked INTEGER NOT NULL DEFAULT 0,
            created_at INTEGER NOT NULL,
            expires_at INTEGER NOT NULL,
            last_used_at INTEGER DEFAULT NULL
        );
        CREATE TABLE IF NOT EXISTS sessions (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            token_hash TEXT NOT NULL UNIQUE,
            otp_id INTEGER NOT NULL,
            device_id TEXT NOT NULL,
            created_at INTEGER NOT NULL,
            expires_at INTEGER NOT NULL
        );
        CREATE TABLE IF NOT EXISTS rate_limits (
            ip_hash TEXT PRIMARY KEY,
            failures INTEGER NOT NULL DEFAULT 0,
            window_start INTEGER NOT NULL
        );
    ');
    return $pdo;
}

function getCsrfToken(): string {
    if (empty($_SESSION['csrf_token'])) {
        $_SESSION['csrf_token'] = bin2hex(random_bytes(32));
    }
    return $_SESSION['csrf_token'];
}

function verifyCsrfToken(?string $submitted): bool {
    $expected = $_SESSION['csrf_token'] ?? '';
    return is_string($submitted) && $expected !== '' && hash_equals($expected, $submitted);
}

$pdo = openDatabase();
$envPassword = getenv('AB_ERASER_ADMIN_PASSWORD');
$hasEnvPassword = is_string($envPassword) && $envPassword !== '';

$stmtHash = $pdo->prepare('SELECT value FROM settings WHERE key = "admin_password_hash" LIMIT 1');
$stmtHash->execute();
$storedHashRow = $stmtHash->fetch();
$storedHash = $storedHashRow ? (string)$storedHashRow['value'] : null;

$needsInitialSetup = !$hasEnvPassword && ($storedHash === null || $storedHash === '');
$isAuthenticated = !empty($_SESSION['ab_admin_authed']);
$errorMessage = '';
$successMessage = '';
$newlyCreatedOtp = null;

if ($_SERVER['REQUEST_METHOD'] === 'POST') {
    $action = (string)($_POST['action'] ?? '');
    if (!verifyCsrfToken($_POST['csrf_token'] ?? null)) {
        $errorMessage = 'Security token mismatch. Please refresh and try again.';
    } elseif ($action === 'setup_admin' && $needsInitialSetup) {
        $pass1 = (string)($_POST['password'] ?? '');
        $pass2 = (string)($_POST['password_confirm'] ?? '');
        if (strlen($pass1) < 8) {
            $errorMessage = 'Admin password must be at least 8 characters.';
        } elseif (!hash_equals($pass1, $pass2)) {
            $errorMessage = 'Passwords do not match.';
        } else {
            $bcrypt = password_hash($pass1, PASSWORD_BCRYPT);
            $ins = $pdo->prepare('INSERT OR IGNORE INTO settings (key, value) VALUES ("admin_password_hash", :hash)');
            $ins->execute([':hash' => $bcrypt]);
            session_regenerate_id(true);
            $_SESSION['ab_admin_authed'] = true;
            $isAuthenticated = true;
            $needsInitialSetup = false;
            $successMessage = 'Admin password saved securely.';
        }
    } elseif ($action === 'login' && !$needsInitialSetup) {
        $submittedPass = (string)($_POST['password'] ?? '');
        $valid = false;
        if ($hasEnvPassword) {
            $valid = hash_equals($envPassword, $submittedPass);
        } elseif ($storedHash !== null) {
            $valid = password_verify($submittedPass, $storedHash);
        }

        if ($valid) {
            session_regenerate_id(true);
            $_SESSION['ab_admin_authed'] = true;
            $isAuthenticated = true;
        } else {
            $errorMessage = 'Incorrect admin password.';
        }
    } elseif ($action === 'logout') {
        $_SESSION = [];
        session_destroy();
        header('Location: admin.php');
        exit;
    } elseif ($isAuthenticated && $action === 'generate_otp') {
        $targetDeviceId = strtoupper(trim((string)($_POST['target_device_id'] ?? '')));
        if (!preg_match('/^[A-Z0-9_-]{4,64}$/', $targetDeviceId)) {
            $errorMessage = 'Please paste a valid customer Hardware ID (e.g. AB-XXXX-XXXX-XXXX).';
        } else {
            $hours = (int)($_POST['valid_hours'] ?? 24);
            if ($hours < 1 || $hours > 8760) {
                $hours = 24;
            }
            $plan = strtoupper(trim((string)($_POST['plan'] ?? 'PRO')));
            if (!in_array($plan, ['STANDARD', 'PRO', 'VIP'], true)) {
                $plan = 'PRO';
            }
            $note = mb_substr(trim((string)($_POST['note'] ?? '')), 0, 80);

            // Generate cryptographically unique 6-digit OTP
            $otpCode = '';
            $otpHash = '';
            for ($attempt = 0; $attempt < 10; $attempt++) {
                $candidate = str_pad((string)random_int(0, 999999), 6, '0', STR_PAD_LEFT);
                $candidateHash = hash('sha256', $candidate);
                $check = $pdo->prepare('SELECT 1 FROM otp_codes WHERE otp_hash = :hash LIMIT 1');
                $check->execute([':hash' => $candidateHash]);
                if (!$check->fetch()) {
                    $otpCode = $candidate;
                    $otpHash = $candidateHash;
                    break;
                }
            }

            if ($otpCode === '') {
                $errorMessage = 'Could not generate a unique OTP. Please retry.';
            } else {
                $otpHint = '•••' . substr($otpCode, -3);
                $now = time();
                $expiresAt = $now + ($hours * 3600);

                $ins = $pdo->prepare('
                    INSERT INTO otp_codes (otp_hash, otp_hint, plan, note, bound_device_id, max_uses, use_count, revoked, created_at, expires_at)
                    VALUES (:hash, :hint, :plan, :note, :device_id, 1, 0, 0, :created, :expires)
                ');
                $ins->execute([
                    ':hash' => $otpHash,
                    ':hint' => $otpHint,
                    ':plan' => $plan,
                    ':note' => $note,
                    ':device_id' => $targetDeviceId,
                    ':created' => $now,
                    ':expires' => $expiresAt,
                ]);

                $newlyCreatedOtp = [
                    'code' => $otpCode,
                    'device_id' => $targetDeviceId,
                    'plan' => $plan,
                    'expires' => gmdate('Y-m-d H:i', $expiresAt) . ' UTC',
                    'note' => $note,
                ];
                $successMessage = 'Device-locked single-use OTP created. It will expire immediately after one verification.';
            }
        }
    } elseif ($isAuthenticated && $action === 'revoke_otp') {
        $otpId = (int)($_POST['otp_id'] ?? 0);
        if ($otpId > 0) {
            $upd = $pdo->prepare('UPDATE otp_codes SET revoked = 1 WHERE id = :id');
            $upd->execute([':id' => $otpId]);
            $successMessage = 'OTP #' . $otpId . ' revoked.';
        }
    }
}

$otpRows = [];
if ($isAuthenticated) {
    $otpRows = $pdo->query('
        SELECT id, otp_hint, plan, note, bound_device_id, use_count, revoked, created_at, expires_at, last_used_at
        FROM otp_codes
        ORDER BY id DESC
        LIMIT 100
    ')->fetchAll();
}

$csrf = getCsrfToken();
?>
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>AB iPhone Eraser v1.0 · Single-Use OTP Admin</title>
  <style>
    :root {
      --bg: #020b1c;
      --surface: #061634;
      --card: #0a1f47;
      --border: #1a4380;
      --blue: #0a84ff;
      --cyan: #1ad6ff;
      --mint: #1cf2a8;
      --danger: #ff4d6d;
      --amber: #ffb547;
      --text: #f2f7ff;
      --muted: #a2bce0;
    }
    * { box-sizing: border-box; }
    body {
      margin: 0;
      font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;
      background: radial-gradient(circle at 80% 10%, rgba(10,132,255,0.22), transparent 42%),
                  radial-gradient(circle at 15% 85%, rgba(26,214,255,0.14), transparent 42%),
                  var(--bg);
      color: var(--text);
      min-height: 100vh;
      padding: 24px 16px 48px;
    }
    .container { max-width: 980px; margin: 0 auto; }
    .header {
      display: flex; flex-wrap: wrap; justify-content: space-between; align-items: center;
      gap: 12px; margin-bottom: 24px;
    }
    .badge {
      display: inline-block; padding: 4px 10px; border-radius: 999px;
      font-size: 12px; font-weight: 700; letter-spacing: 0.4px;
      background: rgba(26,214,255,0.14); color: var(--cyan); border: 1px solid rgba(26,214,255,0.35);
    }
    .card {
      background: linear-gradient(180deg, rgba(13,39,84,0.75), rgba(6,22,52,0.95));
      border: 1px solid var(--border);
      border-radius: 20px;
      padding: 22px;
      margin-bottom: 20px;
    }
    h1 { margin: 4px 0 0; font-size: 24px; }
    h2 { margin: 0 0 12px; font-size: 18px; }
    p.sub { margin: 4px 0 0; color: var(--muted); font-size: 14px; }
    label { display: block; font-size: 13px; color: var(--muted); margin-bottom: 6px; }
    input, select {
      width: 100%; padding: 12px 14px; border-radius: 12px;
      border: 1px solid var(--border); background: var(--bg); color: var(--text);
      font-size: 15px; margin-bottom: 14px;
    }
    .grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(200px, 1fr)); gap: 14px; }
    .btn {
      display: inline-flex; align-items: center; justify-content: center; gap: 8px;
      padding: 12px 18px; border-radius: 12px; border: none; cursor: pointer;
      font-weight: 700; font-size: 14px; text-decoration: none;
    }
    .btn-primary { background: linear-gradient(90deg, var(--blue), var(--cyan)); color: #00182b; }
    .btn-danger { background: rgba(255,77,109,0.16); color: var(--danger); border: 1px solid rgba(255,77,109,0.45); }
    .btn-outline { background: transparent; color: var(--text); border: 1px solid var(--border); }
    .alert { padding: 12px 16px; border-radius: 12px; margin-bottom: 16px; font-size: 14px; }
    .alert-err { background: rgba(255,77,109,0.15); border: 1px solid var(--danger); }
    .alert-ok { background: rgba(28,242,168,0.14); border: 1px solid var(--mint); }
    .otp-spotlight {
      background: var(--bg); border: 1.5px solid var(--cyan); border-radius: 16px;
      padding: 20px; text-align: center; margin-bottom: 20px;
    }
    .otp-code {
      font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
      font-size: 40px; font-weight: 800; letter-spacing: 10px; color: var(--cyan);
      margin: 8px 0;
    }
    .mono { font-family: ui-monospace, SFMono-Regular, Menlo, monospace; }
    table { width: 100%; border-collapse: collapse; font-size: 13px; }
    th, td { padding: 10px 8px; text-align: left; border-bottom: 1px solid rgba(26,67,128,0.55); }
    th { color: var(--muted); font-weight: 600; }
    .pill { padding: 3px 8px; border-radius: 999px; font-size: 11px; font-weight: 700; white-space: nowrap; }
    .pill-ready { background: rgba(28,242,168,0.16); color: var(--mint); }
    .pill-used { background: rgba(255,181,71,0.16); color: var(--amber); }
    .pill-exp { background: rgba(162,188,224,0.16); color: var(--muted); }
    .pill-rev { background: rgba(255,77,109,0.16); color: var(--danger); }
    .table-wrap { overflow-x: auto; }
  </style>
</head>
<body>
<div class="container">
  <div class="header">
    <div>
      <span class="badge">VERSION 1.0 · 1-DEVICE · 1-USE OTP SERVER</span>
      <h1>AB iPhone Eraser Admin</h1>
      <p class="sub">Each OTP key is locked to one customer Hardware ID and expires immediately after one use.</p>
    </div>
    <?php if ($isAuthenticated): ?>
      <form method="post" style="margin:0;">
        <input type="hidden" name="csrf_token" value="<?= h($csrf) ?>" />
        <input type="hidden" name="action" value="logout" />
        <button type="submit" class="btn btn-outline">Sign Out</button>
      </form>
    <?php endif; ?>
  </div>

  <?php if ($errorMessage !== ''): ?>
    <div class="alert alert-err"><?= h($errorMessage) ?></div>
  <?php endif; ?>
  <?php if ($successMessage !== ''): ?>
    <div class="alert alert-ok"><?= h($successMessage) ?></div>
  <?php endif; ?>

  <?php if ($needsInitialSetup): ?>
    <div class="card" style="max-width:460px; margin:40px auto;">
      <h2>First-Run Admin Setup</h2>
      <p class="sub" style="margin-bottom:18px;">
        Choose a strong password to protect your OTP generator panel. It is stored securely as a bcrypt hash.
      </p>
      <form method="post">
        <input type="hidden" name="csrf_token" value="<?= h($csrf) ?>" />
        <input type="hidden" name="action" value="setup_admin" />
        <label for="password">Admin Password (min 8 chars)</label>
        <input id="password" name="password" type="password" required minlength="8" autocomplete="new-password" />
        <label for="password_confirm">Confirm Password</label>
        <input id="password_confirm" name="password_confirm" type="password" required minlength="8" autocomplete="new-password" />
        <button type="submit" class="btn btn-primary" style="width:100%;">Save Admin Password</button>
      </form>
    </div>
  <?php elseif (!$isAuthenticated): ?>
    <div class="card" style="max-width:440px; margin:40px auto;">
      <h2>Admin Sign In</h2>
      <p class="sub" style="margin-bottom:18px;">Enter your admin password to generate device-locked single-use OTP keys.</p>
      <form method="post">
        <input type="hidden" name="csrf_token" value="<?= h($csrf) ?>" />
        <input type="hidden" name="action" value="login" />
        <label for="login_password">Password</label>
        <input id="login_password" name="password" type="password" required autocomplete="current-password" />
        <button type="submit" class="btn btn-primary" style="width:100%;">Unlock Admin Panel</button>
      </form>
    </div>
  <?php else: ?>
    <?php if ($newlyCreatedOtp !== null): ?>
      <div class="otp-spotlight">
        <div style="color: var(--mint); font-size: 13px; font-weight: 700;">DEVICE-LOCKED SINGLE-USE OTP READY</div>
        <div class="otp-code" id="freshOtp"><?= h($newlyCreatedOtp['code']) ?></div>
        <div style="color: var(--muted); font-size: 13px; margin-bottom: 14px;">
          Locked Hardware ID: <strong class="mono" style="color:var(--text);"><?= h($newlyCreatedOtp['device_id']) ?></strong>
          · Plan: <?= h($newlyCreatedOtp['plan']) ?>
          · Valid Until: <?= h($newlyCreatedOtp['expires']) ?>
        </div>
        <?php
          $waReplyText = "AB iPhone Eraser v1.0\n"
              . "Your One-Time OTP Key: " . $newlyCreatedOtp['code'] . "\n"
              . "Locked Hardware ID: " . $newlyCreatedOtp['device_id'] . "\n"
              . "(Single-use key — expires immediately once verified)";
        ?>
        <div style="display:flex; gap:10px; justify-content:center; flex-wrap:wrap;">
          <button type="button" class="btn btn-primary" onclick="navigator.clipboard.writeText(document.getElementById('freshOtp').textContent); this.textContent='OTP Copied!';">
            Copy 6-Digit OTP
          </button>
          <button type="button" class="btn btn-outline" data-reply="<?= h($waReplyText) ?>" onclick="navigator.clipboard.writeText(this.dataset.reply); this.textContent='WhatsApp Reply Copied!';">
            Copy WhatsApp Reply
          </button>
        </div>
      </div>
    <?php endif; ?>

    <div class="card">
      <h2>Generate Device-Locked Single-Use OTP</h2>
      <p class="sub" style="margin-bottom:16px;">Paste the customer's Hardware ID from WhatsApp. Only that exact device can use this key, and it expires immediately after 1 use.</p>
      <form method="post">
        <input type="hidden" name="csrf_token" value="<?= h($csrf) ?>" />
        <input type="hidden" name="action" value="generate_otp" />
        <div class="grid">
          <div>
            <label for="target_device_id">Customer Hardware ID (Required)</label>
            <input id="target_device_id" name="target_device_id" type="text" required maxlength="64" placeholder="e.g. AB-4F9A-8C21-E7B3" class="mono" style="text-transform:uppercase;" />
          </div>
          <div>
            <label for="plan">License Plan</label>
            <select id="plan" name="plan">
              <option value="PRO">PRO</option>
              <option value="VIP">VIP</option>
              <option value="STANDARD">STANDARD</option>
            </select>
          </div>
          <div>
            <label for="valid_hours">Unused Key Expiry</label>
            <select id="valid_hours" name="valid_hours">
              <option value="1">1 Hour</option>
              <option value="6">6 Hours</option>
              <option value="24" selected>24 Hours</option>
              <option value="72">3 Days</option>
              <option value="168">7 Days</option>
            </select>
          </div>
          <div>
            <label for="note">Customer Note (optional)</label>
            <input id="note" name="note" type="text" maxlength="80" placeholder="e.g. Customer Name / Phone" />
          </div>
        </div>
        <button type="submit" class="btn btn-primary">Generate 1-Use Device OTP</button>
      </form>
    </div>

    <div class="card">
      <h2>Issued OTP Keys (Recent 100)</h2>
      <div class="table-wrap">
        <table>
          <thead>
            <tr>
              <th>#</th>
              <th>Masked OTP</th>
              <th>Locked Hardware ID</th>
              <th>Plan</th>
              <th>Note</th>
              <th>Status</th>
              <th>Expires (UTC)</th>
              <th>Action</th>
            </tr>
          </thead>
          <tbody>
          <?php $now = time(); ?>
          <?php foreach ($otpRows as $row): ?>
            <?php
              if ((int)$row['revoked'] === 1) {
                  $statusLabel = 'Revoked';
                  $statusClass = 'pill-rev';
              } elseif ((int)$row['use_count'] >= 1) {
                  $statusLabel = 'Used & Expired';
                  $statusClass = 'pill-used';
              } elseif ((int)$row['expires_at'] <= $now) {
                  $statusLabel = 'Time Expired';
                  $statusClass = 'pill-exp';
              } else {
                  $statusLabel = 'Ready (1-Use)';
                  $statusClass = 'pill-ready';
              }
            ?>
            <tr>
              <td><?= (int)$row['id'] ?></td>
              <td class="mono" style="font-weight:700;"><?= h((string)$row['otp_hint']) ?></td>
              <td class="mono"><?= h((string)$row['bound_device_id']) ?></td>
              <td><?= h((string)$row['plan']) ?></td>
              <td><?= h((string)$row['note']) ?></td>
              <td><span class="pill <?= $statusClass ?>"><?= $statusLabel ?></span></td>
              <td><?= h(gmdate('Y-m-d H:i', (int)$row['expires_at'])) ?></td>
              <td>
                <?php if ((int)$row['revoked'] === 0 && (int)$row['use_count'] === 0): ?>
                  <form method="post" style="margin:0;">
                    <input type="hidden" name="csrf_token" value="<?= h($csrf) ?>" />
                    <input type="hidden" name="action" value="revoke_otp" />
                    <input type="hidden" name="otp_id" value="<?= (int)$row['id'] ?>" />
                    <button type="submit" class="btn btn-danger" style="padding:6px 10px; font-size:12px;">Revoke</button>
                  </form>
                <?php else: ?>
                  —
                <?php endif; ?>
              </td>
            </tr>
          <?php endforeach; ?>
          </tbody>
        </table>
      </div>
    </div>
  <?php endif; ?>
</div>
</body>
</html>
