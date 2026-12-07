import ctypes
import os
import tempfile

libc = ctypes.CDLL(None, use_errno=True)
for directory in (os.getcwd(), tempfile.gettempdir()):
    with tempfile.TemporaryFile(dir=directory) as file:
        result = ctypes.create_string_buffer(256)
        status = libc.syscall(332, file.fileno(), b"", 0x1000, 0x7ff, result)
        print("[jitpack-statx]", directory, "status=", status,
              "errno=", ctypes.get_errno(), "mask=", hex(ctypes.c_uint.from_buffer(result).value))
