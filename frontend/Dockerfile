# Frontend construido y servido por nginx: igual que el Static Site de Render, que también
# sirve los archivos ya construidos. Para desarrollar con recarga en vivo usa `npm run dev`.

# --- Etapa de compilación ---
FROM node:24-alpine AS build
WORKDIR /app

# Primero solo las dependencias, para cachearlas
COPY package.json package-lock.json ./
RUN npm ci

COPY . .
# Vite escribe la dirección del backend dentro del JS al construir.
ARG VITE_API_URL=http://localhost:8080
ENV VITE_API_URL=$VITE_API_URL
RUN npm run build

# --- Etapa de ejecución ---
FROM nginx:1.29-alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist /usr/share/nginx/html
EXPOSE 80
