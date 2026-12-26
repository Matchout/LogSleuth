import hashlib, os, sys
from datetime import datetime, timezone
from pathlib import Path
from cryptography import x509
from cryptography.hazmat.primitives import hashes, serialization as ser
from cryptography.hazmat.primitives.asymmetric import ec

# Signing identity v1. Changing these parameters breaks Android upgrades.
def identity(seed):
    raw = hashlib.scrypt(seed.encode("utf-8"), salt=b"Matchout/LogSleuth/signing/v1",
                         n=2**17, r=8, p=1, dklen=64, maxmem=256 * 1024**2)
    curve = ec.SECP256R1()
    key = ec.derive_private_key(int.from_bytes(raw, "big") % (curve.group_order - 1) + 1, curve)
    name = x509.Name([x509.NameAttribute(x509.NameOID.COMMON_NAME, "LogSleuth")])
    cert = (x509.CertificateBuilder().subject_name(name).issuer_name(name)
            .public_key(key.public_key()).serial_number(1)
            .not_valid_before(datetime(2020, 1, 1, tzinfo=timezone.utc))
            .not_valid_after(datetime(2120, 1, 1, tzinfo=timezone.utc))
            .sign(key, hashes.SHA256(), ecdsa_deterministic=True))
    return key, cert.public_bytes(ser.Encoding.DER)

# Public test vector. Never publish an APK signed with this key.
sample = "LogSleuth-CI-test-only-000000001"
test_key, test_cert = identity(sample)
if hashlib.sha256(test_cert).hexdigest() != "a82fc0af76f4a394332a6640681419cc2de7e5799fc059b28cf32115878abfda":
    raise SystemExit("Signing self-test failed")
seed = os.environ.pop("SIGNING_KEY", "")
if len(seed) < 32 or not seed.isprintable() or seed.strip() != seed or seed == sample:
    raise SystemExit("Set SIGNING_KEY to at least 32 random characters without surrounding whitespace")
key, cert = identity(seed)
out = Path(sys.argv[1])
(out / "key.pk8").write_bytes(key.private_bytes(ser.Encoding.DER, ser.PrivateFormat.PKCS8, ser.NoEncryption()))
(out / "cert.der").write_bytes(cert)
