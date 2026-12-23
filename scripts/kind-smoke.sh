#!/usr/bin/env bash
# Creates and destroys ONLY a fresh disposable local cluster. Never points at production.
set -euo pipefail
cluster="shopsense-smoke-$$"
context="kind-$cluster"
for command in kind kubectl docker curl; do command -v "$command" >/dev/null || { echo "Install $command first"; exit 1; }; done
if kind get clusters | grep -Fxq "$cluster"; then echo "Cluster already exists; refusing"; exit 1; fi
kind create cluster --name "$cluster" --wait 120s
pf=""
cleanup() {
  if [[ -n "$pf" ]]; then kill "$pf" 2>/dev/null || true; fi
  kind delete cluster --name "$cluster"
}
trap cleanup EXIT
k() { kubectl --context "$context" "$@"; }
docker build -t shopsense-backend:local backend
docker build -t shopsense-agent:local agent-service
docker build --build-arg VITE_API_BASE_URL= -t shopsense-frontend:local .
kind load docker-image --name "$cluster" shopsense-backend:local shopsense-agent:local shopsense-frontend:local
k create secret generic shopsense-secrets \
  --from-literal=DATABASE_URL=jdbc:postgresql://shopsense-db:5432/shopsense \
  --from-literal=DATABASE_USERNAME=shopsense --from-literal=DATABASE_PASSWORD=local-smoke-only \
  --from-literal=JWT_SECRET=isolated-smoke-test-secret-at-least-32-characters
k create deployment shopsense-db --image=postgres:16-alpine
k set env deployment/shopsense-db POSTGRES_DB=shopsense POSTGRES_USER=shopsense POSTGRES_PASSWORD=local-smoke-only
k expose deployment shopsense-db --port=5432
k rollout status deployment/shopsense-db --timeout=180s
for i in $(seq 1 60); do
  if k exec deployment/shopsense-db -- pg_isready -U shopsense >/dev/null 2>&1; then break; fi
  sleep 2
done
k exec deployment/shopsense-db -- pg_isready -U shopsense
k apply -f deploy/kubernetes/shopsense.yaml
for name in shopsense-backend shopsense-agent shopsense-frontend; do k rollout status deployment/"$name" --timeout=300s; done
k port-forward --address 127.0.0.1 service/shopsense-backend 18080:8080 >/tmp/"$cluster"-port-forward.log 2>&1 &
pf=$!
for i in $(seq 1 30); do
  if curl -fsS http://127.0.0.1:18080/actuator/health >/dev/null; then break; fi
  sleep 2
done
curl --fail --show-error --silent 'http://127.0.0.1:18080/api/products?size=1'
curl --fail --show-error --silent 'http://127.0.0.1:18080/api/ai/engineering/shortlist?category=electronics&budget=10000'
echo
echo "Kubernetes catalog and LangGraph smoke test passed."
