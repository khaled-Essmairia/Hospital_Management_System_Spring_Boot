# Deploy on Kubernetes

```bash
docker build -t hospital-management:1.0 .
minikube image load hospital-management:1.0      # or push to a registry and edit the image in k8s/app.yaml
kubectl apply -f k8s/secret.yaml
kubectl apply -f k8s/mysql.yaml
kubectl apply -f k8s/app.yaml
kubectl get pods -w
minikube service hospital --url
```

Edit the passwords in `k8s/secret.yaml` first and never commit real values.
