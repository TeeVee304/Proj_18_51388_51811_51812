FROM python:3.11-slim

WORKDIR /app

# Install dependencies
RUN pip install --no-cache-dir flask

# Copy the simulator script
COPY gate_simulator.py .

# Pasta de persistência do cache offline — montada como volume no docker-compose
RUN mkdir -p /app/data

# Variáveis de ambiente com valores por defeito
ENV PORT=5001
ENV CACHE_FILE_PATH=/app/data/gate_cache.json
ENV CACHE_TTL_HOURS=8

# Command to run the simulator
CMD ["python", "gate_simulator.py"]
