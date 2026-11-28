FROM node:24-alpine
WORKDIR /app
COPY package.json package-lock.json ./
RUN npm ci --omit=dev
COPY src ./src
COPY scripts ./scripts
COPY db.seed.json ./
ENV BLING_MOCK_HOST=0.0.0.0 \
    BLING_MOCK_PORT=3002 \
    BLING_MOCK_DB_PATH=/data/db.json
EXPOSE 3002
CMD ["node", "src/server.mjs"]
