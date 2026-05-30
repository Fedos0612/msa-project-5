import json
import os
import secrets
import sys
import urllib.request
from datetime import datetime, timezone


def generate_traceparent() -> str:
    trace_id = secrets.token_hex(16)
    span_id = secrets.token_hex(8)
    return f"00-{trace_id}-{span_id}-01"


def main() -> int:
    api_url = os.getenv(
        "BATCH_API_URL",
        "http://localhost:8082/api/batch/product-loyalty/run",
    )

    traceparent = generate_traceparent()

    request = urllib.request.Request(
        api_url,
        data=b"",
        method="POST",
        headers={
            "Content-Type": "application/json",
            "traceparent": traceparent,
            "X-Client-Name": "task6-python-trigger-client",
        },
    )

    print("Task6 API client started")
    print(f"Timestamp: {datetime.now(timezone.utc).isoformat()}")
    print(f"API URL: {api_url}")
    print(f"traceparent: {traceparent}")

    try:
        with urllib.request.urlopen(request, timeout=30) as response:
            body = response.read().decode("utf-8")
            print(f"HTTP status: {response.status}")
            print("Response:")
            print(json.dumps(json.loads(body), indent=2, ensure_ascii=False))
            return 0

    except Exception as error:
        print("API client failed", file=sys.stderr)
        print(str(error), file=sys.stderr)
        return 1


if __name__ == "__main__":
    sys.exit(main())
