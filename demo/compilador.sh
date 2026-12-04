#!/bin/bash
# Uso: ./compilador.sh [archivo.cpp]   (por defecto: ejemplo_correcto.cpp)
set -e
ARCHIVO="${1:-ejemplo_correcto.cpp}"

echo "Compilando el proyecto con Maven..."
mvn -q clean package

echo "Ejecutando el compilador sobre: $ARCHIVO"
java -jar target/demo-1.0-jar-with-dependencies.jar "$ARCHIVO"
