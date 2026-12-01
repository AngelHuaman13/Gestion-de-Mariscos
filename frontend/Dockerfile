FROM nginx:1.30-alpine

ENV BACKEND_URL=http://backend:8080

RUN rm -f /etc/nginx/conf.d/default.conf /usr/share/nginx/html/*
COPY frontend/nginx/default.conf.template /etc/nginx/templates/default.conf.template

COPY backend/gestionhotelesbackend/src/main/resources/static/ /usr/share/nginx/html/

EXPOSE 80

HEALTHCHECK --interval=15s --timeout=5s --start-period=10s --retries=3 \
  CMD wget -q -O /dev/null http://127.0.0.1/healthz || exit 1