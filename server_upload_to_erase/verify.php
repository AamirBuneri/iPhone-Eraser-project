<?php
declare(strict_types=1);

/**
 * AB iPhone Eraser v1.0 - Strict Single-Device, Single-Use OTP Verification API
 * Upload to: https://www.aamirbuneri.com/erase/verify.php
 *
 * Security Rules:
 * 1. Every OTP key is strictly locked to a specific customer Hardware ID.
 * 2. Every OTP key is single-use: the moment it is verified once, it is atomically
 *    marked as used and immediately expires (cannot be reused on the same or any other device).
 */

header('Content-Type: application/json; charset=utf-8');
header('X-Content-Type-Options: nosniff');
header('Cache-Control: no-store, no-cache, must-revalidate');

const DB_FILE = __DIR__ . '/otp_store.sqlite';
const RATE_LIMIT_WINDOW_SEC = 900; // 15 minutes
const RATE_LIMIT_MAX_FAILURES = 10;

function respond(int $statusCode, array $payload): void {
    http_response_code($statusCode);
    echo json_encode($payload, JSON_UNESCAPED_SLASHES);
    exit;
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

function getClientIpHash(): string {
    $ip = $_SERVER['REMOTE_ADDR'] ?? '0.0.0.0';
    return hash('sha256', $ip);
}

function isRateLimited(PDO $pdo, string $ipHash, int $now): bool {
    $stmt = $pdo->prepare('SELECT failures, window_start FROM rate_limits WHERE ip_hash = :ip');
    $stmt->execute([':ip' => $ipHash]);
    $row = $stmt->fetch();
    if (!$row) {
        return false;
    }
    if (($now - (int)$row['window_start']) > RATE_LIMIT_WINDOW_SEC) {
        return false;
    }
    return (int)$row['failures'] >= RATE_LIMIT_MAX_FAILURES;
}

function recordFailure(PDO $pdo, string $ipHash, int $now): void {
    $stmt = $pdo->prepare('SELECT failures, window_start FROM rate_limits WHERE ip_hash = :ip');
    $stmt->execute([':ip' => $ipHash]);
    $row = $stmt->fetch();

    if (!$row || ($now - (int)$row['window_start']) > RATE_LIMIT_WINDOW_SEC) {
        $upsert = $pdo->prepare('
            INSERT INTO rate_limits (ip_hash, failures, window_start)
            VALUES (:ip, 1, :now)
            ON CONFLICT(ip_hash) DO UPDATE SET failures = 1, window_start = :now
        ');
        $upsert->execute([':ip' => $ipHash, ':now' => $now]);
    } else {
        $upd = $pdo->prepare('UPDATE rate_limits SET failures = failures + 1 WHERE ip_hash = :ip');
        $upd->execute([':ip' => $ipHash]);
    }
}

function clearFailures(PDO $pdo, string $ipHash): void {
    $stmt = $pdo->prepare('DELETE FROM rate_limits WHERE ip_hash = :ip');
    $stmt->execute([':ip' => $ipHash]);
}

try {
    $pdo = openDatabase();
    $now = time();
    $method = $_SERVER['REQUEST_METHOD'] ?? 'GET';

    // Health check endpoint: GET verify.php?action=health
    if ($method === 'GET' && ($_GET['action'] ?? '') === 'health') {
        respond(200, [
            'success' => true,
            'status' => 'online',
            'service' => 'AB iPhone Eraser OTP Server',
            'version' => '1.0',
            'server_time' => $now,
        ]);
    }

    if ($method !== 'POST') {
        respond(405, [
            'success' => false,
            'message' => 'Method not allowed. Use POST with JSON body.',
        ]);
    }

    $ipHash = getClientIpHash();
    if (isRateLimited($pdo, $ipHash, $now)) {
        respond(429, [
            'success' => false,
            'message' => 'Too many failed attempts. Please wait 15 minutes and try again.',
        ]);
    }

    $rawBody = file_get_contents('php://input', false, null, 0, 4096);
    if ($rawBody === false || trim($rawBody) === '') {
        respond(400, [
            'success' => false,
            'message' => 'Empty request body.',
        ]);
    }

    $data = json_decode($rawBody, true);
    if (!is_array($data)) {
        respond(400, [
            'success' => false,
            'message' => 'Invalid JSON payload.',
        ]);
    }

    $otp = trim((string)($data['otp'] ?? ''));
    $deviceId = strtoupper(trim((string)($data['device_id'] ?? '')));

    if (!preg_match('/^[0-9]{6}$/', $otp)) {
        recordFailure($pdo, $ipHash, $now);
        respond(400, [
            'success' => false,
            'message' => 'OTP must be a valid 6-digit number.',
        ]);
    }

    if (!preg_match('/^[A-Z0-9_-]{4,64}$/', $deviceId)) {
        respond(400, [
            'success' => false,
            'message' => 'Invalid Hardware ID.',
        ]);
    }

    $otpHash = hash('sha256', $otp);

    // Begin IMMEDIATE transaction so two concurrent users cannot race-consume the same OTP
    $pdo->exec('BEGIN IMMEDIATE');

    $stmt = $pdo->prepare('
        SELECT id, plan, bound_device_id, use_count, revoked, expires_at
        FROM otp_codes
        WHERE otp_hash = :hash
        LIMIT 1
    ');
    $stmt->execute([':hash' => $otpHash]);
    $record = $stmt->fetch();

    if (!$record) {
        $pdo->exec('ROLLBACK');
        recordFailure($pdo, $ipHash, $now);
        respond(401, [
            'success' => false,
            'message' => 'Invalid OTP key. Tap Get OTP on WhatsApp to request a key for your Hardware ID.',
        ]);
    }

    if ((int)$record['revoked'] === 1) {
        $pdo->exec('ROLLBACK');
        recordFailure($pdo, $ipHash, $now);
        respond(403, [
            'success' => false,
            'message' => 'This OTP key has been revoked by the administrator.',
        ]);
    }

    // Rule 1: Once used, immediately expired forever
    if ((int)$record['use_count'] >= 1) {
        $pdo->exec('ROLLBACK');
        recordFailure($pdo, $ipHash, $now);
        respond(403, [
            'success' => false,
            'message' => 'This OTP key has already been used and is now expired. Request a new key via WhatsApp.',
        ]);
    }

    // Check time expiration before use
    if ((int)$record['expires_at'] <= $now) {
        $pdo->exec('ROLLBACK');
        recordFailure($pdo, $ipHash, $now);
        respond(401, [
            'success' => false,
            'message' => 'This OTP key has expired. Tap Get OTP on WhatsApp for a fresh key.',
        ]);
    }

    // Rule 2: Must strictly match the exact Hardware ID it was generated for
    $boundDevice = strtoupper(trim((string)($record['bound_device_id'] ?? '')));
    if ($boundDevice === '' || !hash_equals($boundDevice, $deviceId)) {
        $pdo->exec('ROLLBACK');
        recordFailure($pdo, $ipHash, $now);
        respond(403, [
            'success' => false,
            'message' => 'Hardware ID mismatch. This OTP key is locked to a different device.',
        ]);
    }

    // Atomic single-use consumption: immediately marks use_count = 1 and sets last_used_at
    $consumeStmt = $pdo->prepare('
        UPDATE otp_codes
        SET use_count = 1,
            last_used_at = :now
        WHERE id = :id
          AND use_count = 0
          AND revoked = 0
          AND expires_at > :now
          AND UPPER(bound_device_id) = :device_id
    ');
    $consumeStmt->execute([
        ':now' => $now,
        ':id' => (int)$record['id'],
        ':device_id' => $deviceId,
    ]);

    if ($consumeStmt->rowCount() !== 1) {
        $pdo->exec('ROLLBACK');
        recordFailure($pdo, $ipHash, $now);
        respond(403, [
            'success' => false,
            'message' => 'This OTP key has already been used or expired.',
        ]);
    }

    $sessionToken = bin2hex(random_bytes(32));
    $tokenHash = hash('sha256', $sessionToken);
    $sessionExpiry = (int)$record['expires_at'];

    $insertSession = $pdo->prepare('
        INSERT INTO sessions (token_hash, otp_id, device_id, created_at, expires_at)
        VALUES (:token_hash, :otp_id, :device_id, :created_at, :expires_at)
    ');
    $insertSession->execute([
        ':token_hash' => $tokenHash,
        ':otp_id' => (int)$record['id'],
        ':device_id' => $deviceId,
        ':created_at' => $now,
        ':expires_at' => $sessionExpiry,
    ]);

    $pdo->exec('COMMIT');
    clearFailures($pdo, $ipHash);

    respond(200, [
        'success' => true,
        'message' => 'OTP verified for your Hardware ID. Key is now consumed and expired.',
        'token' => $sessionToken,
        'plan' => (string)$record['plan'],
        'expires_at' => $sessionExpiry,
        'server_time' => $now,
    ]);
} catch (Throwable $e) {
    if (isset($pdo) && $pdo instanceof PDO) {
        try {
            $pdo->exec('ROLLBACK');
        } catch (Throwable $_) {
            // Ignore rollback error if no active transaction
        }
    }
    respond(500, [
        'success' => false,
        'message' => 'Internal server error while verifying OTP.',
    ]);
}
