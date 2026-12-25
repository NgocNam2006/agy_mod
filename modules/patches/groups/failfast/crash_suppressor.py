"""
crash_suppressor.py - Bypasses preinit CPU feature check and preinit atomic flag initialization for ARMv8.0-A CPUs.
"""
import re
from typing import Tuple, Dict, Any, List, Union

# CPU feature check pattern (wildcarding ADRP + LDR immediate offsets)
CPU_RAW_RE = re.compile(
    rb"....\x0a\x60\x90\x52...\xf9\xe9\x03\x28\x2a\x3f\x01\x0a\xea\xe1\x02\x00\x54\xe8\x03\x38\x36\xe8\x04\x50\x36",
    re.S,
)
REPLACEMENT_CPU = bytes.fromhex("190000141f2003d51f2003d51f2003d51f2003d51f2003d51f2003d51f2003d5")

# Atomic preinit pattern: adrp x8; add x8, x8, #imm; mov w9, #1; swpal x9, x8, [x8]; cbz x8, +8; ret
ATOMIC_RAW_RE = re.compile(
    rb"....\x08..\x91\x29\x00\x80\x52\x08\x01\xe9\xf8\x48\x00\x00\xb4\xc0\x03\x5f\xd6",
    re.S,
)
# Legacy replacement when +24 is NOP (1f2003d5)
ATOMIC_REPL_NOP_BODY = bytes.fromhex("090140f92a008052490000b4c0035fd60a0100f9")
# Compact replacement when +24 is not NOP and -16 is RET (c0035fd6):
# ldr x9,[x8]; mov w10,#1; str x10,[x8]; cbnz x9, -36
ATOMIC_REPL_COMPACT_BODY = bytes.fromhex("090140f92a0080520a0100f9e9feffb5")
NOP_INS = bytes.fromhex("1f2003d5")
RET_INS = bytes.fromhex("c0035fd6")

ATOMIC_PATCHED_RE = re.compile(
    rb"....\x08..\x91(?:" + re.escape(ATOMIC_REPL_NOP_BODY) + rb"|" + re.escape(ATOMIC_REPL_COMPACT_BODY) + rb")",
    re.S,
)

def find_all(data: Union[bytes, bytearray, memoryview], pattern: bytes) -> List[int]:
    matches = []
    pos = 0
    while True:
        pos = data.find(pattern, pos)
        if pos == -1:
            break
        matches.append(pos)
        pos += len(pattern)
    return matches

def apply(data: bytearray, verify: bool = False, dry_run: bool = False, allow_missing: bool = False) -> Tuple[bool, Dict[str, Any]]:
    raw_cpu = [m.start() for m in CPU_RAW_RE.finditer(data)]
    repl_cpu = find_all(data, REPLACEMENT_CPU)
    raw_atomic = [m.start() for m in ATOMIC_RAW_RE.finditer(data)]
    repl_atomic = [m.start() for m in ATOMIC_PATCHED_RE.finditer(data)]

    info = {
        "name": "failfast_cpu_and_atomic",
        "cpu_raw": [hex(x) for x in raw_cpu],
        "cpu_patched": [hex(x) for x in repl_cpu],
        "atomic_raw": [hex(x) for x in raw_atomic],
        "atomic_patched": [hex(x) for x in repl_atomic]
    }

    cpu_total = len(raw_cpu) + len(repl_cpu)
    atomic_total = len(raw_atomic) + len(repl_atomic)

    if (cpu_total == 0 or atomic_total == 0):
        if allow_missing:
            info["status"] = "skipped_missing"
            return True, info
        info["status"] = "missing_signature"
        return False, info

    if verify:
        v_ok = (len(raw_cpu) == 0 and len(repl_cpu) >= 1 and len(raw_atomic) == 0 and len(repl_atomic) >= 1)
        info["status"] = "verified" if v_ok else "unverified"
        return v_ok, info

    if len(raw_cpu) == 0 and len(raw_atomic) == 0:
        info["status"] = "already_patched"
        return True, info

    if not dry_run:
        for pos in raw_cpu:
            data[pos:pos + len(REPLACEMENT_CPU)] = REPLACEMENT_CPU
        for pos in raw_atomic:
            if data[pos + 24:pos + 28] == NOP_INS:
                data[pos + 8:pos + 28] = ATOMIC_REPL_NOP_BODY
            elif pos >= 16 and data[pos - 16:pos - 12] == RET_INS:
                data[pos + 8:pos + 24] = ATOMIC_REPL_COMPACT_BODY
            else:
                info["status"] = f"unsupported_atomic_layout_{hex(pos)}"
                return False, info
        info["status"] = "patched"
    else:
        info["status"] = "dry_run"

    return True, info
