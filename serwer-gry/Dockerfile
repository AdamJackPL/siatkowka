FROM node:22-alpine
WORKDIR /app
COPY package.json package-lock.json ./
RUN npm ci --omit=dev --no-audit --no-fund
COPY server.js konta.js ./
RUN mkdir -p /app/dane && chown node:node /app/dane
USER node
EXPOSE 9000
CMD ["node", "server.js"]
