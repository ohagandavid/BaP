# The Lisp sandbox: SBCL from Debian. BaP builds it as bap-sandbox-lisp the first time a player runs Lisp.
FROM debian:stable-slim
RUN apt-get update && apt-get install -y --no-install-recommends sbcl && rm -rf /var/lib/apt/lists/*
