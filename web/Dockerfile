# Etapa 1: Build del frontend con Vite
FROM node:20-alpine AS build

WORKDIR /app

# Copiar package.json primero para aprovechar el cache de Docker
COPY package.json package-lock.json* ./
RUN npm ci

# Copiar el resto del código y construir
COPY . .
RUN npm run build

# Etapa 2: Servir con Nginx
FROM nginx:alpine

# Eliminar la configuración por defecto de Nginx
RUN rm -rf /etc/nginx/conf.d/default.conf

# Configurar Nginx para SPA (rewrites a index.html)
COPY nginx.conf /etc/nginx/conf.d/default.conf

# Copiar los archivos construidos desde la etapa de build
COPY --from=build /app/dist /usr/share/nginx/html

# Puerto del servidor
EXPOSE 80

# Comando de inicio
CMD ["nginx", "-g", "daemon off;"]
