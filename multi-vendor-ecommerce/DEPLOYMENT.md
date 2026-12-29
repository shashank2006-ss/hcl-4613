# Deploying Multi-Vendor E-Commerce on AWS EC2 (and Optional Netlify)

## 1. Launch an AWS EC2 Instance
- **AMI:** Ubuntu 24.04 LTS (`x86_64`)
- **Instance Type:** `t3.large` (2 vCPU, **8 GB RAM**) with **30 GB gp3** storage
- **Security Group:**
  - `22` (SSH): Your IP
  - `80` (HTTP) & `443` (HTTPS): `0.0.0.0/0`
  - Keep `3306`, `8761`, and `8081–8090` closed to the public internet.

## 2. Install Docker & Add 2 GB Swap on EC2
```bash
sudo apt update && sudo apt install -y docker.io docker-compose-v2 git
sudo systemctl enable --now docker
sudo usermod -aG docker ubuntu
# Log out and SSH back in so docker runs without sudo

sudo fallocate -l 2G /swapfile && sudo chmod 600 /swapfile
sudo mkswap /swapfile && sudo swapon /swapfile
echo '/swapfile none swap sw 0 0' | sudo tee -a /etc/fstab
```

## 3. Configure `.env` & Start Everything
```bash
git clone https://github.com/shashank2006-ss/hcl-4613.git
cd hcl-4613/multi-vendor-ecommerce
cp .env.example .env
nano .env   # Replace YOUR_EC2_PUBLIC_IP, DB_PASSWORD, JWT_SECRET, BOOTSTRAP_ADMIN_PASSWORD

docker compose up -d --build
```
Wait ~60–90 seconds for all 12 services to register with Eureka, then open **`http://YOUR_EC2_PUBLIC_IP`**.

### Useful Commands
```bash
docker compose ps
docker compose logs -f auth-service   # Check dev OTP codes if MAIL_USERNAME is empty
docker compose logs -f api-gateway
```

## 4. Optional: Separate Frontend on Netlify
If you host `frontend/` on **Netlify** instead of the `frontend` container on EC2:
1. Netlify settings:
   - **Base directory:** `multi-vendor-ecommerce/frontend`
   - **Build command:** `npm run build`
   - **Publish directory:** `dist`
   - **Environment variable:** `VITE_API_BASE_URL=https://api.yourdomain.com`
2. In EC2 `.env`:
   - `FRONTEND_ORIGIN=https://your-site.netlify.app`
   - `OAUTH2_FRONTEND_REDIRECT_URI=https://your-site.netlify.app/oauth2/callback`
   - `PUBLIC_GATEWAY_URL=https://api.yourdomain.com`
   - Set Google/GitHub OAuth redirect URI to `https://api.yourdomain.com/login/oauth2/code/google` (and `/github`).
