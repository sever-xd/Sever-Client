"""Verify the bundled native bridge for every supported ABI using ELF metadata."""
import re
import subprocess
import sys
import tempfile
import zipfile
from pathlib import Path

machines = {"arm64-v8a": 183, "armeabi-v7a": 40, "x86_64": 62}
bindings = Path("android/app/build/generated/source/uniffi/dev/sever/core/sever_core.kt")
required = set(re.findall(r"fun ((?:uniffi|ffi)_sever_core_\w+)\(", bindings.read_text()))
if not required:
    raise SystemExit("No UniFFI declarations found")
with zipfile.ZipFile(sys.argv[1]) as apk, tempfile.TemporaryDirectory() as output:
    for abi, machine in machines.items():
        for library in ("libjnidispatch.so", "libsever_core.so"):
            path = Path(apk.extract(f"lib/{abi}/{library}", output))
            with path.open("rb") as binary:
                header = binary.read(20)
            if header[:4] != b"\x7fELF" or int.from_bytes(header[18:20], "little") != machine:
                raise SystemExit(f"Wrong ELF architecture for {abi}/{library}")
        symbols = subprocess.check_output(["readelf", "--dyn-syms", "--wide", path], text=True)
        missing = required.difference(symbols.split())
        if missing:
            raise SystemExit(f"{abi} missing {sorted(missing)}")
        print(f"{abi} verified {len(required)} UniFFI exports")
