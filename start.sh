#!/usr/bin/env bash
set -e

cd "$(dirname "$0")/stockflow"
./mvnw spring-boot:run
