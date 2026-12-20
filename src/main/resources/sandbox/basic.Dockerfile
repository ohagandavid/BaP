# The BASIC sandbox: Yabasic from Debian. BaP builds it as bap-sandbox-basic the first time a player runs BASIC.
FROM debian:stable-slim
RUN apt-get update && apt-get install -y --no-install-recommends yabasic && rm -rf /var/lib/apt/lists/*
