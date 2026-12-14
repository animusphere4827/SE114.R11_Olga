# ---- Build ----
FROM node:22-alpine AS build
WORKDIR /app
COPY package.json package-lock.json ./
COPY prisma ./prisma
COPY prisma.config.ts ./
# prisma generate (postinstall) doc tsconfig de sinh client CommonJS, import khong duoi .ts
COPY tsconfig*.json ./
RUN npm ci
COPY . .
RUN npm run build && npm prune --omit=dev

# ---- Chạy ----
FROM node:22-alpine
WORKDIR /app
ENV NODE_ENV=production
COPY --from=build /app/package.json ./
COPY --from=build /app/node_modules ./node_modules
COPY --from=build /app/dist ./dist
COPY --from=build /app/prisma ./prisma
COPY --from=build /app/prisma.config.ts ./
USER node
EXPOSE 3000
CMD ["npm", "run", "start:migrate"]
