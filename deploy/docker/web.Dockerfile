# syntax=docker/dockerfile:1
FROM --platform=$BUILDPLATFORM node:22-alpine AS build
WORKDIR /app
COPY package.json package-lock.json ./
COPY frontend/package.json ./frontend/package.json
RUN --mount=type=cache,target=/root/.npm npm ci --no-audit --no-fund
COPY frontend ./frontend
COPY deploy/docker/check-source-copies.cjs ./check-source-copies.cjs
RUN node check-source-copies.cjs
ENV VITE_API_MODE=http VITE_API_BASE_URL=/api/v1
# Same compiler/bundler as package.json; source archives have no Git index for npm's prebuild hook.
RUN cd frontend && ../node_modules/.bin/tsc -b && ../node_modules/.bin/vite build

FROM nginx:1.28-alpine
COPY --from=build /app/frontend/dist /usr/share/nginx/html
COPY deploy/docker/nginx.conf /etc/nginx/nginx.conf
USER nginx
EXPOSE 8080
ENTRYPOINT ["nginx"]
CMD ["-g", "daemon off;"]
