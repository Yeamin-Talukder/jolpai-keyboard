# What desktop/linux/build.sh compiles in: an old enough system that the packages work on newer ones.
FROM ubuntu:22.04
ENV DEBIAN_FRONTEND=noninteractive
RUN apt-get update -qq && apt-get install -y -qq --no-install-recommends \
    cmake g++ ninja-build pkg-config libibus-1.0-dev libfcitx5core-dev libgtk-4-dev rpm file binutils && \
    rm -rf /var/lib/apt/lists/*
