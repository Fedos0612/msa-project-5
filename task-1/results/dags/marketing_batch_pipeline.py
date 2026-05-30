from __future__ import annotations

import json
from datetime import datetime, timedelta
from pathlib import Path

import pandas as pd
import psycopg2

from airflow import DAG
from airflow.operators.empty import EmptyOperator
from airflow.operators.email import EmailOperator
from airflow.operators.python import BranchPythonOperator, PythonOperator
from airflow.utils.email import send_email
from airflow.utils.trigger_rule import TriggerRule


DATA_DIR = Path("/opt/airflow/data")
OUTPUT_DIR = DATA_DIR / "output"

CSV_PATH = DATA_DIR / "delivery_statuses.csv"
DELIVERY_SUMMARY_PATH = OUTPUT_DIR / "delivery_summary.csv"
ORDERS_DATASET_PATH = OUTPUT_DIR / "orders_payments_users.csv"
QUALITY_REPORT_PATH = OUTPUT_DIR / "quality_report.json"
EXTENDED_REPORT_PATH = OUTPUT_DIR / "marketing_extended_report.csv"
BASIC_REPORT_PATH = OUTPUT_DIR / "marketing_basic_report.csv"

REPORT_EMAIL = "marketing-team@example.com"


def failure_email_callback(context):
    dag_id = context["dag"].dag_id
    task_id = context["task_instance"].task_id
    run_id = context["run_id"]
    exception = context.get("exception")

    subject = f"[Airflow Task1] Pipeline failed: {dag_id}"
    html_content = f"""
    <h3>Pipeline failed</h3>
    <p><b>DAG:</b> {dag_id}</p>
    <p><b>Task:</b> {task_id}</p>
    <p><b>Run:</b> {run_id}</p>
    <p><b>Error:</b> {exception}</p>
    <p>Check Airflow logs for details.</p>
    """

    send_email(
        to=REPORT_EMAIL,
        subject=subject,
        html_content=html_content,
    )


default_args = {
    "owner": "data-platform-team",
    "depends_on_past": False,
    "email": [REPORT_EMAIL],
    "email_on_failure": True,
    "email_on_retry": True,
    "retries": 2,
    "retry_delay": timedelta(seconds=20),
    "on_failure_callback": failure_email_callback,
}


def extract_delivery_statuses():
    OUTPUT_DIR.mkdir(parents=True, exist_ok=True)

    delivery_df = pd.read_csv(CSV_PATH)

    if delivery_df.empty:
        raise ValueError("CSV source is empty. Pipeline cannot continue.")

    required_columns = {"order_id", "delivery_status", "delivery_city", "updated_at"}
    missing_columns = required_columns.difference(delivery_df.columns)

    if missing_columns:
        raise ValueError(f"CSV source has missing columns: {sorted(missing_columns)}")

    summary = (
        delivery_df.groupby("delivery_status", as_index=False)
        .agg(order_count=("order_id", "count"))
        .sort_values("delivery_status")
    )

    summary.to_csv(DELIVERY_SUMMARY_PATH, index=False)

    total_orders = int(delivery_df["order_id"].nunique())
    delivered_orders = int((delivery_df["delivery_status"] == "delivered").sum())
    delivered_share = round(delivered_orders / total_orders, 4)

    return {
        "total_orders_in_csv": total_orders,
        "delivered_orders": delivered_orders,
        "delivered_share": delivered_share,
        "delivery_summary_path": str(DELIVERY_SUMMARY_PATH),
    }


def extract_orders_payments_users():
    OUTPUT_DIR.mkdir(parents=True, exist_ok=True)

    connection = psycopg2.connect(
        host="source-postgres",
        port=5432,
        dbname="marketing",
        user="marketing",
        password="marketing",
    )

    query = """
        SELECT
            o.order_id,
            o.user_id,
            u.full_name,
            u.segment,
            u.registration_date,
            o.order_status,
            o.order_amount,
            o.created_at,
            p.payment_status,
            p.paid_amount,
            p.paid_at
        FROM orders o
        JOIN users_extended u ON u.user_id = o.user_id
        LEFT JOIN payments p ON p.order_id = o.order_id
        ORDER BY o.order_id;
    """

    orders_df = pd.read_sql_query(query, connection)
    connection.close()

    if orders_df.empty:
        raise ValueError("PostgreSQL source returned no rows. Pipeline cannot continue.")

    orders_df.to_csv(ORDERS_DATASET_PATH, index=False)

    total_orders = int(orders_df["order_id"].nunique())
    paid_orders = int((orders_df["payment_status"] == "paid").sum())
    total_revenue = float(orders_df.loc[orders_df["payment_status"] == "paid", "paid_amount"].sum())
    paid_share = round(paid_orders / total_orders, 4)

    return {
        "total_orders_in_postgres": total_orders,
        "paid_orders": paid_orders,
        "paid_share": paid_share,
        "total_revenue": total_revenue,
        "orders_dataset_path": str(ORDERS_DATASET_PATH),
    }


