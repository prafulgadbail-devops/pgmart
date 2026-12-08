# ---------- STAGE 1: BUILD REACT APPLICATION ----------
FROM node:22-alpine AS build

WORKDIR /app

COPY package*.json ./
RUN npm ci

COPY . .
RUN npm run build


# ---------- STAGE 2: RUN REACT APPLICATION ----------
FROM nginx:alpine AS run

ENV GATEWAY_URL=http://gateway-service:8080
ENV NGINX_ENVSUBST_FILTER=GATEWAY_
COPY nginx.conf.template /etc/nginx/templates/default.conf.template
COPY --from=build /app/dist /usr/share/nginx/html

EXPOSE 80

CMD ["nginx", "-g", "daemon off;"]