FROM python:3.11-slim

WORKDIR /app

# Install system dependencies for Tkinter (although running GUI from container requires X11)
RUN apt-get update && apt-get install -y \
    python3-tk \
    tk-dev \
    && rm -rf /var/lib/apt/lists/*

# Install Python dependencies
# We just need requests and flask according to the error logs and functionality.
RUN pip install --no-cache-dir requests flask

# Copy the simulator script and any local files
COPY cabinet_simulator.py .
COPY mock_db.json .

# Set environment variable to point to the docker-compose backend service by default
ENV BACKEND_URL=http://backend_api:8080

# Command to run the simulator
CMD ["python", "cabinet_simulator.py"]