def analyze_quality(**context):
    delivery_stats = context["ti"].xcom_pull(task_ids="extract_delivery_statuses")
    orders_stats = context["ti"].xcom_pull(task_ids="extract_orders_payments_users")

    delivered_share = float(delivery_stats["delivered_share"])
    paid_share = float(orders_stats["paid_share"])
    total_revenue = float(orders_stats["total_revenue"])

    quality_score = round((delivered_share + paid_share) / 2, 4)

    report = {
        "run_at": datetime.utcnow().isoformat(),
        "source_volume": {
            "csv_orders": delivery_stats["total_orders_in_csv"],
            "postgres_orders": orders_stats["total_orders_in_postgres"],
        },
        "business_metrics": {
            "delivered_share": delivered_share,
            "paid_share": paid_share,
            "total_revenue": total_revenue,
            "quality_score": quality_score,
        },
        "decision_rule": {
            "extended_report_condition": "quality_score >= 0.75 and total_revenue >= 30000",
            "actual_result": quality_score >= 0.75 and total_revenue >= 30000,
        },
    }

    with open(QUALITY_REPORT_PATH, "w", encoding="utf-8") as file:
        json.dump(report, file, ensure_ascii=False, indent=2)

    return report


def choose_report_branch(**context):
    report = context["ti"].xcom_pull(task_ids="analyze_quality")

    quality_score = float(report["business_metrics"]["quality_score"])
    total_revenue = float(report["business_metrics"]["total_revenue"])

    if quality_score >= 0.75 and total_revenue >= 30000:
        return "build_extended_report"

    return "build_basic_report"


def build_extended_report():
    orders_df = pd.read_csv(ORDERS_DATASET_PATH)
    delivery_df = pd.read_csv(CSV_PATH)

    final_df = orders_df.merge(delivery_df, on="order_id", how="left")

    segment_report = (
        final_df.groupby("segment", as_index=False)
        .agg(
            orders=("order_id", "count"),
            paid_orders=("payment_status", lambda x: int((x == "paid").sum())),
            delivered_orders=("delivery_status", lambda x: int((x == "delivered").sum())),
            revenue=("paid_amount", "sum"),
            avg_order_amount=("order_amount", "mean"),
        )
        .sort_values("revenue", ascending=False)
    )

    segment_report.to_csv(EXTENDED_REPORT_PATH, index=False)

    return {
        "report_type": "extended",
        "report_path": str(EXTENDED_REPORT_PATH),
    }


def build_basic_report():
    orders_df = pd.read_csv(ORDERS_DATASET_PATH)

    basic_report = pd.DataFrame(
        [
            {
                "metric": "orders",
                "value": int(orders_df["order_id"].nunique()),
            },
            {
                "metric": "paid_orders",
                "value": int((orders_df["payment_status"] == "paid").sum()),
            },
            {
                "metric": "revenue",
                "value": float(orders_df["paid_amount"].sum()),
            },
        ]
    )

    basic_report.to_csv(BASIC_REPORT_PATH, index=False)

    return {
        "report_type": "basic",
        "report_path": str(BASIC_REPORT_PATH),
    }


with DAG(
    dag_id="marketing_batch_pipeline_poc",
    description="Task1 POC: batch data processing pipeline with branching, retries and email notifications",
    default_args=default_args,
    start_date=datetime(2026, 5, 1),
    schedule_interval=None,
    catchup=False,
    tags=["task1", "batch-processing", "poc"],
) as dag:

    start = EmptyOperator(task_id="start")

    extract_delivery_statuses_task = PythonOperator(
        task_id="extract_delivery_statuses",
        python_callable=extract_delivery_statuses,
    )

    extract_orders_payments_users_task = PythonOperator(
        task_id="extract_orders_payments_users",
        python_callable=extract_orders_payments_users,
    )

    analyze_quality_task = PythonOperator(
        task_id="analyze_quality",
        python_callable=analyze_quality,
    )

    choose_report_branch_task = BranchPythonOperator(
        task_id="choose_report_branch",
        python_callable=choose_report_branch,
    )

    build_extended_report_task = PythonOperator(
        task_id="build_extended_report",
        python_callable=build_extended_report,
    )

    build_basic_report_task = PythonOperator(
        task_id="build_basic_report",
        python_callable=build_basic_report,
    )

    send_success_email_task = EmailOperator(
        task_id="send_success_email",
        to=REPORT_EMAIL,
        subject="[Airflow Task1] Marketing batch pipeline completed successfully",
        html_content="""
        <h3>Marketing batch pipeline completed successfully</h3>
        <p>The pipeline read data from CSV and PostgreSQL, analyzed data quality, applied branching logic and generated a report.</p>
        <p>Generated files are available in the container directory: <b>/opt/airflow/data/output</b></p>
        <ul>
            <li>delivery_summary.csv</li>
            <li>orders_payments_users.csv</li>
            <li>quality_report.json</li>
            <li>marketing_extended_report.csv or marketing_basic_report.csv</li>
        </ul>
        """,
        trigger_rule=TriggerRule.NONE_FAILED_MIN_ONE_SUCCESS,
    )

    finish = EmptyOperator(
        task_id="finish",
        trigger_rule=TriggerRule.NONE_FAILED_MIN_ONE_SUCCESS,
    )

    start >> [extract_delivery_statuses_task, extract_orders_payments_users_task]
    [extract_delivery_statuses_task, extract_orders_payments_users_task] >> analyze_quality_task
    analyze_quality_task >> choose_report_branch_task
    choose_report_branch_task >> [build_extended_report_task, build_basic_report_task]
    [build_extended_report_task, build_basic_report_task] >> send_success_email_task >> finish