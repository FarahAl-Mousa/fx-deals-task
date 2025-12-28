.PHONY: help build test coverage up down clean logs k6

help:
	echo "FX Deals - Available Commands:"
	echo "  make build        - Build the application"
	echo "  make test         - Run all tests"
	echo "  make coverage     - Run tests with coverage report"
	echo "  make up           - Start application with Docker Compose"
	echo "  make down         - Stop Docker Compose services"
	echo "  make clean        - Clean build artifacts"
	echo "  make k6           - Run K6 performance tests (requires app running)"

build:
	mvn clean package -DskipTests

test:
	mvn test

coverage:
	mvn verify
	echo "Coverage report: target/site/jacoco/index.html"

up:
	docker-compose up --build -d

down:
	docker-compose down -v

clean:
	mvn clean
	docker-compose down -v --rmi local 2>/dev/null || true

k6:
	k6 run k6/performance-test.js

