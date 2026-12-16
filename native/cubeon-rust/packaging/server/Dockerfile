# cubeon-server in a container (docs/server.md, section 3). Build context: the repository root:
#   docker build -f packaging/server/Dockerfile -t cubeon-server .
#
# The image holds none of Minecraft's files. Prepare them on the host from your own Minecraft 26.3
# (cubeon-prepare --prepare, see packaging/PLAY.txt) and mount the folder it writes, read-only:
#   docker run -d --name cubeon -p 25565:25565 --stop-timeout 180 \
#     -v cubeon-data:/data \
#     -v /path/to/.local/cubeon-client/26.3:/opt/cubeon/.local/cubeon-client/26.3:ro \
#     -e CUBEON_EULA=true -e CUBEON_WHITELIST=true -e CUBEON_PLAYERS=Alex,Steve -e CUBEON_OP=Alex \
#     cubeon-server
#
# CUBEON_EULA=true accepts the Minecraft EULA (https://aka.ms/MinecraftEULA) for this server. The first
# start writes /data/server.toml from CUBEON_* (EULA, WORLD, SEED, PORT, WHITELIST, PLAYERS, OP); later
# starts use the file. Manage it with `docker exec cubeon cubeon-server status|cmd|backup|logs ...`.
FROM rust:1-slim-bookworm AS build
WORKDIR /src
COPY . .
# Optional override for builds from a gitless source archive; git clones resolve HEAD from .git.
ARG CUBEON_GAME_BUILD_ID
# The server build of the game (no sound, no controllers: it needs neither ALSA nor udev) as cubeon-engine.
RUN cargo build --release --locked -p cubeon-game --no-default-features --bin cubeon-client \
    && cargo build --release --locked -p cubeon-server --bin cubeon-server \
    && mkdir /out && cp target/release/cubeon-client /out/cubeon-engine && cp target/release/cubeon-server /out/

FROM debian:bookworm-slim
RUN useradd --system --home-dir /data --shell /usr/sbin/nologin cubeon \
    && mkdir -p /data /opt/cubeon/.local/cubeon-client \
    && chown cubeon:cubeon /data
COPY --from=build /out/ /opt/cubeon/
ENV PATH=/opt/cubeon:$PATH \
    CUBEON_NO_AUDIO=1
WORKDIR /data
VOLUME /data
EXPOSE 25565
USER cubeon
# SIGTERM makes cubeon-server stop the game cleanly (it saves first): give it --stop-timeout 180.
CMD ["sh", "-c", "test -f server.toml || cubeon-server init --yes || exit 1; exec cubeon-server run"]
