FROM python:3.12-slim
WORKDIR /app
COPY relay.py .
USER 65534:65534
EXPOSE 45882
CMD ["python", "-u", "relay.py"]