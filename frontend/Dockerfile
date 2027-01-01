# syntax=docker/dockerfile:1

# ---- Build Angular SPA ----
# node:22 is compatible with Angular 21; alpine3.23 aligns OS with backend runtime.
FROM node:22-alpine3.23 AS build

WORKDIR /app

COPY package.json package-lock.json ./
RUN npm ci

COPY . .
RUN npm run build

# ---- Serve with nginx (Alpine package, not official nginx image) ----
# Official nginx:*-alpine pins optional modules to an older nginx apk revision,
# which blocks security upgrades and left the web container crash-looping after
# apk del/upgrade. A plain Alpine runtime installs the patched nginx from the
# distro repos (1.28.3-r6+) without those module pins.
FROM alpine:3.23 AS runtime

RUN apk upgrade --no-cache \
    && apk add --no-cache nginx \
    && mkdir -p /usr/share/nginx/html /run/nginx \
    && rm -f /etc/nginx/http.d/default.conf

COPY nginx.main.conf /etc/nginx/nginx.conf
COPY nginx.conf /etc/nginx/http.d/default.conf
COPY --from=build /app/dist/3mb-events/browser /usr/share/nginx/html

EXPOSE 80

HEALTHCHECK --interval=30s --timeout=3s --start-period=5s --retries=3 \
  CMD wget -qO- http://127.0.0.1/health || exit 1

CMD ["nginx", "-g", "daemon off;"]
