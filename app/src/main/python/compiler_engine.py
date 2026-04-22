import io
import traceback
from contextlib import redirect_stdout, redirect_stderr


def run_user_code(code: str):
    stdout_buf = io.StringIO()
    stderr_buf = io.StringIO()

    safe_globals = {
        "__name__": "__main__",
    }

    try:
        with redirect_stdout(stdout_buf), redirect_stderr(stderr_buf):
            exec(code, safe_globals, safe_globals)
    except Exception:
        stderr_buf.write(traceback.format_exc())

    return [stdout_buf.getvalue().rstrip(), stderr_buf.getvalue().rstrip()]
