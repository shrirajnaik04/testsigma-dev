# Stage 1: Build Angular app
FROM node:18.19.0-alpine AS builder

WORKDIR /app

# Copy package files
COPY package*.json ./

# Install dependencies
RUN npm ci --legacy-peer-deps

# Copy source code
COPY . .

# Set OpenSSL legacy provider for webpack compatibility
ENV NODE_OPTIONS=--openssl-legacy-provider

# Build production version
RUN npm run build -- --configuration=docker

# Stage 2: Serve with nginx
FROM nginx:alpine

# Copy built assets from builder (testsigma-angular subfolder)
COPY --from=builder /app/dist/testsigma-angular /usr/share/nginx/html

# Copy custom nginx config for SPA routing
RUN echo 'server { \
  listen 80; \
  server_name localhost; \
  root /usr/share/nginx/html; \
  index index.html; \
  location / { \
  try_files $uri $uri/ /index.html; \
  } \
  }' > /etc/nginx/conf.d/default.conf

EXPOSE 80

CMD ["nginx", "-g", "daemon off;"]
