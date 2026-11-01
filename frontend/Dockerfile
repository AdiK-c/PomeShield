# =============================================================================
# Stage 1: Build React/Vite Application
# =============================================================================
FROM node:20-alpine AS builder

WORKDIR /app

# Copy dependency definitions and install cleanly
COPY package*.json ./
RUN npm ci

# Copy source and build production bundle
COPY . .
# Set build-time API base URL for reverse proxy routing through /api/v1
ENV VITE_API_BASE_URL=/api/v1
RUN npm run build

# =============================================================================
# Stage 2: Serve Bundle via Nginx
# =============================================================================
FROM nginx:1.25-alpine

LABEL maintainer="PomeShield Team"
LABEL description="PomeShield Production Frontend Web Interface"

# Remove default Nginx site configuration
RUN rm -rf /etc/nginx/conf.d/*

# Copy custom Nginx reverse proxy configuration
COPY nginx.conf /etc/nginx/conf.d/default.conf

# Copy built static assets from builder stage
COPY --from=builder /app/dist /usr/share/nginx/html

EXPOSE 80

HEALTHCHECK --interval=30s --timeout=5s --start-period=10s --retries=3 \
  CMD wget -q -O - http://127.0.0.1/healthz > /dev/null || exit 1

CMD ["nginx", "-g", "daemon off;"]
