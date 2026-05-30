FROM python:3.12-slim

WORKDIR /app

COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt

COPY export_shipments.py .

RUN useradd --uid 1000 --create-home exporter \
    && mkdir -p /exports \
    && chown -R 1000:1000 /app /exports

USER 1000

CMD ["python", "export_shipments.py"]