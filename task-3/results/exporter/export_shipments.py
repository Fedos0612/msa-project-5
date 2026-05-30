import os
import sys
from datetime import datetime
from pathlib import Path

import psycopg2


def get_required_env(name: str) -> str:
    value = os.getenv(name)
    if value is None or value.strip() == "":
        raise ValueError(f"Required environment variable {name} is not set")
    return value


def main() -> int:
    db_host = get_required_env("DB_HOST")
    db_port = int(get_required_env("DB_PORT"))
    db_name = get_required_env("DB_NAME")
    db_user = get_required_env("DB_USER")
    db_password = get_required_env("DB_PASSWORD")

    export_dir = Path(os.getenv("EXPORT_DIR", "/exports"))
    export_file_prefix = os.getenv("EXPORT_FILE_PREFIX", "shipments_export")

    export_sql = os.getenv(
        "EXPORT_SQL",
        """
        SELECT
            shipment_id,
            client_id,
            driver_id,
            vehicle_id,
            status,
            origin_city,
            destination_city,
            cargo_weight_kg,
            created_at,
            updated_at
        FROM shipments
        ORDER BY shipment_id
        """,
    ).strip().rstrip(";")

    export_dir.mkdir(parents=True, exist_ok=True)

    run_timestamp = datetime.utcnow().strftime("%Y%m%d_%H%M%S")
    export_file = export_dir / f"{export_file_prefix}_{run_timestamp}.csv"

    print("Starting daily shipments export")
    print(f"Database host: {db_host}")
    print(f"Database name: {db_name}")
    print(f"Export directory: {export_dir}")
    print(f"Export file: {export_file}")

    connection = None

    try:
        connection = psycopg2.connect(
            host=db_host,
            port=db_port,
            dbname=db_name,
            user=db_user,
            password=db_password,
            connect_timeout=15,
        )

        with connection.cursor() as cursor:
            cursor.execute("SELECT COUNT(*) FROM shipments")
            row_count = cursor.fetchone()[0]
            print(f"Rows in source table shipments: {row_count}")

            copy_sql = f"""
            COPY (
                {export_sql}
            )
            TO STDOUT
            WITH CSV HEADER
            """

            with export_file.open("w", encoding="utf-8", newline="") as file:
                cursor.copy_expert(copy_sql, file)

        file_size_bytes = export_file.stat().st_size

        if file_size_bytes == 0:
            raise RuntimeError("Export file was created, but it is empty")

        print("Shipments export completed successfully")
        print(f"Created file: {export_file}")
        print(f"File size bytes: {file_size_bytes}")
        print(f"Exported rows expected: {row_count}")

        return 0

    except Exception as error:
        print("Shipments export failed", file=sys.stderr)
        print(str(error), file=sys.stderr)
        return 1

    finally:
        if connection is not None:
            connection.close()
            print("Database connection closed")


if __name__ == "__main__":
    sys.exit(main())