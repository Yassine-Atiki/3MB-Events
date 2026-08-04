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

# Official image ships nginx 1.28.3-r1 + optional modules pinned to that revision.
# Alpine 3.23 has patched nginx >= 1.28.3-r6 (CVE-2026-42055 / 42533 / 49975 / 60005 / 9256).
# Drop unused modules (SPA static + reverse-proxy only) so apk can upgrade nginx cleanly.
RUN apk update \
    && apk upgrade --no-cache \
    && apk del \
         nginx-module-acme \
         nginx-module-geoip \
         nginx-module-image-filter \
         nginx-module-njs \
         nginx-module-xslt \
    && apk add --no-cache --upgrade "nginx>=1.28.3-r6"

COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist/3mb-events/browser /usr/share/nginx/html

EXPOSE 80

HEALTHCHECK --interval=30s --timeout=3s --start-period=5s --retries=3 \
  CMD wget -qO- http://127.0.0.1/health || exit 1

CMD ["nginx", "-g", "daemon off;"]
