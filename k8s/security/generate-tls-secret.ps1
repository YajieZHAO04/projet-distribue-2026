# Generate a self-signed TLS certificate and create the K8s TLS secret
param(
    [string]$HostName = "car-rental.local",
    [string]$Namespace = "car-rental",
    [string]$SecretName = "car-rental-tls"
)

$ErrorActionPreference = "Stop"
$certDir = Join-Path $PSScriptRoot "certs"
New-Item -ItemType Directory -Force -Path $certDir | Out-Null

$keyFile = Join-Path $certDir "tls.key"
$crtFile = Join-Path $certDir "tls.crt"

if (-not (Get-Command openssl -ErrorAction SilentlyContinue)) {
    Write-Error "openssl not found. Install OpenSSL or run this script from Git Bash."
}

openssl req -x509 -nodes -days 365 -newkey rsa:2048 `
    -keyout $keyFile `
    -out $crtFile `
    -subj "/CN=$HostName/O=MLSD Car Rental" `
    -addext "subjectAltName=DNS:$HostName,DNS:localhost"

kubectl create namespace $Namespace --dry-run=client -o yaml | kubectl apply -f -
kubectl -n $Namespace create secret tls $SecretName `
    --key $keyFile `
    --cert $crtFile `
    --dry-run=client -o yaml | kubectl apply -f -

Write-Host "Created TLS secret: $Namespace/$SecretName"
