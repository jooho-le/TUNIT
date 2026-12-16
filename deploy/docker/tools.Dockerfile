FROM node:22-alpine
WORKDIR /tools
COPY deploy/docker/init-secrets.cjs deploy/docker/check.cjs /tools/
RUN mkdir /results && chown node:node /results
USER node
CMD ["node", "/tools/check.cjs", "verify"]
