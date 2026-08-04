# syntax=docker/dockerfile:1

# ---- Build Angular SPA ----
# node:22 is compatible with Angular 21; alpine3.23 aligns OS with backend runtime.
FROM node:22-alpine3.23 AS build

WORKDIR /app

COPY package.json package-lock.json ./
RUN npm ci

COPY . .
RUN npm run build

# ---- Serve with nginx ----
# Was nginx:1.27-alpine (Alpine 3.21.x → OpenSSL CRITICAL + many HIGH).
# Pin stable nginx on Alpine 3.23 to clear base-image CVEs without touching the SPA.
FROM nginx:1.28.3-alpine3.23 AS runtime

# Apply any package fixes published after this image digest was built.
RUN apk upgrade --no-cache

COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist/3mb-events/browser /usr/share/nginx/html

EXPOSE 80

HEALTHCHECK --interval=30s --timeout=3s --start-period=5s --retries=3 \
  CMD wget -qO- http://127.0.0.1/health || exit 1

CMD ["nginx", "-g", "daemon off;"]
