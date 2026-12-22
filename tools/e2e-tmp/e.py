import subprocess, sys
d, script, *parts = sys.argv[1:]
rc = 0
for p in (parts[0] if parts else "x"):
    rc |= subprocess.call([sys.executable, "-u", f"tools/e2e-tmp/{script}", d, p])
sys.exit(rc)
